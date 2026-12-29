package io.github.masteryoga1.bleach.entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Wonderweiss Margela, Arrancar 77, the only one ever made over: his wits and his words were taken from him for what was put
 * in their place. A pale boy with a crown of bone and a blade on his back too big for him, who moans, stares at whatever
 * moves, and waits in Tōsen's control room for Tōsen.
 *
 * <p>He begins nothing: he is after nobody but who has struck him, and forgets it once it is dead or gone from his ground.
 * Sealed, he rakes, is behind his foe with a hand through it, and screams, which throws all about him back and breaks any
 * frost on him and his kind. Released, Extinguir, without a word, long arms burst out of his shoulders: he strikes with all
 * of them, shoots five out in a fan with gaps between, and has them come down one after another where his foe stands; and
 * what is cut of him grows again while nobody cuts more. Only his body was made for this, not his head: a bare fist does him
 * half as much again then.
 *
 * <p>What it was made for is Ryūjin Jakka: while he stands released, whatever flame of it burns within {@link #SEALS} of him
 * goes into him in place of whom it was meant for. It does not stay there: beaten, he swells and shines with it, and it
 * bursts out of him.
 */
public class Wonderweiss extends Fraccion {
    public static final Art ZARPA = new Art("zarpa", true, false, 12, 6, 3, 0.0, 3.4, 6.0F),
            MANO = new Art("mano", true, false, 14, 14, 7, 3.0, 14.0, 10.0F),
            GRITO = new Art("grito", true, true, 22, 4, 12, 0.0, 24.0, 4.0F),
            PUNOS = new Art("punos", false, true, 16, 26, 5, 0.0, 4.8, 6.0F),
            BRAZOS = new Art("brazos", false, true, 18, 12, 6, 3.0, 14.0, 8.0F),
            LLUVIA = new Art("lluvia", false, true, 20, 40, 9, 2.0, 14.0, 7.0F);
    private static final List<Art> ARTS = List.of(GRITO, LLUVIA, MANO, PUNOS, BRAZOS, ZARPA);
    public static final Row ROW = new Row(77, HollowTier.ADJUCHAS, 1500.0F, BleachConfig.WONDERWEISS_HEALTH,
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.RED, EspadaGround.WONDERWEISS, new Look(-1, null,
            new ArmorMaterial.Layer(BleachMod.id("wonderweiss_uniform")),
            new ArmorMaterial.Layer(BleachMod.id("wonderweiss_uniform"), "_released", false), "extinguir", 0x9B7FD1, 0, 77),
            List.of(RELEASE_SHARE), 1.0F, BleachConfig.ARRANCAR_NPC_PRIVARON, false);
    /** How long after his step his hand goes through, and how long before that his aim is fixed, in ticks. */
    public static final int LATER = 11, FIXED = 4;
    /** From one round of blows to the next, in ticks, and how many there are. */
    public static final int ROUND = 12, ROUNDS = 3;
    /** The arms of the fan: how many, how far apart, in degrees, how far they reach and how thick they are. */
    public static final int FAN = 5;
    public static final float APART = 20.0F;
    public static final double REACH = 15.0;
    private static final double THICK = 0.45;
    /** The arms that come down: how many, from one to the next, from its shadow to its blow, and how far about it strikes. */
    public static final int FALLS = 4, EVERY = 8, FALLS_FOR = 12;
    public static final double ABOUT = 1.7;
    /** How far his scream throws, and how far off it breaks the frost on his kind. */
    private static final double SCREAM = 8.0, THAWS = 16.0;
    private static final int DAZED = 100;
    /** How long nobody may have struck him for him to mend, in ticks, and how much more a bare fist does him, released. */
    public static final int UNHURT = 60;
    public static final float FIST = 1.5F;
    /** How far off he takes in Ryūjin Jakka's flames, released, and how many fill him. */
    public static final double SEALS = 24.0;
    public static final int FULL = 8;
    /** How long he swells with them, beaten, in ticks, and how far they burst; how much of their harm the first alone does. */
    public static final int SWELLS = 60;
    public static final double BURSTS = 8.0;
    private static final float LEAST = 0.3F;
    private static final int BURNS = 5;
    private static final DustParticleOptions FLESH = new DustParticleOptions(new Vector3f(0.86F, 0.82F, 0.93F), 1.4F);

    /** Those who have struck him, by id: whom alone he is after. Server side; never saved, as he is not. */
    private final Set<UUID> foes = new HashSet<>();
    /** Whom he has looked up at since it last came onto his ground. Server side. */
    private final Set<UUID> seen = new HashSet<>();
    /** Where his arms come down, as each place is fixed. Server side. */
    private final List<Vec3> falls = new ArrayList<>();
    /** When a blow last landed on him, by his own ticks. Server side. */
    private int struckAt = -UNHURT;
    /** How many flames he has taken in, and for how many more ticks he swells with them, beaten. Server side. */
    private int eaten, swells;

    public Wonderweiss(EntityType<? extends Wonderweiss> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected double size() {
        return 0.94;
    }

    /** Beside nobody. */
    @Override
    protected Vec3 place() {
        return Vec3.ZERO;
    }

    @Override
    protected String milestone() {
        return Milestones.WONDERWEISS;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    // ---- He has no words ----

    @Override
    protected void say(List<? extends Player> souls, String line) {
        tellOf(souls, line);
    }

    @Override
    protected void call(ServerLevel server) {
        tellOf(hearCall(server), "release");
        SpiritSenses.play(this, SoundEvents.GHAST_SCREAM, getSoundSource(), 2.0F, 0.6F, false);
    }

    /** He looks up at who comes onto his ground and lets it be. */
    @Override
    public void challenge(List<? extends Player> souls) {
        super.challenge(souls);
        List<? extends Player> here = souls.stream().filter(this::sees).toList();
        here.stream().filter(soul -> seen.add(soul.getUUID()) && spares(soul)).forEach(soul -> {
            tellOf(List.of(soul), "meets");
            getLookControl().setLookAt(soul, 30.0F, 30.0F);
        });
        seen.retainAll(here.stream().map(Player::getUUID).toList());
    }

    private boolean sees(Player soul) {
        return standsOnGround(soul) && reaches(soul);
    }

    /** Whether he could do this soul harm at all: it lives, by survival's rules, and sees him. */
    private static boolean reaches(Player soul) {
        return soul.isAlive() && HollowPlayerLogic.survivalRules(soul) && SoulLogic.seesSpirits(soul);
    }

    // ---- Whom he is after ----

    /** Whom he is after now, by id. For the tests. */
    public Collection<UUID> foes() {
        return Set.copyOf(foes);
    }

    @Override
    protected boolean spares(Player soul) {
        return !foes.contains(soul.getUUID());
    }

    /** Nobody but a soul that has struck him; and of all else, whoever did last. */
    @Override
    public boolean hunts(LivingEntity target) {
        return target instanceof Player ? super.hunts(target) : target == getLastHurtByMob();
    }

    @Override
    protected void provoked(Player soul) {
        foes.add(soul.getUUID());
        if (getTarget() == null && canAttack(soul)) {
            setTarget(soul);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Player soul = source.getEntity() instanceof Player player ? player : null;
        boolean fist = isReleased() && soul != null && source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == soul
                && soul.getMainHandItem().isEmpty();
        if (!super.hurt(source, fist ? amount * FIST : amount)) {
            return false;
        }
        struckAt = tickCount;
        if (soul != null) {
            provoked(soul);
        }
        return true;
    }

    /** Once a second he forgets who is dead or gone, and, released and left alone, what was cut of him grows again. */
    @Override
    public void everySecond(List<? extends Player> souls) {
        super.everySecond(souls);
        if (isBeaten() || tickCount % 20 != 0) {
            return;
        }
        foes.removeIf(id -> {
            Player soul = level().getPlayerByUUID(id);
            return soul == null || !soul.isAlive() || atHome() && !standsOnGround(soul);
        });
        if (isReleased() && tickCount - struckAt >= UNHURT && getHealth() < getMaxHealth() && level() instanceof ServerLevel server) {
            heal((float) (double) BleachConfig.get(BleachConfig.WONDERWEISS_MEND));
            SpiritSenses.particles(server, FLESH, getX(), getY(0.7), getZ(), 10, 0.4, 0.3, 0.4, 0.0);
        }
    }

    /** Someone lays a hand on Tōsen's screens: whom he would have let be he is after now. True if he sees to it. */
    public boolean guards(Player soul) {
        if (isBeaten() || !reaches(soul)) {
            return false;
        }
        if (spares(soul)) {
            tellOf(List.of(soul), "guards");
            SpiritSenses.play(this, SoundEvents.GHAST_WARN, getSoundSource(), 1.5F, 0.8F, false);
        }
        provoked(soul);
        return true;
    }

    // ---- What he was made for ----

    /** The released one nearest there that takes in the flames that burn there, or null. */
    @Nullable
    public static Wonderweiss sealing(Level level, Vec3 at) {
        return level.getEntitiesOfClass(Wonderweiss.class, new AABB(at, at).inflate(SEALS),
                        boy -> boy.isAlive() && boy.isReleased() && !boy.isBeaten() && boy.position().closerThan(at, SEALS)).stream()
                .min(Comparator.comparingDouble(boy -> boy.position().distanceToSqr(at))).orElse(null);
    }

    /** Whether one is near enough to take in this flame of this soul's, that burns there; if so, he has. */
    public static boolean takes(ServerLevel server, Player wielder, Vec3 from) {
        Wonderweiss boy = sealing(server, from);
        if (boy == null) {
            return false;
        }
        boy.eaten = Math.min(FULL, boy.eaten + 1);
        trail(server, ParticleTypes.FLAME, from, boy.getEyePosition());
        SpiritSenses.play(boy, SoundEvents.FIRE_EXTINGUISH, boy.getSoundSource(), 1.5F, 0.5F, false);
        wielder.displayClientMessage(Component.translatable("message.bleach.wonderweiss.takes", boy.getDisplayName())
                .withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    /** How many flames he has taken in. For the tests. */
    public int eaten() {
        return eaten;
    }

    @Override
    protected void falls(ServerLevel server) {
        super.falls(server);
        if (eaten > 0) {
            swells = SWELLS;
            tellOf(hearers(server), "swells");
        }
    }

    /** What he has taken in comes out before he goes. */
    @Override
    protected boolean goes(ServerLevel server) {
        if (swells <= 0) {
            return super.goes(server);
        }
        float full = 1.0F - (float) swells / SWELLS;
        SpiritSenses.particles(server, ParticleTypes.FLAME, getX(), getY(0.5), getZ(), 2 + (int) (10 * full), 0.4, 0.6, 0.4, 0.02 + 0.1 * full);
        if (swells % 10 == 0) {
            SpiritSenses.play(this, SoundEvents.FIRECHARGE_USE, getSoundSource(), 1.0F + full, 0.5F + full, false);
        }
        if (--swells == 0) {
            bursts(server);
        }
        return false;
    }

    /** Fire knows no friend: every soul near that sees him is burnt and thrown, but for one behind a wall. No block breaks. */
    private void bursts(ServerLevel server) {
        Vec3 at = chest();
        SpiritSenses.play(this, SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 3.0F, 0.6F, false);
        SpiritSenses.particles(server, ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        SpiritSenses.particles(server, ParticleTypes.FLAME, at.x, at.y, at.z, 200, 0.5, 0.5, 0.5, 0.5);
        float harm = (float) (BleachConfig.get(BleachConfig.WONDERWEISS_BURST) * (LEAST + (1.0F - LEAST) * eaten / FULL));
        DamageSource source = damageSources().source(BLOW, this);
        for (ServerPlayer soul : server.players()) {
            if (reaches(soul) && soul.getBoundingBox().getCenter().closerThan(at, BURSTS) && CeroBeam.inTheOpen(server, at, soul.getBoundingBox())
                    && soul.hurt(source, harm)) {
                soul.igniteForSeconds(BURNS);
                soul.knockback(1.5, getX() - soul.getX(), getZ() - soul.getZ());
                soul.hurtMarked = true;
            }
        }
    }

    // ---- His arts ----

    private boolean frozen(LivingEntity body) {
        return body.hasEffect(ModEffects.RIME) || body.getTicksFrozen() > 0;
    }

    /** He screams at who comes close, or from anywhere when frost has hold of him. */
    @Override
    protected boolean wants(Art art, LivingEntity foe) {
        return super.wants(art, foe) && (art != GRITO || frozen(this) || distanceTo(foe) < 4.0);
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            falls.clear();
            SpiritSenses.play(this, art == GRITO ? SoundEvents.GHAST_WARN : art.sealed() ? SoundEvents.PLAYER_ATTACK_WEAK
                    : SoundEvents.SLIME_SQUISH, getSoundSource(), 1.4F, art == GRITO ? 1.3F : 0.6F, false);
        }
        if (art == GRITO) {
            SpiritSenses.particles(server, ParticleTypes.CLOUD, getX(), getEyeY(), getZ(), 1, 0.3, 0.2, 0.3, 0.01);
        } else if (art == BRAZOS) { // Where each will go.
            for (int one = 0; one < FAN; one++) {
                Vec3 at = chest().add(arm(flat(getForward()), one).scale(1.0 + ticks * 0.25));
                SpiritSenses.particles(server, FLESH, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.0);
            }
        }
    }

    /** Where the one of the arms of the fan goes about that way, from his right to his left. */
    public static Vec3 arm(Vec3 way, int one) {
        return way.yRot((float) Math.toRadians(APART * (one - FAN / 2)));
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        LivingEntity foe = getTarget();
        if (art == ZARPA) {
            cuts(server, art, ticks, way, 3.9, 90.0F, 0.5F, 1.3F);
        } else if (art == MANO) {
            if (ticks < LATER && foe != null) {
                if (ticks == 0) {
                    stepsBehind(server, foe);
                }
                if (ticks <= LATER - FIXED) {
                    reaim(foe.getBoundingBox().getCenter().subtract(chest()));
                }
            } else if (ticks == LATER) {
                SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_STRONG, getSoundSource(), 1.4F, 0.7F, false);
                line(server, art, BLOW, chest(), way, 3.4, 0.4, 0.2F, body -> false);
            }
        } else if (art == GRITO && ticks == 0) {
            screams(server, art, way);
        } else if (art == PUNOS) {
            pounds(server, art, ticks, way, foe);
        } else if (art == BRAZOS && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 1.6F, 0.5F, false);
            Vec3 from = chest();
            for (int one = 0; one < FAN; one++) {
                trail(server, FLESH, from, line(server, art, BLOW, from, arm(way, one), REACH, THICK, 0.8F, body -> false));
            }
        } else if (art == LLUVIA) {
            rains(server, art, ticks, foe);
        }
    }

    /** All about him are thrown back and dazed, but for who holds a shield against it, and no frost holds on him or on his kind. */
    private void screams(ServerLevel server, Art art, Vec3 way) {
        SpiritSenses.play(this, SoundEvents.GHAST_SCREAM, getSoundSource(), 2.0F, 0.9F, false);
        SpiritSenses.particles(server, ParticleTypes.SONIC_BOOM, getX(), getEyeY(), getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        SpiritSenses.particles(server, ParticleTypes.CLOUD, getX(), getEyeY(), getZ(), 60, 0.4, 0.3, 0.4, 0.6);
        List<LivingEntity> thrown = sweep(server, art, SPIRIT, flat(way), SCREAM, 360.0F, 1.6F);
        toss(thrown, 0.25);
        thrown.forEach(foe -> foe.addEffect(new MobEffectInstance(MobEffects.CONFUSION, DAZED), this));
        List<ArrancarNpc> kind = server.getEntitiesOfClass(ArrancarNpc.class, new AABB(position(), position()).inflate(THAWS),
                body -> frozen(body) && body.closerThan(this, THAWS));
        for (ArrancarNpc body : kind) {
            body.removeEffect(ModEffects.RIME);
            body.setTicksFrozen(0);
            SpiritSenses.particles(server, ParticleTypes.SNOWFLAKE, body.getX(), body.getY(0.5), body.getZ(), 30, 0.4, 0.8, 0.4, 0.1);
            SpiritSenses.play(body, SoundEvents.GLASS_BREAK, getSoundSource(), 1.2F, 0.8F, false);
        }
    }

    /** Every arm at once on who stands before him, round after round; he turns after his foe between them, but slowly. */
    private void pounds(ServerLevel server, Art art, int ticks, Vec3 way, LivingEntity foe) {
        int since = ticks % ROUND;
        if (ticks / ROUND >= ROUNDS) {
            return;
        }
        if (since == 0) {
            harmed().clear();
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_STRONG, getSoundSource(), 1.5F, 0.6F + 0.1F * ticks / ROUND, false);
            boolean last = ticks / ROUND == ROUNDS - 1;
            sweep(server, art, BLOW, flat(way), 5.4, 80.0F, last ? 1.5F : 0.0F);
            for (int i = 0; i < 6; i++) {
                Vec3 at = chest().add(flat(way).yRot((random.nextFloat() - 0.5F) * 1.2F).scale(2.0 + random.nextDouble() * 3.0));
                SpiritSenses.particles(server, ParticleTypes.CRIT, at.x, at.y, at.z, 4, 0.2, 0.4, 0.2, 0.1);
            }
        } else if (since == 2 && foe != null) {
            reaim(foe.getBoundingBox().getCenter().subtract(chest()));
        }
    }

    /** One arm after another comes down where his foe stood as its shadow fell there. */
    private void rains(ServerLevel server, Art art, int ticks, LivingEntity foe) {
        if (ticks % EVERY == 0 && falls.size() < FALLS) {
            falls.add(foe == null ? position().add(flat(getForward()).scale(4.0)) : foe.position());
        }
        for (int one = 0; one < falls.size(); one++) {
            Vec3 at = falls.get(one);
            int left = one * EVERY + FALLS_FOR - ticks;
            if (left > 0) {
                SpiritSenses.particles(server, ParticleTypes.SQUID_INK, at.x, at.y + 0.1, at.z, 4, ABOUT * 0.4, 0.0, ABOUT * 0.4, 0.0);
            } else if (left == 0) {
                harmed().clear();
                trail(server, FLESH, at.add(0.0, 7.0, 0.0), at);
                breaks(server, art, at, ABOUT, 0.3F, 0.4, 0.8F);
            }
        }
    }

    /** Where his arms have come down or will, as far as that is fixed. For the tests. */
    public List<Vec3> falls() {
        return List.copyOf(falls);
    }
}
