package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CupFighter;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.mixin.PlayerAccessor;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.pet.Pets;
import io.github.masteryoga1.bleach.ride.Rides;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Two players who practise on each other. Both are taken onto a stage of Yukio's world ({@link GameStage#DUELS}), whole and
 * rested, and there the two harm each other, even friends on one team and where players may not fight, and nobody else harms
 * either. The blow that would leave one all but dead loses it the duel instead.
 *
 * <p>It costs nothing. All that a player has and is, its bag, its health, its soul with every cooldown, is noted down before the
 * duel ({@link #noteDown}) and put back after it ({@link #putBack}), however it ends: the note is saved with the player, so one
 * who leaves the game in the middle, or whose server falls over, has it back as it returns. So nothing is won in a duel either,
 * but a line in the record and, once a day, a small lesson for both.
 *
 * <p>The way home is {@link XcutionGame}'s, as are the rules of the world. {@link WaveArena} takes its players in and out as this does,
 * and so its rules of who harms whom are asked for here too; {@link Race} does as well, and nothing harms anybody in that.
 *
 * <p>A {@link Match} of a tournament is a duel too. There the other may be a {@link CupFighter}, whose blows and bar count by shares
 * as a player's do; and what comes after it is the tournament's.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class Duel {
    private static final String WORDS = "message.bleach.duel.";
    private static final int SECOND_TICKS = 20, COUNT_TICKS = 5 * SECOND_TICKS, LAST_SECONDS = 5;
    /** Ticks in which all that reaches one is a single blow to its bar: as long as a body struck by hand is spared the next blow. */
    private static final int ONE_BLOW = 10;
    /** How far a player may fall and still be let off into a duel. */
    private static final float FALLS = 3.0F;
    /** What the note keeps of a player, by its keys. */
    private static final String BAG = "bag", LEFT_SHOULDER = "left_shoulder", RIGHT_SHOULDER = "right_shoulder", HEALTH = "health", MORE_HEALTH = "absorption", FOOD = "food", EFFECTS = "effects", LEVELS = "levels",
            PROGRESS = "progress", POINTS = "points", SOUL = "soul", LESSON = "lesson", PRIZE = "prize";
    /** Those that go on now. Server thread only. */
    private static final List<Duel> DUELS = new ArrayList<>();

    private final ServerLevel level;
    private final GameStage stage;
    private final UUID one, two;
    /** The one of the two that is no player, if there is one, and what this is a match of, if it is. */
    @Nullable
    private final CupFighter fighter;
    @Nullable
    private final Match match;
    private final int seconds;
    /** What each reads of the other over its screen. */
    private final ServerBossEvent ofOne, ofTwo;
    /** What either was last struck by, and since when. */
    private final Map<UUID, Struck> struck = new HashMap<>();
    private long startsAt;
    private boolean running;

    private record Struck(long since, float harm) {
    }

    /** What a duel is a match of: it is over once one of the two has lost, by a blow, as it is gone, or at the end of its time. */
    public interface Match {
        /** This one has lost it. Nobody is let go, and the stage has been swept. */
        void over(UUID beaten, boolean gone);

        /** Who looks on. */
        List<ServerPlayer> watchers();
    }

    private Duel(ServerLevel level, GameStage stage, LivingEntity one, LivingEntity two, int seconds, @Nullable Match match) {
        this.level = level;
        this.stage = stage;
        this.one = one.getUUID();
        this.two = two.getUUID();
        this.seconds = seconds;
        this.match = match;
        fighter = two instanceof CupFighter his ? his : null;
        ofOne = new ServerBossEvent(one.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
        ofTwo = new ServerBossEvent(two.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
        startsAt = level.getGameTime() + COUNT_TICKS;
    }

    // ---- Who is in one ----

    /** The duel this body is in, itself or as a player's companion, or null. Server side; a client knows of none. */
    @Nullable
    public static Duel of(@Nullable Entity body) {
        if (body == null || body.level().isClientSide() || DUELS.isEmpty()) {
            return null;
        }
        UUID soul = side(body);
        for (Duel duel : DUELS) {
            if (duel.one.equals(soul) || duel.two.equals(soul)) {
                return duel;
            }
        }
        return null;
    }

    /** Whose side this body is on: its own, or that of the player it belongs to. */
    @Nullable
    private static UUID side(Entity body) {
        return body instanceof CupFighter ? body.getUUID() : Friends.soulOf(body);
    }

    /** Whether these two stand against each other in a duel, whether or not it has begun. */
    public static boolean opposed(@Nullable Entity one, @Nullable Entity other) {
        Duel duel = of(one);
        return duel != null && duel == of(other) && !side(one).equals(side(other));
    }

    /**
     * What the reiatsu of the one who is struck counts for against that of the one who strikes: in a duel, no more than the
     * other's own, so that a young soul's blows are not shrugged off by an old one's and it may practise too.
     */
    static float weighed(LivingEntity by, float reiatsu, LivingEntity struck, float its) {
        return its > reiatsu && opposed(by, struck) ? reiatsu : its;
    }

    /** Whether the count is over: only then do the two harm each other. */
    public boolean running() {
        return running;
    }

    public GameStage stage() {
        return stage;
    }

    /** Whether this player's things are noted down: it is in a duel, or has yet to be let go from one. */
    public static boolean isGuest(Player soul) {
        return soul.hasData(SoulAttachments.BEFORE_DUEL);
    }

    // ---- In ----

    /** Why this player may begin no duel now, as the end of the words' key, or null when it may. */
    @Nullable
    public static String refusal(ServerPlayer soul) {
        return BleachConfig.get(BleachConfig.DUELS) ? hindrance(soul) : "off";
    }

    /** Why this player may not be taken onto a stage of players' now, whatever for, in the same words. */
    @Nullable
    public static String hindrance(ServerPlayer soul) {
        SoulData data = SoulLogic.get(soul);
        return !XcutionGame.plays(soul) ? "watching"
                : isGuest(soul) || Bout.of(soul) != null || Bout.busy(soul, data) != null || HollowPack.ALONE.contains(soul.level().dimension()) ? "busy"
                : VisoredLogic.takenOver(data) || SoulForm.isHeld(soul) ? "held"
                // A duel is no way out of a fight, nor of a fall.
                : soul.getLastHurtByMob() != null || soul.fallDistance > FALLS || soul.isOnFire() || soul.isInLava() ? "danger"
                // It could not be set down again where it is.
                : TravelEvents.footing(soul, soul.serverLevel(), Vec3.atBottomCenterOf(soul.blockPosition())) == null ? "unsteady" : null;
    }

    /** Takes these two, whom nothing hinders ({@link #refusal}), onto a stage; false if none has room for them, and both are as they were. */
    public static boolean begin(ServerPlayer one, ServerPlayer two) {
        ServerLevel level = BleachWorlds.level(one.server, BleachWorlds.DIGITAL_SPACE);
        GameStage stage = level == null ? null : free(level);
        if (stage == null) {
            return false;
        }
        // As a portal does, for as long as it takes them to come.
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(stage.middle()), 4, stage.middle());
        stage.load(level);
        Vec3 first = SafeLanding.landingSpot(one, level, stage.mark(true)), second = SafeLanding.landingSpot(two, level, stage.mark(false));
        if (first == null || second == null) {
            return false;
        }
        for (ServerPlayer soul : List.of(one, two)) {
            soul.closeContainer();
            noteDown(soul);
        }
        // From here on nobody else harms either.
        Duel duel = new Duel(level, stage, one, two, BleachConfig.get(BleachConfig.DUEL_SECONDS), null);
        DUELS.add(duel);
        if (!bring(level, one, first, 180.0F) || !bring(level, two, second, 0.0F)) {
            DUELS.remove(duel);
            for (ServerPlayer soul : List.of(one, two)) {
                XcutionGame.leave(soul);
                putBack(soul);
            }
            return false;
        }
        duel.ofTwo.addPlayer(one);
        duel.ofOne.addPlayer(two);
        for (ServerPlayer soul : List.of(one, two)) {
            Milestones.grant(soul, Milestones.DUEL);
            tell(soul, ChatFormatting.GRAY, "begun", duel.player(duel.other(soul.getUUID())).getDisplayName());
        }
        return true;
    }

    /**
     * Has these two, who are on this stage already, whole and rested, fight a match on it: the second may be a fighter, which begins
     * with the count. The first wins one that ends with both as well off as each other.
     */
    public static Duel match(ServerLevel level, GameStage stage, ServerPlayer one, LivingEntity two, int seconds, Match match) {
        Duel duel = new Duel(level, stage, one, two, seconds, match);
        DUELS.add(duel);
        if (duel.fighter != null) {
            duel.fighter.takeUp(one);
        }
        duel.seen();
        return duel;
    }

    /** One of the stages that nobody is on, any of them, or null. */
    @Nullable
    private static GameStage free(ServerLevel level) {
        List<GameStage> stages = new ArrayList<>(GameStage.DUELS);
        Collections.shuffle(stages);
        return stages.stream().filter(stage -> !taken(level, stage)).findFirst().orElse(null);
    }

    /** Whether a player stands on this stage of players', or is to. */
    public static boolean taken(ServerLevel level, GameStage stage) {
        return DUELS.stream().anyMatch(duel -> duel.stage == stage)
                || level.players().stream().anyMatch(soul -> !soul.isSpectator() && stage.room().contains(soul.position()));
    }

    /** Notes this one down and brings it onto a stage of players', whole and rested; whether it came. If not, it is as it was. */
    public static boolean takeIn(ServerLevel level, ServerPlayer soul, Vec3 spot, float yaw) {
        soul.closeContainer();
        noteDown(soul);
        if (bring(level, soul, spot, yaw)) {
            return true;
        }
        XcutionGame.leave(soul);
        putBack(soul);
        return false;
    }

    /** Brings this one onto the stage, whole and rested; whether it came. */
    static boolean bring(ServerLevel level, ServerPlayer soul, Vec3 mark, float yaw) {
        return bring(level, soul, mark, yaw, Duel::rested);
    }

    /** With no cooldown from before, but for those that a soul keeps for good. */
    private static SoulData rested(SoulData own) {
        SoulData rested = own.copy();
        rested.setReiryoku(rested.maxReiryoku());
        // Out of a gigai, which would shut its arts away and break in place of the last blow; it is back in it after.
        if (SoulForm.inGigai(rested)) {
            rested.setBody(BodyRecord.NONE);
        }
        return rested;
    }

    /** The same, with what this makes of its soul in place of that. */
    static boolean bring(ServerLevel level, ServerPlayer soul, Vec3 mark, float yaw, UnaryOperator<SoulData> as) {
        GlobalPos from = GlobalPos.of(soul.level().dimension(), soul.blockPosition());
        if (!TravelEvents.carry(soul, level, mark, yaw)) {
            return false;
        }
        soul.setData(SoulAttachments.TRAVEL, soul.getData(SoulAttachments.TRAVEL).withGame(from));
        whole(soul, as.apply(SoulLogic.get(soul)));
        return true;
    }

    /** Makes it whole, with this for its soul. */
    private static void whole(ServerPlayer soul, SoulData as) {
        soul.removeAllEffects();
        soul.setAbsorptionAmount(0.0F);
        soul.setData(SoulAttachments.SOUL, as);
        SoulEvents.refresh(soul);
        soul.getFoodData().setFoodLevel(20);
        soul.getFoodData().setSaturation(5.0F);
        soul.setHealth(soul.getMaxHealth());
        soul.clearFire();
        soul.setTicksFrozen(0);
    }

    /** Makes one that is on a stage already as it was when it came, whole and rested, with all that was in its bag then: for its next match. */
    static void anew(ServerPlayer soul) {
        whole(soul, rested(noted(soul, soul.getData(SoulAttachments.BEFORE_DUEL))));
    }

    // ---- Its ticks ----

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        for (Duel duel : List.copyOf(DUELS)) {
            duel.tick();
        }
    }

    private void tick() {
        LivingEntity first = body(one), second = body(two);
        if (!stands(first) || !stands(second)) {
            finish(stands(first) ? two : one, true);
            return;
        }
        if (fighter != null && fighter.beaten()) {
            finish(fighter.getUUID(), false);
            return;
        }
        long now = level.getGameTime(), endsAt = startsAt + (long) seconds * SECOND_TICKS;
        if (match != null && now % SECOND_TICKS == 0) {
            seen();
        }
        if (now < startsAt) {
            if (!level.isPositionEntityTicking(stage.middle())) {
                startsAt = now + COUNT_TICKS;
            } else if ((startsAt - now) % SECOND_TICKS == 0) {
                both(Component.literal(String.valueOf((startsAt - now) / SECOND_TICKS)).withStyle(ChatFormatting.GOLD), words("ready"), SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F);
            }
        } else if (!running) {
            running = true;
            if (fighter != null) {
                fighter.fight();
            }
            both(words("fight").withStyle(ChatFormatting.RED), Component.empty(), SoundEvents.NOTE_BLOCK_BELL.value(), 1.4F);
        } else if (now >= endsAt) {
            // Somebody has to go on to the next round.
            finish(match == null ? null : bar(second) > bar(first) ? one : two, false);
            return;
        } else if (endsAt - now <= LAST_SECONDS * SECOND_TICKS && (endsAt - now) % SECOND_TICKS == 0) {
            both(Component.empty(), Component.literal(String.valueOf((endsAt - now) / SECOND_TICKS)).withStyle(ChatFormatting.GOLD), SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F);
        }
        long left = Mth.clamp((endsAt - now) / SECOND_TICKS, 0L, seconds);
        show(ofOne, first, left);
        show(ofTwo, second, left);
    }

    private static float bar(LivingEntity body) {
        return Mth.clamp(body.getHealth() / body.getMaxHealth(), 0.0F, 1.0F);
    }

    /** Shows each the bar of the other, and both to who looks on, and to nobody else. */
    private void seen() {
        List<ServerPlayer> watchers = match == null ? List.of() : match.watchers();
        seen(ofOne, player(two), watchers);
        seen(ofTwo, player(one), watchers);
    }

    private static void seen(ServerBossEvent bar, @Nullable ServerPlayer by, List<ServerPlayer> watchers) {
        for (ServerPlayer each : List.copyOf(bar.getPlayers())) {
            if (each != by && !watchers.contains(each)) {
                bar.removePlayer(each);
            }
        }
        if (by != null) {
            bar.addPlayer(by);
        }
        watchers.forEach(bar::addPlayer);
    }

    private static void show(ServerBossEvent bar, LivingEntity soul, long left) {
        bar.setProgress(bar(soul));
        bar.setName(Component.translatable("bossbar.bleach.duel", soul.getDisplayName(), left / 60, String.format(Locale.ROOT, "%02d", left % 60)));
    }

    private void both(Component title, Component under, SoundEvent sound, float pitch) {
        List<ServerPlayer> souls = new ArrayList<>(match == null ? List.of() : match.watchers());
        souls.add(player(one));
        souls.add(player(two));
        for (ServerPlayer soul : souls) {
            if (soul != null) {
                XcutionGame.title(soul, title, under, SECOND_TICKS);
                soul.playNotifySound(sound, SoundSource.PLAYERS, 1.0F, pitch);
            }
        }
    }

    /** Whether this one is still on the stage, and itself. */
    private boolean stands(@Nullable LivingEntity body) {
        return body != null && body.isAlive() && !body.isRemoved() && body.level() == level && stage.room().inflate(1.0).contains(body.position())
                && !(body instanceof ServerPlayer soul && (!XcutionGame.plays(soul) || VisoredLogic.takenOver(SoulLogic.get(soul))));
    }

    /** The one of the two of this UUID, or null if it is a player who is gone. */
    @Nullable
    private LivingEntity body(UUID side) {
        return fighter != null && fighter.getUUID().equals(side) ? fighter : player(side);
    }

    @Nullable
    private ServerPlayer player(UUID soul) {
        return level.getServer().getPlayerList().getPlayer(soul);
    }

    private UUID other(UUID side) {
        return side.equals(one) ? two : one;
    }

    // ---- Its end ----

    /** This one has lost the duel it is in, by a blow, or as it gives up, goes or leaves the game; whether it was in one. */
    public static boolean lost(ServerPlayer soul, boolean gone) {
        Duel duel = of(soul);
        if (duel != null) {
            duel.finish(soul.getUUID(), gone);
        }
        return duel != null;
    }

    /** Ends it, once: with this one beaten, or with nobody when its time is over. Both are let go once they have read how it went. */
    private void finish(@Nullable UUID beaten, boolean gone) {
        if (!DUELS.remove(this)) {
            return;
        }
        ofOne.removeAllPlayers();
        ofTwo.removeAllPlayers();
        // What they threw down and shot is in the notes too, and must not be there twice.
        level.getEntities((Entity) null, stage.room(), entity -> !(entity instanceof Player)).forEach(Entity::discard);
        if (match != null) {
            match.over(beaten, gone);
            return;
        }
        for (UUID each : List.of(one, two)) {
            ServerPlayer soul = player(each);
            if (soul == null) {
                continue;
            }
            boolean won = beaten != null && !beaten.equals(each);
            String how = beaten == null ? "drawn" : won ? "won" : "lost";
            ServerPlayer other = player(other(each));
            Component against = other != null ? other.getDisplayName() : (each.equals(one) ? ofTwo : ofOne).getName();
            DuelRecord record = soul.getData(SoulAttachments.DUELS);
            record = beaten == null ? record.withDrawn() : won ? record.withWon() : record.withLost();
            long today = KidoLogic.lessonDay(level.getGameTime(), level.getServer().overworld().getDayTime());
            // Nobody learns from one that was broken off.
            if (running && !gone && record.day() != today && BleachConfig.get(BleachConfig.DUEL_LESSON_XP) > 0 && isGuest(soul)) {
                record = record.learnt(today);
                soul.getData(SoulAttachments.BEFORE_DUEL).putBoolean(LESSON, true);
            }
            soul.setData(SoulAttachments.DUELS, record);
            XcutionGame.title(soul, words(how).withStyle(won ? ChatFormatting.GREEN : ChatFormatting.GOLD), words("home"));
            soul.playNotifySound(won ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
            tell(soul, won ? ChatFormatting.GREEN : ChatFormatting.GRAY, how + (gone && won ? ".gone" : ".under"), against);
            tell(soul, ChatFormatting.GRAY, "record", record.won(), record.fought());
            if (won && !gone) {
                Milestones.grant(soul, Milestones.DUEL_WON);
            }
            XcutionGame.sendHome(soul);
        }
    }

    // ---- All that a player has and is ----

    /** Ends every release and art this soul has going, so that nothing of them stays on the body when its soul is set anew. */
    static void calm(ServerPlayer soul, SoulData data, long now) {
        Tengen.leaves(soul, data);
        ShikaiEvents.forceSeal(soul, data, null);
        ResurreccionEvents.end(soul, data, now, null);
        QuincyArtsEvents.endAll(soul, data);
        QuincyRansotengai.closeTrial(soul, data);
        DevourEvents.stopDevour(soul, data, null, now);
        DevourEvents.stopGnaw(data);
        HollowCero.cancel(soul, data);
        GranReyCero.cancel(soul, data);
        KidoEvents.dropGather(soul, data);
        AspectEvents.stop(soul, data);
        Regrowth.stop(data);
        data.packFoe = null;
        VisoredEvents.endAll(soul, data, now);
        JinzenLogic.end(soul, data);
        if (data.isReiatsuReleased()) {
            ReiatsuEvents.seal(soul, data);
        }
        HollowBody.flushDebt(data);
    }

    /** Notes down all that this player has and is, sealed and at rest. */
    static void noteDown(ServerPlayer soul) {
        // Its little spirit's ball belongs in the bag.
        Pets.putAway(soul);
        // And nobody is noted down in the saddle.
        Rides.putAway(soul);
        SoulData data = SoulLogic.get(soul);
        calm(soul, data, soul.level().getGameTime());
        CompoundTag note = new CompoundTag(), food = new CompoundTag();
        note.put(BAG, soul.getInventory().save(new ListTag()));
        note.putFloat(HEALTH, soul.getHealth());
        note.putFloat(MORE_HEALTH, soul.getAbsorptionAmount());
        soul.getFoodData().addAdditionalSaveData(food);
        note.put(FOOD, food);
        ListTag effects = new ListTag();
        soul.getActiveEffects().forEach(effect -> effects.add(effect.save()));
        note.put(EFFECTS, effects);
        note.putInt(LEVELS, soul.experienceLevel);
        note.putFloat(PROGRESS, soul.experienceProgress);
        note.putInt(POINTS, soul.totalExperience);
        note.put(SOUL, SoulData.CODEC.encodeStart(ops(soul), data).getOrThrow());
        // A parrot would hop off at the first blow, and be cleared away with all else that lies about there.
        note.put(LEFT_SHOULDER, soul.getShoulderEntityLeft());
        note.put(RIGHT_SHOULDER, soul.getShoulderEntityRight());
        shoulder(soul, new CompoundTag(), new CompoundTag());
        soul.setData(SoulAttachments.BEFORE_DUEL, note);
    }

    private static void shoulder(ServerPlayer soul, CompoundTag left, CompoundTag right) {
        ((PlayerAccessor) soul).bleach$setShoulderEntityLeft(left);
        ((PlayerAccessor) soul).bleach$setShoulderEntityRight(right);
    }

    private static RegistryOps<Tag> ops(ServerPlayer soul) {
        return soul.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    }

    /** Empties its hands, its bag and what it holds on a screen, none of which is to come home with it. */
    static void strip(ServerPlayer soul) {
        soul.containerMenu.setCarried(ItemStack.EMPTY);
        soul.inventoryMenu.setCarried(ItemStack.EMPTY);
        soul.inventoryMenu.getCraftSlots().clearContent();
        soul.getInventory().clearContent();
        soul.closeContainer();
    }

    /** What a player in the Hollow arena, in races, at hide-and-seek or in a tournament has won so far, which it is given once all else is put back ({@link WaveArena#pay}, {@link Race#pay}, {@link HideGame#pay}, {@link Tournament#pay}): written on by who asks. */
    static CompoundTag prize(ServerPlayer soul) {
        CompoundTag note = soul.getData(SoulAttachments.BEFORE_DUEL);
        if (!note.contains(PRIZE, Tag.TAG_COMPOUND)) {
            note.put(PRIZE, new CompoundTag());
        }
        return note.getCompound(PRIZE);
    }

    /** Gives this player the bag that was noted down, in place of all it has on it, and says what soul was: all it still did with its own is over. */
    private static SoulData noted(ServerPlayer soul, CompoundTag note) {
        SoulData played = SoulLogic.get(soul);
        calm(soul, played, soul.level().getGameTime());
        SoulData back = SoulData.CODEC.parse(ops(soul), note.get(SOUL)).resultOrPartial(why -> BleachMod.LOGGER.error("A soul was noted down wrongly before a duel: {}", why))
                .orElseGet(played::copy);
        // A body it had left somewhere and its pack stayed behind in the world meanwhile, and what befell them there is so.
        if (back.body().kind().isApart()) {
            back.setBody(played.body());
        }
        back.setHollow(back.hollow().withPowers(back.hollow().powers().withPack(played.hollow().powers().pack())));
        strip(soul);
        soul.getInventory().load(note.getList(BAG, Tag.TAG_COMPOUND));
        return back;
    }

    /** Puts back all that was noted down of this player, and gives it what it learnt or won; whether anything was. */
    static boolean putBack(ServerPlayer soul) {
        if (!isGuest(soul)) {
            return false;
        }
        CompoundTag note = soul.getData(SoulAttachments.BEFORE_DUEL);
        SoulData back = noted(soul, note);
        soul.removeAllEffects();
        shoulder(soul, note.getCompound(LEFT_SHOULDER), note.getCompound(RIGHT_SHOULDER));
        soul.setData(SoulAttachments.SOUL, back);
        SoulEvents.refresh(soul);
        ListTag effects = note.getList(EFFECTS, Tag.TAG_COMPOUND);
        for (int i = 0; i < effects.size(); i++) {
            MobEffectInstance effect = MobEffectInstance.load(effects.getCompound(i));
            if (effect != null) {
                soul.addEffect(effect);
            }
        }
        soul.setAbsorptionAmount(note.getFloat(MORE_HEALTH));
        soul.getFoodData().readAdditionalSaveData(note.getCompound(FOOD));
        soul.setHealth(Math.max(1.0F, note.getFloat(HEALTH)));
        soul.experienceProgress = note.getFloat(PROGRESS);
        soul.totalExperience = note.getInt(POINTS);
        soul.setExperienceLevels(note.getInt(LEVELS));
        soul.clearFire();
        soul.setTicksFrozen(0);
        soul.setAirSupply(soul.getMaxAirSupply());
        soul.removeData(SoulAttachments.BEFORE_DUEL);
        if (note.getBoolean(LESSON)) {
            tell(soul, ChatFormatting.AQUA, "learnt");
            SoulLogic.addStatXp(soul, back, Stat.HAKUDA, BleachConfig.get(BleachConfig.DUEL_LESSON_XP));
            SoulLogic.addStatXp(soul, back, Stat.HOHO, BleachConfig.get(BleachConfig.DUEL_LESSON_XP));
            BleachNetwork.syncSoul(soul, back);
        }
        if (note.contains(PRIZE, Tag.TAG_COMPOUND)) {
            WaveArena.pay(soul, back, note.getCompound(PRIZE));
            Race.pay(soul, back, note.getCompound(PRIZE));
            HideGame.pay(soul, back, note.getCompound(PRIZE));
            Tournament.pay(soul, back, note.getCompound(PRIZE));
        }
        return true;
    }

    // ---- Events ----

    /** One whose things are noted down and who is out of that world, however it came to be, has them back. */
    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer soul && isGuest(soul) && soul.isAlive() && soul.level().dimension() != BleachWorlds.DIGITAL_SPACE) {
            lost(soul, true);
            WaveArena.leaves(soul);
            Race.leaves(soul);
            HideGame.leaves(soul);
            Tournament.leaves(soul);
            putBack(soul);
        }
    }

    /**
     * The two harm each other, once the count is over, and nobody else harms either or is harmed by them; what names nobody, as a
     * fall, still hurts. Before that and after it nothing does.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer struck) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        Entity by = event.getSource().getEntity();
        if (WaveArena.of(struck) != null) {
            float harm = WaveArena.harm(struck, by);
            if (harm <= 0.0F) {
                event.setCanceled(true);
            } else {
                event.setAmount(event.getAmount() * harm);
            }
            return;
        }
        Duel duel = of(struck);
        if (duel == null ? isGuest(struck) || of(by) != null : !duel.running || by != null && by != struck && !opposed(by, struck)) {
            event.setCanceled(true);
        }
    }

    /**
     * What one's blow leaves of the other, once armour and all else have had their say: a share of its bar ({@link #share}), so
     * that two strong souls are not done with each other in two blows, neither kind of soul outlasts another by its health alone,
     * and a young one still has time to do something against an old one. Before {@link XcutionGame} asks whether it is the last.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity struck = event.getEntity();
        Entity by = event.getSource().getEntity();
        if (!(struck instanceof ServerPlayer || struck instanceof CupFighter) || !opposed(by, struck)) {
            return;
        }
        event.setNewDamage(struck.getMaxHealth() * (by instanceof CupFighter fighter ? dealt(fighter, event.getSource(), event.getOriginalDamage(), event.getNewDamage())
                : of(struck).takes(struck, event.getNewDamage()) / (struck instanceof CupFighter fighter ? (float) fighter.toughness() : 1.0F)));
    }

    /**
     * The share of a bar that a fighter's blow of this much takes, of which armour and the like left so much: by how good the fighter
     * is, whoever it fights, so that it is no easier for an old soul in its armour than for a young one. What one wears turns away
     * half of it at the most, but what stops all of a blow stops it.
     */
    private static float dealt(CupFighter fighter, DamageSource of, float blow, float left) {
        float spared = blow <= 0.0F ? 0.0F : Mth.clamp(left / blow, 0.0F, 1.0F), meant = of.scalesWithDifficulty() ? meant(blow, fighter.level().getDifficulty()) : blow;
        return spared <= 0.0F ? 0.0F : (float) (BleachConfig.get(BleachConfig.TOURNAMENT_BLOW) * fighter.strength() * meant / CupFighter.BLOW * (1.0F + spared) / 2.0);
    }

    /** How strong a blow on a player was meant to be, before the world's difficulty had its say: a cup is as hard in every world. */
    public static float meant(float blow, Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> Math.max(blow, 2.0F * blow - 2.0F);
            case HARD -> blow * 2.0F / 3.0F;
            default -> blow;
        };
    }

    /**
     * The share of this one's bar that a blow of this much takes now: what it adds to those of the last half second. So a rain of
     * little arrows or three claws one after the other take no more than one blow as strong as all of them.
     */
    private float takes(LivingEntity on, float blow) {
        long now = level.getGameTime();
        Struck before = struck.get(on.getUUID());
        if (before == null || now - before.since >= ONE_BLOW) {
            before = new Struck(now, 0.0F);
        }
        float all = before.harm + Math.max(0.0F, blow);
        struck.put(on.getUUID(), new Struck(before.since, all));
        return share(all) - share(before.harm);
    }

    /**
     * The share of a bar that a blow of this much takes: of a small one what it would take of {@code [duel] body} health, of a
     * greater one ever less than that, and never as much as {@code most}.
     */
    public static float share(float blow) {
        return blow <= 0.0F ? 0.0F : (float) (blow / (BleachConfig.get(BleachConfig.DUEL_BODY) + blow / BleachConfig.get(BleachConfig.DUEL_MOST)));
    }

    /** Nor does a harmful effect of anybody else's take hold of either. */
    @SubscribeEvent
    static void onEffect(MobEffectEvent.Applicable event) {
        Entity source = event.getEffectSource();
        Entity from = source instanceof TraceableEntity thrown && thrown.getOwner() != null ? thrown.getOwner() : source;
        if (event.getEntity() instanceof ServerPlayer soul && from != null && from != soul && isGuest(soul)
                && event.getEffectInstance().getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                && !(opposed(from, soul) && of(soul).running) && !(WaveArena.of(soul) != null && WaveArena.harm(soul, from) > 0.0F)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    /** Nobody dies of a duel, not even of what nothing survives. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer soul && isGuest(soul)) {
            event.setCanceled(true);
            soul.setHealth(1.0F);
            lost(soul, false);
            WaveArena.fell(soul);
            Race.leaves(soul);
            HideGame.leaves(soul);
        }
    }

    @SubscribeEvent
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer soul) {
            lost(soul, true);
            WaveArena.leaves(soul);
            Race.leaves(soul);
            HideGame.leaves(soul);
            Tournament.leaves(soul);
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        DUELS.clear();
    }

    // ---- Words ----

    private static MutableComponent words(String last, Object... about) {
        return Component.translatable(WORDS + last, about);
    }

    private static void tell(ServerPlayer soul, ChatFormatting colour, String last, Object... about) {
        soul.sendSystemMessage(words(last, about).withStyle(colour));
    }
}
