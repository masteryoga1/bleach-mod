package io.github.masteryoga1.bleach.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.Sonido;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * One who serves an Espada: of his Fracción, a Número and no Espada, with a name, a blade, a release and arts of its own, as
 * a {@link FormerEspada} has. It comes to its master's side at his post ({@link Retinue}), fights on his ground whom he
 * would, and before him: while any of his stands he only watches, unless he is struck himself. It goes when he does. One a
 * command makes serves nobody and stays. Beaten, it kneels a while and is gone, and no ledger hears of it.
 */
public abstract class Fraccion extends FormerEspada {
    /** What the blows of their arts are, by hand, blade or body: a shield stops them. */
    public static final ResourceKey<DamageType> BLOW =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("fraccion"));
    /** What those of their arts are that are no blow, but breath, fire, water or poison, or their reiryoku shot. */
    public static final ResourceKey<DamageType> SPIRIT =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("fraccion_spirit"));
    /** How long it kneels, beaten, before it is gone, in ticks. */
    public static final int KNEELS = 40;
    /** How much it grows in a tick, as a share of an Arrancar's size, and a giant's pace beside another's. */
    private static final double GROWS = 0.04, SLOW = 0.8;

    /** The one body it serves, by its entity id, or below 0 for nobody's. Server side. */
    private int masterId = -1;
    /** How long it has knelt, and in how many ticks it releases of itself, or 0. Server side. */
    private int knelt, releasesIn;
    /** The lines it has said that it says once ({@link #names}). Server side. */
    private final Set<String> named = new HashSet<>();
    /** Where an art of its is laid on the ground. Server side. */
    private Vec3 spot = Vec3.ZERO;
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
        return row(number, maxReiryoku, health, colour, released, ground, blade, bladeColour, List.of(RELEASE_SHARE),
                new ArmorMaterial.Layer(BleachMod.id(id + "_uniform")),
                new ArmorMaterial.Layer(BleachMod.id(id + "_uniform"), "_released", false));
    }

    /** The row of one who never releases, and whose blade's name nobody has heard. */
    protected static Row row(String id, int number, float maxReiryoku, ModConfigSpec.DoubleValue health,
                             BossEvent.BossBarColor colour, EspadaGround ground, int bladeColour) {
        ArmorMaterial.Layer uniform = new ArmorMaterial.Layer(BleachMod.id(id + "_uniform"));
        return row(number, maxReiryoku, health, colour, colour, ground, "unnamed", bladeColour, List.of(), uniform, uniform);
    }

    private static Row row(int number, float maxReiryoku, ModConfigSpec.DoubleValue health, BossEvent.BossBarColor colour,
                           BossEvent.BossBarColor released, EspadaGround ground, String blade, int bladeColour, List<Float> releases,
                           ArmorMaterial.Layer uniform, ArmorMaterial.Layer uncovered) {
        return new Row(number, HollowTier.ADJUCHAS, maxReiryoku, health, colour, released, ground, new Look(-1, null, uniform,
                uncovered, blade, bladeColour, 0, 0), releases, 1.0F, BleachConfig.ARRANCAR_NPC_NUMERO, false);
    }

    /** Whether it has a release to call. */
    public boolean releases() {
        return row().lastForm() > SEALED;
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
        vanish(level); // It comes out of the ink it goes in.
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
        grows();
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
        if (his != null && !his.leads()) {
            his.say(his.hearers(server), "alone");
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

    // ---- Its size ----

    /** How large it is beside an Arrancar, sealed or released, as it is now. */
    protected double size() {
        return 1.0;
    }

    /** Whether it is one of the giants: slow, never thrown by a blow, and striking down at who stands before it. */
    protected boolean giant() {
        return false;
    }

    @Override
    public void setUp(ArrancarRank rank, RandomSource random, long leaveAt) {
        super.setUp(rank, random, leaveAt);
        getAttribute(Attributes.SCALE).setBaseValue(size());
        refreshDimensions();
        if (giant()) {
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * SLOW);
        }
    }

    /** It grows to its size bit by bit, as far as there is room for it. */
    private void grows() {
        double now = getAttributeBaseValue(Attributes.SCALE);
        if (now < size() && !isRemoved() && level() instanceof ServerLevel server && server.noCollision(this,
                getBoundingBox().inflate(GROWS, 0.0, GROWS).expandTowards(0.0, 2.0 * GROWS, 0.0))) {
            getAttribute(Attributes.SCALE).setBaseValue(Math.min(size(), now + GROWS));
        }
    }

    @Override
    protected Vec3 chest() {
        return giant() ? position().add(0.0, 1.2, 0.0) : super.chest();
    }

    // ---- What many of their arts do ----

    /** A cut of its blade, this wide an arc as far as this, over the first three ticks of the art. */
    protected void cuts(ServerLevel server, Art art, int ticks, Vec3 way, double range, float angle, float push, float pitch) {
        if (ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1.2F, pitch, false);
        }
        if (ticks < 3) {
            sweep(server, art, BLOW, flat(way), range, angle, push);
        }
    }

    /** The ground breaks there, and all within this of it are struck, thrown back this hard and up this fast. */
    protected void breaks(ServerLevel server, Art art, Vec3 at, double about, float push, double up, float pitch) {
        SpiritSenses.play(this, SoundEvents.MACE_SMASH_GROUND_HEAVY, getSoundSource(), 1.5F, pitch, false);
        SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.QUARTZ_BLOCK.defaultBlockState()),
                at.x, at.y + 0.1, at.z, (int) (15 * about), about * 0.4, 0.1, about * 0.4, 0.2);
        toss(sweep(server, art, BLOW, at.add(0.0, 0.6, 0.0), flat(getForward()), about, 360.0F, push), up);
    }

    /** Runs straight on that way this fast until it has caught someone, whom it throws back this hard and up this fast. */
    protected void rushes(ServerLevel server, Art art, Vec3 way, double speed, double range, float push, double up) {
        if (harmed().isEmpty()) {
            dash(way, speed, Math.min(getDeltaMovement().y, -0.08)); // Pressed to the ground, or no slab would be a step to it.
            toss(sweep(server, art, BLOW, flat(way), range, 80.0F, push), up);
        }
    }

    /** Throws these up, this fast. */
    protected static void toss(List<LivingEntity> struck, double up) {
        for (LivingEntity foe : struck) {
            foe.setDeltaMovement(foe.getDeltaMovement().add(0.0, up, 0.0));
            foe.hurtMarked = true;
        }
    }

    /** Motes of this from there to there, one each half block. */
    protected static void trail(ServerLevel server, ParticleOptions mote, Vec3 from, Vec3 to) {
        double far = from.distanceTo(to);
        for (double at = 0.0; at < far; at += 0.5) {
            Vec3 there = from.lerp(to, at / far);
            SpiritSenses.particles(server, mote, there.x, there.y, there.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
    }

    /** Behind that foe's back, if there is room for it and ground under it; else it stays. */
    protected void stepsBehind(ServerLevel server, LivingEntity foe) {
        Vec3 there = foe.position().subtract(flat(Vec3.directionFromRotation(0.0F, foe.getYRot())).scale(2.2));
        if (server.noCollision(this, getDimensions(getPose()).makeBoundingBox(there))
                && !server.noCollision(this, getDimensions(getPose()).makeBoundingBox(there.subtract(0.0, 1.0, 0.0)))) {
            Sonido.effects(server, position());
            teleportTo(there.x, there.y, there.z);
            getNavigation().stop();
            Sonido.effects(server, there);
        }
    }

    /** The first time in its life it does this, it says this line of its to who hears it. */
    protected void names(ServerLevel server, String line) {
        if (named.add(line)) {
            say(hearers(server), line);
        }
    }

    /** Where an art is laid on the ground: its foe's feet, till this many ticks before it strikes, or its own if it has none. */
    protected Vec3 marks(Art art, int ticks, int before) {
        LivingEntity foe = getTarget();
        if (foe != null && ticks < art.tell() - before || ticks == 0) {
            spot = foe == null ? position() : foe.position();
        }
        return spot;
    }

    /** Where {@link #marks} laid it. */
    protected Vec3 spot() {
        return spot;
    }

    /** One without words: what is seen of it is told in their place. */
    protected void tellOf(List<? extends Player> souls, String line) {
        Component told = Component.translatable(line(line), getDisplayName()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
        souls.forEach(soul -> soul.sendSystemMessage(told));
    }

    /** This way along the ground. */
    protected static Vec3 flat(Vec3 way) {
        return new Vec3(way.x, 0.0, way.z).normalize();
    }
}
