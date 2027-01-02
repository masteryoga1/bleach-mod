package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.entity.SealEngine;
import io.github.masteryoga1.bleach.entity.ZabimaruLash;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Shikai on the server: calling the zanpakutō's name to release it, sealing it, what a release
 * drains while it lasts, and the released blade's technique, Zangetsu's Getsuga Tenshō or
 * Zabimaru's lash. The keys reach here through {@link #onKey}; everything else takes a
 * {@link Player}, so game tests can use mock players.
 */
public final class ShikaiEvents {
    /** The reach Zabimaru gives up while its segments draw back together after a lash. */
    public static final ResourceLocation RETRACT_ID = BleachMod.id("zabimaru_retracted");
    /** Ticks after a release or a seal before the blade will change again. */
    public static final int SETTLE_TICKS = 40;

    /** Ticks a released blade can be out of its owner's hand before it seals, those in which that one eats or drinks not counted. */
    private static final int AWAY_TICKS = 20;
    private static final int RELEASE_XP = 3;
    private static final long RELEASE_XP_COOLDOWN_TICKS = 1200L;
    /** How big the mark is that a blade in Shikai leaves on whom it cuts, and one in Bankai, in blocks. */
    private static final float SHIKAI_CUT = 1.1F;
    private static final float BANKAI_CUT = 1.6F;
    /** How wide the burst from the blade is as an art goes out, in Shikai and in Bankai, in blocks. */
    private static final float FLOURISH = 0.45F, BANKAI_FLOURISH = 0.75F;
    /** How strongly the reiatsu burns about a soul in Bankai, and how often that is told. */
    private static final float BANKAI_AURA = 0.4F;
    private static final int AURA_TICKS = 10;
    private static final int GATHER_LOOK_TICKS = 4;
    /** A Bankai is heard deeper than a Shikai, called out and falling back alike. */
    private static final float BANKAI_PITCH = 0.7F;
    /** What a soul is told when its Bankai falls back to the Shikai under it. */
    public static final String BANKAI_ENDED = "message.bleach.bankai.ended";
    private static final double SPEECH_RANGE = 24.0;
    /** A lash only comes out for a blow struck farther away than an ordinary blade could reach. */
    private static final double LASH_DISTANCE = 3.5;
    private static final float SHOUT_CHARGE = 0.75F;
    private static final int TITLE_FADE_IN = 10;
    private static final int TITLE_STAY = 50;
    private static final int TITLE_FADE_OUT = 20;
    /** The black Getsuga Tenshō is heard a little lower than the pale one. */
    private static final float BLACK_FIRE_PITCH = 0.85F;

    /**
     * What came of asking to release or seal, or, in Bankai, for one of its arts. Every one but {@link #RELEASED},
     * {@link #SEALED}, {@link #BANKAI}, {@link #STEPPED_DOWN} and {@link #ART}, which are shown their own way, is told to the
     * player.
     */
    public enum Result {
        RELEASED, SEALED, NO_BLADE, NAMELESS, NOT_YOURS, LENT, SILENT, SETTLING, CONSTANT, ALREADY,
        TOO_WEAK, NOT_RELEASED, CANNOT_SEAL, BANKAI, STEPPED_DOWN, UNDONE, ART, UNMASTERED,
        BOUND, BUSY, RESTING, ART_TOO_WEAK, NO_TARGET, NO_SLIVER, NO_KONJIKI, STOLEN, NO_NOOSE, NO_ACT, NO_CREST,
        NOBODY_IN, NOBODY_MISTED, NO_FELLOWS, NOBODY_HEARS;

