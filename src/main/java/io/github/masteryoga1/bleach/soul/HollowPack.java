package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The pack of a player who stays a Hollow. Common Hollows flock to a stronger one, as Grimmjow's went with him while he still
 * was an Adjuchas: an Adjuchas or a Vasto Lorde that has beaten one half down makes it kneel with the Technique key, and it
 * follows, grown strong on its leader's reiatsu, and goes for whomever its leader strikes, is struck by, or points at with the
 * same key. Pointed at nothing the key calls it to heel; sneaking, it lets all of them go.
 *
 * <p>Who is in it is on the leader's record ({@link HollowPowers#pack}), and each Hollow only remembers whose it is
 * ({@link Hollow#packOf}): one that finds itself on that list no more is wild again. What a pack bites counts as bitten by its
 * leader, and it leaves whatever its leader may devour just alive enough for that.
 */
public final class HollowPack {
    private static final String MESSAGE = "message.bleach.pack.";
    private static final ResourceLocation LEADER_ID = BleachMod.id("pack_leader");
    private static final CeroBeam.Kind BITE = new CeroBeam.Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("hollow_pack")), true, 1);
    /** How far off a foe may be pointed at, how far from its leader a pack still fights, and from where it is fetched. */
    private static final double POINTS = 32.0, FIGHTS = 48.0, FETCHED = 24.0;
    /** Bites do only a share to one with more health than this: a pack is no match for an Espada. */
    private static final float GREAT = 300.0F;
    /** What a bite leaves of prey, as a share of what lets its leader devour it. */
    private static final float LEFT = 0.8F;
    private static final int SETTLES = 20, FETCH_TRIES = 12, FLOATS = 400;
    /** Where a pack never comes along: on the way between the worlds, and into a game. */
    static final Set<ResourceKey<Level>> ALONE = Set.of(BleachWorlds.DANGAI, BleachWorlds.DIGITAL_SPACE);

    private HollowPack() {
    }

    static void register(IEventBus bus) {
        bus.addListener(HollowPack::onDamaged);
        bus.addListener(EventPriority.LOW, HollowPack::onDeath);
        bus.addListener(HollowPack::onTravelled);
    }

    // ---- Who leads, and whom ----

    /** Whether this soul may lead a pack: an Adjuchas or a Vasto Lorde. */
    public static boolean leads(SoulData data) {
        return Pounce.knows(data) && most(data) > 0;
    }

    /** How many follow it at most. */
    public static int most(SoulData data) {
        return BleachConfig.get(HollowCrown.wears(data) ? BleachConfig.CROWN_PACK
                : HollowTier.of(data) == HollowTier.VASTO_LORDE ? BleachConfig.PACK_VASTO_LORDE : BleachConfig.PACK_ADJUCHAS);
    }

    public static int size(SoulData data) {
        return data.hollow().powers().pack().size();
    }

    /** Whether such a Hollow may be in a pack at all: a common one that fights, is nobody's yet, whole, and here to stay, as a town's raider is not. */
    private static boolean mayJoin(Hollow hollow) {
        return hollow.kind().isCommon() && !hollow.kind().isMorsel() && hollow.packOf() == null && hollow.isAlive() && !hollow.isPractice() && !hollow.isDeparting()
                && !hollow.isPurifying() && !hollow.isHellbound() && !hollow.isMaskForming() && !hollow.isBaitHeld() && !hollow.isMarked() && !hollow.isRaider();
    }

    /** Whether it would kneel to this soul: beaten down enough, or to a king at once. */
    private static boolean kneels(SoulData data, Hollow hollow) {
        return HollowCrown.wears(data) || beaten(hollow);
    }

    private static boolean beaten(Hollow hollow) {
        return hollow.getHealth() <= hollow.getMaxHealth() * BleachConfig.get(BleachConfig.PACK_KNEELS_AT);
    }

    /** The leader of this Hollow, if online. */
    @Nullable
    private static ServerPlayer leader(Hollow hollow) {
        return hollow.packOf() == null || hollow.getServer() == null ? null : hollow.getServer().getPlayerList().getPlayer(hollow.packOf());
    }

    /** The reiatsu one of a pack stands in when another's bears down on it: its leader's, near by; 0 for any other creature. */
    static float shelter(LivingEntity one) {
        ServerPlayer leader = one instanceof Hollow hollow ? leader(hollow) : null;
        return leader != null && leader.level() == one.level() && leader.distanceToSqr(one) <= FIGHTS * FIGHTS ? SoulLogic.reiatsu(leader) : 0.0F;
    }

    // ---- The key ----

    /** The Technique key of an Adjuchas or a Vasto Lorde: see the class. */
    static void press(Player player, SoulData data) {
        if (!(player.level() instanceof ServerLevel level) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (Bout.of(player) != null || Duel.isGuest(player)) {
            tell(player, "bout");
        } else if (AspectEvents.switches(player)) {
            int had = size(data);
            free(data);
            tell(player, had == 0 ? "none" : "freed");
        } else {
            point(level, player, data);
        }
    }

    private static void point(ServerLevel level, Player player, SoulData data) {
        Vec3 eyes = player.getEyePosition(), to = eyes.add(player.getLookAngle().scale(POINTS));
        // Past those of its own that stand in the way.
        List<LivingEntity> met = SpiritProjectiles.metBetween(level, eyes, to, 0.5, each -> each != player
                && (each instanceof Hollow hollow ? !player.getUUID().equals(hollow.packOf()) : SpiritProjectiles.mayStrike(player, each))
                && CeroBeam.inTheOpen(level, eyes, each.getBoundingBox()));
        LivingEntity at = met.isEmpty() ? null : met.getFirst();
        boolean kneels = at instanceof Hollow hollow && mayJoin(hollow) && kneels(data, hollow);
        if (kneels && size(data) >= most(data)) {
            // One that was left far behind, or is gone, gives its place up to one that is here.
            write(data, about(player, data).stream().map(Hollow::getUUID).toList());
        }
        // With no place left, a king's pack goes for one that is still whole.
        if (kneels && at instanceof Hollow hollow && (size(data) < most(data) || beaten(hollow))) {
            if (size(data) >= most(data)) {
                tell(player, "full", most(data));
            } else {
                join(player, data, hollow);
                tell(player, "kneels", hollow.getDisplayName(), size(data), most(data));
            }
        } else if (size(data) == 0) {
            tell(player, at instanceof Hollow hollow && mayJoin(hollow) ? "proud" : "none");
        } else if (at != null && SpiritProjectiles.mayStrike(player, at) && ripe(player, at)) {
            tell(player, "ripe", at.getDisplayName(), Component.keybind("key.bleach.devour"));
        } else if (at != null && SpiritProjectiles.mayStrike(player, at)) {
            data.packFoe = at;
            tell(player, "attack", at.getDisplayName());
            cry(player);
        } else {
            data.packFoe = null;
            List<Hollow> about = about(player, data);
            for (Hollow each : about) {
                each.setTarget(null);
                if (each.level() != level || each.distanceToSqr(player) > FETCHED * FETCHED) {
                    fetch(each, player);
                }
            }
            tell(player, "heel", about.size(), size(data));
            cry(player);
        }
    }

    /** It kneels, is healed, and is its leader's. Public for the command and the tests. */
    public static void join(Player player, SoulData data, Hollow hollow) {
        List<UUID> pack = new ArrayList<>(data.hollow().powers().pack());
        pack.add(hollow.getUUID());
        write(data, pack);
        hollow.setPackOf(player.getUUID());
        strengthen(hollow, player, data);
        hollow.setHealth(hollow.getMaxHealth());
        hollow.setTarget(null);
        if (data.packFoe == hollow) {
            data.packFoe = null;
        }
        PowerLooks.release(hollow, PowerLooks.reiatsu(player, data), PowerLooks.SHIKAI);
        SpiritSenses.play(player, ModSounds.HOLLOW_KNEELS.get(), SoundSource.PLAYERS, 1.2F, 1.0F, false);
        if (player instanceof ServerPlayer server) {
            Milestones.grant(server, Milestones.PACK);
        }
        AspectEvents.sync(player, data);
    }

    /** All of them are let go; each finds out by itself, wherever it is. */
    static void free(SoulData data) {
        data.packFoe = null;
        if (size(data) > 0) {
            write(data, List.of());
        }
    }

    private static void write(SoulData data, List<UUID> pack) {
        data.setHollow(data.hollow().withPowers(data.hollow().powers().withPack(pack)));
    }

    // ---- Whom it fights ----

    /** Whether a Hollow of a pack goes for this one: its leader's foe, near enough, and not yet ripe to be devoured. */
    public static boolean fights(Hollow hollow, LivingEntity target) {
        ServerPlayer leader = leader(hollow);
        return leader != null && SoulLogic.hasSoul(leader) && foe(leader, SoulLogic.get(leader)) == target && target.level() == hollow.level();
    }

    /** The one its pack goes for, or null: a foe that is gone, or ripe, is forgotten. */
    @Nullable
    private static LivingEntity foe(Player leader, SoulData data) {
        LivingEntity foe = data.packFoe;
        if (foe != null && (foe.isRemoved() || foe.level() != leader.level() || foe.distanceToSqr(leader) > FIGHTS * FIGHTS
                || Bout.of(leader) != null || !SpiritProjectiles.mayStrike(leader, foe) || ripe(leader, foe))) {
            data.packFoe = null;
        }
        return data.packFoe;
    }

    /** Whether its leader could devour it by now, mask whole or not, which the pack leaves to it. */
    private static boolean ripe(Player leader, LivingEntity foe) {
        return foe.getHealth() <= foe.getMaxHealth() * BleachConfig.get(BleachConfig.DEVOUR_HEALTH_FRACTION) && DevourLogic.edible(leader, foe);
    }

    /** Whom its leader strikes, or is struck by, or whoever strikes one of the pack, is the pack's foe. A new one of the leader's own goes first. */
    private static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity hurt = event.getEntity();
        if (hurt.level().isClientSide() || event.getNewDamage() <= 0.0F || DevourLogic.isDevoured(event.getSource())
                || !(event.getSource().getEntity() instanceof LivingEntity by) || by == hurt) {
            return;
        }
        if (by instanceof Player leader) {
            sic(leader, hurt, true);
        }
        if (hurt instanceof Player leader) {
            sic(leader, by, false);
        } else if (hurt instanceof Hollow hollow && leader(hollow) instanceof ServerPlayer leader && leader != by) {
            sic(leader, by, false);
        }
    }

    private static void sic(Player leader, LivingEntity foe, boolean first) {
        SoulData data = SoulLogic.hasSoul(leader) ? SoulLogic.get(leader) : null;
        if (data != null && size(data) > 0 && (first || foe(leader, data) == null) && SpiritProjectiles.mayStrike(leader, foe) && !ripe(leader, foe)) {
            data.packFoe = foe;
        }
    }

    /**
     * A Hollow of a pack bites, as its leader's: it counts as its leader's doing, and takes no other blow's place.
     *
     * @return whether it hurt
     */
    public static boolean bite(Hollow hollow, Entity target) {
        ServerPlayer leader = leader(hollow);
        if (leader == null || !(hollow.level() instanceof ServerLevel level) || !(target instanceof LivingEntity foe) || !fights(hollow, foe)) {
            return false;
        }
        float harm = (float) hollow.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (foe.getMaxHealth() > GREAT) {
            harm *= (float) BleachConfig.get(BleachConfig.PACK_GREAT_SHARE);
        }
        if (DevourLogic.edible(leader, foe)) {
            harm = Math.min(harm, foe.getHealth() - foe.getMaxHealth() * LEFT * (float) BleachConfig.get(BleachConfig.DEVOUR_HEALTH_FRACTION));
        }
        hollow.setLastHurtMob(foe);
        return harm > 0.0F && BankaiArts.strikeBeside(level, leader, foe, BITE, hollow.getEyePosition(), harm);
    }

    /** Whether this was a pack's bite, and none of its leader's own blows. */
    static boolean bit(DamageSource source) {
        return source.is(BITE.damage());
    }

    // ---- How it lives ----

    /** One tick of a Hollow that is somebody's. While its leader is away it waits where it is. */
    public static void tick(Hollow hollow) {
        ServerPlayer leader = leader(hollow);
        SoulData data = leader == null || !SoulLogic.hasSoul(leader) ? null : SoulLogic.get(leader);
        if (data == null) {
            hollow.setTarget(null);
            return;
        }
        if (!data.hollow().powers().pack().contains(hollow.getUUID()) || !leads(data)) {
            leave(hollow);
            return;
        }
        LivingEntity foe = foe(leader, data);
        if (hollow.getTarget() != foe) {
            hollow.setTarget(foe);
        }
        if ((hollow.tickCount + hollow.getId()) % SETTLES != 0) {
            return;
        }
        strengthen(hollow, leader, data);
        if (leader.level() == hollow.level() && foe == null && hollow.distanceToSqr(leader) > FETCHED * FETCHED && leader.isAlive() && !leader.isSpectator()) {
            fetch(hollow, leader);
        }
        PowerLooks.one((ServerLevel) hollow.level(), PowerLooks.reiatsu(leader, data).wisp(0.5F, 14),
                hollow.position().add(0.0, hollow.getBbHeight() + 0.2, 0.0), new Vec3(0.0, 0.04, 0.0));
    }

    /** It is wild again, and no stronger than its kind. */
    private static void leave(Hollow hollow) {
        hollow.setPackOf(null);
        hollow.setTarget(null);
        for (var attribute : List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE)) {
            hollow.getAttribute(attribute).removeModifier(LEADER_ID);
        }
        hollow.setHealth(hollow.getHealth());
    }

    /** Its leader's reiatsu feeds it: a share of the leader's health, and of a full Cero in each bite. */
    private static void strengthen(Hollow hollow, Player leader, SoulData data) {
        hollow.strengthen(Attributes.MAX_HEALTH, LEADER_ID, leader.getMaxHealth() * BleachConfig.get(BleachConfig.PACK_HEALTH));
        hollow.strengthen(Attributes.ATTACK_DAMAGE, LEADER_ID, HollowCero.damage(data, HollowTier.of(data)) * BleachConfig.get(BleachConfig.PACK_BITE));
    }

    /** Those of its pack that are loaded, in any world. */
    private static List<Hollow> about(Player leader, SoulData data) {
        List<Hollow> about = new ArrayList<>();
        for (UUID id : data.hollow().powers().pack()) {
            for (ServerLevel level : leader.getServer().getAllLevels()) {
                if (level.getEntity(id) instanceof Hollow hollow && hollow.isAlive() && leader.getUUID().equals(hollow.packOf())) {
                    about.add(hollow);
                    break;
                }
            }
        }
        return about;
    }

    /** It is with its leader, from however far, if there is room for it. */
    private static void fetch(Hollow hollow, Player leader) {
        ServerLevel level = (ServerLevel) leader.level();
        if (ALONE.contains(level.dimension()) || Bout.of(leader) != null) {
            return;
        }
        for (int i = 0; i < FETCH_TRIES; i++) {
            double turn = level.random.nextDouble() * Math.PI * 2.0, out = 1.5 + level.random.nextDouble() * 2.5;
            BlockPos at = BlockPos.containing(leader.getX() + Math.cos(turn) * out, leader.getY() + level.random.nextInt(3) - 1.0, leader.getZ() + Math.sin(turn) * out);
            Vec3 foot = Vec3.atBottomCenterOf(at);
            AABB box = hollow.getDimensions(hollow.getPose()).makeBoundingBox(foot);
            if (level.noCollision(hollow, box) && !level.containsAnyLiquid(box) && level.getBlockState(at.below()).entityCanStandOn(level, at.below(), hollow)) {
                set(hollow, level, foot, (float) (Mth.atan2(leader.getZ() - foot.z, leader.getX() - foot.x) * Mth.RAD_TO_DEG) - 90.0F);
                return;
            }
        }
        // Into another world with its leader even so, floating down after a leader that falls.
        if (hollow.level() != level) {
            hollow.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, FLOATS, 0, false, false));
            set(hollow, level, leader.position(), leader.getYRot());
        }
    }

    private static void set(Hollow hollow, ServerLevel level, Vec3 foot, float turned) {
        if (hollow.level() == level) {
            hollow.moveTo(foot.x, foot.y, foot.z, turned, 0.0F);
            hollow.getNavigation().stop();
        } else {
            hollow.changeDimension(new DimensionTransition(level, foot, Vec3.ZERO, turned, 0.0F, DimensionTransition.DO_NOTHING));
        }
    }

    /** A pack loses its dead, and a dead leader its pack. */
    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof Player leader && SoulLogic.hasSoul(leader)) {
            free(SoulLogic.get(leader));
        } else if (event.getEntity() instanceof Hollow hollow && leader(hollow) instanceof ServerPlayer leader && SoulLogic.hasSoul(leader)) {
            SoulData data = SoulLogic.get(leader);
            List<UUID> left = data.hollow().powers().pack().stream().filter(id -> !id.equals(hollow.getUUID())).toList();
            if (left.size() < size(data)) {
                write(data, left);
                tell(leader, "fallen", hollow.getDisplayName(), size(data), most(data));
                AspectEvents.sync(leader, data);
            }
        }
    }

    /** Those with their leader as it left one world come along into the next. */
    private static void onTravelled(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer leader && SoulLogic.hasSoul(leader) && size(SoulLogic.get(leader)) > 0) {
            SoulLogic.get(leader).packFoe = null;
            about(leader, SoulLogic.get(leader)).stream().filter(each -> each.level() != leader.level()).forEach(each -> fetch(each, leader));
        }
    }

    // ---- Telling ----

    private static void cry(Player player) {
        SpiritSenses.play(player, ModSounds.HOLLOW_PACK_CALL.get(), SoundSource.PLAYERS, 1.2F, 1.0F, false);
    }

    private static void tell(Player player, String what, Object... with) {
        AspectEvents.tell(player, Component.translatable(MESSAGE + what, with), ChatFormatting.GRAY);
    }

    /** The soul screen's row, with the name of the key. */
    public static Component screenLine(SoulData data, Component key) {
        return Component.translatable("screen.bleach.soul.pack", key, size(data), most(data));
    }
}
