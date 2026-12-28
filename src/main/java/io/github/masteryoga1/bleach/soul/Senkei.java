package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Senkei, the last art of Senbonzakura Kageyoshi: the petals draw together into rows of swords that stand in a ring about
 * the ground he called them on. For ten seconds one flies each second at the creature in the ring that he looks at, from
 * behind it, and who goes out through the rows is cut by three. The release key pressed again gathers them all into the
 * blade in his hand, {@link Wings Shūkei: Hakuteiken}, for one thrust, and there is no ring after it.
 */
final class Senkei implements BankaiArt {
    static final Senkei ART = new Senkei();
    /** Ticks the ring stands, from one sword to the next, and from the key to the thrust. */
    static final int STANDS = 200, EVERY = 20, GATHERS = 15;
    /** How far from its middle the rows stand, how far from it he loses them, and how far the thrust goes, in blocks. */
    static final double RADIUS = 12.0, LOST = 24.0, THRUST = 16.0;
    /** How many swords meet who goes out. */
    private static final double LEAVING = 3.0;
    private static final int SWORDS = 24, DRAWN_EVERY = 20, PINK = 0xFFC4DC, WHITE = 0xFFFFFF;
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(Petals.DAMAGE, true, Integer.MAX_VALUE);

    private Senkei() {
    }

    @Override
    public String id() {
        return "senkei";
    }

    @Override
    public double cost() {
        return 0.4;
    }

    @Override
    public int waitSeconds() {
        return 120;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        Rows rows = new Rows(wielder.position(), new HashSet<>(), now);
        rows.draw(level);
        data.cast = rows;
        SpiritSenses.play(wielder, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 2.0F, 0.5F, false);
        wielder.displayClientMessage(Component.translatable("message.bleach.senkei.stands",
                Component.keybind("key.bleach.zanpakuto_release")), true);
    }

    /** Some swords' cut on one body, from here, which is what a shield is asked. */
    private static void cut(ServerLevel level, Player wielder, SoulData data, LivingEntity on, Vec3 from, double swords) {
        Vec3 to = on.getBoundingBox().getCenter();
        CeroBeam.trace(level, null, new CeroBeam.Shot(from, to, false, false, List.of(), 0), 0.1F, PINK, 10);
        BankaiArts.strike(level, wielder, on, KIND, from, ZanpakutoLogic.artDamage(data,
                swords * BleachConfig.get(BleachConfig.BANKAI_SENKEI_SHARE), true));
        SpiritSenses.play(level, to.x, to.y, to.z, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 1.5F, false);
    }

    /** The ring about here since this game time, and whom it has in it. */
    record Rows(Vec3 at, Set<LivingEntity> held, long since) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long age = now - since;
            if (age >= STANDS || wielder.position().distanceTo(at) > LOST) {
                Cloud.end(data, now, 0);
                return;
            }
            for (LivingEntity each : List.copyOf(held)) {
                Vec3 middle = each.getBoundingBox().getCenter();
                if (!each.isAlive() || each.level() != level) {
                    held.remove(each);
                } else if (each.getBoundingBox().distanceToSqr(at) > RADIUS * RADIUS) {
                    held.remove(each);
                    if (middle.distanceTo(at) <= LOST) { // Further, and it went by no way that leads through the rows.
                        cut(level, wielder, data, each, middle.add(middle.subtract(at).normalize().scale(3.0)), LEAVING);
                    }
                }
            }
            held.addAll(BankaiArts.within(level, wielder, at, RADIUS));
            if (age > 0 && age % EVERY == 0 && BankaiArts.lookedAt(wielder, LOST) instanceof LivingEntity on && held.contains(on)) {
                Vec3 past = on.position().subtract(wielder.position()).multiply(1.0, 0.0, 1.0).normalize();
                cut(level, wielder, data, on, on.getBoundingBox().getCenter().add(past.scale(4.0)).add(0.0, 2.0, 0.0), 1.0);
            }
            if (age % DRAWN_EVERY == 0) {
                draw(level);
            }
        }

        /** Two rows, one over the other, each sword a slim blade of light, the upper row's between the lower's. */
        private void draw(ServerLevel level) {
            for (int sword = 0; sword < SWORDS; sword++) {
                for (int row = 0; row < 2; row++) {
                    Vec3 on = at.add(Vec3.directionFromRotation(0.0F, (sword + 0.5F * row) * 360.0F / SWORDS).scale(RADIUS))
                            .add(0.0, 0.5 + 3.5 * row, 0.0);
                    CeroBeam.trace(level, null, new CeroBeam.Shot(on, on.add(0.0, 2.4, 0.0), false, false, List.of(), 0),
                            0.1F, row == 0 ? WHITE : PINK, DRAWN_EVERY + 6);
                }
            }
        }

        /** The key again: Hakuteiken, paid for with the ring. */
        @Override
        public boolean again(ServerLevel level, Player wielder, SoulData data, long now) {
            data.cast = new Wings(now + GATHERS);
            Vec3 back = wielder.position().add(0.0, 1.3, 0.0).subtract(wielder.getLookAngle().multiply(0.4, 0.0, 0.4));
            for (int side = -1; side <= 1; side += 2) {
                Vec3 out = Vec3.directionFromRotation(-35.0F, wielder.getYRot() + side * 110.0F).scale(4.0);
                CeroBeam.trace(level, null, new CeroBeam.Shot(back, back.add(out), false, false, List.of(), 0), 0.35F, WHITE,
                        GATHERS + 5);
            }
            ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.bankai_art",
                    Component.translatable("bankai_art.bleach.hakuteiken")));
            SpiritSenses.play(wielder, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 2.0F, 1.2F, false);
            return true;
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    /** Shūkei: Hakuteiken: every petal in one white blade, that thrusts at this game time through all before him. */
    record Wings(long thrustAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now < thrustAt) {
                return;
            }
            Cloud.end(data, now, 0);
            Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F);
            Marker blade = new Marker(EntityType.MARKER, level); // What a shield meets: not a blow of his hand.
            blade.setPos(from);
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_HAKUTEIKEN_SHARE), true);
            CeroBeam.Shot shot = CeroBeam.fire(level, wielder, blade, from, wielder.getLookAngle(),
                    new CeroBeam.Spec(harm, THRUST, 0.75F, 0.0F, 0.0F, 0, 0.0F, WHITE, 1, 0, false), KIND);
            CeroBeam.trace(level, wielder, shot, 0.5F, WHITE, 16);
            wielder.swing(InteractionHand.MAIN_HAND, true);
            SpiritSenses.play(wielder, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.0F, 1.6F, false);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
