package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The little stories of Karakura Town: Karin feels who needs help, and tells a soul that can fight, one after the other.
 * Each is played once by each soul ({@link TownStory}); how many a soul has been through is in its {@link TownRecord}.
 */
public final class TownStories {
    /** Them all, in the order Karin tells them. {@code worth} is what one is worth, as the fall of a Hollow with this reiatsu. */
    public enum Tale {
        /** The ghost girl by the pole, whose flowers were kicked over. */
        GIRL(200.0F, TownTales.Girl::new),
        /** The ghost boy in the park who only wants to play, and the Hexapodus that has smelt him. */
        BOY(250.0F, TownTales.Boy::new),
        /** The parakeet that brings bad luck, the boy in it, and the Shrieker who put him there. */
        PARAKEET(400.0F, TownTales.Parakeet::new),
        /** Don Kanonji's show at the old hospital, and what his cane does to the ghost there. */
        SHOW(500.0F, TownTales.Show::new),
        /** The Hollows over the crossing, and the Menos Grande that comes after them. */
        MENOS(900.0F, TownTales.Menos::new);

        private final float worth;
        private final BiFunction<ServerPlayer, BlockPos, TownStory> played;

        Tale(float worth, BiFunction<ServerPlayer, BlockPos, TownStory> played) {
            this.worth = worth;
            this.played = played;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Component title() {
            return Component.translatable("event.bleach.karakura.story." + key());
        }

        /** The key of a line of this tale's. */
        String words(String kind, Object line) {
            return kind + ".bleach.karakura.story." + key() + "." + line;
        }
    }

    /** What a soul is thanked with for each. */
    private static final int EXPERIENCE = 100, EMERALDS = 5;
    /** On creatures of vanilla's that play in one: a world that was closed in the middle of it opens without them. */
    static final String CAST = "bleach.karakura_story";

    private static final Map<UUID, TownStory> RUNNING = new HashMap<>();

    private TownStories() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(TownStories::onServerTick);
        bus.addListener((ServerStoppedEvent event) -> RUNNING.clear());
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> leave(event.getEntity()));
        // Before what a blade in the hand does, or a seed for a parrot.
        bus.addListener(EventPriority.HIGH, TownStories::onInteract);
        bus.addListener((EntityJoinLevelEvent event) -> {
            if (event.loadedFromDisk() && event.getEntity().getTags().contains(CAST)) {
                event.setCanceled(true);
            }
        });
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        for (TownStory story : List.copyOf(RUNNING.values())) {
            story.tick();
        }
        RUNNING.values().removeIf(TownStory::over);
    }

    private static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator()
                && (event.getTarget() instanceof PlusSpirit plus && plus.isTale() || event.getTarget().getTags().contains(CAST))) {
            TownStory story = RUNNING.get(player.getUUID());
            // To anyone else they have nothing to say, and to the other hand neither.
            if (event.getHand() != InteractionHand.MAIN_HAND || story == null || story.over() || story.touched(player, event.getTarget())) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        }
    }

    // ---- Which ----

    /** The tale this soul is in now, or null. */
    @Nullable
    public static Tale playing(Player soul) {
        TownStory story = RUNNING.get(soul.getUUID());
        return story == null || story.over() ? null : story.tale;
    }

    /** The next this soul has not been through, or null when it knows them all. */
    @Nullable
    public static Tale next(TownRecord record) {
        return record.stories() < Tale.values().length ? Tale.values()[Math.max(record.stories(), 0)] : null;
    }

    /** Whether this soul can hear the next now. */
    static boolean ready(ServerPlayer soul) {
        return next(TownFavours.record(soul)) != null && playing(soul) == null && TownTrouble.active() == null
                && TownTrouble.fights(soul) && soul.level().getDifficulty() != Difficulty.PEACEFUL;
    }

    /** What to do now in the tale this soul is in, or null. */
    @Nullable
    static Component line(ServerPlayer soul) {
        TownStory story = RUNNING.get(soul.getUUID());
        return story == null || story.over() ? null : story.line(soul);
    }

    // ---- Beginning and end ----

    /** Begins this one for this soul, in the town it is in; false if it can't be there, or there is no town around it. */
    public static boolean begin(ServerPlayer soul, Tale tale) {
        BlockPos corner = KarakuraTown.contains(soul.level(), soul.blockPosition()) ? KarakuraTown.corner(soul.serverLevel()) : null;
        if (corner == null || !TownTrouble.fights(soul) || soul.level().getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        begin(soul, tale, corner);
        return true;
    }

    /** The same in a town of this corner, whatever stands there. Public for tests. */
    public static void begin(ServerPlayer soul, Tale tale, BlockPos corner) {
        leave(soul);
        RUNNING.put(soul.getUUID(), tale.played.apply(soul, corner));
    }

    /** Whatever this soul was in the middle of is over. False if it was in none. */
    public static boolean leave(Player soul) {
        TownStory story = RUNNING.remove(soul.getUUID());
        if (story != null) {
            story.end();
        }
        return story != null;
    }

    /** The soul has been through this one to its good end. */
    static void told(ServerPlayer soul, Tale tale) {
        SoulData data = SoulLogic.get(soul);
        SoulLogic.grow(data, HollowLogic.killGrowth(tale.worth, data.maxReiryoku(), false));
        soul.giveExperiencePoints(EXPERIENCE);
        TownFavours.pay(soul, EMERALDS);
        TownRecord record = TownFavours.record(soul);
        // One heard again by a command counts for nothing more.
        int known = Math.max(record.stories(), tale.ordinal() == record.stories() ? tale.ordinal() + 1 : 0), all = Tale.values().length;
        soul.setData(SoulAttachments.TOWN, record.withStories(known));
        soul.level().playSound(null, soul.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
        soul.sendSystemMessage(Component.translatable("message.bleach.karakura.story.told", tale.title(), known, all, EMERALDS)
                .withStyle(ChatFormatting.GREEN));
        if (known == all) {
            if (record.stories() < all) {
                soul.sendSystemMessage(Component.translatable("message.bleach.karakura.story.all").withStyle(ChatFormatting.GOLD));
            }
            Milestones.grant(soul, Milestones.KARAKURA_STORIES);
        }
    }

    // ---- How it stands, for the tests ----

    /** Where the soul has to go now in the tale it is in, or null. */
    @Nullable
    public static Vec3 aim(Player soul) {
        TownStory story = RUNNING.get(soul.getUUID());
        return story == null ? null : story.aim();
    }

    /** The ghost of the tale it is in, or null. */
    @Nullable
    public static PlusSpirit ghost(Player soul) {
        TownStory story = RUNNING.get(soul.getUUID());
        return story == null ? null : story.ghost;
    }

    /** The Hollows that are after it. */
    public static List<Hollow> hunters(Player soul) {
        TownStory story = RUNNING.get(soul.getUUID());
        return story == null ? List.of() : List.copyOf(story.hollows());
    }

    // ---- Its ghosts ----

    /** Whether this Hollow is one of those that are after this ghost of a tale: no other sees it as prey. */
    public static boolean hunts(Hollow hollow, PlusSpirit ghost) {
        return RUNNING.values().stream().anyMatch(story -> story.ghost == ghost && story.hollows().contains(hollow));
    }

    /** Whether this ghost of a tale may be sent on by this soul: it is the soul's own, and safe. */
    static boolean mayGo(Player performer, Entity ghost) {
        TownStory story = RUNNING.get(performer.getUUID());
        return story != null && !story.over() && story.ghost == ghost && story.freed();
    }
}
