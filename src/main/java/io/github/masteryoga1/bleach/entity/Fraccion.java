package io.github.masteryoga1.bleach.entity;

import java.util.List;

import javax.annotation.Nullable;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * One who serves an Espada: of his Fracción, a Número and no Espada, with a name, a blade, a release and arts of its own, as
 * a {@link FormerEspada} has. It comes to its master's side at his post ({@link Retinue}), fights on his ground whom he
 * would, and before him: while any of his stands he only watches, unless he is struck himself. It goes when he does. One a
 * command makes serves nobody and stays. Beaten, it kneels a while and is gone, and no ledger hears of it.
 */
public abstract class Fraccion extends FormerEspada {
    /** What the blows of all their arts are: a shield stops them. */
    public static final ResourceKey<DamageType> BLOW =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("fraccion"));
    /** How long it kneels, beaten, before it is gone, in ticks. */
    public static final int KNEELS = 40;

    /** The one body it serves, by its entity id, or below 0 for nobody's. Server side. */
    private int masterId = -1;
    /** How long it has knelt, and in how many ticks it releases of itself, or 0. Server side. */
    private int knelt, releasesIn;
    /** Whether it has come down from the leap going on. Server side. */
    private boolean down;

    protected Fraccion(EntityType<? extends Fraccion> type, Level level) {
        super(type, level);
    }

    /**
     * The row of one of them: its number and reiryoku, its health's setting, its bar's colours, its master's ground, its
     * blade's name and colour. A Número in all else, once an Adjuchas, that releases at half its health. Neither a hole nor
     * its number is drawn on it, and its blade is a part of its look.
     */
    protected static Row row(String id, int number, float maxReiryoku, ModConfigSpec.DoubleValue health,
                             BossEvent.BossBarColor colour, BossEvent.BossBarColor released, EspadaGround ground, String blade,
                             int bladeColour) {
        ResourceLocation uniform = BleachMod.id(id + "_uniform");
        return new Row(number, HollowTier.ADJUCHAS, maxReiryoku, health, colour, released, ground, new Look(-1, null,
                new ArmorMaterial.Layer(uniform), new ArmorMaterial.Layer(uniform, "_released", false), blade, bladeColour, 0, 0),
                List.of(RELEASE_SHARE), 1.0F, BleachConfig.ARRANCAR_NPC_NUMERO, false);
    }

    /** Where it stands beside its master, from his post. */
    protected abstract Vec3 place();

    /** Comes, whole, to serve this body of its master's, here. Whether the level took it. Server side. */
    boolean serve(NamedEspada his, ServerLevel level, Vec3 at) {
        masterId = his.getId();
        setLeader(his.getUUID());
        moveTo(at.x, at.y, at.z, his.getYRot(), 0.0F);
        setYHeadRot(his.getYRot());
        setYBodyRot(his.getYRot());
        setUp(ArrancarRank.NONE, random, NEVER);
        return level.addFreshEntity(this);
    }

    /** The body it serves while that stands in this world, unbeaten, or null: for nobody's, always null. Server side. */
    @Nullable
    public NamedEspada master() {
        return masterId >= 0 && level().getEntity(masterId) instanceof NamedEspada his && his.isAlive() && !his.isBeaten()
                ? his : null;
    }

    /** Its number, whatever rank it is given or loads: its row's, which is no seat. */
    @Override
    protected ArrancarRank heldRank(ArrancarRank given) {
        return new ArrancarRank(row().seat(), 0);
    }

    /** Its master spares this soul: whatever it is at ends, and it is after that soul no more. */
    void letBe(Player soul) {
        stopAll();
        if (getTarget() == soul) {
            setTarget(null);
        }
        if (getLastHurtByMob() == soul) {
            setLastHurtByMob(null);
        }
    }

    /** A blow that lands from a soul its master has spared ends that, as one on its master does; no armour's thorns count. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        Player soul = source.getEntity() instanceof Player player && spares(player) ? player : null;
        if (soul != null && source.is(DamageTypes.THORNS)) {
            return false;
        }
        NamedEspada his = master();
        boolean landed = super.hurt(source, amount);
        if (landed && soul != null && his != null) {
            his.provoked(soul);
        }
        return landed;
    }

    /** Whom its master has spared it lets be too. */
    @Override
    protected boolean spares(Player soul) {
        NamedEspada his = master();
        return his != null && his.spares(soul);
    }

    @Override
    public boolean hunts(LivingEntity target) {
        return !(target instanceof Player soul && spares(soul)) && super.hunts(target);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof Player soul && spares(soul)) && super.canAttack(target);
    }

    /** Its master gone from this world, or beaten, so is it. */
    @Override
    public void tick() {
        if (masterId >= 0 && !isBeaten() && level() instanceof ServerLevel server && master() == null) {
            vanish(server);
            discard();
            return;
        }
        super.tick();
        if (releasesIn > 0 && --releasesIn == 0 && !isReleased() && level() instanceof ServerLevel) {
            release(RELEASE_TICKS);
        }
    }

    /** Has it release of itself, whatever its health, in this many ticks. Server side. */
    void releaseIn(int ticks) {
        releasesIn = ticks;
    }

    /** Whoever it has challenged hears its release too, as it may be no blow that brought it. */
    @Override
    protected List<ServerPlayer> hearCall(ServerLevel server) {
        return hearers(server);
    }

    /** Beaten, it kneels where it is. */
    @Override
    public boolean isImmobile() {
        return super.isImmobile() || isBeaten();
    }

    @Override
    protected void falls(ServerLevel server) {
        setPose(Pose.CROUCHING);
        NamedEspada his = master();
        if (his != null && his.retinue.standing().isEmpty()) {
            his.say(audience(server), "alone");
        }
    }

    /** No light lifts it away: it kneels a while, and is gone. */
    @Override
    protected boolean goes(ServerLevel server) {
        if (++knelt < KNEELS) {
            return false;
        }
        vanish(server);
        return true;
    }

    private void vanish(ServerLevel server) {
        SpiritSenses.particles(server, ParticleTypes.SQUID_INK, getX(), getY() + getBbHeight() * 0.5, getZ(), 20,
                getBbWidth() * 0.5, getBbHeight() * 0.4, getBbWidth() * 0.5, 0.02);
    }

    /** Its bar comes up once it is in the fight, so that no soul on the ground sees a row of full ones. */
    @Override
    public boolean barReaches(Level world, BlockPos at) {
        return fights() && super.barReaches(world, at);
    }

    /** Whether it is in the fight: hurt or released. */
    protected boolean fights() {
        return isReleased() || getHealth() < getMaxHealth();
    }

    /**
     * A leap: off at its first tick, going up this fast, to come down this far short of where its foe was then; at most this
     * many ticks long. Whether it comes down on this tick, once a leap.
     */
    protected boolean leaps(Art art, int ticks, int longest, double up, double shortBy) {
        if (ticks == 0) {
            down = false;
            LivingEntity foe = getTarget();
            double far = foe == null ? art.far() * 0.5
                    : Math.min(art.far(), foe.position().subtract(position()).horizontalDistance());
            dash(foe == null ? getForward() : foe.position().subtract(position()), Math.max(0.0, far - shortBy) / carries(up), up);
            SpiritSenses.play(this, SoundEvents.GOAT_LONG_JUMP, getSoundSource(), 1.2F, 0.7F, false);
        }
        fallDistance = 0.0F;
        if (down || ticks <= 3 || !onGround() && ticks < longest) {
            return false;
        }
        down = true;
        setDeltaMovement(Vec3.ZERO);
        return true;
    }

    /** How many times its first speed along the ground a leap that goes up this fast carries it, till it is down as low. */
    private static double carries(double up) {
        double high = 0.0, rises = up, goes = 1.0, all = 0.0;
        do {
            all += goes;
            goes *= 0.91;
            high += rises;
            rises = (rises - 0.08) * 0.98;
        } while (high > 0.0);
        return all;
    }

    /** This way along the ground. */
    protected static Vec3 flat(Vec3 way) {
        return new Vec3(way.x, 0.0, way.z).normalize();
    }
}
