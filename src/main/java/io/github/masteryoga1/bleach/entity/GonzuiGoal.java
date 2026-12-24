package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Yammy's Gonzui, sealed and as Ira: one long breath in. For 1.5 seconds light runs to his mouth from all across a cone
 * before him; then for as long it draws each soul in that cone whom his Cero would strike toward him, and takes a little of
 * its strength. It harms nobody. The cone lies the way he faced as it began and follows nobody, so a soul steps out of it; a
 * Dankū keeps it off; and any harm done him ends it ({@link Yammy#hurt}). Public for the tests.
 */
public final class GonzuiGoal extends WindUpGoal {
    /** How near and how far off across the floor a foe is as he begins, how far over or under him; and the cone's angle. */
    public static final double NEAR = 6.0, FAR = 16.0, LEVEL = 3.0;
    public static final float ANGLE = 60.0F;
    /** The ticks it is told, and those it then draws; and from one pull on a soul to the next. */
    private static final int TELL = 30, DRAWS = 30, EVERY = 3;
    /**
     * A pull's pace, in blocks a tick, as in Runuganga's pit; how near him it leaves a soul; and what share of the way there
     * its pace may be, so small that but for lag it carries not even one in the air past that.
     */
    private static final double PACE = 0.3, NEAREST = 4.0, EASE = 0.09;
    /** How high over his feet the cone's point is, about a soul's eyes: as Ira his mouth is far over the head of one near. */
    private static final double HIGH = 1.5;
    private final Yammy yammy;

    GonzuiGoal(Yammy yammy) {
        super(yammy, BleachConfig.YAMMY_GONZUI_SECONDS, () -> TELL);
        this.yammy = yammy;
    }

    /** Wherever he faces: he turns to his foe as he begins, as for each of his arts. */
    @Override
    protected boolean mayBegin(LivingEntity target) {
        Vec3 off = target.position().subtract(yammy.position());
        double across = off.horizontalDistance();
        return BleachConfig.get(BleachConfig.YAMMY_GONZUI_SECONDS) > 0 && !yammy.raging() && across >= NEAR && across <= FAR
                && Math.abs(off.y) <= LEVEL;
    }

    @Override
    protected void begins() {
        yammy.setAct(Yammy.BREATH, null);
        SpiritSenses.play(yammy, ModSounds.YAMMY_GONZUI.get(), yammy.getSoundSource(), 2.0F, 1.0F, false);
    }

    /** The breath is heard again, deeper, as it begins to draw. */
    @Override
    protected void loose(Vec3 way) {
        yammy.setAct(Yammy.BREATH, null);
        SpiritSenses.play(yammy, ModSounds.YAMMY_GONZUI.get(), yammy.getSoundSource(), 2.0F, 0.7F, false);
    }

    /** His foe dead, gone or let go ends it, as his stamp; one that has only run does not. */
    @Override
    public boolean canContinueToUse() {
        LivingEntity foe = yammy.getTarget();
        return super.canContinueToUse() && foe != null && foe.isAlive();
    }

    @Override
    protected boolean goesOn(int ticks) {
        return ticks < DRAWS;
    }

    /** Six motes a tick: two in along each edge of the cone, so that a soul inside sees where it ends, and two between. */
    @Override
    protected void winds(int ticks) {
        Vec3 mouth = yammy.ceroMuzzle(1.0F);
        for (int i = 0; i < 6; i++) {
            float aside = ANGLE * (i < 4 ? i % 2 - 0.5F : yammy.getRandom().nextFloat() - 0.5F);
            Vec3 from = yammy.position().add(0.0, 1.0, 0.0).add(Vec3.directionFromRotation(0.0F, yammy.getYRot() + aside)
                    .scale(Mth.lerp(yammy.getRandom().nextFloat(), 3.0, FAR)));
            Vec3 gap = mouth.subtract(from);
            // A count of 0 sends one mote this way: at such a share of the gap it comes to rest at his mouth.
            SpiritSenses.particles((ServerLevel) yammy.level(), ParticleTypes.END_ROD, from.x, from.y, from.z, 0,
                    gap.x, gap.y, gap.z, 0.09);
        }
    }

    /** Nothing solid and no Dankū may lie between, and one in a Bakudō or a Negación is left alone. */
    @Override
    protected void follows(int ticks, Vec3 way) {
        ServerLevel server = (ServerLevel) yammy.level();
        for (LivingEntity soul : CeroBeam.inCone(server, yammy, yammy.position().add(0.0, HIGH, 0.0), way, FAR, ANGLE)) {
            if (BakudoEffect.held(soul) || BakudoEffect.bound(soul) || Negacion.held(soul)) {
                continue;
            }
            Vec3 in = yammy.position().subtract(soul.position()).multiply(1.0, 0.0, 1.0);
            double pace = Math.min(PACE, EASE * (in.length() - NEAREST));
            if (ticks % EVERY == 1 && pace > 0.0 && HarribelArts.openAhead(server, soul, in)) {
                // A fall is kept, a rise is not. A player's own client moves it, and is sent this at once, as a blow's push
                // is: in the next tick's round the ground would have had near half of it.
                in = in.normalize().scale(pace);
                soul.setDeltaMovement(in.x, Math.min(soul.getDeltaMovement().y, 0.0), in.z);
                soul.hurtMarked = !(soul instanceof ServerPlayer);
                if (soul instanceof ServerPlayer player) {
                    player.connection.send(new ClientboundSetEntityMotionPacket(player));
                }
            }
            if (SoulLogic.hasSoul(soul)) {
                SoulLogic.drawOff(SoulLogic.get(soul), BleachConfig.get(BleachConfig.YAMMY_GONZUI_SHARE) / DRAWS,
                        server.getGameTime());
            }
        }
    }
}