        public String messageKey() {
            return "message.bleach.shikai." + name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * What came of starting to gather a Getsuga Tenshō. Every one but {@link #GATHERING} is told to the player.
     * {@link #BOUND}, for arms a Bakudō binds, is checked first but appended last, as every later value is.
     */
    public enum GatherResult {
        GATHERING, NO_BLADE, NOT_YOURS, NO_TECHNIQUE, NOT_RELEASED, LENT, SILENT, COOLDOWN, TOO_WEAK, ALREADY_GATHERING,
        BOUND, LIQUID, TAKEN, NO_GROUND, NOT_YET, BEAT_LOST, UNWEIGHED, NOBODY, NO_SHADOW, HELD, UNHURT,
        UNTURNED;

        public String messageKey() {
            return "message.bleach.getsuga." + name().toLowerCase(Locale.ROOT);
        }
    }

    private ShikaiEvents() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(ShikaiEvents::onPlayerTick);
        bus.addListener(ShikaiEvents::onDamaged);
        bus.addListener(ShikaiEvents::onShieldBlock);
        bus.addListener(ShikaiEvents::onDeath);
        bus.addListener(ShikaiEvents::onLoggedOut);
        bus.addListener(ShikaiEvents::onServerStopping);
        bus.addListener(OwnArt::onIncomingDamage);
        // What a soul has out in one world is lost with it: its place means nothing in another.
        bus.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, event -> {
            SoulData data = SoulLogic.get(event.getEntity());
            Cloud.end(data, event.getEntity().level().getGameTime(), Cloud.REST_TICKS);
            data.net = null;
            data.ring = null;
            OwnMove.end(event.getEntity(), data);
            data.own = null;
            data.solidAt = null;
        });
    }

    /**
     * A zanpakutō key pressed on the client. Refusals are shown above the hotbar. A Hollow's and an
     * Arrancar's keys go to {@link ArrancarEvents#onKey} instead, which has no Shikai for them: there,
     * release and seal tear at a Menos's mask, or call out and end an Arrancar's Resurrección. M, the
     * Hollow mask, goes to {@link VisoredEvents#onMaskKey}, no blade needed, unless {@link SealEngine#undoes}, and sneaking
     * to {@link FullHollow#press} once that is won. An Arrancar
     * whose arms a Bakudō binds fires no Bala; a Hollow so bound still calls down Negación, which is
     * no art of the hands. A soul in a gigai has none of these: release gets it out. A Substitute kept to soul form has
     * only its Fullbring in its body, and may still seal what is out and take a mask off.
     */
    public static void onKey(ServerPlayer player, ZanpakutoKey key) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        // A Bala is thrown from the hand; the Shikai route meets the bind in gather instead.
        if (key == ZanpakutoKey.TECHNIQUE_PRESS && ArrancarLogic.isArrancar(data)
                && player.hasEffect(ModEffects.BAKUDO_BOUND)) {
            tell(player, "message.bleach.bakudo.bound");
            return;
        }
        if (HollowPlayerLogic.isHollowOrArrancar(data)) {
            ArrancarEvents.onKey(player, data, key, player.level().getGameTime());
            return;
        }
        // In a gigai the release key lets the soul out, blade or none, and no other key does anything.
        if (SoulForm.inGigai(data)) {
            if (key == ZanpakutoKey.RELEASE) {
                SoulForm.stepOut(player);
            } else if (key != ZanpakutoKey.TECHNIQUE_RELEASE && key != ZanpakutoKey.TECHNIQUE_CANCEL) {
                SoulForm.shuts(player);
            }
            return;
        }
        // With a Cross in hand the key is for a bow of its Quincy's own making, and with no zanpakutō there for a Fullbring of its bearer's, drawn out.
        if (key == ZanpakutoKey.TECHNIQUE_PRESS && (BowArts.onKey(player, data) || FullbringArts.onKey(player, data))) {
            return;
        }
        // A Fullbringer's release comes first, unless its zanpakutō is in hand (see FullbringEvents.onKey).
        if (key == ZanpakutoKey.RELEASE && FullbringEvents.onKey(player, data, key)) {
            return;
        }
        boolean calls = key == ZanpakutoKey.RELEASE || key == ZanpakutoKey.TECHNIQUE_PRESS
                || key == ZanpakutoKey.MASK && !VisoredLogic.isMasked(data) && !VisoredLogic.takenOver(data);
        if (calls && SoulForm.shuts(player)) {
            return;
        }
        switch (key) {
            case RELEASE -> {
                Result result = release(player);
                if (result != Result.RELEASED && result != Result.BANKAI && result != Result.ART) {
                    tell(player, result.messageKey());
                }
            }
            case SEAL -> {
                Result result = seal(player);
                // A blade with nothing to seal leaves the key to a released Fullbring.
                if (result != Result.SEALED && result != Result.STEPPED_DOWN
                        && !FullbringEvents.onKey(player, data, key)) {
                    tell(player, result.messageKey());
                }
            }
            case TECHNIQUE_PRESS -> {
                GatherResult result = gather(player);
                if (result == GatherResult.NO_BLADE && (FullbringArts.sleeps(player, data) || BowArts.isAway(player, data))) {
                    return;
                }
                if (result != GatherResult.GATHERING) {
                    tell(player, result.messageKey());
                }
            }
            case TECHNIQUE_RELEASE -> fire(player);
            case TECHNIQUE_CANCEL -> cancelGather(player, data);
            case MASK -> {
                long now = player.level().getGameTime();
                // Sneaking, a Visored that has won it calls its Hollow out whole; out, any press ends it.
                if (player.isShiftKeyDown() && FullHollow.won(data) && !FullHollow.in(data)
                        && !VisoredLogic.takenOver(data)) {
                    FullHollow.press(player, data, now);
                    return;
                }
                // Only a press that would call the mask, its wait and its cost aside: any other is VisoredEvents' to answer.
                if (VisoredLogic.enabled() && VisoredLogic.isVisored(data) && !VisoredLogic.takenOver(data)
                        && !VisoredLogic.isMasked(data) && !ShinigamiLogic.isPowerLent(data, now) && !Negacion.held(player)
                        && SealEngine.undoes(player)) {
                    tell(player, "message.bleach.visored.mask.undone");
                } else {
                    VisoredEvents.onMaskKey(player, data, now);
                }
            }
            default -> {
            }
        }
    }

    // ---- Release and seal ----

