package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Sealing Engine behind Szayelaporro in his laboratory, the mod's name for it. While it stands whole, no soul on his
 * ground can begin a great release: each start asks {@link #undoes} before it takes anything from the soul. What stood
 * before goes on, and so does every lesser art. It is a living body, as a soul's arts find no other, and any soul may break
 * it, with a fist too; nothing mends or moves it, and its Espada never sets up another ({@link Szayelaporro#furnish}).
 */
public class SealEngine extends EspadaCreature {
    /** The reach of the one in his laboratory: his ground itself, whatever the distance. Any other is blocks about it. */
    public static final double GROUND = 0.0;
    /** How far from a soul an engine is looked for: farther than any cell of his ground is from where it stands there. */
    private static final double LOOK = 32.0;

    /** Server side only. */
    private double reach = GROUND;

    public SealEngine(EntityType<? extends SealEngine> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** Sets it here as this Espada's, whole, before it joins his world. */
    void setUp(NamedEspada owner, Vec3 at, double reach) {
        setOwner(owner);
        this.reach = reach;
        moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(BleachConfig.get(BleachConfig.SZAYELAPORRO_ENGINE_HEALTH));
        setHealth(getMaxHealth());
    }

    /**
     * Whether an engine undoes a great release this soul would begin now, flaring as it does. Every such start asks once the
     * soul could release at all, and before any cost, wait or cooldown, so that what is undone takes nothing.
     */
    public static boolean undoes(Player soul) {
        if (soul.level() instanceof ServerLevel level) {
            for (SealEngine engine : level.getEntitiesOfClass(SealEngine.class, soul.getBoundingBox().inflate(LOOK),
                    each -> each.isAlive() && each.owner() != null && each.reaches(soul))) {
                SpiritSenses.particles(level, ParticleTypes.END_ROD, engine.getX(), engine.getY(0.8), engine.getZ(), 40,
                        0.5, 0.6, 0.5, 0.15);
                engine.playSound(ModSounds.SEAL_ENGINE_HUM.get(), 1.5F, 1.8F);
                return true;
            }
        }
        return false;
    }

    /** Whether this soul stands where it undoes a release. */
    public boolean reaches(LivingEntity soul) {
        return reach == GROUND ? soul.level() == level() && EspadaGround.SZAYELAPORRO.holds(level(), soul.blockPosition())
                : distanceToSqr(soul) <= reach * reach;
    }

    /** In his laboratory a soul's blow from off his ground lands nothing, as none does on him, and the soul is told so. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level() instanceof ServerLevel && reach == GROUND && source.getEntity() instanceof Player soul
                && !reaches(soul)) {
            soul.displayClientMessage(Component.translatable(NamedEspada.FAR, getDisplayName())
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        return super.hurt(source, amount);
    }

    /** Only a creature's blow harms it, never its own Espada's; {@code /kill} and the void do too. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (!(source.getEntity() instanceof LivingEntity striker) || striker == owner());
    }

    @Override
    public void heal(float amount) {
    }

    /** Broken, it is gone on the next tick, in sparks. */
    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel server && !isRemoved()) {
            SpiritSenses.particles(server, ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.5), getZ(), 60, 0.5, 0.8, 0.5, 0.4);
            remove(RemovalReason.KILLED);
        }
    }

    /** It never moves: no step, fall, blow, current or piston carries it. */
    @Override
    public void move(MoverType type, Vec3 by) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** Nor does it push anyone, or an unaware body beside it would feel a spirit. */
    @Override
    protected void pushEntities() {
    }

    @Override
    public void playAmbientSound() {
        playSound(ModSounds.SEAL_ENGINE_HUM.get(), 1.0F, 1.0F);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.NETHERITE_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SEAL_ENGINE_BREAK.get();
    }
}
