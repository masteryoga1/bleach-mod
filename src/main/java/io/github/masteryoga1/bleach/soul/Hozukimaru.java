package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.SplitStaff;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Hōzukimaru, a spear that comes apart. At a word on the Technique key it splits into three staves on two chains, and is
 * swung once to one side; for as long as the key is held, once to the other, and at last all round, which throws them back.
 * The end stave comes round whatever they hold up before them, so no shield keeps it off. Sneaking, he takes the salve out
 * of the end of the hilt and stops his own wounds with it, if they leave him the time. In Bankai the bare key swings the
 * great axe instead ({@link Ryumon}).
 */
public final class Hozukimaru implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("hozukimaru"));
    static final SpiritArt ART = new Hozukimaru();
    static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final float COST = 0.07F;
    /** How far the staves reach at their longest, from his middle. */
    static final double LONG = 5.0;
    /** The blows of one splitting, the ticks each swing is on its way, and how far to either side of his look the first two go. */
    private static final int BLOWS = 3, SWING = 11;
    private static final float WIDE = 100.0F;
    /** How hard the last one throws a body back. */
    private static final double THROWS = 0.9;
    /** Ticks it takes to put the salve on. */
    static final int SALVES = 30;

    private Hozukimaru() {
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() || data.reiryoku() - COST * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? data.sneakArtReadyAt : data.artReadyAt;
    }

    @Override
    @Nullable
    public ShikaiEvents.GatherResult waits(Player wielder, SoulData data, long now) {
        ShikaiEvents.GatherResult wait = SpiritArt.super.waits(wielder, data, now);
        return wait == null && wielder.isShiftKeyDown() && wielder.getHealth() >= wielder.getMaxHealth()
                ? ShikaiEvents.GatherResult.UNHURT : wait;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        if (wielder.isShiftKeyDown()) {
            data.gatherStartedAt = SoulData.NEVER; // It is put on, not held.
            data.cast = new Salve(now);
            SpiritSenses.play(wielder, SoundEvents.HONEYCOMB_WAX_ON, SoundSource.PLAYERS, 1.0F, 0.8F, false);
            return;
        }
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - COST * data.maxReiryoku()));
        if (BankaiForms.crested(wielder, data)) {
            data.cast = new Ryumon.Whirl(now);
            Ryumon.Whirl.swings(wielder);
            return;
        }
        data.cast = new Split(now);
        Split.swings(wielder);
        ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.hozukimaru.split"));
    }

    /** Whether these are the staves the soul has out: any others fall back together. */
    public static boolean holds(Player wielder, SplitStaff staff) {
        return SoulLogic.get(wielder).cast instanceof Split split && split.staff == staff;
    }

    static Vec3 hand(Player wielder) {
        return wielder.getEyePosition().subtract(0.0, 0.5, 0.0);
    }

    /** The spear in three, from the word until its blows are done or the key is let go. */
    private static final class Split implements SpiritArt.Cast {
        private final long from;
        @Nullable
        private SplitStaff staff;

        private Split(long from) {
            this.from = from;
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            int gone = (int) (now - from), blow = gone / SWING, into = gone % SWING;
            if (staff == null) {
                staff = SplitStaff.out(level, wielder, end(wielder, 0, 0));
            }
            if (staff.isRemoved() || staff.level() != level || blow >= BLOWS || into == 0 && blow > 0 && !data.isGathering()) {
                Cloud.end(data, now, BleachConfig.get(BleachConfig.HOZUKIMARU_WAIT_TICKS));
                SpiritSenses.play(wielder, SoundEvents.BAMBOO_WOOD_PLACE, SoundSource.PLAYERS, 1.0F, 1.3F, false);
                return;
            }
            staff.setPos(end(wielder, blow, into));
            if (into == 0 && blow > 0) {
                swings(wielder);
            } else if (into == SWING / 2) {
                lands(level, wielder, data, blow == BLOWS - 1);
            }
        }

        /** He swings: the first time as the key goes down, before any tick of this. */
        private static void swings(Player wielder) {
            wielder.swing(InteractionHand.MAIN_HAND, true);
            SpiritSenses.play(wielder, SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 1.2F, 0.9F, false);
        }

        /** Where the spearhead is so many ticks into this blow: across before him and back, and then once round him. */
        private static Vec3 end(Player wielder, int blow, int into) {
            float share = into / (SWING - 1.0F);
            float turn = switch (blow) {
                case 0 -> Mth.lerp(share, WIDE, -WIDE);
                case 1 -> Mth.lerp(share, -WIDE, WIDE);
                default -> WIDE - 360.0F * share;
            };
            return hand(wielder).add(Vec3.directionFromRotation(0.0F, wielder.getYRot() + turn).scale(LONG));
        }

        /** One blow, on everybody before him, or, as the last, all round him. */
        private static void lands(ServerLevel level, Player wielder, SoulData data, boolean last) {
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(last ? BleachConfig.HOZUKIMARU_LAST_SHARE
                    : BleachConfig.HOZUKIMARU_SPLIT_SHARE), false);
            Vec3 ahead = Vec3.directionFromRotation(0.0F, wielder.getYRot());
            for (LivingEntity each : BankaiArts.within(level, wielder, hand(wielder), LONG)) {
                Vec3 to = each.position().subtract(wielder.position()).multiply(1.0, 0.0, 1.0);
                if ((last || to.length() < 1.0 || to.normalize().dot(ahead) >= Mth.cos(WIDE * Mth.DEG_TO_RAD))
                        && BankaiArts.strike(level, wielder, each, KIND, behind(each), harm)) {
                    SpiritSenses.particles(level, ParticleTypes.CRIT, each.getX(), each.getY(0.6), each.getZ(), 8, 0.3, 0.3,
                            0.3, 0.2);
                    if (last) {
                        each.knockback(THROWS, -to.x, -to.z);
                    }
                }
            }
            SpiritSenses.play(wielder, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, last ? 0.7F : 1.1F, false);
        }
    }

    /** At a body's back, which is where the end stave comes to it from, and so past what it holds before it. */
    private static Vec3 behind(LivingEntity body) {
        return body.getEyePosition().subtract(Vec3.directionFromRotation(0.0F, body.getYHeadRot()));
    }

    /** The salve being put on: it is on once he has been left alone so long, and spilt by whatever hurts him before that. */
    private record Salve(long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            boolean spilt = data.lastHurtAt > from;
            if (spilt || now - from >= SALVES) {
                Cloud.end(data, now, 0);
                data.sneakArtReadyAt = now + BleachConfig.get(BleachConfig.HOZUKIMARU_SALVE_WAIT_SECONDS) * (spilt ? 5L : 20L);
                if (spilt) {
                    ShikaiEvents.tell(wielder, "message.bleach.hozukimaru.spilt");
                    return;
                }
                wielder.heal(wielder.getMaxHealth() * (float) BleachConfig.get(BleachConfig.HOZUKIMARU_SALVE_SHARE));
                SpiritSenses.play(wielder, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.PLAYERS, 1.0F, 1.2F, false);
            }
            if (now % 3L == 0L) {
                SpiritSenses.particles(level, ParticleTypes.WAX_ON, wielder.getX(), wielder.getY(0.6), wielder.getZ(), 3, 0.3,
                        0.4, 0.3, 0.0);
            }
        }

        /** Its wait is its own. */
        @Override
        public boolean rests() {
            return false;
        }
    }
}