    /**
     * Calls out the held zanpakutō's name. The first check that fails wins; on success the soul pays
     * the release cost and the blade takes its Shikai form. A constant release, like Zangetsu's, is
     * for good: its Shikai never drains and never seals. A blade in Shikai, constant or not, whose
     * soul has reached the Bankai its spirit names is called on into Bankai instead (see {@link #bankai}), and one in
     * Bankai gives an art of it ({@link BankaiArts#call}).
     */
    public static Result release(Player player) {
        SoulData data = SoulLogic.get(player);
        ItemStack stack = player.getMainHandItem();
        long now = player.level().getGameTime();
        if (!(stack.getItem() instanceof ZanpakutoItem)) {
            return Result.NO_BLADE;
        }
        ZanpakutoBlade blade = ZanpakutoItem.blade(stack);
        ZanpakutoBond bond = data.zanpakuto();
        if (!blade.isBound() || !bond.named()) {
            return Result.NAMELESS;
        }
        if (!blade.isOwnedBy(player.getUUID())) {
            return Result.NOT_YOURS;
        }
        if (ShinigamiLogic.isPowerLent(data, now)) {
            return Result.LENT;
        }
        // The Hollow holding the body says it is the blade (Ch. 218): it does not answer its host.
        if (!ZanpakutoLogic.canWield(data) || VisoredLogic.takenOver(data)) {
            return Result.SILENT;
        }
        if (player.tickCount - data.lastShikaiChangeTick < SETTLE_TICKS) {
            return Result.SETTLING;
        }
        if (blade.stage() == ZanpakutoStage.BANKAI) {
            return BankaiArts.call(player, data, player.isShiftKeyDown(), now);
        }
        Optional<ZanpakutoSpirit> found = spiritOf(player, data, blade);
        Optional<Component> bankaiName = found.flatMap(BankaiLogic::nameOf);
        if (blade.stage() == ZanpakutoStage.SHIKAI && bond.bankai().achieved() && bankaiName.isPresent()) {
            if (Medallion.stolen(data)) {
                return Result.STOLEN;
            }
            return bankai(player, data, stack, blade, found.get(), bankaiName.get());
        }
        if (blade.constant() && blade.released()) {
            return Result.CONSTANT;
        }
        if (blade.released()) {
            return Result.ALREADY;
        }
        if (found.isEmpty()) {
            return Result.SILENT;
        }
        ZanpakutoSpirit spirit = found.get();
        float cost = ZanpakutoLogic.releaseCost(data, spirit);
        if (data.reiryoku() - cost < ZanpakutoLogic.RESERVE) {
            return Result.TOO_WEAK;
        }

        SoulLogic.trySpend(player, data, cost);
        boolean constant = spirit.isConstant();
        ZanpakutoItem.setReleased(stack, spirit, true);
        ZanpakutoBlade marked = ZanpakutoItem.blade(stack);
        if (constant && !marked.constant()) {
            // A constant release is marked as one for good, even on a blade bound before its spirit changed kind.
            stack.set(ModComponents.ZANPAKUTO_BLADE.get(), new ZanpakutoBlade(marked.owner(), marked.ownerName(),
                    marked.spirit(), marked.stage(), true, marked.colour()));
        }
        if (!constant) {
            data.shikaiActive = true;
            data.shikaiAwayTicks = 0;
        }
        data.lastShikaiChangeTick = player.tickCount;
        Component name = nameOf(bond, spirit);
        if (!bond.firstReleaseDone()) {
            data.setZanpakuto(data.zanpakuto().withFirstReleaseDone(true));
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.connection.send(new ClientboundSetTitlesAnimationPacket(TITLE_FADE_IN, TITLE_STAY, TITLE_FADE_OUT));
                serverPlayer.connection.send(new ClientboundSetSubtitleTextPacket(
                        Component.translatable("message.bleach.shikai.first.subtitle")));
                serverPlayer.connection.send(new ClientboundSetTitleTextPacket(name));
                Milestones.grant(serverPlayer, Milestones.SHIKAI);
            }
        }
        if (!constant && spirit.command().isPresent()) {
            speak(player, Component.translatable("speech.bleach.release", spirit.command().get(), name));
        }
        PowerLooks.release(player, PowerTint.blade(player.getMainHandItem()), PowerLooks.SHIKAI);
        SpiritSenses.play(player, ModSounds.ZANPAKUTO_RELEASE.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
        if (now - data.lastShikaiXpAt >= RELEASE_XP_COOLDOWN_TICKS) {
            data.lastShikaiXpAt = now;
            SoulLogic.addStatXp(player, data, Stat.REIATSU_CONTROL, RELEASE_XP);
        }
        player.displayClientMessage(Component.translatable("message.bleach.shikai.released", name), true);
        return Result.RELEASED;
    }

