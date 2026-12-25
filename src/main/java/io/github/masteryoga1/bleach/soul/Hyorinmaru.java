package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.IceDragon;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Hyōrinmaru's cold: the blows of his released blade lay {@link RimeEffect coats of rime}, and what the Technique key gathers
 * goes out as his {@link IceDragon dragon}, or, from a wielder who sneaked as it went down, his {@link Chain} is thrown. The
 * dragon has a wait of its own, as it is by a Getsuga Tenshō's that a masked soul's Hollow reckons
 * ({@link VisoredLogic#takeoverChance}): a mask makes the dragon stronger, and the Hollow is not called.
 */
public final class Hyorinmaru implements SpiritArt {
    static final SpiritArt ART = new Hyorinmaru();
    /** The share of a swing past which vanilla has it sweep: hurried blows, which land more often, lay nothing. */
    private static final float FULL_SWING = 0.9F;
    /** What a tap costs, of maximum reiryoku, and does, of a Getsuga Tenshō's base; and the charge that lays two coats. */
    private static final float LEAST_COST = 0.08F, LEAST_SHARE = 0.6F, COLDEST = 0.9F;
    /** Ticks his chain is whirled before it flies, and is seen after; and its reach, in blocks. */
    private static final int WHIRL = 8, CHAIN_REACH = 12;
    /** Its harm, of a Getsuga Tenshō's base; how far to its side it strikes, and is drawn; and its colour. */
    private static final float CHAIN_SHARE = 0.25F, CHAIN_RADIUS = 0.25F, CHAIN_DRAWN = 0.07F;
    private static final int CHAIN_COLOUR = 0xC4DCE8;
    private static final DustParticleOptions LINK = new DustParticleOptions(Vec3.fromRGB24(CHAIN_COLOUR).toVector3f(), 0.7F);

    private Hyorinmaru() {
    }

    /** A blow of his that did harm lays a coat, if swung in full, and so on each body that its sweep takes along. */
    static void struck(Player wielder, LivingEntity target) {
        if (target.isAlive() && wielder.getAttackStrengthScale(0.5F) > FULL_SWING) {
            RimeEffect.lay(target, 1, wielder);
        }
    }

    /** What a dragon of this charge costs: as a Getsuga Tenshō of it, but never less than its own least. */
    private static float cost(SoulData data, float charge) {
        return Math.max(LEAST_COST * data.maxReiryoku(), ZanpakutoLogic.getsugaCost(data, charge));
    }

    private static void pay(SoulData data, float charge) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(data, charge)));
    }

    /** Whether it can pay for a tap's dragon, or for the chain, which costs as much. */
    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - cost(data, 0.0F) >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? data.chainReadyAt : data.artReadyAt;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        if (wielder.isShiftKeyDown()) {
            pay(data, 0.0F);
            data.chainReadyAt = now + 20L * BleachConfig.get(BleachConfig.HYORINMARU_CHAIN_WAIT_SECONDS);
            data.cast = new Chain(now + WHIRL);
        }
    }

    @Override
    public void loose(Player wielder, SoulData data, float charge, long now) {
        pay(data, charge);
        data.artReadyAt = now + BleachConfig.get(BleachConfig.HYORINMARU_DRAGON_WAIT_TICKS);
        wielder.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(wielder, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.6F, 1.7F, false);
        IceDragon.loose((ServerLevel) wielder.level(), wielder, wielder.getEyePosition().subtract(0.0, 0.4, 0.0),
                wielder.getLookAngle(), harm(wielder, data, charge), charge >= COLDEST ? 2 : 1);
    }

    /** What a dragon loosed by this soul here at this charge does to whom it meets: less in the heat of the Nether. */
    public static float harm(Player wielder, SoulData data, float charge) {
        return harmOf(wielder, data, Mth.lerp(charge, LEAST_SHARE, BleachConfig.get(BleachConfig.HYORINMARU_DRAGON_SHARE)));
    }

    /** What an ice of this share does, his or Sode no Shirayuki's, and Nejibana's water. */
    static float harmOf(Player wielder, SoulData data, double share) {
        double heat = RimeEffect.inTheHeat(wielder) ? BleachConfig.get(BleachConfig.HYORINMARU_HEAT_SHARE) : 1.0;
        return ZanpakutoLogic.artDamage(data, share * heat, BankaiForms.inBankai(wielder, data));
    }

    /**
     * The chain from the blade's grip, its crescent whirled over him until this game time and then thrown where he looks,
     * whether the key is still down or not: at the first creature, for little harm, but for two coats if it did any. What
     * takes the blade or its hand from him stops it, and a blast through him, its cost and its wait spent.
     */
    record Chain(long thrownAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now < thrownAt) {
                for (int link = 1; link <= 4; link++) {
                    Vec3 at = new Vec3(0.35 * link, 0.0, 0.0).yRot((thrownAt - now) * 1.1F).add(wielder.position());
                    SpiritSenses.particles(level, link == 4 ? ParticleTypes.SNOWFLAKE : LINK, at.x,
                            at.y + wielder.getBbHeight() + 0.3, at.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                if (now % 2 == 0) {
                    SpiritSenses.play(wielder, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.7F, 1.4F, false);
                }
                return;
            }
            Cloud.end(data, now, 0);
            Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F);
            Marker crescent = new Marker(EntityType.MARKER, level); // What a shield meets: not a blow of his hand.
            crescent.setPos(from);
            CeroBeam.Shot shot = CeroBeam.fire(level, wielder, crescent, from, wielder.getLookAngle(),
                    new CeroBeam.Spec(harmOf(wielder, data, CHAIN_SHARE), CHAIN_REACH, CHAIN_RADIUS, 0.0F, 0.0F, 0, 0.0F,
                            CHAIN_COLOUR, 1, 0, false), IceDragon.KIND);
            CeroBeam.trace(level, wielder, shot, CHAIN_DRAWN, CHAIN_COLOUR, WHIRL);
            wielder.swing(InteractionHand.MAIN_HAND, true);
            SpiritSenses.play(wielder, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0F, 1.3F, false);
            shot.struck().stream().filter(LivingEntity::isAlive).forEach(each -> RimeEffect.lay(each, 2, wielder));
        }

        /** His own body, as with the petals' wall. */
        @Override
        public AABB box(Player wielder) {
            return wielder.getBoundingBox();
        }

        @Override
        public String scattered() {
            return "message.bleach.art.chain_stopped";
        }

        /** So that the dragon can be gathered as soon as it could have been. */
        @Override
        public boolean rests() {
            return false;
        }
    }
}
