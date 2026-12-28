package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.Konjiki;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.function.Predicate;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Ashisogi Jizō's bent trident, with a baby's face at its root. A full swing of it takes the use of the limbs it lands on
 * ({@link NumbEffect}): the arms if he looks at the upper half of a body, the legs if at the lower, and once all four are
 * numb the next holds the body fast. The Technique key has the face breathe out a poison, which drifts from it, spreads and
 * hangs in the air, and in which whatever is numb stays numb. Sneaking, he runs it into himself instead, and is liquid for a
 * moment ({@link LiquidEffect}). In Bankai {@link Konjiki} is out beside him, and breathes for him, twice as far and as wide.
 */
public final class Ashisogi implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("ashisogi_jizo"));
    static final SpiritArt ART = new Ashisogi();
    /** The key a body is wary of the hold by, whoever cut it. */
    public static final String HOLD = "numb";
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final int GOLD = 0xE8C24A;
    private static final DustParticleOptions PURPLE = new DustParticleOptions(Vec3.fromRGB24(0x8E4BB0).toVector3f(), 2.0F);
    /** What a breath costs, and turning to liquid, of maximum reiryoku. */
    private static final float COST = 0.08F, MELT_COST = 0.15F;
    /** How wide it leaves the mouth, spreads in a tick, and comes to be, in blocks from its middle. */
    private static final double BEGINS = 1.0, SPREADS = 0.1, WIDEST = 3.0;
    /** How far it drifts in a tick, for how many, and the ticks from one choking to the next. */
    private static final double DRIFTS = 0.2;
    private static final int DRIFTING = 25, CHOKES = 10;
    /** How near his eyes it is not drawn, or he would see nothing else as it leaves the blade. */
    private static final double UNDRAWN = 2.5;
    /** How far off what he looks at may be for Konjiki to breathe at it. */
    private static final double LOOKS = 32.0;

    private Ashisogi() {
    }

    // ---- The cut ----

    /** A full blow of his that did harm: the third on limbs that all are numb holds them, if a Bakudō of his could. */
    static void cut(Player wielder, LivingEntity on) {
        if (NumbEffect.all(on) && SpiritArts.hold(wielder, on, HOLD,
                BleachConfig.get(BleachConfig.ASHISOGI_JIZO_HOLD_SECONDS), GOLD)) {
            NumbEffect.until(on, on.getEffect(ModEffects.BAKUDO_HELD).getDuration());
            SpiritSenses.play(on, SoundEvents.GHAST_AMBIENT, on.getSoundSource(), 0.8F, 1.9F, false);
            if (on instanceof Player held) {
                held.displayClientMessage(Component.translatable("message.bleach.numb.held").withStyle(ChatFormatting.GRAY), true);
            }
            return;
        }
        NumbEffect.lay(on, high(wielder.getEyePosition(), wielder.getLookAngle(), on.getBoundingBox()), wielder);
    }

    /** Whether one who looks this way from here looks at the upper half of a body, or over it, as far off as its middle is. */
    public static boolean high(Vec3 eyes, Vec3 look, AABB body) {
        Vec3 middle = body.getCenter();
        double far = middle.subtract(eyes).horizontalDistance(), level = look.horizontalDistance();
        return level < 1.0E-4 ? look.y > 0.0 : eyes.y + look.y / level * far >= middle.y;
    }

    // ---- Konjiki ----

    /** Has it out beside him while he holds his Bankai; it goes by itself once he does not. */
    static void mind(ServerLevel level, Player wielder, SoulData data) {
        Konjiki old = data.konjiki;
        if (by(wielder, data) || !BankaiForms.caterpillar(wielder, data)) {
            return;
        }
        Konjiki next = Konjiki.out(level, wielder);
        if (old != null && (next != null || old.level() != level)) {
            old.discard();
        }
        data.konjiki = next == null && old != null && !old.isRemoved() ? old : next;
    }

    /** Whether he has it out, and not left behind. */
    static boolean by(Player wielder, SoulData data) {
        return data.konjiki != null && !data.konjiki.isRemoved() && !data.konjiki.lost(wielder);
    }

    /** Whether this one is his, and he holds his Bankai. */
    public static boolean has(Player wielder, Konjiki konjiki) {
        SoulData data = SoulLogic.get(wielder);
        return data.konjiki == konjiki && BankaiForms.caterpillar(wielder, data);
    }

    /** Its blades run into this body from here, for this share of a Getsuga Tenshō, and take the use of its legs. */
    public static void stab(ServerLevel level, Player wielder, LivingEntity body, Vec3 from, double share) {
        if (BankaiArts.strike(level, wielder, body, KIND, from, ZanpakutoLogic.artDamage(SoulLogic.get(wielder), share, true))
                && body.isAlive()) {
            NumbEffect.lay(body, false, wielder);
        }
        SpiritSenses.play(body, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 0.8F, false);
    }

    /** Its blades run, for this share, into all this near to here whom he may strike, but these, whom they have met by now. */
    public static List<LivingEntity> gore(ServerLevel level, Player wielder, Vec3 from, double near, double share,
                                          Set<LivingEntity> met) {
        List<LivingEntity> gored = BankaiArts.within(level, wielder, from, near).stream().filter(met::add).toList();
        gored.forEach(each -> stab(level, wielder, each, from, share));
        return gored;
    }

    /** The poison that wells from it while it is great, about here, on all this near. */
    public static void well(ServerLevel level, Player wielder, Vec3 at, double near) {
        new Breath(at, Vec3.ZERO, near, 1, 0L).choke(level, wielder, SoulLogic.get(wielder));
        SpiritSenses.particles(level, PURPLE, at.x, at.y, at.z, 60, near * 0.4, near * 0.25, near * 0.4, 0.0);
    }

    /** Where what he looks at is, which it breathes at and charges. */
    static Vec3 seen(Player wielder) {
        return GintoSpells.look(wielder, LOOKS).getLocation();
    }

    // ---- The breath ----

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - cost(wielder) * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    private static float cost(Player wielder) {
        return wielder.isShiftKeyDown() ? MELT_COST : COST;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? data.sneakArtReadyAt : data.artReadyAt;
    }

    /** He may turn to liquid with his poison about. */
    @Override
    @Nullable
    public ShikaiEvents.GatherResult waits(Player wielder, SoulData data, long now) {
        return data.cast != null && !wielder.isShiftKeyDown() || now < readyAt(wielder, data)
                ? ShikaiEvents.GatherResult.COOLDOWN : null;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(wielder) * data.maxReiryoku()));
        data.gatherStartedAt = SoulData.NEVER; // Neither is gathered for, however long the key is down.
        if (wielder.isShiftKeyDown()) {
            data.sneakArtReadyAt = now + 20L * BleachConfig.get(BleachConfig.ASHISOGI_JIZO_LIQUID_WAIT_SECONDS);
            LiquidEffect.melt(wielder, BleachConfig.get(BleachConfig.ASHISOGI_JIZO_LIQUID_TICKS));
            return;
        }
        data.artReadyAt = now + BleachConfig.get(BleachConfig.ASHISOGI_JIZO_WAIT_TICKS);
        if (BankaiForms.caterpillar(wielder, data)) {
            // From his own blade where Konjiki is not by, or has its head in the stone of a low roof.
            Vec3 mouth = by(wielder, data) && data.konjiki.breathesFor(wielder) ? data.konjiki.mouth()
                    : CeroBeam.muzzleOf(wielder, 1.0F);
            data.cast = new Breath(mouth, seen(wielder).subtract(mouth).normalize(), BEGINS, 2, now);
        } else {
            data.cast = new Breath(CeroBeam.muzzleOf(wielder, 1.0F), wielder.getLookAngle(), BEGINS, 1, now);
        }
        SpiritSenses.play(wielder, SoundEvents.GHAST_AMBIENT, SoundSource.PLAYERS, 0.8F, 1.6F, false);
    }

    /** The poison about this middle, so far to each side, breathed out this way, by so great a mouth, at this game time. */
    record Breath(Vec3 at, Vec3 way, double wide, int great, long since) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long age = now - since;
            Vec3 to = age > DRIFTING ? at : at.add(way.scale(DRIFTS * great));
            SpiritClip.Hit hit = SpiritClip.clip(level, new ClipContext(at, to, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, wielder));
            if (hit.negated()) {
                SpiritClip.fizzle(level, hit.block().getLocation(), SoundSource.PLAYERS);
            }
            if (hit.negated() || age > BleachConfig.get(BleachConfig.ASHISOGI_JIZO_BREATH_TICKS)
                    || !level.isLoaded(BlockPos.containing(to))) {
                Cloud.end(data, now, 0);
                return;
            }
            boolean stopped = hit.block().getType() != HitResult.Type.MISS
                    || DankuWall.shelters(level, at, to, wielder, DankuWall.Art.GETSUGA);
            Breath next = new Breath(stopped ? at : to, way, Math.min(WIDEST * great, wide + SPREADS * great), great, since);
            data.cast = next;
            if (age % CHOKES == 0) {
                next.choke(level, wielder, data);
            }
            if (age % 2 == 0 && next.at.distanceTo(wielder.getEyePosition()) >= UNDRAWN) {
                double spread = next.wide * 0.45;
                SpiritSenses.particles(level, PURPLE, next.at.x, next.at.y, next.at.z, 6 + (int) (6 * next.wide * great), spread, spread,
                        spread, 0.0);
                SpiritSenses.particles(level, ParticleTypes.WITCH, next.at.x, next.at.y, next.at.z, 2, spread, spread, spread, 0.0);
            }
        }

        /** All in it that his Cero could strike breathe it, whatever they hold before them. */
        private void choke(ServerLevel level, Player wielder, SoulData data) {
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.ASHISOGI_JIZO_BREATH_SHARE),
                    BankaiForms.inBankai(wielder, data));
            for (LivingEntity each : BankaiArts.within(level, wielder, at, wide)) {
                BankaiArts.strike(level, wielder, each, KIND, each.position(), harm);
                NumbEffect.renew(each, wielder);
            }
        }

        @Override
        @Nullable
        public SpiritArt.Cast blown(Player wielder, Predicate<AABB> met) {
            return met.test(new AABB(at, at).inflate(wide)) ? null : this;
        }

        @Override
        public String scattered() {
            return "message.bleach.numb.scattered";
        }

        /** The wait runs from the press. */
        @Override
        public boolean rests() {
            return false;
        }
    }
}
