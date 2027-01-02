package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.command.StoryCommand;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.hunt.HuntPlace;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.Pets;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.HuntPay;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.TravelEvents;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.squad.SquadCheer;
import io.github.masteryoga1.bleach.squad.SquadStars;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The story adventures that go on in this world ({@link Chapter}), kept in the Overworld's saved data. One is played alone or with
 * friends, by every kind of soul, and can be left and taken up again wherever it stood. Nothing of it is ever built: who and what belongs
 * to it is there while one of those who play is near, and is seen by them alone.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class Stories extends SavedData {
    public static final String NAME = "bleach_stories";
    private static final String WORDS = "message.bleach.story.";
    private static final int TICKS = 5, SECOND_TICKS = 20;
    /** From how near the playground Nao sits there, how far off she is gone again, and from how near she calls. */
    private static final double SITS = 48.0, LEAVES = 72.0, CALLS = 14.0;
    /** How near friends are who are taken along at once. */
    private static final double WITH = 40.0;
    /** How long friends are left alone once they have been asked along, and how long one is dizzy. */
    private static final int ASK_AGAIN_TICKS = 15 * SECOND_TICKS, DIZZY_TICKS = 7 * SECOND_TICKS;
    /** How long, and how far about, nothing comes at one who is done at a place. */
    private static final int REST_TICKS = 180 * SECOND_TICKS;
    private static final double RESTS = 40.0;
    private static final int COMPANY_TICKS = 600 * SECOND_TICKS;
    /** From how near one needs no door home. */
    private static final double AT_HOME = 128.0;
    /** What a chapter is worth the first time. */
    private static final int EMERALDS = 6, POINTS = 40, STARS = 1;

    private final List<StoryRun> runs = new ArrayList<>();
    /** The chapters that somebody has been through who was away as they ended. */
    private final Map<UUID, Set<String>> owed = new HashMap<>();
    private final Map<UUID, Long> asked = new HashMap<>();
    /** Those Nao has called to since they came. */
    private final Set<UUID> called = new HashSet<>();

    /** Where and till when somebody is let be. */
    private record Rest(ResourceKey<Level> level, BlockPos at, long till) {
    }

    private final Map<UUID, Rest> rests = new HashMap<>();

    /** Those who have been through a chapter together have the same one: till when they are taken to go on together. */
    private record Company(long till) {
    }

    private final Map<UUID, Company> company = new HashMap<>();

    public static Stories get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Stories::new, Stories::load, null), NAME);
    }

    public static void changed(MinecraftServer server) {
        get(server).setDirty();
    }

    // ---- Who is in one ----

    /** The adventure this player is in, or null. */
    @Nullable
    public static StoryRun of(ServerPlayer player) {
        StoryRun run = get(player.server).run(player.getUUID());
        return run == null || run.quiet ? null : run;
    }

    @Nullable
    private StoryRun run(UUID soul) {
        return runs.stream().filter(run -> run.has(soul)).findFirst().orElse(null);
    }

    /** Whether these two souls play it together and are both where it is going on: no blow of the one that goes wide harms the other there. */
    public static boolean together(MinecraftServer server, UUID one, UUID other) {
        StoryRun run = enabled() ? get(server).run(one) : null;
        return run != null && !run.quiet && run.has(other) && run.isThere(server.getPlayerList().getPlayer(one)) && run.isThere(server.getPlayerList().getPlayer(other));
    }

    public static StoryRecord record(Player player) {
        return player.getData(SoulAttachments.STORY);
    }

    public static boolean enabled() {
        return BleachConfig.get(BleachConfig.STORY);
    }

    /** Whether this player is where its adventure is going on: nothing that fights may come to it there by itself. */
    public static boolean near(ServerPlayer player) {
        if (!enabled()) {
            return false;
        }
        StoryRun run = of(player);
        Rest rest = get(player.server).rests.get(player.getUUID());
        return run != null && run.calm() && run.isThere(player)
                || rest != null && rest.level == player.level().dimension() && rest.till > player.server.overworld().getGameTime() && rest.at.distSqr(player.blockPosition()) < RESTS * RESTS;
    }

    /** Whether Mugi goes about with this player in its adventure now. */
    public static boolean isWithMugi(ServerPlayer player) {
        StoryRun run = enabled() ? of(player) : null;
        Mugi mugi = run == null ? null : run.mugi();
        return mugi != null && mugi.level() == player.level() && mugi.distanceToSqr(player) < WITH * WITH;
    }

    /** What this one had to do here is done: nothing comes at it for a while, so that it can look about, and take the door. */
    void rests(ServerPlayer player) {
        rests.put(player.getUUID(), new Rest(player.level().dimension(), player.blockPosition(), player.server.overworld().getGameTime() + REST_TICKS));
    }

    // ---- Beginning one ----

    /** Begins the next chapter this player does not know, or the first again when it knows them all; why not, or null. */
    @Nullable
    public static Component begin(ServerPlayer player) {
        Chapter next = record(player).next();
        return begin(player, next == null ? Chapter.values()[0] : next);
    }

    /** Begins this chapter for this player and the friends who are near, and lets the others know; why not, or null. */
    @Nullable
    public static Component begin(ServerPlayer player, Chapter chapter) {
        Stories all = get(player.server);
        StoryRun run = all.run(player.getUUID());
        if (enabled() && run != null && !run.quiet && run.isFar(player)) {
            String not = hindrance(player);
            if (not != null) {
                return words("not." + not);
            }
            run.calls(player);
            return null;
        }
        String not = !enabled() ? "off" : run != null && !run.quiet ? "already" : !StoryRun.free(player) ? "busy" : !record(player).opens(chapter) ? "before" : all.nowhere(player.server, chapter) ? "no_town" : null;
        if (not != null) {
            return words("not." + not);
        }
        StoryRun theirs = all.theirs(player, chapter);
        if (theirs != null) {
            all.joins(player, theirs, Component.literal(theirs.members.values().iterator().next()));
            return null;
        }
        if (run == null || run.chapter() != chapter) {
            if (run != null) {
                all.end(run);
            }
            run = new StoryRun(chapter);
            run.members.put(player.getUUID(), player.getGameProfile().getName());
            all.runs.add(run);
        }
        all.loud(run, player);
        return null;
    }

    /** This chapter as one of those has begun it who were with this player in the one just before, or null: they stay together. */
    @Nullable
    private StoryRun theirs(ServerPlayer player, Chapter chapter) {
        Company with = company.get(player.getUUID());
        return with == null || player.server.getTickCount() > with.till ? null : runs.stream()
                .filter(run -> !run.quiet && run.chapter() == chapter && run.open() && run.members.keySet().stream().anyMatch(soul -> company.get(soul) == with)).findFirst().orElse(null);
    }

    /** Why this player, who is in none, can begin no chapter now, in words, or null when it can. Public for the page of fun things. */
    @Nullable
    public static Component refusal(ServerPlayer player) {
        String not = !enabled() ? "off" : !StoryRun.free(player) ? "busy" : isNowhere(player.server) ? "no_town" : null;
        return not == null ? null : words("not." + not);
    }

    /** Whether this world has no town for the story to begin in. */
    public static boolean isNowhere(MinecraftServer server) {
        return get(server).nowhere(server, Chapter.TOWN);
    }

    private boolean nowhere(MinecraftServer server, Chapter chapter) {
        ServerLevel level = StoryRun.level(server, chapter);
        return level == null || chapter.world() == Level.OVERWORLD && KarakuraTown.corner(level) == null;
    }

    /** Begins one whose things stand where a test wants them, whether there is a town or not. Public for tests. */
    public static StoryRun begin(ServerPlayer player, Chapter chapter, Map<String, BlockPos> places) {
        Stories all = get(player.server);
        StoryRun run = new StoryRun(chapter);
        places.forEach(run::place);
        run.members.put(player.getUUID(), player.getGameProfile().getName());
        all.runs.add(run);
        all.loud(run, player);
        return run;
    }

    /** Whether Nao waits for this player to ask her, and has no other for it. Public for tests. */
    public static boolean waitsFor(ServerPlayer player) {
        StoryRun run = get(player.server).run(player.getUUID());
        return run != null && run.quiet;
    }

    /** From now on it is a real one. */
    private void loud(StoryRun run, ServerPlayer player) {
        run.quiet = false;
        run.called = true;
        setDirty();
        opens(run, player);
        for (ServerPlayer mate : Friends.mates(player)) {
            StoryRun other = run(mate.getUUID());
            if ((other == null || other.quiet) && StoryRun.free(mate) && mate.level() == player.level() && mate.distanceToSqr(player) < WITH * WITH && run.open()) {
                come(mate, run);
                mate.sendSystemMessage(words("you_joined", player.getDisplayName()).withStyle(ChatFormatting.AQUA));
                opens(run, mate);
            }
        }
        call(player);
    }

    /** Tells this player that it is in the chapter now. */
    private static void opens(StoryRun run, ServerPlayer player) {
        Chapter chapter = run.chapter();
        player.sendSystemMessage(words("begun", chapter.number(), chapter.title().withStyle(ChatFormatting.GOLD)).withStyle(ChatFormatting.LIGHT_PURPLE));
        player.sendSystemMessage(words("how").withStyle(ChatFormatting.GRAY));
        sound(player, SoundEvents.BOOK_PAGE_TURN, 1.0F);
        sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F);
    }

    /** Big words over the middle of its screen, or small ones over the hotbar where those would be in the way. */
    static void title(ServerPlayer player, MutableComponent big, MutableComponent small) {
        big.withStyle(ChatFormatting.GOLD);
        small.withStyle(ChatFormatting.LIGHT_PURPLE);
        if (!StoryRun.free(player) || SquadCheer.busy(player)) {
            player.displayClientMessage(big.append(": ").append(small), true);
            return;
        }
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(small));
        player.connection.send(new ClientboundSetTitleTextPacket(big));
    }

    private void come(ServerPlayer player, StoryRun run) {
        StoryRun before = run(player.getUUID());
        if (before != null) {
            end(before);
        }
        run.members.put(player.getUUID(), player.getGameProfile().getName());
        // Whoever is there has to be seen by one more.
        run.clear();
        setDirty();
    }

    private void end(StoryRun run) {
        run.over = true;
        run.shuts(null);
        run.clear();
        runs.remove(run);
        setDirty();
    }

    // ---- Friends ----

    /** Tells this one's friends of its adventure, or everybody where it has none, and lets them come to it; why not, or null. */
    @Nullable
    public static Component call(ServerPlayer player) {
        Stories all = get(player.server);
        StoryRun run = of(player);
        if (run == null) {
            return words("not.none");
        }
        run.called = true;
        all.setDirty();
        List<ServerPlayer> friends = Friends.mates(player);
        List<ServerPlayer> others = (Friends.get(player.server).team(player.getUUID()).isEmpty() ? player.server.getPlayerList().getPlayers() : friends).stream().filter(each -> !run.has(each.getUUID())).toList();
        if (others.isEmpty()) {
            return words("not.alone");
        }
        long now = player.server.getTickCount();
        Long before = all.asked.get(player.getUUID());
        if (before != null && now - before < ASK_AGAIN_TICKS) {
            return words("not.asked");
        }
        all.asked.put(player.getUUID(), now);
        for (ServerPlayer each : others) {
            each.sendSystemMessage(words("calls", player.getDisplayName(), run.chapter().title()).withStyle(ChatFormatting.LIGHT_PURPLE).append(" ").append(click("click.join", "join " + player.getGameProfile().getName())));
            sound(each, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2F);
        }
        return null;
    }

    /** Whether there is room for this player in the adventure that this other one is in, and it may come to it. */
    static boolean open(ServerPlayer host, ServerPlayer guest) {
        StoryRun run = of(host);
        return run != null && run.open() && StoryRun.asks(host, guest);
    }

    /** Takes this player into the adventure that this other one is in; why not, or null. */
    @Nullable
    public static Component join(ServerPlayer player, ServerPlayer friend) {
        StoryRun run = of(friend);
        String not = !enabled() ? "off" : of(player) != null ? "already" : !StoryRun.free(player) ? "busy" : run == null ? "friend_none" : !run.open() ? "full" : !StoryRun.asks(friend, player) ? "not_friend" : null;
        if (not != null) {
            return words("not." + not, friend.getDisplayName());
        }
        get(player.server).joins(player, run, friend.getDisplayName());
        return null;
    }

    private void joins(ServerPlayer player, StoryRun run, Component friend) {
        run.each(player.server, each -> each.sendSystemMessage(words("joined", player.getDisplayName()).withStyle(ChatFormatting.AQUA)));
        come(player, run);
        player.sendSystemMessage(words("you_joined", friend).withStyle(ChatFormatting.AQUA));
        opens(run, player);
    }

    /** Takes this player out of its adventure; why not, or null. */
    @Nullable
    public static Component leave(ServerPlayer player) {
        Stories all = get(player.server);
        StoryRun run = of(player);
        if (run == null) {
            return words("not.none");
        }
        run.shuts(player.getUUID());
        run.members.remove(player.getUUID());
        run.told.remove(player.getUUID());
        run.clear();
        all.setDirty();
        BleachNetwork.sendStory(player, null);
        if (run.members.isEmpty()) {
            all.end(run);
        } else {
            run.each(player.server, each -> each.sendSystemMessage(words("left", player.getDisplayName()).withStyle(ChatFormatting.GRAY)));
        }
        all.company.remove(player.getUUID());
        // Nao does not call the one who has just gone.
        all.called.add(player.getUUID());
        player.sendSystemMessage(words("stopped").withStyle(ChatFormatting.GRAY));
        return null;
    }

    // ---- The dream doors ----

    /** Worlds that keep whoever is in them: no dream door is a way out of them, nor back into them. */
    private static final Set<ResourceKey<Level>> KEEP = Set.of(BleachWorlds.HELL, BleachWorlds.DANGAI, BleachWorlds.SCHATTEN_BEREICH, BleachWorlds.REIOKYU, BleachWorlds.WAHRWELT, BleachWorlds.DIGITAL_SPACE);

    /** Why no dream door takes this player away now, as the end of the words' key, or null when one may: it is no way out of a fight. */
    @Nullable
    static String hindrance(ServerPlayer player) {
        String not = Duel.hindrance(player);
        return !StoryRun.free(player) ? "busy" : KEEP.contains(player.level().dimension()) ? "kept" : player.isPassenger() || player.isVehicle() ? "riding"
                // To whoever only builds or stands on something odd it comes all the same.
                : "watching".equals(not) || "unsteady".equals(not) ? null : not;
    }

    /** Opens a door for this player to where it stood before a dream door first took it elsewhere; why not, or null. */
    @Nullable
    public static Component home(ServerPlayer player) {
        String not = record(player).home().isEmpty() ? "no_home" : hindrance(player);
        if (not != null) {
            return words("not." + not);
        }
        StoryThing door = StoryThing.home(player.serverLevel(), StoryRun.before(player), player);
        player.serverLevel().getEntitiesOfClass(StoryThing.class, player.getBoundingBox().inflate(32.0), one -> one.leadsHome() && one.broadcastToPlayer(player)).forEach(StoryThing::burst);
        player.serverLevel().addFreshEntity(door);
        player.sendSystemMessage(words("home_door").withStyle(ChatFormatting.LIGHT_PURPLE));
        sound(player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.8F);
        return null;
    }

    /** This player has walked into this door. */
    static void through(ServerPlayer player, StoryThing door) {
        String not = hindrance(player);
        if (!enabled() && !door.leadsHome() || not != null) {
            if (not != null) {
                player.displayClientMessage(words("not." + not), true);
            }
            return;
        }
        GlobalPos left = GlobalPos.of(player.level().dimension(), player.blockPosition());
        StoryRecord record = record(player);
        if (door.leadsHome()) {
            StoryRun run = of(player);
            if (run != null) {
                run.lets(player);
            }
            if (goesHome(player, record.home())) {
                player.setData(SoulAttachments.STORY, record(player).withHome(Optional.empty()));
            }
        } else if (door.run() != null && door.run().takes(player)) {
            GlobalPos from = record.home().isEmpty() || left.dimension() == Level.OVERWORLD ? left : record.home().get();
            // Whoever is brought back to its own world is at home there, unless its home is far off in it.
            boolean back = from.dimension() == player.level().dimension() && from.pos().distSqr(player.blockPosition()) < AT_HOME * AT_HOME;
            player.setData(SoulAttachments.STORY, record(player).withHome(back ? Optional.empty() : Optional.of(from)));
        }
        door.burst();
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F);
    }

    /** Whoever comes back to its home's world some other way needs no door there any more. */
    @SubscribeEvent
    public static void onTravelled(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && record(player).home().filter(home -> home.dimension() == event.getTo()).isPresent()) {
            player.setData(SoulAttachments.STORY, record(player).withHome(Optional.empty()));
        }
    }

    private static boolean goesHome(ServerPlayer player, Optional<GlobalPos> home) {
        ServerLevel level = home.map(at -> player.server.getLevel(at.dimension())).orElse(null);
        Vec3 spot = level == null ? null : TravelEvents.landing(player, level, home.get().pos().getBottomCenter());
        return spot != null ? TravelEvents.carry(player, level, spot, player.getYRot()) : TravelEvents.letBack(player, home);
    }

    // ---- A hand on something ----

    /** This player has put a hand on somebody or something of an adventure. */
    static void touch(ServerPlayer player, StoryPart part) {
        StoryRun run = part.run();
        if (run == null || run.over || !run.has(player.getUUID()) || !StoryRun.free(player)) {
            return;
        }
        boolean begins = run.quiet;
        if (begins) {
            // It asks Nao what is the matter: so it begins, and she tells at once.
            Component not = begin(player, run.chapter());
            if (not != null) {
                player.displayClientMessage(not, true);
                return;
            }
        }
        if (!(part instanceof Entity one)) {
            return;
        }
        Scene scene = run.scene();
        if (!begins && part instanceof StoryFigure figure && scene.aim(run, player) != figure) {
            // Whoever has nothing new to say tells once more what there is to do.
            figure.talks();
            run.say(player, List.of(new StoryLine(figure.face(), scene.tells(run))), false);
            return;
        }
        scene.touched(run, player, one);
    }

    /** This player has read what was said to it. */
    public static void read(ServerPlayer player, int id) {
        StoryRun run = of(player);
        if (run != null) {
            run.read(player, id);
        }
    }

    // ---- Foes ----

    /** One of them hits this player for such a share of its whole health. Whom that might kill is dizzy instead, and is let be for a while. Public for tests. */
    public static void strike(LivingEntity foe, ServerPlayer player, float share) {
        float harm = player.getMaxHealth() * share;
        if (player.getHealth() <= harm * 2.0F) {
            dizzy(foe, player);
        } else {
            player.hurt(foe.damageSources().mobAttack(foe), harm);
        }
    }

    private static void dizzy(LivingEntity foe, ServerPlayer player) {
        StoryRun run = foe instanceof StoryFoe one ? one.run() : null;
        if (run == null || run.isDizzy(player)) {
            return;
        }
        run.dizzy(player, DIZZY_TICKS);
        player.displayClientMessage(words("dizzy").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        sound(player, SoundEvents.ALLAY_ITEM_GIVEN, 0.7F);
        player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getEyeY(), player.getZ(), 6, 0.5, 0.4, 0.5, 0.0);
    }

    /** The fight is won: half of its health comes back. */
    static void comforts(ServerPlayer player) {
        sound(player, SoundEvents.PLAYER_LEVELUP, 1.3F);
        player.heal(player.getMaxHealth() * 0.5F);
        player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getEyeY(), player.getZ(), 5, 0.5, 0.4, 0.5, 0.0);
    }

    /** This one has beaten it: Mugi eats what is left. */
    static void beaten(LivingEntity foe, ServerPlayer by) {
        StoryRun run = foe instanceof StoryFoe one ? one.run() : null;
        if (run == null) {
            return;
        }
        Mugi mugi = run.mugi();
        Vec3 from = foe.position().add(0.0, foe.getBbHeight() * 0.5, 0.0), to = mugi == null ? from.add(0.0, 2.0, 0.0) : mugi.position().add(0.0, 0.5, 0.0);
        run.each(by.server, each -> {
            for (int step = 0; step <= 12 && each.level() == foe.level(); step++) {
                Vec3 at = from.lerp(to, step / 12.0);
                each.serverLevel().sendParticles(each, ParticleTypes.WITCH, true, at.x, at.y, at.z, 2, 0.08, 0.08, 0.08, 0.0);
            }
        });
        if (mugi != null) {
            mugi.eats();
        }
        run.scene().beaten(run, foe);
        changed(by.server);
    }

    // ---- The end of a chapter ----

    /** All of this chapter is done: those who are in the game have what they are due, and the others as they come back. */
    static void finish(MinecraftServer server, StoryRun run) {
        Stories all = get(server);
        Chapter chapter = run.chapter();
        Company company = new Company(server.getTickCount() + COMPANY_TICKS);
        for (UUID soul : run.members.keySet()) {
            all.company.put(soul, company);
            ServerPlayer player = server.getPlayerList().getPlayer(soul);
            // What is given to the dead, or to who plays in a bag that is not its own, would be lost.
            boolean there = player != null && StoryRun.free(player);
            if (!there) {
                all.owed.computeIfAbsent(soul, one -> new HashSet<>()).add(chapter.key());
            }
            if (player != null) {
                BleachNetwork.sendStory(player, null);
                all.called.add(soul);
                all.rests(player);
                title(player, words("done", chapter.number()), chapter.title());
                if (there) {
                    ends(player, chapter);
                }
            }
        }
        // They wave a little while, and are gone.
        run.over = true;
        run.shuts(null);
        all.runs.remove(run);
        all.setDirty();
    }

    /** What this player has of it. */
    private static void ends(ServerPlayer player, Chapter chapter) {
        StoryRecord before = record(player);
        List<Component> gifts = new ArrayList<>();
        player.sendSystemMessage(Component.translatable("story.bleach." + chapter.key() + ".done").withStyle(ChatFormatting.LIGHT_PURPLE));
        sound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.2F);
        if (before.has(chapter)) {
            player.sendSystemMessage(words("again").withStyle(ChatFormatting.GRAY));
        } else {
            player.setData(SoulAttachments.STORY, before.with(chapter));
            for (Component gift : HuntPay.pay(player, EMERALDS, POINTS, false)) {
                gifts.add(words("paid", gift));
                player.sendSystemMessage(words("paid", gift).withStyle(ChatFormatting.GREEN));
            }
            SquadStars.earn(player, STARS);
        }
        // Mugi fills a jar each time, so that whoever plays it again with friends has one more to put up.
        ItemStack jar = ModItems.DREAM_JARS.get(chapter.jar()).toStack();
        Component named = words("jar", jar.getHoverName());
        ItemHandlerHelper.giveItemToPlayer(player, jar);
        gifts.addFirst(words("paid", named));
        player.sendSystemMessage(words("paid", named).withStyle(ChatFormatting.GREEN));
        if (stays(player)) {
            gifts.add(words("mugi"));
        }
        Milestones.grant(player, Milestones.story(chapter));
        Component next = record(player).next() == null ? words("more") : words("next", click("click.next", "start"));
        player.sendSystemMessage(next.copy().withStyle(ChatFormatting.GRAY));
        BleachNetwork.sendStoryEnd(player, new StoryEnd(chapter.ordinal(), gifts, record(player).next() != null, record(player).home().isPresent()));
        if (record(player).home().isPresent()) {
            player.sendSystemMessage(words("home", click("click.home", "home")).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Mugi goes with whoever has been through all of the story, if it does not yet; false where it does, or there are no such friends. */
    private static boolean stays(ServerPlayer player) {
        if (!record(player).has(StoryRecord.LAST) || !Pets.enabled() || !Pets.befriend(player, PetKind.BAKU, null)) {
            return false;
        }
        // They know each other well by now.
        Pets.setHearts(player, PetKind.BAKU, Pets.HELPS);
        if (!SoulLogic.seesSpirits(player)) {
            player.sendSystemMessage(words("mugi.later").withStyle(ChatFormatting.GRAY));
        }
        return true;
    }

    /** For operators: this player knows these chapters, and is in none. */
    public static void know(ServerPlayer player, List<Chapter> chapters) {
        player.setData(SoulAttachments.STORY, new StoryRecord(chapters.stream().map(Chapter::key).toList(), record(player).home()));
        if (of(player) != null) {
            leave(player);
        }
        get(player.server).called.remove(player.getUUID());
    }

    // ---- As it goes on ----

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % TICKS == 0) {
            get(server).tick(server);
        }
    }

    private void tick(MinecraftServer server) {
        if (!owed.isEmpty() && server.getTickCount() % SECOND_TICKS == 0) {
            List.copyOf(owed.keySet()).stream().map(server.getPlayerList()::getPlayer).filter(player -> player != null).forEach(this::pays);
        }
        if (!enabled()) {
            // Nothing of it is there, but where each was is kept for when it is turned on again.
            runs.stream().filter(run -> run.quiet).toList().forEach(this::end);
            runs.forEach(run -> {
                run.clear();
                run.shuts(null);
                run.each(server, each -> {
                    if (run.told.remove(each.getUUID()) != null) {
                        BleachNetwork.sendStory(each, null);
                    }
                });
            });
            return;
        }
        if (server.getTickCount() % SECOND_TICKS == 0) {
            sitDown(server);
        }
        for (StoryRun run : List.copyOf(runs)) {
            if (run.over) {
                continue;
            }
            run.tick(server);
            if (!run.over) {
                run.each(server, each -> tell(run, each));
            }
        }
    }

    private static void tell(StoryRun run, ServerPlayer player) {
        StoryView view = run.view(player);
        if (view == null ? run.told.remove(player.getUUID()) != null : !view.equals(run.told.put(player.getUUID(), view))) {
            BleachNetwork.sendStory(player, view);
        }
    }

    /** Nao sits by the swings for everybody who does not know the first chapter, and calls whoever comes by; and is gone when they are. Public for tests. */
    public void sitDown(MinecraftServer server) {
        ServerLevel level = StoryRun.level(server, Chapter.TOWN);
        BlockPos swings = level == null ? null : HuntPlace.SWINGS.at(level);
        for (StoryRun run : List.copyOf(runs)) {
            if (run.quiet && (swings == null || run.here(level).stream().noneMatch(each -> each.blockPosition().distSqr(swings) < LEAVES * LEAVES))) {
                end(run);
            }
        }
        if (swings == null) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            double far = player.blockPosition().distSqr(swings);
            if (far > SITS * SITS || record(player).has(Chapter.TOWN) || !StoryRun.free(player)) {
                continue;
            }
            StoryRun run = run(player.getUUID());
            if (run == null) {
                run = new StoryRun(Chapter.TOWN);
                run.quiet = true;
                run.members.put(player.getUUID(), player.getGameProfile().getName());
                runs.add(run);
            }
            if (run.quiet && far < CALLS * CALLS && TownTrouble.active() == null && called.add(player.getUUID())) {
                player.sendSystemMessage(words("psst").withStyle(ChatFormatting.LIGHT_PURPLE));
                sound(player, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.4F);
            }
        }
    }

    // ---- Rules ----

    /** Nothing harms whoever reads what somebody says to it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHarm(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            StoryRun run = of(player);
            if (run != null && (run.sheltered(player) || run.rests(player) && event.getSource().getEntity() instanceof StoryFoe)) {
                event.setCanceled(true);
            }
        }
    }

    /** A foe of the story never kills. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHarmed(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getSource().getEntity() instanceof StoryFoe foe)) {
            return;
        }
        if (event.getNewDamage() >= player.getHealth() - 1.0F) {
            event.setNewDamage(0.0F);
            dizzy((LivingEntity) foe, player);
        } else if (foe.run() != null) {
            foe.run().takes(player, event.getNewDamage());
        }
    }

    /** What has healed since the foes of the story took it needs no giving back. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHealed(LivingHealEvent event) {
        StoryRun run = event.getEntity() instanceof ServerPlayer player ? of(player) : null;
        if (run != null) {
            run.heals(event.getEntity().getUUID(), event.getAmount());
        }
    }

    @SubscribeEvent
    public static void onRespawned(PlayerEvent.PlayerRespawnEvent event) {
        StoryRun run = event.getEntity() instanceof ServerPlayer player ? of(player) : null;
        if (run != null) {
            run.heals(event.getEntity().getUUID(), Float.MAX_VALUE);
        }
    }

    /** What those shoot who do not see it goes through it. */
    @SubscribeEvent
    public static void onShot(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof StoryPart part
                && !(event.getProjectile().getOwner() instanceof ServerPlayer by && part.run() != null && part.run().has(by.getUUID()))) {
            event.setCanceled(true);
        }
    }

    /** What lives about the place of a scene lets those be who play it, unless they begin with it. A raid on the town is not stopped by it. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && event.getEntity() instanceof Mob mob && !(mob instanceof StoryFoe)
                && mob.getLastHurtByMob() != player && TownTrouble.active() == null && near(player)) {
            event.setCanceled(true);
        }
    }

    /** Whoever comes back has an empty screen, and may be due something. */
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Stories all = get(player.server);
            all.runs.forEach(run -> run.told.remove(player.getUUID()));
            all.called.remove(player.getUUID());
            all.pays(player);
            if (StoryRun.free(player)) {
                // Where there were no such friends as the story ended.
                stays(player);
            }
        }
    }

    /** Gives this player what it is due of chapters that ended without it, as soon as it can hold it. */
    private void pays(ServerPlayer player) {
        Set<String> due = StoryRun.free(player) ? owed.remove(player.getUUID()) : null;
        if (due != null) {
            setDirty();
            due.stream().map(Chapter::of).filter(chapter -> chapter != null).sorted().forEach(chapter -> ends(player, chapter));
        }
    }

    // ---- Words and sounds ----

    static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.playNotifySound(sound, SoundSource.PLAYERS, 0.7F, pitch);
    }

    private static MutableComponent click(String words, String typed) {
        String command = "/" + StoryCommand.NAME + " " + typed;
        return ComponentUtils.wrapInSquareBrackets(words(words)).withStyle(style -> style.withColor(ChatFormatting.GREEN).withBold(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.bleach.friends.click", command))));
    }

    static MutableComponent words(String last, Object... about) {
        return Component.translatable(WORDS + last, about);
    }

    // ---- Kept with the world ----

    /** Never throws: what can't be read is left out. */
    public static Stories load(CompoundTag tag, HolderLookup.Provider registries) {
        Stories loaded = new Stories();
        for (Tag each : tag.getList("runs", Tag.TAG_COMPOUND)) {
            try {
                StoryRun.CODEC.parse(NbtOps.INSTANCE, each).resultOrPartial(why -> BleachMod.LOGGER.warn("Left out a story adventure: {}", why)).filter(run -> !run.members.isEmpty()).ifPresent(loaded.runs::add);
            } catch (IllegalArgumentException why) {
                BleachMod.LOGGER.warn("Left out a story adventure: {}", why.getMessage());
            }
        }
        CompoundTag due = tag.getCompound("owed");
        for (String soul : due.getAllKeys()) {
            try {
                Set<String> chapters = new HashSet<>();
                due.getList(soul, Tag.TAG_STRING).forEach(each -> chapters.add(each.getAsString()));
                loaded.owed.put(UUID.fromString(soul), chapters);
            } catch (IllegalArgumentException why) {
                BleachMod.LOGGER.warn("Left out what a story adventure owes: {}", why.getMessage());
            }
        }
        return loaded;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag all = new ListTag();
        runs.stream().filter(run -> !run.quiet).forEach(run -> all.add(StoryRun.CODEC.encodeStart(NbtOps.INSTANCE, run).getOrThrow()));
        tag.put("runs", all);
        CompoundTag due = new CompoundTag();
        owed.forEach((soul, chapters) -> {
            ListTag list = new ListTag();
            chapters.forEach(chapter -> list.add(StringTag.valueOf(chapter)));
            due.put(soul.toString(), list);
        });
        tag.put("owed", due);
        return tag;
    }
}
