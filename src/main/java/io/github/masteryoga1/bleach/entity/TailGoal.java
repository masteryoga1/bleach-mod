package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Ulquiorra's tail, in his Segunda Etapa alone: drawn back low behind his left side, then once round him, a quarter on each
 * tick: his left, before him, his right and behind him. A common jump keeps a soul half a block up for 8 ticks, from its
 * second on, so one begun in any of the 5 ticks before the tail comes clears all 4 of its round. He stands rooted, and only
 * a client turns him with it ({@link Ulquiorra#tick}); a blow may shove him, and the round goes with him. Nothing but what
 * ends every wind-up ends it, so with his foe gone it goes its round. Public for the tests.
 */
public final class TailGoal extends WindUpGoal {
    /** Tagged for no knockback of vanilla's: it throws nobody, over a rail or anywhere. */
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("latigo"));
    private static final CeroBeam.Kind BLOW = new CeroBeam.Kind(DAMAGE, true, Integer.MAX_VALUE);
    /**
     * How near a foe must be, across the ground from his middle to its own, as every nearness of his is; and how far the tail
     * reaches, to the side of a body, where it is drawn to: so some 4.8 to a man's middle.
     */
    public static final double NEAR = 5.0, REACH = 4.5;
    /** Whose feet are this far over his it passes under; and how far over or under his a foe's may be as he begins. */
    public static final double LEAP = 0.5, LEVEL = 1.3;
    /** The ticks it is drawn back, a jump's time for a soul 150 ms away to see it and be up, and those it goes round in. */
    public static final int BACK_TICKS = 14, ROUND_TICKS = 4;
    /** How far to the left of where he faces its round begins, in degrees. */
    private static final float BEHIND = 135.0F;

    private final Ulquiorra his;
    private final Set<LivingEntity> met = new HashSet<>();

    TailGoal(Ulquiorra his) {
        super(his, BleachConfig.ULQUIORRA_TAIL_SECONDS, () -> BACK_TICKS);
        this.his = his;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        Vec3 off = target.position().subtract(his.position());
        return BleachConfig.get(BleachConfig.ULQUIORRA_TAIL_SECONDS) > 0 && his.form() == NamedEspada.SECOND
                && his.onGround() && off.horizontalDistance() <= NEAR && Math.abs(off.y) <= LEVEL;
    }

    @Override
    protected void begins() {
        met.clear();
        his.setWinds(Ulquiorra.TAIL);
        SpiritSenses.play(his, ModSounds.ULQUIORRA_TAIL.get(), his.getSoundSource(), 1.5F, 1.0F, false);
    }

    /** A ring as his dive's, about him and as far out as the tail goes, while it is drawn back. */
    @Override
    protected void winds(int ticks) {
        if (ticks < BACK_TICKS) {
            DiveGoal.ring((ServerLevel) his.level(), his.position(), REACH, ticks);
        }
    }

    @Override
    protected void loose(Vec3 way) {
        his.setWinds(Ulquiorra.TAIL);
        SpiritSenses.play(his, SoundEvents.PLAYER_ATTACK_SWEEP, his.getSoundSource(), 1.5F, 0.6F, false);
        passes(0);
    }

    /** One tick past its round, so that a client, told a little late, draws the whole of it. */
    @Override
    protected boolean goesOn(int ticks) {
        return ticks < ROUND_TICKS;
    }

    @Override
    protected void follows(int ticks, Vec3 way) {
        if (ticks < ROUND_TICKS) {
            passes(ticks);
        }
    }

    /**
     * Weighs, once each and only as it comes to them, those whom his Cero would strike, in the open from him, in this quarter
     * of its round or in the last, which one who runs against it may just have come into: how high they stand now, on a slab,
     * a stair or the rail too. Where they were as it was drawn back is not asked.
     */
    private void passes(int quarter) {
        ServerLevel server = (ServerLevel) his.level();
        // From the height that clears it: so a whole block between them shelters.
        Vec3 low = his.position().add(0.0, LEAP, 0.0);
        DamageSource source = CeroBeam.sourceOf(server, his, AaronieroArts.standIn(server, low), BLOW);
        for (LivingEntity each : CeroBeam.inCone(server, his, low, new Vec3(0, 1, 0), REACH, 360.0F)) {
            Vec3 off = each.position().subtract(his.position());
            double round = Mth.atan2(off.z, off.x) * Mth.RAD_TO_DEG - 90.0 - his.getYRot() + BEHIND;
            int its = (int) (Mth.positiveModulo(round, 360.0) * ROUND_TICKS / 360.0);
            if ((its == quarter || its == quarter - 1) && met.add(each) && off.y < LEAP && off.y + each.getBbHeight() > 0.0) {
                each.hurt(source, (float) BleachConfig.get(BleachConfig.ULQUIORRA_TAIL_DAMAGE));
            }
        }
    }
}
