package io.github.masteryoga1.bleach.pet;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.SpiritPet;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.mixin.ItemEntityAccessor;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

/**
 * What a little spirit does for its friend, from its second heart and more at its last, while it is along and has eaten: small
 * comforts, and nothing that decides a fight. None does anything in a duel or on a stage of Yukio's, where it cannot come.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class PetHelp {
    /** How dark it must be for the wisp's light, how long that lasts once given, and when it is given again: night vision flickers in its last ten seconds. */
    private static final int DARK = 7, LIT_TICKS = 320, LIT_AGAIN = 220;
    /** How far the wisp's light reaches its friend's friends. */
    private static final double SHARED = 16.0;
    /** What is left of a fall. */
    public static final float SOFT = 0.5F, SOFTER = 0.2F;
    /** What is left of fire and lava. */
    public static final float COOL = 0.75F, COOLER = 0.5F;
    /** How much faster reiryoku comes back. */
    public static final double REFILL = 1.1, REFILL_MORE = 1.2;
    /** How far the fox reaches for things, and how fast they come, in blocks a tick. */
    private static final double REACH = 5.0, REACH_MORE = 9.0, PULL = 0.35;
    /** The mark with which other mods say that a thing is to be left where it is. */
    private static final String LEAVE_IT = "PreventRemoteMovement";
    /** How far the pup smells a Hollow, and for how many ticks it says no more of one. */
    private static final double SMELL = 24.0, SMELL_MORE = 48.0;
    private static final int QUIET = 300;
    /** How long after a creature's last blow the toad lets the flames be: a fight's fire is the fight's. */
    private static final int FIGHT = 100;
    /** For how long the two hearts of a good dream are there. */
    private static final int DREAMT_TICKS = 6000;
    /** Whose bag a thing fell out of at a death: on the item itself. */
    private static final String FELL_FROM = "bleach:fell_from";

    private PetHelp() {
    }

    /** 0 where this kind does nothing for this player now, 1 where it helps, 2 where it is its best friend. */
    static int from(ServerPlayer player, PetKind kind) {
        if (Pets.helper(player) != kind) {
            return 0;
        }
        int hearts = Pets.record(player).pet(kind).helpHearts(player.level().getGameTime());
        return hearts >= Pet.MOST_HEARTS ? 2 : hearts >= Pets.HELPS ? 1 : 0;
    }

    /** What is done all along, each {@link Pets#LOOK_TICKS}. */
    static void tick(ServerPlayer player, PetKind kind, int hearts) {
        if (hearts < Pets.HELPS) {
            return;
        }
        boolean best = hearts >= Pet.MOST_HEARTS;
        switch (kind) {
            case WISP -> {
                light(player);
                if (best) {
                    Friends.mates(player).stream().filter(mate -> mate.level() == player.level() && mate.distanceToSqr(player) <= SHARED * SHARED && Pets.mayBeWith(mate)).forEach(PetHelp::light);
                }
            }
            case FOX -> gather(player, best ? REACH_MORE : REACH);
            case PUP -> smell(player, best ? SMELL_MORE : SMELL);
            case TOAD -> {
                // It swallows the flames: at once as a best friend, else within a second.
                if (player.isOnFire() && !player.isInLava() && !fights(player)) {
                    player.setRemainingFireTicks(best ? 0 : Math.min(player.getRemainingFireTicks(), 20));
                }
            }
            case CAT, SPARROW, BAKU -> {
            }
        }
    }

    private static boolean fights(ServerPlayer player) {
        return player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < FIGHT;
    }

    private static void light(ServerPlayer player) {
        if (player.level().getMaxLocalRawBrightness(player.blockPosition()) <= DARK) {
            MobEffectInstance now = player.getEffect(MobEffects.NIGHT_VISION);
            if (now == null || !now.isInfiniteDuration() && now.getDuration() < LIT_AGAIN) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, LIT_TICKS, 0, true, false, false));
            }
        }
    }

    /**
     * What lies about in sight comes to the player, unless it sneaks: nothing that somebody threw or lost by dying, that is kept
     * for another, that lies nearer to one, or that may not be taken yet or has no room in the bag.
     */
    public static void gather(ServerPlayer player, double reach) {
        if (player.isShiftKeyDown()) {
            return;
        }
        Vec3 middle = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0);
        // What one digs or wins is its own, whoever's fox is about; and two foxes do not pull at one thing.
        List<? extends Player> others = player.level().players().stream().filter(other -> other != player && other.isAlive() && !other.isSpectator() && other.distanceToSqr(player) < 4.0 * reach * reach).toList();
        for (Entity thing : player.level().getEntities(player, player.getBoundingBox().inflate(reach), thing -> thing instanceof ExperienceOrb
                || thing instanceof ItemEntity item && mayGather(player, item))) {
            Vec3 to = middle.subtract(thing.position());
            double far = to.length();
            if (far > 1.0 && far <= reach && others.stream().noneMatch(other -> other.distanceToSqr(thing) < player.distanceToSqr(thing)) && player.hasLineOfSight(thing)) {
                thing.setDeltaMovement(to.scale(PULL / far).add(0.0, 0.08, 0.0));
                thing.hasImpulse = true;
            }
        }
    }

    private static boolean mayGather(ServerPlayer player, ItemEntity item) {
        CompoundTag marks = item.getPersistentData();
        return !item.hasPickUpDelay() && !item.isPassenger() && ((ItemEntityAccessor) item).bleach$getThrower() == null
                && (item.getTarget() == null || item.getTarget().equals(player.getUUID())) && !marks.getBoolean(LEAVE_IT)
                && (!marks.hasUUID(FELL_FROM) || marks.getUUID(FELL_FROM).equals(player.getUUID()))
                && (player.getInventory().getFreeSlot() >= 0 || player.getInventory().getSlotWithRemainingSpace(item.getItem()) >= 0);
    }

    /** What the dead drop waits for them, as far as a fox goes: anyone may still pick it up. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            event.getDrops().forEach(item -> item.getPersistentData().putUUID(FELL_FROM, player.getUUID()));
        }
    }

    /** It growls at a Hollow it has not told of yet, and looks which way that is. */
    private static void smell(ServerPlayer player, double reach) {
        SpiritPet body = Pets.bodyOf(player);
        if (body == null || body.growledWithin(QUIET)) {
            return;
        }
        List<Hollow> near = player.level().getEntitiesOfClass(Hollow.class, player.getBoundingBox().inflate(reach),
                hollow -> hollow.isAlive() && hollow.distanceToSqr(player) <= reach * reach && !player.getUUID().equals(hollow.getOwnerUUID()) && !Friends.spares(player, hollow));
        near.stream().filter(hollow -> !body.hasToldOf(hollow.getId())).min(Comparator.comparingDouble(player::distanceToSqr)).ifPresent(hollow -> {
            body.growlAt(hollow);
            SpiritSenses.play(body, SoundEvents.WOLF_GROWL, SoundSource.NEUTRAL, 0.6F, 1.6F, false);
            Pets.say(player, Pets.words("smells", body.getName(), Component.translatable(ShinigamiLogic.compassKey(hollow.getX() - player.getX(), hollow.getZ() - player.getZ())),
                    Math.round(hollow.distanceTo(player))).withStyle(ChatFormatting.GOLD));
        });
    }

    /** How much faster this soul's reiryoku comes back beside a sparrow. */
    public static double refill(Player player) {
        return !(player instanceof ServerPlayer soul) ? 1.0 : switch (from(soul, PetKind.SPARROW)) {
            case 0 -> 1.0;
            case 1 -> REFILL;
            default -> REFILL_MORE;
        };
    }

    @SubscribeEvent
    static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            int help = from(player, PetKind.CAT);
            if (help > 0) {
                event.setDamageMultiplier(event.getDamageMultiplier() * (help > 1 ? SOFTER : SOFT));
            }
        }
    }

    /** No phantom comes for the friend of a baku, and none that is there already goes for it. */
    @SubscribeEvent
    static void onPhantoms(PlayerSpawnPhantomsEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && from(player, PetKind.BAKU) > 0) {
            event.setResult(PlayerSpawnPhantomsEvent.Result.DENY);
        }
    }

    @SubscribeEvent
    static void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Phantom && event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && from(player, PetKind.BAKU) > 0) {
            event.setCanceled(true);
        }
    }

    /** It watches over its friend's sleep, so that monsters near by are no reason to stay awake. */
    @SubscribeEvent
    static void onLieDown(CanPlayerSleepEvent event) {
        if (event.getProblem() == Player.BedSleepingProblem.NOT_SAFE && from(event.getEntity(), PetKind.BAKU) > 0) {
            event.setProblem(null);
        }
    }

    /** Whoever has slept a night through beside its best friend has had good dreams. Only as the night is over the whole world is not told of each one that wakes. */
    @SubscribeEvent
    static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.wakeImmediately() && !event.updateLevel() && from(player, PetKind.BAKU) > 1) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, DREAMT_TICKS, 0, true, false, true));
            Pets.say(player, Pets.words("dreamt", Pets.called(Pets.record(player).pet(PetKind.BAKU))).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** Only plain fire and lava, and not in a fight: a spirit art's flames are that fight's. */
    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity() instanceof ServerPlayer player && source.getEntity() == null
                && (source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.LAVA) || source.is(DamageTypes.HOT_FLOOR) || source.is(DamageTypes.CAMPFIRE))) {
            int help = fights(player) ? 0 : from(player, PetKind.TOAD);
            if (help > 0) {
                event.setAmount(event.getAmount() * (help > 1 ? COOLER : COOL));
            }
        }
    }
}
