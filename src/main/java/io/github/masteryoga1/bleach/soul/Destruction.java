package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.List;

/**
 * Destruction, Grimmjow's: ten claws of light rake what is before their bearer, as his Desgarrón does. In the second release
 * they fly far.
 */
final class Destruction implements AspectArt {
    static final AspectArt ART = new Destruction();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(Grimmjow.DESGARRON_DAMAGE, true, 1);
    private static final int CLAWS = 10, SEEN = 10;
    private static final double REACH = 6.5, FULL_REACH = 22.0, THROWS = 0.5;
    /** How far to the side and before him his hands are, and how far one claw flies over the next. */
    private static final double HAND = 0.5, SPLAY = 0.07;
    /** Their arc in degrees, and how thick each is seen. */
    private static final float ARC = 150.0F, FULL_ARC = 60.0F, THICK = 0.08F, FULL_THICK = 0.2F;

    private Destruction() {
    }

    @Override
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        Vec3 from = bearer.getEyePosition().add(0.0, -0.4 * bearer.getScale(), 0.0), way = bearer.getLookAngle();
        double reach = full ? FULL_REACH : REACH * bearer.getScale();
        float arc = full ? FULL_ARC : ARC, harm = AspectLogic.harm(data, DeathAspect.DESTRUCTION, full);
        for (LivingEntity each : CeroBeam.inCone(level, bearer, from, way, reach, arc)) {
            if (BankaiArts.strikeBeside(level, bearer, each, KIND, from, harm)) {
                each.knockback(THROWS, bearer.getX() - each.getX(), bearer.getZ() - each.getZ());
                each.hurtMarked = true;
            }
        }
        // Five from each hand, one over the other, crossing before him whichever way he looks.
        Vec3 side = Vec3.directionFromRotation(0.0F, bearer.getYRot() + 90.0F), up = side.cross(way);
        for (int i = 0; i < CLAWS; i++) {
            int hand = i < CLAWS / 2 ? -1 : 1, finger = i % (CLAWS / 2) - CLAWS / 4;
            Vec3 start = from.add(side.scale(HAND * hand * bearer.getScale())).add(way.scale(HAND)).add(up.scale(0.15 * finger));
            float turned = ((i + 0.5F) / CLAWS - 0.5F) * arc * Mth.DEG_TO_RAD;
            Vec3 line = way.scale(Mth.cos(turned)).add(side.scale(Mth.sin(turned))).add(up.scale(SPLAY * finger * hand)).scale(reach);
            Vec3 end = SpiritClip.clip(level, new ClipContext(from, from.add(line), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, CollisionContext.empty())).block().getLocation();
            CeroBeam.trace(level, null, new CeroBeam.Shot(start, end, false, false, List.of(), 0),
                    full ? FULL_THICK : THICK, DeathAspect.DESTRUCTION.colour(), SEEN);
        }
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, ModSounds.GRIMMJOW_DESGARRON.get(), SoundSource.PLAYERS, full ? 2.0F : 1.0F, full ? 0.8F : 1.0F,
                false);
        return null;
    }
}
