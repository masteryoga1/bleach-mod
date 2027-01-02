package io.github.masteryoga1.bleach.snow;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.Bystander;
import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.entity.Sled;
import io.github.masteryoga1.bleach.entity.Snowman;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.Duel;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Snowballs: a bare hand on snow, the town's or any other, has some in it, and whoever is hit by one has snow in its face for a moment
 * and is pushed back a step, and nobody is hurt. On a snow day the people of the town laugh about it and throw some back.
 */
public final class SnowPlay {
    /** How many one reach into the snow brings, and to whoever is in a fight. */
    public static final int SCOOP = 4, GRABS = 8;
    /** So that a hand still held down does not throw them at once, in ticks. */
    public static final int HOLDS = 8;
    /** How long after its last throw somebody is still at play, in ticks. */
    private static final int PLAYS = 1200;
    private static final double PUSH = 0.28;

    /** When each player last threw one. Not saved. */
    private static final Map<UUID, Long> THREW = new HashMap<>();
    /** Which kinds of block do something when a bare hand is laid on them. */
    private static final ClassValue<Boolean> ANSWERS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> kind = type; kind != null && kind != Block.class && kind != BlockBehaviour.class; kind = kind.getSuperclass()) {
                try {
                    kind.getDeclaredMethod("useWithoutItem", BlockState.class, Level.class, BlockPos.class, Player.class, BlockHitResult.class);
                    return true;
                } catch (NoSuchMethodException none) {
                    // This one does not; the kind it is made from may.
                }
            }
            return false;
        }
    };

    private SnowPlay() {
    }

    static void register(IEventBus bus) {
        // Whoever sits on a sled reaches over its ends, and is in no wall when it bumps into something.
        bus.addListener((EntityInvulnerabilityCheckEvent event) -> {
            if (event.getSource().is(DamageTypes.IN_WALL) && event.getEntity().getVehicle() instanceof Sled) {
                event.setInvulnerable(true);
            }
        });
        bus.addListener(EventPriority.LOW, SnowPlay::onUse);
        bus.addListener(SnowPlay::onImpact);
        bus.addListener((EntityJoinLevelEvent event) -> {
            if (!event.loadedFromDisk() && event.getEntity() instanceof Snowball ball && ball.getOwner() instanceof ServerPlayer thrower) {
                THREW.put(thrower.getUUID(), event.getLevel().getGameTime());
            }
        });
    }

    static void forget() {
        THREW.clear();
    }

    /** Whether this player has thrown a snowball a short while ago, and so does not mind one. */
    public static boolean plays(Player player) {
        Long threw = THREW.get(player.getUUID());
        long now = player.level().getGameTime();
        // Who is in a fight has enough to do.
        return threw != null && now >= threw && now - threw < PLAYS && SnowBattle.side(player) == null;
    }

    // ---- Out of the snow ----

    /** Whether there is snow on this block, or it is some. */
    public static boolean isSnowy(Level level, BlockPos at) {
        return level.getBlockState(at).is(BlockTags.SNOW) || level.getBlockState(at.above()).is(BlockTags.SNOW) || SnowGround.lies(level, at);
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && scoops(event.getEntity(), event.getPos(), event.getFace())) {
            if (event.getEntity() instanceof ServerPlayer player) {
                take(player, event.getHitVec().getLocation());
            }
            event.getEntity().getCooldowns().addCooldown(Items.SNOWBALL, HOLDS);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    /**
     * Whether this player's hand on this block takes snow from it: a bare one, or one that crouches for more. Who has something in the
     * other hand may want to use that, and crouches to take snow. Asked on both sides. Public for tests.
     */
    public static boolean scoops(Player player, BlockPos at, Direction face) {
        ItemStack held = player.getMainHandItem();
        boolean more = held.is(Items.SNOWBALL) && player.isSecondaryUseActive(), bare = held.isEmpty() && (player.getOffhandItem().isEmpty() || player.isSecondaryUseActive());
        return (bare || more) && face != Direction.DOWN && !player.isSpectator() && !player.getCooldowns().isOnCooldown(Items.SNOWBALL) && !Duel.isGuest(player)
                && (more || !ANSWERS.get(player.level().getBlockState(at).getBlock().getClass())) && isSnowy(player.level(), at);
    }

    /** Takes a handful of snow; or, with a whole stack of snowballs in the hand, packs them together into a big one to roll ({@link Snowman}). Public for tests. */
    public static void take(ServerPlayer player, Vec3 from) {
        ItemStack held = player.getMainHandItem();
        // Nobody in a fight rolls a snowman by mistake.
        boolean fights = SnowBattle.side(player) != null;
        if (fights || !held.is(Items.SNOWBALL) || held.getCount() < held.getMaxStackSize()) {
            scoop(player, from);
            if (!fights && player.getMainHandItem().getCount() >= player.getMainHandItem().getMaxStackSize()) {
                player.displayClientMessage(Component.translatable("message.bleach.snowman.hint").withStyle(ChatFormatting.AQUA), true);
            }
            return;
        }
        Component not = Snowman.pack(player, from);
        if (not == null) {
            held.consume(held.getCount(), player);
        }
        player.displayClientMessage((not == null ? Component.translatable("message.bleach.snowman.ball") : not.copy()).withStyle(ChatFormatting.AQUA), true);
    }

    /** Puts a handful of snowballs in this hand, which holds some already or nothing. Public for tests. */
    public static void scoop(ServerPlayer player, Vec3 from) {
        ItemStack held = player.getMainHandItem();
        int many = SnowBattle.side(player) == null ? SCOOP : GRABS;
        if (held.isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL, many));
        } else {
            held.setCount(Math.min(held.getMaxStackSize(), held.getCount() + many));
        }
        puff(player.serverLevel(), from, 8);
        player.level().playSound(null, from.x, from.y, from.z, ModSounds.SNOW_SCOOP.get(), SoundSource.PLAYERS, 0.8F, 1.1F + player.getRandom().nextFloat() * 0.3F);
    }

    // ---- And at somebody ----

    /** Whether this ball does not fly past this one. */
    public static boolean meets(Snowball ball, Entity one) {
        return one instanceof LivingEntity && one.canBeHitByProjectile() && one != ball.getOwner() && (ball.getOwner() == null || SnowBattle.side(one) == null || SnowBattle.side(one) != SnowBattle.side(ball.getOwner()));
    }

    private static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof Snowball ball) || !(ball.level() instanceof ServerLevel level) || !(event.getRayTraceResult() instanceof EntityHitResult hit)) {
            return;
        }
        LivingEntity thrower = ball.getOwner() instanceof LivingEntity living ? living : null;
        SnowBattle.Strike strike = SnowBattle.strikes(hit.getEntity(), thrower);
        if (strike == SnowBattle.Strike.PASSES) {
            event.setCanceled(true);
        } else if (strike == SnowBattle.Strike.MESS || strike == SnowBattle.Strike.POINT && !(hit.getEntity() instanceof ServerPlayer)) {
            splash(event, ball, level, hit.getEntity());
        } else if (hit.getEntity() instanceof ServerPlayer victim && victim != thrower && !Duel.isGuest(victim)) {
            hit(ball, victim, thrower);
            if (thrower instanceof ServerPlayer player) {
                Milestones.grant(player, Milestones.SNOWBALL);
            }
        } else if (hit.getEntity() instanceof Citizen citizen && SnowDay.on(level)) {
            splash(event, ball, level, citizen);
            citizen.pelted(thrower);
            if (thrower instanceof ServerPlayer player) {
                Milestones.grant(player, Milestones.SNOWBALL);
            }
        } else if (hit.getEntity() instanceof Bystander bystander && thrower instanceof ServerPlayer player && SnowDay.on(level)) {
            splash(event, ball, level, bystander);
            bystander.pelted(player);
            Milestones.grant(player, Milestones.SNOWBALL);
        } else if (thrower instanceof Citizen || thrower instanceof Bystander) {
            // A dog or a golem that is hit by mistake is not to take it amiss.
            splash(event, ball, level, hit.getEntity());
        }
    }

    /** No blow to run from, only snow. */
    private static void splash(ProjectileImpactEvent event, Snowball ball, ServerLevel level, Entity victim) {
        event.setCanceled(true);
        puff(level, ball.position(), 12);
        level.playSound(null, victim, ModSounds.SNOW_SPLAT.get(), SoundSource.NEUTRAL, 1.0F, 1.2F);
        ball.discard();
    }

    /** Somebody of the town throws one at somebody, and often enough it flies wide. */
    public static void hurl(LivingEntity thrower, LivingEntity at) {
        thrower.swing(InteractionHand.MAIN_HAND);
        Snowball ball = new Snowball(thrower.level(), thrower);
        double x = at.getX() - thrower.getX(), z = at.getZ() - thrower.getZ(), y = at.getY() + at.getBbHeight() * 0.7 - ball.getY();
        ball.shoot(x, y + Math.sqrt(x * x + z * z) * 0.16, z, 1.1F, 7.0F);
        thrower.playSound(SoundEvents.SNOWBALL_THROW, 0.6F, 0.5F + thrower.getRandom().nextFloat() * 0.3F);
        thrower.level().addFreshEntity(ball);
    }

    private static void hit(Snowball ball, ServerPlayer victim, LivingEntity thrower) {
        ServerLevel level = victim.serverLevel();
        BleachNetwork.sendSplat(victim);
        puff(level, victim.getEyePosition().subtract(0.0, 0.3, 0.0), 14);
        level.playSound(null, victim, ModSounds.SNOW_SPLAT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        // A step back, where one stands and is not among friends who do each other nothing.
        Vec3 way = ball.getDeltaMovement().multiply(1.0, 0.0, 1.0);
        if (victim.onGround() && !victim.isPassenger() && way.lengthSqr() > 1.0E-4 && !(thrower instanceof Player player && !player.canHarmPlayer(victim))) {
            way = way.normalize().scale(PUSH);
            victim.push(way.x, 0.12, way.z);
            victim.hurtMarked = true;
        }
    }

    /** Snow flies about. */
    public static void puff(ServerLevel level, Vec3 at, int flakes) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SNOWBALL)), at.x, at.y, at.z, flakes, 0.15, 0.15, 0.15, 0.08);
    }
}