    /**
     * Calls out the Bankai of the blade in Shikai in hand: "Bankai", then its name, heard nearby. After the checks a
     * release makes first, a soul that cannot pay is too weak. On success the soul pays the Bankai's cost, the blade
     * takes its form, its name is shown as a title, the Bankai advancement is earned, and it drains its own share while
     * it lasts (see {@link #upkeep}), and its form's art comes on ({@link BankaiForms#keep}). It trains nothing of its
     * own. Where a Sealing Engine undoes it ({@link SealEngine#undoes}), all of that is as it was.
     */
    private static Result bankai(Player player, SoulData data, ItemStack stack, ZanpakutoBlade blade,
                                 ZanpakutoSpirit spirit, Component name) {
        if (SealEngine.undoes(player)) {
            return Result.UNDONE;
        }
        float cost = ZanpakutoLogic.bankaiReleaseCost(data, spirit);
        if (data.reiryoku() - cost < ZanpakutoLogic.RESERVE) {
            return Result.TOO_WEAK;
        }

        SoulLogic.trySpend(player, data, cost);
        ZanpakutoItem.setStage(stack, spirit, ZanpakutoStage.BANKAI);
        data.bankaiActive = true;
        if (!blade.constant()) {
            data.shikaiActive = true;
        }
        data.shikaiAwayTicks = 0;
        data.lastShikaiChangeTick = player.tickCount;
        BankaiForms.keep(player, data);
        speak(player, Component.translatable("speech.bleach.bankai", name));
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetTitlesAnimationPacket(TITLE_FADE_IN, TITLE_STAY, TITLE_FADE_OUT));
            serverPlayer.connection.send(new ClientboundSetSubtitleTextPacket(
                    Component.translatable("message.bleach.bankai.subtitle")));
            serverPlayer.connection.send(new ClientboundSetTitleTextPacket(name));
            Milestones.grant(serverPlayer, Milestones.BANKAI);
        }
        if (player.level() instanceof ServerLevel level) {
            PowerLooks.release(player, PowerTint.blade(stack), PowerLooks.BANKAI);
            switch (BankaiForms.held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE)) {
                case TWO_CLOUDS -> Petals.rows(level, player);
                case WHITE_OUT -> Dances.whiteOut(level, player, data);
                default -> {
                }
            }
        }
        SpiritSenses.play(player, ModSounds.BANKAI_RELEASE.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
        player.displayClientMessage(Component.translatable("message.bleach.shikai.released", name), true);
        return Result.BANKAI;
    }

    /**
     * Seals the released zanpakutō in hand. A constant release has no sealed form any more: in Bankai it falls back to
     * Shikai, and in Shikai it cannot seal.
     */
    public static Result seal(Player player) {
        SoulData data = SoulLogic.get(player);
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof ZanpakutoItem)) {
            return Result.NO_BLADE;
        }
        ZanpakutoBlade blade = ZanpakutoItem.blade(stack);
        boolean ownReleased = blade.isOwnedBy(player.getUUID()) && blade.released();
        if (ownReleased && blade.constant() && blade.stage() == ZanpakutoStage.BANKAI) {
            endBankai(player, data, BANKAI_ENDED);
            return Result.STEPPED_DOWN;
        }
        if (ownReleased && blade.constant()) {
            return Result.CANNOT_SEAL;
        }
        if (!ownReleased && !data.shikaiActive) {
            return Result.NOT_RELEASED;
        }
        forceSeal(player, data, "message.bleach.shikai.sealed");
        return Result.SEALED;
    }

    /**
     * Seals every one of the soul's own released blades that can seal, wherever they are carried, steps
     * a constant release's Bankai down to Shikai, and ends what a release brought with it: the drain, a
     * Bankai and its form's art, a gathering Getsuga Tenshō and Zabimaru's drawn-back reach. The change is heard, and the
     * message shown, only if something was released; a Bankai that only fell back to Shikai says so.
     */
    public static void forceSeal(Player player, SoulData data, @Nullable String messageKey) {
        boolean sealed = data.shikaiActive;
        boolean ended = data.bankaiActive;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            ZanpakutoBlade blade = ZanpakutoItem.blade(stack);
            if (ZanpakutoLogic.isOwnBlade(stack, player) && lapses(blade)) {
                lapseStack(stack, player.level());
                sealed |= !blade.constant();
                ended = true;
            }
        }
        data.shikaiActive = false;
        data.bankaiActive = false;
        data.shikaiAwayTicks = 0;
        cancelGather(player, data);
        Cloud.end(data, player.level().getGameTime(), Cloud.REST_TICKS);
        removeRetract(player, data);
        BankaiForms.clear(player);
        if (sealed || ended) {
            data.lastShikaiChangeTick = player.tickCount;
            float pitch = sealed ? 1.0F : BANKAI_PITCH;
            SpiritSenses.play(player, ModSounds.ZANPAKUTO_SEAL.get(), SoundSource.PLAYERS, 1.0F, pitch, false);
            if (messageKey != null) {
                tell(player, sealed ? messageKey : BANKAI_ENDED);
            }
        }
    }

    /**
     * Whether this blade's release ends when its soul's does: any release that can seal, and a constant release in
     * Bankai, which falls back to Shikai.
     */
    public static boolean lapses(ZanpakutoBlade blade) {
        return blade.released() && (!blade.constant() || blade.stage() == ZanpakutoStage.BANKAI);
    }

    /**
     * Ends one blade's release: a constant release falls back from Bankai to Shikai, and any other seals. Call this
     * rather than {@link #sealStack}, which leaves a constant release's Bankai as it is.
     */
    public static void lapseStack(ItemStack stack, Level level) {
        if (ZanpakutoItem.blade(stack).constant()) {
            toShikai(stack, level);
        } else {
            sealStack(stack, level);
        }
    }

    /**
     * Ends the soul's Bankai and leaves its Shikai: each of its own blades in Bankai, wherever it is carried, falls back
     * to Shikai, and its form's art comes off, with what it has out. The fall is heard, and the message shown, only if a
     * Bankai was released.
     */
    public static void endBankai(Player player, SoulData data, @Nullable String messageKey) {
        boolean ended = data.bankaiActive;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (ZanpakutoLogic.isOwnBlade(stack, player) && ZanpakutoItem.blade(stack).stage() == ZanpakutoStage.BANKAI) {
                toShikai(stack, player.level());
                ended = true;
            }
        }
        data.bankaiActive = false;
        data.shikaiAwayTicks = 0;
        BankaiForms.clear(player);
        if (ended) {
            Cloud.end(data, player.level().getGameTime(), Cloud.REST_TICKS);
            data.lastShikaiChangeTick = player.tickCount;
            SpiritSenses.play(player, ModSounds.ZANPAKUTO_SEAL.get(), SoundSource.PLAYERS, 1.0F, BANKAI_PITCH, false);
            if (messageKey != null) {
                tell(player, messageKey);
            }
        }
    }

    /** One blade in Bankai back in Shikai: its spirit's Shikai form, or sealed as a plain Asauchi if the spirit is gone. */
    public static void toShikai(ItemStack stack, Level level) {
        ZanpakutoBlade blade = ZanpakutoItem.blade(stack);
        if (blade.stage() != ZanpakutoStage.BANKAI) {
            return;
        }
        Optional<ZanpakutoSpirit> spirit = ZanpakutoSpirits.get(level, blade.spirit());
        if (spirit.isPresent()) {
            ZanpakutoItem.setStage(stack, spirit.get(), ZanpakutoStage.SHIKAI);
        } else {
            ZanpakutoItem.applyForm(stack, ZanpakutoSpirit.Form.ASAUCHI);
            stack.set(ModComponents.ZANPAKUTO_BLADE.get(), blade.withStage(ZanpakutoStage.SEALED));
        }
    }

    /** Seals one released blade that can seal: its spirit's sealed form, or the plain Asauchi's if the spirit is gone. */
    public static void sealStack(ItemStack stack, Level level) {
        ZanpakutoBlade blade = ZanpakutoItem.blade(stack);
        if (!blade.released() || blade.constant()) {
            return;
        }
        Optional<ZanpakutoSpirit> spirit = ZanpakutoSpirits.get(level, blade.spirit());
        if (spirit.isPresent()) {
            ZanpakutoItem.setReleased(stack, spirit.get(), false);
        } else {
            ZanpakutoItem.applyForm(stack, ZanpakutoSpirit.Form.ASAUCHI);
            stack.set(ModComponents.ZANPAKUTO_BLADE.get(), blade.withStage(ZanpakutoStage.SEALED));
        }
    }

    // ---- Getsuga Tenshō ----

    /**
     * Starts gathering reiatsu into the released blade for a Getsuga Tenshō. The first check that fails wins, and
     * the first of all is arms a Bakudō binds, or a blade hand an eye of Zommari's has taken, which swing no blade.
     * A spirit's own art ({@link SpiritArts}) gathers too, or is out from here, while the key is held or until it has run
     * its course; its wait is its own.
     */
    public static GatherResult gather(Player player) {
        SoulData data = SoulLogic.get(player);
        ItemStack stack = player.getMainHandItem();
        long now = player.level().getGameTime();
        if (player.hasEffect(ModEffects.BAKUDO_BOUND)) {
            return GatherResult.BOUND;
        }
        if (player.hasEffect(ModEffects.LIQUID)) {
            return GatherResult.LIQUID;
        }
        if (player.hasEffect(ModEffects.AMOR_ARM)) {
            return GatherResult.TAKEN;
        }
        if (!(stack.getItem() instanceof ZanpakutoItem)) {
            return GatherResult.NO_BLADE;
        }
        ZanpakutoBlade blade = ZanpakutoItem.blade(stack);
        if (blade.isBound() && !blade.isOwnedBy(player.getUUID())) {
            return GatherResult.NOT_YOURS;
        }
        Optional<ZanpakutoSpirit> spirit = spiritOf(player, data, blade);
        SpiritArt art = spirit.map(his -> SpiritArts.of(his.ability())).orElse(null);
        if (!blade.isBound() || (spirit.isPresent() && spirit.get().ability() != ZanpakutoSpirit.Ability.GETSUGA_TENSHO
                && art == null && !BankaiForms.serpentine(player, data))) {
            return GatherResult.NO_TECHNIQUE;
        }
        if (!blade.released()) {
            return GatherResult.NOT_RELEASED;
        }
        if (ShinigamiLogic.isPowerLent(data, now)) {
            return GatherResult.LENT;
        }
        if (!ZanpakutoLogic.canWield(data) || spirit.isEmpty() || VisoredLogic.takenOver(data)) {
            return GatherResult.SILENT;
        }
        GatherResult wait = art != null ? art.waits(player, data, now) : now - data.lastGetsugaAt
                < BleachConfig.get(BleachConfig.GETSUGA_COOLDOWN_TICKS) ? GatherResult.COOLDOWN : null;
        if (wait != null) {
            return wait;
        }
        if (art != null ? !art.affords(player, data) : ZanpakutoLogic.affordableCharge(data, 0.0F) < 0.0F) {
            return GatherResult.TOO_WEAK;
        }
        // One art at a time: a Cero gathering at the mask holds the soul's reiatsu as a Getsuga Tenshō would.
        if (!HollowCero.charging(data) && KuroiGetsuga.loosened(data, now)) {
            fire(player); // It was gathered long since, on the blade: it flies as the key goes down.
            return GatherResult.GATHERING;
        }
        if (data.isGathering() || data.cast != null && art == null || HollowCero.charging(data)) {
            return GatherResult.ALREADY_GATHERING;
        }
        if (art != null && !art.hasGround(player, data)) {
            return GatherResult.NO_GROUND;
        }
        data.gatherStartedAt = now;
        if (art != null) {
            float had = data.reiryoku();
            SpiritArt.Cast before = data.cast;
            art.press(player, data, now);
            // Paid for just now, or out since and paid for by the second.
            flourish(player, data, data.reiryoku() < had || data.cast != null && data.cast != before && !data.cast.gathers());
        }
        float pitch = art != null ? 1.5F : 1.0F;
        SpiritSenses.play(player, ModSounds.GETSUGA_GATHER.get(), SoundSource.PLAYERS, 1.0F, pitch, false);
        return GatherResult.GATHERING;
    }

    /** Power bursts from the blade as an art of its spirit goes out, if it did. */
    private static void flourish(Player player, SoulData data, boolean out) {
        if (out) {
            PowerLooks.flourish(player, PowerTint.blade(player.getMainHandItem()), data.bankaiActive ? BANKAI_FLOURISH : FLOURISH);
        }
    }

    /**
     * Swings the gathered reiatsu out as a Getsuga Tenshō, as strong as the gathering and the soul's
     * reiryoku allow. Behind a Visored's mask it is the black crescent, half again as strong, decided as the
     * blade swings ({@link VisoredLogic#blackGetsuga}); loosed in Bankai it is the black one too, half again as strong
     * again ({@link BankaiForms#inBankai}), and the two multiply. Loosed behind the mask near death, it lets the Hollow
     * take the body ({@link VisoredLogic#losesControl}); a Bankai's black alone does not. Held in Hihiō Zabimaru, the
     * gathered reiatsu goes out instead as Hikotsu Taihō from the serpent's jaws ({@link HikotsuTaiho#fire}), at the
     * Getsuga Tenshō's cost and cooldown, and counts towards no name. Null, firing no crescent, if nothing was
     * gathering, the blade can no longer do it, or it was Hikotsu Taihō, or another art ({@link SpiritArt#loose}).
     */
    @Nullable
    public static GetsugaTensho fire(Player player) {
        SoulData data = SoulLogic.get(player);
        if (!data.isGathering()) {
            return null;
        }
        long now = player.level().getGameTime();
        long started = data.gatherStartedAt;
        cancelGather(player, data);
        ItemStack stack = player.getMainHandItem();
        if (!hasArt(player, data, stack, now)) {
            return null;
        }
        if (data.cast != null) {
            float had = data.reiryoku();
            data.cast.loose(player, data, now);
            flourish(player, data, data.reiryoku() < had);
            return null;
        }
        float charge = Math.min(1.0F, (now - started) / (float) BleachConfig.get(BleachConfig.GETSUGA_FULL_CHARGE_TICKS));
        charge = ZanpakutoLogic.affordableCharge(data, charge);
        SpiritArt art = spiritOf(player, data, ZanpakutoItem.blade(stack))
                .map(his -> SpiritArts.of(his.ability())).orElse(null);
        if (charge < 0.0F || art != null && !art.affords(player, data)) {
            tell(player, GatherResult.TOO_WEAK.messageKey());
            return null;
        }
        if (art != null) {
            float had = data.reiryoku();
            art.loose(player, data, charge, now);
            flourish(player, data, data.reiryoku() < had);
            return null;
        }
        // Never below the reserve: an affordable charge only misses it by rounding.
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - ZanpakutoLogic.getsugaCost(data, charge)));
        player.swing(InteractionHand.MAIN_HAND, true);
        Vec3 look = player.getLookAngle();
        Vec3 root = player.getEyePosition().subtract(0.0, 0.4, 0.0);
        // Read as the blade swings, so a mask that came off or a Bankai stepped down mid-gather gives a pale one;
        // getsugaDamage reads the mask too.
        boolean masked = VisoredLogic.blackGetsuga(data);
        if (BankaiForms.serpentine(player, data)) {
            // Heard by the blast's own Cero sound, not a Getsuga Tenshō's.
            HikotsuTaiho.fire(player, data, charge, ZanpakutoItem.blade(stack).colour() & 0xFFFFFF);
            data.lastGetsugaAt = now;
            if (charge >= SHOUT_CHARGE) {
                speak(player, Component.translatable("speech.bleach.hikotsu_taiho"));
            }
            if (masked && VisoredLogic.losesControl(data, player.getHealth(), player.getMaxHealth(), now)) {
                VisoredEvents.startTakeover(player, data, true, now);
            }
            return null;
        }
        boolean bankai = BankaiForms.inBankai(player, data);
        boolean black = masked || bankai;
        GetsugaTensho crescent = GetsugaTensho.launch(player.level(), player, root, look, charge,
                ZanpakutoLogic.getsugaDamage(data, charge, bankai),
                GetsugaTensho.lifeTicksFor(BleachConfig.get(BleachConfig.GETSUGA_RANGE)),
                stack.copy(), (ZanpakutoItem.blade(stack).colour() & 0xFFFFFF) | (black ? GetsugaTensho.BLACK : 0));
        SpiritSenses.play(player, ModSounds.GETSUGA_FIRE.get(), SoundSource.PLAYERS, 1.0F,
                black ? BLACK_FIRE_PITCH : 1.0F, false);
        data.lastGetsugaAt = now;
        noteGetsugaFired(player, data, charge);
        FullHollowArts.creciente(player, data, charge, now);
        // Reaching for the Hollow's power at the edge of death lets it in, even behind a beaten Hollow's mask
        // (Ch. 211-213, 218).
        if (masked && VisoredLogic.losesControl(data, player.getHealth(), player.getMaxHealth(), now)) {
            VisoredEvents.startTakeover(player, data, true, now);
        }
        return crescent;
    }

    /** A soul whose zanpakutō was reset waits for nothing that its last spirit's arts have left it to wait for. */
    public static void forgetWaits(SoulData data) {
        data.artReadyAt = data.chainReadyAt = data.sneakArtReadyAt = data.thawsAt = SoulData.NEVER;
        data.firstArtReadyAt = data.lastArtReadyAt = data.senkaReadyAt = data.shunkoReadyAt = SoulData.NEVER;
    }

    /** Lets the gathered reiatsu go without a swing. */
    public static void cancelGather(Player player, SoulData data) {
        data.gatherStartedAt = ZanpakutoBond.NEVER;
    }

    /**
     * Counts a Getsuga Tenshō. After enough of them Zangetsu names the technique, and from then on a
     * strong swing is shouted.
     *
     * @return true if it was named just now
     */
    public static boolean noteGetsugaFired(Player player, SoulData data, float charge) {
        ZanpakutoBond bond = data.zanpakuto();
        boolean wasNamed = bond.getsugaNamed();
        int fired = bond.getsugaFired() == Integer.MAX_VALUE ? Integer.MAX_VALUE : bond.getsugaFired() + 1;
        bond = bond.withGetsugaFired(fired);
        boolean namedNow = !wasNamed && fired >= BleachConfig.get(BleachConfig.GETSUGA_NAMED_AFTER);
        if (namedNow) {
            bond = bond.withGetsugaNamed(true);
        }
        data.setZanpakuto(bond);
        if (namedNow) {
            player.sendSystemMessage(Component.translatable("message.bleach.getsuga.named")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            if (player instanceof ServerPlayer serverPlayer) {
                Milestones.grant(serverPlayer, Milestones.GETSUGA_TENSHO);
            }
        } else if (wasNamed && charge >= SHOUT_CHARGE) {
            speak(player, Component.translatable("speech.bleach.getsuga"));
        }
        return namedNow;
    }

    /**
     * One tick of a soul that holds the technique key or has an art out, as the game and the tests run it. What takes the
     * blade or its hand from the soul ends either. What is gathered too long fades; petals have their own limit.
     */
    public static void tickArt(ServerLevel level, Player player, SoulData data, long now) {
        if (!hasArt(player, data, player.getMainHandItem(), now)) {
            cancelGather(player, data);
            Cloud.end(data, now, Cloud.REST_TICKS);
        } else if (data.cast != null) {
            if (level.tickRateManager().runsNormally()) { // Frozen, players still tick, and the same moment comes round again.
                data.cast.tick(level, player, data, now);
            }
        } else if (now - data.gatherStartedAt >= BleachConfig.get(BleachConfig.GETSUGA_GATHER_FADE_TICKS)) {
            cancelGather(player, data);
            tell(player, "message.bleach.getsuga.faded");
        } else if ((now - data.gatherStartedAt) % GATHER_LOOK_TICKS == 0L) {
            float full = Math.min(1.0F, (now - data.gatherStartedAt) / (float) BleachConfig.get(BleachConfig.GETSUGA_FULL_CHARGE_TICKS));
            PowerLooks.gather(player, VisoredLogic.blackGetsuga(data) ? PowerTint.BLACK : PowerTint.blade(player.getMainHandItem()),
                    0.3F + 0.7F * full, GATHER_LOOK_TICKS);
        }
    }

    /**
     * Whether the held blade can still loose a Getsuga Tenshō, or in Hihiō Zabimaru Hikotsu Taihō, or its spirit's own art:
     * the soul's own, released, with an art for the key, power in hand, and not while its Hollow holds the body, and not
     * while its arms are bound or its blade hand is taken. Asked as it fires and at each tick of a gather, which either
     * of these cancels, as does stepping the serpent down or putting it out of hand.
     */
    private static boolean hasArt(Player player, SoulData data, ItemStack stack, long now) {
        if (!ZanpakutoLogic.isOwnBlade(stack, player) || ShinigamiLogic.isPowerLent(data, now)
                || !ZanpakutoLogic.canWield(data) || data.jinzen != null || VisoredLogic.takenOver(data)
                || player.hasEffect(ModEffects.BAKUDO_BOUND) || player.hasEffect(ModEffects.AMOR_ARM)) {
            return false;
        }
        ZanpakutoBlade blade = ZanpakutoItem.blade(stack);
        return blade.released() && (spiritOf(player, data, blade)
                .filter(spirit -> spirit.ability() == ZanpakutoSpirit.Ability.GETSUGA_TENSHO
                        || SpiritArts.of(spirit.ability()) != null).isPresent()
                || BankaiForms.serpentine(player, data));
    }

    // ---- Zabimaru's lash ----

    /**
     * A blow from beyond arm's length with Zabimaru released: the blade lashes out in segments to the
     * target, then draws back, shortening the wielder's reach for a moment. In Hihiō Zabimaru the serpent lashes out
     * in its place, heard lower, and its own longer reach is withheld until it is back ({@link BankaiForms#keep});
     * until then no second serpent is drawn, so the far reach is never free every swing.
     *
     * @return true if it lashed
     */
    public static boolean lash(Player player, LivingEntity target, ItemStack blade) {
        if (!ZanpakutoLogic.isOwnBlade(blade, player)) {
            return false;
        }
        SoulData data = SoulLogic.get(player);
        ZanpakutoBlade held = ZanpakutoItem.blade(blade);
        Optional<ZanpakutoSpirit> spirit = spiritOf(player, data, held);
        boolean serpent = BankaiForms.serpentine(player, data);
        if (!held.released() || spirit.isEmpty()
                || !serpent && spirit.get().ability() != ZanpakutoSpirit.Ability.SEGMENT_LASH) {
            return false;
        }
        if (Math.sqrt(target.getBoundingBox().distanceToSqr(player.getEyePosition())) <= LASH_DISTANCE
                || serpent && data.lashRetractUntil != ZanpakutoBond.NEVER) {
            return false;
        }
        Vec3 at = target.getBoundingBox().getCenter();
        if (serpent) {
            float sweep = (float) (ZanpakutoLogic.form(spirit.get(), ZanpakutoStage.BANKAI).damage()
                    * BleachConfig.get(BleachConfig.BANKAI_SERPENT_SWEEP_SHARE));
            Vec3 root = player.getEyePosition().subtract(0.0, 0.4, 0.0);
            ZabimaruLash.serpent(player.level(), player, at).sweepFrom(root, sweep);
        } else {
            ZabimaruLash.spawn(player.level(), player, at);
        }
        SpiritSenses.play(player, ModSounds.ZABIMARU_LASH.get(), SoundSource.PLAYERS, 1.0F, serpent ? BANKAI_PITCH : 1.0F,
                false);
        AttributeInstance reach = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (reach != null) {
            reach.addOrUpdateTransientModifier(new AttributeModifier(RETRACT_ID, -spirit.get().shikai().reach(),
                    AttributeModifier.Operation.ADD_VALUE));
        }
        data.lashRetractUntil = player.level().getGameTime() + BleachConfig.get(BleachConfig.LASH_RETRACT_TICKS);
        // The serpent's reach comes off at once, not on the next tick; each tick puts it back once the retract is over.
        BankaiForms.keep(player, data);
        return true;
    }

    private static void removeRetract(Player player, SoulData data) {
        data.lashRetractUntil = ZanpakutoBond.NEVER;
        AttributeInstance reach = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (reach != null) {
            reach.removeModifier(RETRACT_ID);
        }
    }

    // ---- Speech ----

    /** Says something aloud in the speaker's name, heard by the speaker and every soul nearby that sees spirits. */
    public static void speak(Player speaker, Component text) {
        Component line = Component.translatable("chat.type.text", speaker.getDisplayName(), text);
        speaker.sendSystemMessage(line);
        if (speaker.level() instanceof ServerLevel level) {
            for (ServerPlayer listener : SpiritSenses.awareNear(level, speaker.position(), SPEECH_RANGE)) {
                if (listener != speaker) {
                    listener.sendSystemMessage(line);
                }
            }
        }
    }

    // ---- Upkeep ----

    /** One tick of what spirits' arts leave out or about a soul, key or no key. */
    public static void mindArts(ServerLevel level, Player player, SoulData data, long now) {
        Korose.show(level, data, now);
        Tobiume.mind(level, player, data, now);
        Ryujin.mind(level, player, data, now);
        Zanka.mind(level, player, data, now);
        TheWind.mind(level, player, data, now);
        TheLove.mind(level, player, data, now);
        Ashisogi.mind(level, player, data);
        Noose.mind(level, player, data, now);
        Karamatsu.mind(level, player, data, now);
        Ryumon.mind(level, player, data, now);
        Tengen.mind(level, player, data, now);
        Enma.mind(level, player, data, now);
        Fusagari.mind(level, player, data, now);
        Butodan.mind(level, player, data, now);
        OwnArt.mind(level, player, data, now);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        long now = player.level().getGameTime();
        if (data.lashRetractUntil != ZanpakutoBond.NEVER && now >= data.lashRetractUntil) {
            removeRetract(player, data);
        }
        if (data.shikaiActive || data.bankaiActive) {
            upkeep(player, data, now);
        }
        // Every tick, so a Bankai put out of hand, a soul replaced or a copy in hand takes its art off by the next.
        BankaiForms.keep(player, data);
        if (player.level() instanceof ServerLevel level) {
            mindArts(level, player, data, now);
        }
        if ((data.isGathering() || data.cast != null) && player.level() instanceof ServerLevel level) {
            tickArt(level, player, data, now);
        }
        if (data.crest != null && player.level() instanceof ServerLevel level) {
            Crests.tick(level, data, now);
        }
    }

    /**
     * Whether this soul is eating or drinking: what it drew out waits for it then, however long the bite takes, or an apple
     * in the middle of a fight would cost it its Bankai. The drain goes on all the while.
     */
    static boolean eatsOrDrinks(Player player) {
        UseAnim using = player.isUsingItem() ? player.getUseItem().getUseAnimation() : UseAnim.NONE;
        return using == UseAnim.EAT || using == UseAnim.DRINK;
    }

    /**
     * One tick of a release that can seal, or of a Bankai: it ends when it must, and otherwise drains reiryoku. A
     * Bankai must be its own blade in hand in Bankai, and drains its own heavier share in place of its Shikai's; run
     * dry, it seals, unless it is a constant release's, which falls back to Shikai.
     */
    private static void upkeep(Player player, SoulData data, long now) {
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            forceSeal(player, data, null);
            return;
        }
        if (ShinigamiLogic.isPowerLent(data, now) || !ZanpakutoLogic.canWield(data)) {
            forceSeal(player, data, "message.bleach.shikai.sealed");
            return;
        }
        ItemStack held = player.getMainHandItem();
        ZanpakutoBlade blade = ZanpakutoItem.blade(held);
        boolean holding = ZanpakutoLogic.isOwnBlade(held, player)
                && (data.bankaiActive ? blade.stage() == ZanpakutoStage.BANKAI : blade.released());
        if (!holding) {
            if (!eatsOrDrinks(player) && ++data.shikaiAwayTicks >= AWAY_TICKS) {
                forceSeal(player, data, "message.bleach.shikai.away");
                return;
            }
        } else {
            data.shikaiAwayTicks = 0;
        }
        Optional<ZanpakutoSpirit> spirit = ZanpakutoSpirits.get(player.level(), data.zanpakuto().spirit());
        if (data.bankaiActive) {
            if (holding && now % AURA_TICKS == 0L) {
                PowerLooks.aura(player, PowerTint.blade(held), BANKAI_AURA, AURA_TICKS);
            }
            float drain = spirit.map(found -> ZanpakutoLogic.bankaiDrainPerTick(data, found)).orElse(0.0F);
            if (drain > 0.0F && !SoulLogic.drain(player, data, drain)) {
                // At no reiryoku a draining Shikai seals on the next tick, so a blade that can seal seals now.
                if (data.shikaiActive) {
                    forceSeal(player, data, "message.bleach.shikai.exhausted");
                } else {
                    endBankai(player, data, "message.bleach.bankai.exhausted");
                }
            }
            return;
        }
        float drain = spirit.map(found -> ZanpakutoLogic.shikaiDrainPerTick(data, found)).orElse(0.0F);
        if (drain > 0.0F && !SoulLogic.drain(player, data, drain)) {
            forceSeal(player, data, "message.bleach.shikai.exhausted");
        }
    }

    /** On a melee blow that landed: Zabimaru's lash and, if it did harm, what the released blade's art adds to it. */
    private static void onDamaged(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() instanceof Player player
                && source.getDirectEntity() == player && event.getEntity() != player && !player.level().isClientSide()) {
            ItemStack held = player.getMainHandItem();
            lash(player, event.getEntity(), held);
            ZanpakutoBlade blade = ZanpakutoItem.blade(held);
            float harm = event.getNewDamage() + event.getReduction(DamageContainer.Reduction.ABSORPTION);
            if (ZanpakutoLogic.isOwnBlade(held, player) && blade.released() && harm > 0.0F) {
                PowerLooks.cut(event.getEntity(), player, PowerTint.blade(held),
                        blade.stage() == ZanpakutoStage.BANKAI ? BANKAI_CUT : SHIKAI_CUT);
                spiritOf(player, SoulLogic.get(player), blade)
                        .ifPresent(his -> SpiritArts.struck(his.ability(), player, event.getEntity(), harm));
            }
        }
    }

    /** A blow that a raised shield takes does no harm, so {@link #onDamaged} passes it over: the weight is laid here. */
    private static void onShieldBlock(LivingShieldBlockEvent event) {
        DamageSource source = event.getDamageSource();
        if (event.getBlocked() && source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() instanceof Player player
                && wields(player, ZanpakutoSpirit.Ability.WEIGHT)) {
            Weights.blocked(player, event.getEntity(), event.shieldDamage());
        }
    }

    /** A soul that dies seals first, so its blades drop or are kept sealed. */
    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            forceSeal(player, SoulLogic.get(player), null);
        }
    }

    /** A release does not outlast the session; the blades are saved sealed. */
    private static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        leaves(event.getEntity());
    }

    /** A stop saves every player before any of them logs out, so every blade is sealed here first. */
    private static void onServerStopping(ServerStoppingEvent event) {
        event.getServer().getPlayerList().getPlayers().forEach(ShikaiEvents::leaves);
    }

    private static void leaves(Player player) {
        Tengen.leaves(player, SoulLogic.get(player));
        forceSeal(player, SoulLogic.get(player), null);
    }

    // ---- Helpers ----

    /**
     * The spirit in the soul's own blade: the named bond's spirit, as long as the blade holds that
     * one. Empty for a nameless blade or soul, a blade still holding a spirit the soul no longer has,
     * or a spirit missing from the registry.
     */
    static Optional<ZanpakutoSpirit> spiritOf(Player player, SoulData data, ZanpakutoBlade blade) {
        Optional<ResourceLocation> id = data.zanpakuto().spirit();
        if (!data.zanpakuto().named() || id.isEmpty() || !blade.spirit().equals(id)) {
            return Optional.empty();
        }
        return ZanpakutoSpirits.get(player.level(), id);
    }

    /** Whether the soul holds its own released blade, and its spirit has this ability. */
    static boolean wields(Player player, ZanpakutoSpirit.Ability ability) {
        ItemStack held = player.getMainHandItem();
        ZanpakutoBlade blade = ZanpakutoItem.blade(held);
        return ZanpakutoLogic.isOwnBlade(held, player) && blade.released()
                && spiritOf(player, SoulLogic.get(player), blade).filter(his -> his.ability() == ability).isPresent();
    }

    private static Component nameOf(ZanpakutoBond bond, ZanpakutoSpirit spirit) {
        return bond.named() && !bond.name().getString().isEmpty() ? bond.name()
                : spirit.name().copy().withColor(spirit.colour());
    }

    static void tell(Player player, String key) {
        tell(player, Component.translatable(key));
    }

    static void tell(Player player, MutableComponent line) {
        player.displayClientMessage(line.withStyle(ChatFormatting.GRAY), true);
    }
}
