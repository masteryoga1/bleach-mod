package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What Harribel's arts do as she looses them, and the pushes they give. Server side. */
public final class HarribelArts {
    /** How far the cut reaches, its arc about her front, in degrees, and its push; and her boiling water's, up. */
    static final double REACH = 4.5;
    private static final float ARC = 150.0F;
    private static final double PUSH = 0.6, LIFT = 0.5;
    /** What the cut strikes with, the bolt's own damage type; and what her boiling water does. */
    private static final CeroBeam.Kind CUT = new CeroBeam.Kind(Dart.Kind.OLA_AZUL.damage(), true, Integer.MAX_VALUE),
            SCALD = new CeroBeam.Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("hirviendo")), true,
                    Integer.MAX_VALUE);
    private static final CeroBeam.Kind WASH = new CeroBeam.Kind(ResourceKey.create(Registries.DAMAGE_TYPE,
            BleachMod.id("cascada")), true, Integer.MAX_VALUE);

    private HarribelArts() {
    }

    /** Throws the light of her blade from her hand at this point, wherever her foe is by now: one bolt, as a dart flies. */
    static void bolt(Harribel her, Vec3 aim) {
        Vec3 from = her.shortOfWall(her.hand(her.getMainArm(), 1.0F), 1.0F);
        Dart.launch(her.level(), Dart.Kind.OLA_AZUL, her, from, aim.subtract(from),
                (float) BleachConfig.get(BleachConfig.HARRIBEL_OLA_AZUL_DAMAGE));
        her.swing(InteractionHand.MAIN_HAND);
        SpiritSenses.play(her, SoundEvents.PLAYER_ATTACK_SWEEP, her.getSoundSource(), 1.0F, 1.4F, false);
    }

    /** Shows water gathering at the great blade's point, drawn back behind her as {@code HarribelModel} poses it. */
    static void gather(Harribel her) {
        Vec3 at = new Vec3(-0.75, 0.75, -1.1).scale(her.getScale()).yRot(-her.getYRot() * Mth.DEG_TO_RAD).add(her.position());
        SpiritSenses.particles((ServerLevel) her.level(), ResurreccionEvents.dust(her.look().bladeColour()), at.x, at.y, at.z,
                3, 0.15, 0.15, 0.15, 0.0);
    }

    /**
     * Throws a drop of La Gota from the great blade's point at this soul's feet: it meets the body over them first, or ends
     * on the ground there if that has stepped aside. At its middle, if its feet are over the point, for the ground under them
     * would stop it. Water lies where it ends.
     */
    static void drop(Harribel her, LivingEntity soul) {
        Vec3 from = her.ceroMuzzle(1.0F);
        Vec3 aim = soul.getY() > from.y ? soul.getBoundingBox().getCenter() : soul.position();
        Dart drop = Dart.aimed(her.level(), Dart.Kind.LA_GOTA, her, from, aim.subtract(from),
                (float) BleachConfig.get(BleachConfig.HARRIBEL_GOTA_DAMAGE));
        drop.ended = (at, met, hurt) -> TiburonWater.lie(her, at);
        her.level().addFreshEntity(drop);
        her.swing(InteractionHand.MAIN_HAND);
        SpiritSenses.play(her, SoundEvents.PLAYER_SPLASH, her.getSoundSource(), 1.0F, 1.3F, false);
    }

    /** Cuts about this level way: once each, whom her Cero would strike, in the open from her chest, and pushes it off. */
    static void cut(Harribel her, Vec3 way) {
        ServerLevel server = (ServerLevel) her.level();
        Vec3 chest = AaronieroArts.chest(her);
        DamageSource source = CeroBeam.sourceOf(server, her, AaronieroArts.standIn(server, chest), CUT);
        float damage = (float) BleachConfig.get(BleachConfig.HARRIBEL_OLA_AZUL_DAMAGE);
        for (LivingEntity struck : CeroBeam.inCone(server, her, chest, way, REACH, ARC)) {
            if (struck.hurt(source, damage)) {
                safePush(server, struck, struck.position().subtract(her.position()), PUSH);
            }
        }
        for (int i = -5; i <= 5; i++) {
            Vec3 at = chest.add(way.normalize().scale(REACH - 0.5).yRot(i * ARC / 10.0F * Mth.DEG_TO_RAD));
            SpiritSenses.particles(server, ResurreccionEvents.dust(Harribel.LIGHT), at.x, at.y, at.z, 4, 0.2, 0.1, 0.2, 0.0);
        }
        her.swing(InteractionHand.MAIN_HAND);
        SpiritSenses.play(her, SoundEvents.PLAYER_ATTACK_SWEEP, her.getSoundSource(), 1.0F, 0.7F, false);
    }

    /**
     * Bursts every pool of hers that has boiled, and it is gone. Whoever stands in one, if her Cero would strike it, is hurt
     * once, however many it stands in, its fire put out, and thrown up and not out. The water comes from under it, so no
     * shield or Dankū turns it.
     */
    static void burst(Harribel her) {
        ServerLevel server = (ServerLevel) her.level();
        List<TiburonWater> boiled = TiburonWater.of(her).stream().filter(TiburonWater::boils).toList();
        DamageSource source = CeroBeam.sourceOf(server, her, AaronieroArts.standIn(server, her.position()), SCALD);
        for (LivingEntity struck : SpiritProjectiles.creaturesIn(server, her.getBoundingBox().inflate(66.0),
                soul -> boiled.stream().anyMatch(water -> water.holds(soul)) && CeroBeam.mayStrike(her, soul))) {
            if (struck.hurt(source, (float) BleachConfig.get(BleachConfig.HARRIBEL_HIRVIENDO_DAMAGE))) {
                struck.clearFire();
                give(struck, new Vec3(0.0, LIFT, 0.0));
            }
        }
        for (TiburonWater water : boiled) {
            SpiritSenses.particles(server, ParticleTypes.SPLASH, water.getX(), water.getY() + 0.5, water.getZ(),
                    80, 0.7, 0.4, 0.7, 0.1);
            SpiritSenses.play(water, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, her.getSoundSource(), 0.6F, 0.7F, false);
            water.discard();
        }
    }

    /** Hurts whom Cascada's front has just passed, its fire put out, and pushes it off; a shield turned to it takes it. */
    static void wash(Harribel her, TiburonWater water, int ticks) {
        ServerLevel server = (ServerLevel) her.level();
        DamageSource source = CeroBeam.sourceOf(server, her, AaronieroArts.standIn(server, water.position()), WASH);
        for (LivingEntity struck : water.passes(her, ticks)) {
            if (struck.hurt(source, (float) BleachConfig.get(BleachConfig.HARRIBEL_CASCADA_DAMAGE))) {
                struck.clearFire();
                safePush(server, struck, struck.position().subtract(water.position()), 1.0);
            }
        }
    }

    /**
     * Every push of hers along the ground: this way, at so many blocks a tick, less by what the struck one resists. None
     * where the next 3 blocks that way are not open to all of its body, or have no floor less than 4 down.
     */
    public static void safePush(ServerLevel server, LivingEntity struck, Vec3 way, double speed) {
        if (openAhead(server, struck, way)) {
            give(struck, new Vec3(way.x, 0.0, way.z).normalize().scale(speed));
        }
    }

    /** Whether those 3 blocks are open so, and floored: Gonzui draws nobody where they are not. */
    static boolean openAhead(ServerLevel server, LivingEntity struck, Vec3 way) {
        Vec3 line = new Vec3(way.x, 0.0, way.z).normalize();
        for (int step = 1; step <= 6; step++) {
            AABB there = struck.getBoundingBox().move(line.scale(step * 0.5));
            if (!server.noCollision(struck, there) || server.noCollision(struck, there.expandTowards(0.0, -3.99, 0.0))) {
                return false;
            }
        }
        return true;
    }

    /** Gives whom she has struck this push, in blocks a tick, less by what it resists, and tells its own client. */
    private static void give(LivingEntity struck, Vec3 push) {
        struck.push(push.scale(1.0 - struck.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
        struck.hurtMarked = true;
    }
}
