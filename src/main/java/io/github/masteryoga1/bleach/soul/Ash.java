package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Haineko's blade in Shikai: ash, a {@link Cloud} that harms nobody where it drifts but settles on all who stand in it. The
 * key let go is a flick of the hilt, and a moment later what lies on each of them cuts, wherever they have got to.
 */
public final class Ash implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("haineko"));
    static final SpiritArt ART = new Ash();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final DustParticleOptions GREY = new DustParticleOptions(Vec3.fromRGB24(0xA9A6A1).toVector3f(), 1.0F);
    /** How far the ash goes, how near the middle of its wielder's body it lets be, and how far from his eyes a flick cuts. */
    private static final double REACH = 16.0, RING = 2.0, CUT_REACH = 24.0;
    /** What a flick costs, of maximum reiryoku. */
    private static final float COST = 0.06F;
    /** Ticks from the flick, which hisses, to its cut; and those in which water or rain washes a body clean. */
    private static final int FLICK = 8, WASHED = 20;

    private Ash() {
    }

    /** Asked for the flick, which is what the ash goes out for. What holding it costs is the cloud's to ask. */
    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - COST * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        new Cloud(REACH, BleachConfig.HAINEKO_SPEED, null, BleachConfig.HAINEKO_COST_PER_SECOND, RING, Cloud.HALF, 0.0,
                Ash::draw, new Dust()).begin(wielder, data, now);
    }

    /** What lies on one body: how many dustings, and the ticks until they fall off it, all at once. */
    private record Lying(int count, int left) {
    }

    /**
     * What one cloud of it has left on bodies. It is kept by the cloud, and then by its flick, and nowhere else: whatever
     * ends them, be it a seal, a death, a blast, another world or the way home, it falls and cuts nobody.
     */
    private static final class Dust implements Cloud.Window {
        private final Map<LivingEntity, Lying> on = new LinkedHashMap<>();

        /**
         * One more on each, up to the most, and all of them last anew; but on a wet body only the first settles, and its time
         * runs on. None on its way home, when no flick can follow.
         */
        @Override
        public void open(ServerLevel level, Player wielder, SoulData data, Vec3 at, List<LivingEntity> in) {
            if (!data.isGathering()) {
                return;
            }
            int most = BleachConfig.get(BleachConfig.HAINEKO_MOST);
            int lasts = 20 * BleachConfig.get(BleachConfig.HAINEKO_LASTS_SECONDS);
            for (LivingEntity each : in) {
                Lying had = on.getOrDefault(each, new Lying(0, lasts));
                Lying has = each.isInWaterOrRain() ? new Lying(Math.max(1, had.count()), had.left())
                        : new Lying(Math.min(most, had.count() + 1), lasts);
                on.put(each, has);
                // It does no harm yet, so nothing else would tell him.
                if (has.count() != had.count() && each instanceof Player dusted && SoulLogic.seesSpirits(dusted)) {
                    dusted.displayClientMessage(Component.translatable("message.bleach.ash", has.count(), most)
                            .withStyle(ChatFormatting.GRAY), true);
                }
            }
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.SAND_FALL, SoundSource.PLAYERS, 0.8F, 0.6F, false);
        }

        @Override
        public void tick(ServerLevel level) {
            on.keySet().removeIf(body -> !body.isAlive() || body.level() != level);
            on.replaceAll((body, lying) -> new Lying(lying.count(),
                    (body.isInWaterOrRain() ? Math.min(WASHED, lying.left()) : lying.left()) - 1));
            on.values().removeIf(lying -> lying.left() <= 0);
            on.forEach((body, lying) -> {
                if (lying.left() % 5 == 0) {
                    show(level, body, 3 * lying.count());
                }
            });
        }

        @Override
        public void letGo(Player wielder, SoulData data) {
            if (on.isEmpty()) {
                return;
            }
            if (!ART.affords(wielder, data)) {
                ShikaiEvents.tell(wielder, ShikaiEvents.GatherResult.TOO_WEAK.messageKey());
                return;
            }
            data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - COST * data.maxReiryoku()));
            data.cast = new Flick(this, FLICK);
            wielder.swing(InteractionHand.MAIN_HAND, true);
            // Heard as far off as it cuts.
            SpiritSenses.play(wielder, SoundEvents.CAT_HISS, SoundSource.PLAYERS, 1.5F, 0.7F, false);
        }
    }

    /**
     * The flick, this many ticks before it cuts whoever still wears the ash, near enough, and with nothing solid nor a Dankū
     * between his eyes and them. The rest of it has fallen, so no blast scatters it; but what takes the blade, or its hand,
     * from him stops it, paid for.
     */
    private record Flick(Dust dust, int left) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            dust.tick(level);
            if (left > 1) {
                data.cast = new Flick(dust, left - 1);
                return;
            }
            Cloud.end(data, now, BleachConfig.get(BleachConfig.HAINEKO_WAIT_TICKS));
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.HAINEKO_CUT_SHARE),
                    BankaiForms.inBankai(wielder, data));
            Vec3 eyes = wielder.getEyePosition();
            dust.on.forEach((body, lying) -> {
                AABB box = body.getBoundingBox();
                if (CeroBeam.mayStrike(wielder, body) && box.distanceToSqr(eyes) <= CUT_REACH * CUT_REACH
                        && CeroBeam.inTheOpen(level, eyes, box)
                        && !DankuWall.shelters(level, eyes, box.getCenter(), wielder, DankuWall.Art.GETSUGA)) {
                    show(level, body, 16);
                    SpiritSenses.play(body, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.7F, false);
                    Marker under = new Marker(EntityType.MARKER, level); // The ash is past any shield by now.
                    under.setPos(body.position());
                    body.hurt(CeroBeam.sourceOf(level, wielder, under, KIND), harm * lying.count());
                }
            });
        }
    }

    /** Grey dust all about this body. */
    private static void show(ServerLevel level, LivingEntity body, int count) {
        Vec3 at = body.getBoundingBox().getCenter();
        SpiritSenses.particles(level, GREY, at.x, at.y, at.z, count, 0.5 * body.getBbWidth(), 0.3 * body.getBbHeight(),
                0.5 * body.getBbWidth(), 0.0);
    }

    private static void draw(ServerLevel level, Vec3 at) {
        SpiritSenses.particles(level, GREY, at.x, at.y, at.z, 18, 0.5, 0.5, 0.5, 0.0);
        SpiritSenses.particles(level, ParticleTypes.ASH, at.x, at.y, at.z, 6, 0.5, 0.5, 0.5, 0.0);
    }
}
