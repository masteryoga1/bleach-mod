package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import net.minecraft.Util;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Zommari's Gemelos Sonído, five of him at once: sealed, at a foe on his ground within 8 blocks, its wait over ({@code
 * zommari_gemelos_seconds}) and his Sonído ready, he steps to one of five places about the foe, and images of him stand
 * at the others, their arms raised as his are, since his own renderer draws them. After {@code
 * zommari_gemelos_wind_up_ticks} each strikes inwards over its own fifth of the ring. The ways out are to leave the ring,
 * to cut an image down and stand where it would have struck, and to harm him ({@link Zommari#hurt}). Public for the tests.
 */
public final class GemelosGoal extends WindUpGoal {
    /** How many of him there may be, and with places for how many he begins. */
    public static final int FIGURES = 5, LEAST = 3;
    /** How near his foe must be; how far from the ring's middle, where the foe stood, he stands, and how far they strike. */
    public static final double WITHIN = 8.0, OUT = 3.0, REACH = 3.5;
    /** Nearer the middle than this, a body is in all five fifths; and how high in each of him his blade comes from. */
    private static final double MIDDLE = 0.5, CHEST = 1.1;

    private final Zommari zommari;
    /** The ring's middle, the way from it to its first place, in radians, its places, and who stands at each, if anyone. */
    private Vec3 middle = Vec3.ZERO;
    private double first;
    private Vec3[] places = new Vec3[FIGURES];
    private final Entity[] figures = new Entity[FIGURES];

    GemelosGoal(Zommari zommari) {
        super(zommari, BleachConfig.ZOMMARI_GEMELOS_SECONDS, BleachConfig.ZOMMARI_GEMELOS_WIND_UP_TICKS);
        this.zommari = zommari;
    }

    /** Lays the ring out too, its first way at random: {@link #begins} takes it in the same tick. */
    @Override
    protected boolean mayBegin(LivingEntity target) {
        if (!(zommari.level() instanceof ServerLevel server) || BleachConfig.get(BleachConfig.ZOMMARI_GEMELOS_SECONDS) == 0
                || zommari.isReleased() || !zommari.sonidoReady() || zommari.distanceTo(target) > WITHIN
                || !zommari.onHisGround(target)) {
            return false;
        }
        middle = target.position();
        first = zommari.getRandom().nextDouble() * Mth.TWO_PI;
        places = places(server, zommari, middle, first);
        return Arrays.stream(places).filter(Objects::nonNull).count() >= LEAST;
    }

    /**
     * The five places about this middle, a fifth of a turn apart from this first way on, null where he may not stand. His
     * body goes out to each along the ground, so it has footing, room and a clear way inwards; and it is on his ground.
     */
    public static Vec3[] places(ServerLevel server, Zommari his, Vec3 middle, double first) {
        Vec3[] places = new Vec3[FIGURES];
        AABB there = his.getBoundingBox().move(middle.subtract(his.position()));
        for (int n = 0; n < FIGURES; n++) {
            double turn = first + n * Mth.TWO_PI / FIGURES;
            FlashStep.DashPath path = FlashStep.sweep(server, his, there, new Vec3(Math.cos(turn), 0.0, Math.sin(turn)),
                    OUT, true);
            if (path.supported() && path.end().subtract(middle).horizontalDistance() > OUT - 0.1
                    && his.mayLand(server, path.end())) {
                places[n] = path.end();
            }
        }
        return places;
    }

    /** Which place's fifth of a ring so laid this spot is in: that of the place nearest it by its way from the middle. */
    public static int fifth(Vec3 middle, double first, Vec3 at) {
        double turn = Math.atan2(at.z - middle.z, at.x - middle.x) - first;
        return Math.floorMod(Math.round(turn * FIGURES / Mth.TWO_PI), FIGURES);
    }

    /**
     * He steps before all else, to any of the places his Sonído reaches, each as likely, or a soul could learn which side he
     * tends to: refused at each, he shows no pose and leaves no image, and this ends by itself.
     */
    @Override
    protected void begins() {
        Arrays.fill(figures, null);
        int own = Util.toShuffledList(IntStream.range(0, FIGURES).boxed(), zommari.getRandom()).stream()
                .filter(n -> steps(places[n])).findFirst().orElse(FIGURES);
        if (own == FIGURES || !(zommari.level() instanceof ServerLevel server)) {
            return;
        }
        zommari.getEntityData().set(Zommari.DATA_ART, Zommari.GEMELOS);
        figures[own] = zommari;
        for (int n = 0; n < FIGURES; n++) {
            if (n != own && places[n] != null) {
                Vec3 in = middle.subtract(places[n]);
                figures[n] = SonidoImage.leave(zommari, places[n], (float) (Mth.atan2(in.z, in.x) * Mth.RAD_TO_DEG) - 90.0F,
                        SonidoImage.RING);
            }
        }
        relock(middle.subtract(zommari.position()));
        zommari.say(zommari.hearers(server), "gemelos");
        SpiritSenses.play(zommari, ModSounds.ZOMMARI_GEMELOS.get(), zommari.getSoundSource(), 1.0F, 1.0F, false);
    }

    /** Whether his Sonído takes him to this place, or as near as its steps of a quarter block come; never to none. */
    private boolean steps(Vec3 place) {
        Vec3 way = place == null ? Vec3.ZERO : place.subtract(zommari.position());
        double far = way.horizontalDistance();
        return zommari.sonido(way, far, Math.max(ArrancarNpc.SONIDO_MIN_STEP, far - 0.5));
    }

    /** His foe gone, dead or let go, ends it too. */
    @Override
    public boolean canContinueToUse() {
        LivingEntity foe = zommari.getTarget();
        return super.canContinueToUse() && foe != null && foe.isAlive();
    }

    @Override
    protected void loose(Vec3 way) {
        close();
    }

    /**
     * Each of him that stands strikes now, in the open from its chest, whom his Cero would in its own fifth of the ring; no
     * creature is struck twice. Returns those struck. Public for the tests.
     */
    public List<LivingEntity> close() {
        List<LivingEntity> struck = new ArrayList<>();
        for (int n = 0; n < FIGURES; n++) {
            if (figures[n] == null || figures[n].isRemoved() || !(figures[n].level() instanceof ServerLevel server)) {
                continue;
            }
            // As Grimmjow's claws: the art and not his hand is what a shield meets, a marker never added.
            Marker art = new Marker(EntityType.MARKER, server);
            art.setPos(figures[n].position().add(0.0, CHEST, 0.0));
            DamageSource source = CeroBeam.sourceOf(server, zommari, art,
                    new CeroBeam.Kind(Zommari.GEMELOS_DAMAGE, true, Integer.MAX_VALUE));
            // All about it, so along a line straight up; and for no shooter, or a Dankū would count from his eyes alone.
            for (LivingEntity creature : CeroBeam.inCone(server, null, art.position(), new Vec3(0, 1, 0), REACH, 360.0F)) {
                double out = creature.position().subtract(middle).horizontalDistance();
                if (!struck.contains(creature) && CeroBeam.mayStrike(zommari, creature) && out <= REACH
                        && (out < MIDDLE || fifth(middle, first, creature.position()) == n)
                        && creature.hurt(source, (float) BleachConfig.get(BleachConfig.ZOMMARI_GEMELOS_DAMAGE))) {
                    struck.add(creature);
                }
            }
            Vec3 at = art.position().add(middle.subtract(figures[n].position()).normalize());
            SpiritSenses.particles(server, ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        zommari.swing(InteractionHand.MAIN_HAND);
        SpiritSenses.play(zommari, SoundEvents.PLAYER_ATTACK_SWEEP, zommari.getSoundSource(), 1.0F, 0.8F, false);
        return struck;
    }
}
