package io.github.masteryoga1.bleach.pet;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.SpiritPet;
import io.github.masteryoga1.bleach.item.Cooked;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.story.Stories;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The little spirits players are friends with. What one is lives in its friend's {@link PetRecord}; its body ({@link
 * SpiritPet}) is never saved, and is set down beside its friend again wherever that one goes, so none is ever lost. It
 * cannot be hurt and never leaves: unfed, it is only hungry, and does nothing for its friend until it has eaten.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class Pets {
    /** How often a player's is looked at, and how many of those looks make the minute its bond grows by. */
    public static final int LOOK_TICKS = 10;
    private static final int MINUTE_LOOKS = 120;
    /** What its bond grows by with a meal, a stroke or a ball brought back, which count twice a minute, and a minute side by side. */
    public static final int FED = 12, TREATED = 24, STROKED = 3, PLAYED = 6, TOGETHER = 1;
    public static final long STROKE_REST = 600L;
    /** The hearts from which it helps, and from which it brings things, a Minecraft day apart. */
    public static final int HELPS = 2, BRINGS = 3;
    private static final long GIFT_REST = 24_000L;
    /** One in so many looks it brings what it has found, once that time has come. */
    private static final int GIFT_ODDS = 60;
    /** One in so many looks a merry one sparkles; and how near it must be to eat with its friend. */
    private static final int MERRY_ODDS = 4;
    private static final double BITE = 12.0;
    /** How far its body may be from its friend before it is set down beside that one afresh. */
    private static final double LEASH = 40.0;
    /** The body of each player's that is out. Only the server's own thread asks. */
    private static final Map<UUID, SpiritPet> BODIES = new HashMap<>();

    private Pets() {
    }

    public static boolean enabled() {
        return BleachConfig.get(BleachConfig.PETS);
    }

    public static PetRecord record(ServerPlayer player) {
        return player.getData(SoulAttachments.PETS);
    }

    private static void set(ServerPlayer player, PetRecord record) {
        player.setData(SoulAttachments.PETS, record);
    }

    private static void change(ServerPlayer player, PetKind kind, UnaryOperator<Pet> change) {
        PetRecord record = record(player);
        Pet pet = record.pet(kind);
        if (pet != null) {
            set(player, record.with(kind, change.apply(pet)));
        }
    }

    /** The body of this player's that is out, or null. */
    @Nullable
    public static SpiritPet bodyOf(ServerPlayer player) {
        SpiritPet body = BODIES.get(player.getUUID());
        return body == null || body.isRemoved() ? null : body;
    }

    /** Whether a little spirit can be beside this player now: not on a stage of Yukio's, in a duel or in the Dangai, and not while that one sees no spirits. */
    public static boolean mayBeWith(ServerPlayer player) {
        return enabled() && player.isAlive() && !player.isSpectator() && SoulLogic.seesSpirits(player) && !Duel.isGuest(player)
                && player.level().dimension() != BleachWorlds.DANGAI && player.level().dimension() != BleachWorlds.DIGITAL_SPACE;
    }

    /** The same for this kind: the one out of the story is there with its friend while that one plays it, and there are no two of it. */
    private static boolean mayBeWith(ServerPlayer player, PetKind kind) {
        return mayBeWith(player) && (kind.roams() || !Stories.isWithMugi(player));
    }

    /** The one that is with this player now and well fed, for what it does for its friend; null for none. */
    @Nullable
    static PetKind helper(ServerPlayer player) {
        PetKind kind = record(player).company();
        return kind != null && mayBeWith(player, kind) && !record(player).pet(kind).isHungry(player.level().getGameTime()) ? kind : null;
    }

    // ---- Making friends ----

    /**
     * Makes this player a friend of this kind, which comes along at once, in this body if there is one; what was along goes
     * home. Returns false if it has one of the kind already.
     */
    public static boolean befriend(ServerPlayer player, PetKind kind, @Nullable SpiritPet body) {
        PetRecord record = record(player);
        if (record.has(kind)) {
            return false;
        }
        // One out of a tale has the name it has there.
        Pet pet = Pet.fresh(kind.roams() ? kind.names().get(player.getRandom().nextInt(kind.names().size())) : kind.names().getFirst(), player.level().getGameTime());
        set(player, record.with(kind, pet).withAlong(kind));
        dismiss(player);
        if (body != null) {
            body.follow(player);
            body.show(pet, player.level().getGameTime());
            BODIES.put(player.getUUID(), body);
        }
        player.sendSystemMessage(words("friends", kind.title().copy().withStyle(ChatFormatting.WHITE), called(pet)).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (record.pets().isEmpty()) {
            player.sendSystemMessage(words("first", Component.literal("/pets").withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GRAY));
        }
        Milestones.grant(player, Milestones.PET);
        if (Arrays.stream(PetKind.values()).filter(PetKind::roams).allMatch(record(player)::has)) {
            Milestones.grant(player, Milestones.PET_ALL);
        }
        return true;
    }

    /** Ends a friendship: only for operators, and the tests. */
    public static boolean forget(ServerPlayer player, PetKind kind) {
        PetRecord record = record(player);
        if (!record.has(kind)) {
            return false;
        }
        set(player, (record.company() == kind ? record.withAlong(null) : record).without(kind));
        look(player);
        return true;
    }

    /** Makes this one so fond of its friend, without a word about it; for operators, and the tests. */
    public static boolean setHearts(ServerPlayer player, PetKind kind, int hearts) {
        boolean has = record(player).has(kind);
        change(player, kind, pet -> pet.withBond(Pet.bondOf(hearts)));
        return has;
    }

    /** Has the one that is along need food now; for operators, and the tests. */
    public static boolean starve(ServerPlayer player) {
        PetKind kind = record(player).company();
        if (kind != null) {
            change(player, kind, pet -> pet.withFed(player.level().getGameTime() - Pet.FULL));
            refresh(player);
        }
        return kind != null;
    }

    /** Has the one that is along bring something now; for operators. */
    public static boolean giftNow(ServerPlayer player) {
        SpiritPet body = bodyOf(player);
        if (body != null) {
            bring(player, body);
        }
        return body != null;
    }

    // ---- Coming along ----

    /** Calls this one along, and sends home what was. Returns why not, or null. */
    @Nullable
    public static Component call(ServerPlayer player, PetKind kind) {
        if (!enabled()) {
            return words("off");
        }
        PetRecord record = record(player);
        Pet pet = record.pet(kind);
        if (pet == null) {
            return words("none", kind.title(), kind.home());
        }
        if (!mayBeWith(player, kind)) {
            return words(mayBeWith(player) ? "in_story" : "not_here", called(pet));
        }
        set(player, record.withAlong(kind));
        look(player);
        say(player, words("comes", called(pet)));
        return null;
    }

    /** Sends home whichever is along. Returns why not, or null. */
    @Nullable
    public static Component sendHome(ServerPlayer player) {
        PetRecord record = record(player);
        PetKind kind = record.company();
        if (kind == null) {
            return words("none_along");
        }
        set(player, record.withAlong(null));
        look(player);
        say(player, words("goes", called(record.pet(kind))));
        return null;
    }

    /** Gives this one a name of the player's choosing. Returns why not, or null. */
    @Nullable
    public static Component rename(ServerPlayer player, PetKind kind, String name) {
        String clean = StringUtil.filterText(name).strip();
        if (!record(player).has(kind)) {
            return words("none", kind.title(), kind.home());
        }
        if (clean.isEmpty()) {
            return words("no_name");
        }
        change(player, kind, pet -> pet.withName(clean));
        refresh(player);
        say(player, words("named", called(record(player).pet(kind))));
        return null;
    }

    private static void dismiss(ServerPlayer player) {
        SpiritPet body = BODIES.remove(player.getUUID());
        if (body != null && !body.isRemoved()) {
            body.leave();
        }
    }

    /** Has the one that is out go home for now, with what it carries in its friend's bag: before all that one has is noted down. */
    public static void putAway(ServerPlayer player) {
        dismiss(player);
    }

    private static void refresh(ServerPlayer player) {
        PetKind kind = record(player).company();
        SpiritPet body = bodyOf(player);
        if (kind != null && body != null && body.kind() == kind) {
            body.show(record(player).pet(kind), player.level().getGameTime());
        }
    }

    // ---- Caring for it ----

    /** This player holds out what it has in hand, or an empty hand, to this one: its own, a friend's or a wild one. */
    public static void touched(ServerPlayer player, SpiritPet body) {
        ItemStack held = player.getMainHandItem();
        if (!enabled()) {
            return;
        }
        if (body.isWild()) {
            if (body.kind().eats(held)) {
                body.takes(player, held);
            } else {
                say(player, words("wants", body.kind().title(), body.kind().snack().getDescription()));
            }
            return;
        }
        boolean own = body == bodyOf(player);
        if (held.isEmpty()) {
            if (own && player.isShiftKeyDown()) {
                body.setStaying(!body.isStaying());
                say(player, words(body.isStaying() ? "stays" : "follows", body.getName()));
            } else {
                stroke(player, body, own);
            }
        } else if (!own) {
            Player friend = body.friend();
            say(player, friend == null ? words("not_yours", body.getName()) : words("not_yours.of", body.getName(), friend.getDisplayName()));
        } else if (body.kind().eats(held)) {
            feed(player, body, held);
        } else if (held.getItem() instanceof DyeItem dye) {
            tie(player, body.kind(), dye.getDyeColor().getTextureDiffuseColor());
            held.consume(1, player);
            body.beGlad();
        } else if (held.is(Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME) && rename(player, body.kind(), held.getHoverName().getString()) == null) {
            held.consume(1, player);
        }
    }

    private static void stroke(ServerPlayer player, SpiritPet body, boolean own) {
        body.beGlad();
        long now = player.level().getGameTime();
        Pet pet = own ? record(player).pet(body.kind()) : null;
        if (pet != null) {
            if (pet.hearts() >= Pet.MOST_HEARTS - 1) {
                body.doTrick();
            }
            if (Math.abs(now - pet.strokedAt()) >= STROKE_REST) {
                change(player, body.kind(), stroked -> stroked.withStroked(now));
                grow(player, body.kind(), STROKED);
            }
        }
    }

    /** Sends the one that is along after this player's ball, and tells it why none goes. */
    public static void fetch(ServerPlayer player, ItemEntity ball) {
        SpiritPet body = bodyOf(player);
        if (body == null) {
            say(player, words(record(player).kinds().isEmpty() ? "ball.none" : "ball.alone"));
        } else {
            body.fetch(ball);
        }
    }

    /** It gave its friend the ball back. */
    public static void played(ServerPlayer player, SpiritPet body) {
        body.beGlad();
        long now = player.level().getGameTime();
        Pet pet = record(player).pet(body.kind());
        if (pet != null && Math.abs(now - pet.strokedAt()) >= STROKE_REST) {
            change(player, body.kind(), played -> played.withStroked(now));
            grow(player, body.kind(), PLAYED);
        }
    }

    private static void feed(ServerPlayer player, SpiritPet body, ItemStack held) {
        long now = player.level().getGameTime();
        Pet pet = record(player).pet(body.kind());
        boolean treat = held.is(PetKind.TREATS);
        // For a cookie there is always room, but one at a time.
        if (treat ? pet.isMerry(now) : !pet.hasRoom(now)) {
            say(player, words(treat ? "merry.still" : "full", called(pet)));
            return;
        }
        body.eat(held);
        if (treat) {
            long until = now + Pet.merry(Cooked.isYummy(held));
            change(player, body.kind(), fed -> fed.withMerry(until));
            body.doTrick();
        }
        held.consume(1, player);
        change(player, body.kind(), fed -> fed.withFed(now));
        grow(player, body.kind(), treat ? TREATED : FED);
        refresh(player);
        say(player, words(treat ? "merry" : "fed", called(pet)));
    }

    /** The one that is along, if it is near and has room, gets a bite of what its friend eats. */
    public static void bite(ServerPlayer player) {
        SpiritPet body = bodyOf(player);
        long now = player.level().getGameTime();
        if (body != null && body.distanceToSqr(player) <= BITE * BITE && record(player).pet(body.kind()) instanceof Pet pet && pet.hasRoom(now)) {
            body.eat(new ItemStack(ModItems.HOT_POT.get()));
            change(player, body.kind(), fed -> fed.withFed(now));
            grow(player, body.kind(), FED);
            refresh(player);
        }
    }

    /** Ties a ribbon of this colour on it; how clear that is does not matter. */
    public static void tie(ServerPlayer player, PetKind kind, int colour) {
        change(player, kind, pet -> pet.withRibbon(colour & 0xFFFFFF));
        refresh(player);
    }

    /** It grows fonder of its friend by this much; the friend is told of each new heart, and what comes with it. */
    public static void grow(ServerPlayer player, PetKind kind, int by) {
        Pet before = record(player).pet(kind);
        if (before == null) {
            return;
        }
        // No further than the last heart asks, or the number would mean nothing.
        int bond = Math.min(Pet.bondOf(Pet.MOST_HEARTS), (int) Math.min(Integer.MAX_VALUE, (long) before.bond() + by));
        if (bond <= before.bond()) {
            return;
        }
        change(player, kind, pet -> pet.withBond(bond));
        int hearts = record(player).pet(kind).hearts();
        if (hearts == before.hearts()) {
            return;
        }
        player.sendSystemMessage(words("hearts", called(before), hearts(hearts)).withStyle(ChatFormatting.LIGHT_PURPLE));
        player.sendSystemMessage(words("hearts." + hearts, called(before), kind.help()).withStyle(ChatFormatting.GRAY));
        SpiritPet body = bodyOf(player);
        if (body != null && body.kind() == kind) {
            body.beGlad();
            body.doTrick();
        }
        if (hearts == Pet.MOST_HEARTS) {
            Milestones.grant(player, Milestones.PET_BEST);
        }
    }

    // ---- As time goes by ----

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.tickCount % LOOK_TICKS == 0
                && player.hasData(SoulAttachments.PETS)) {
            look(player);
            PetKind kind = record(player).company();
            if (kind != null && mayBeWith(player, kind)) {
                live(player, kind, player.tickCount / LOOK_TICKS % MINUTE_LOOKS == 0);
            }
        }
    }

    /** Sees to it that the one that comes along is there, near its friend, and no other is. */
    public static void look(ServerPlayer player) {
        PetKind kind = record(player).company();
        SpiritPet body = bodyOf(player);
        if (kind == null || !mayBeWith(player, kind)) {
            dismiss(player);
            return;
        }
        if (body == null || body.kind() != kind || body.level() != player.level() || body.distanceToSqr(player) > LEASH * LEASH) {
            dismiss(player);
            body = SpiritPet.beside(player, kind);
            if (body == null) {
                return;
            }
            BODIES.put(player.getUUID(), body);
        }
        body.show(record(player).pet(kind), player.level().getGameTime());
    }

    private static void live(ServerPlayer player, PetKind kind, boolean minute) {
        long now = player.level().getGameTime();
        Pet pet = record(player).pet(kind);
        if (minute) {
            grow(player, kind, TOGETHER);
        }
        long sinceFed = now - pet.fedAt();
        if (sinceFed >= Pet.FULL && sinceFed < Pet.FULL + LOOK_TICKS) {
            player.sendSystemMessage(words("hungry", called(pet), kind.snack().getDescription()).withStyle(ChatFormatting.GOLD));
        }
        if (helper(player) != kind) {
            return;
        }
        SpiritPet body = bodyOf(player);
        if (mayBring(pet, now) && body != null && !body.isShy() && player.getRandom().nextInt(GIFT_ODDS) == 0) {
            bring(player, body);
        }
        PetHelp.tick(player, kind, pet.helpHearts(now));
        if (pet.isMerry(now) && body != null && player.getRandom().nextInt(MERRY_ODDS) == 0) {
            player.serverLevel().sendParticles(ParticleTypes.WAX_ON, body.getX(), body.getY() + 0.4, body.getZ(), 3, 0.25, 0.2, 0.25, 0.5);
        }
    }

    /** Whether it is fond enough to bring something, and a day is over since it last did. */
    public static boolean mayBring(Pet pet, long now) {
        return pet.hearts() >= BRINGS && Math.abs(now - pet.giftAt()) >= GIFT_REST;
    }

    /** It lays something it has found at its friend's feet, for that one alone. */
    public static void bring(ServerPlayer player, SpiritPet body) {
        LootParams params = new LootParams.Builder(player.serverLevel()).withParameter(LootContextParams.ORIGIN, body.position())
                .withParameter(LootContextParams.THIS_ENTITY, body).create(LootContextParamSets.GIFT);
        List<ItemStack> found = player.server.reloadableRegistries().getLootTable(body.kind().gifts()).getRandomItems(params);
        change(player, body.kind(), pet -> pet.withGift(player.level().getGameTime()));
        for (ItemStack stack : found) {
            player.sendSystemMessage(words("gift", body.getName(), stack.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
            ItemEntity item = new ItemEntity(player.level(), body.getX(), body.getY() + 0.3, body.getZ(), stack);
            item.setDeltaMovement(player.position().subtract(body.position()).multiply(0.1, 0.0, 0.1).add(0.0, 0.2, 0.0));
            item.setTarget(player.getUUID());
            player.level().addFreshEntity(item);
        }
        body.beGlad();
    }

    @SubscribeEvent
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            dismiss(player);
        }
    }

    /** A stopping server saves the players without a word of their leaving, so what the pets carry is given back before that. */
    @SubscribeEvent
    static void onServerStopping(ServerStoppingEvent event) {
        event.getServer().getPlayerList().getPlayers().forEach(Pets::dismiss);
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        BODIES.clear();
    }

    // ---- Words ----

    static MutableComponent words(String key, Object... with) {
        return Component.translatable("message.bleach.pet." + key, with);
    }

    public static Component called(Pet pet) {
        return Component.literal(pet.name()).withStyle(ChatFormatting.AQUA);
    }

    /** So many full hearts, and the rest empty. */
    public static Component hearts(int many) {
        return Component.literal("❤".repeat(many)).withStyle(ChatFormatting.RED)
                .append(Component.literal("❤".repeat(Math.max(0, Pet.MOST_HEARTS - many))).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** A line over the hotbar. */
    public static void say(ServerPlayer player, Component line) {
        player.displayClientMessage(line, true);
    }
}
