package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.mixin.LivingEntityAccessor;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a mastered Bankai gives past what its Shikai's keys do. The release key, pressed in Bankai, calls its first art from
 * {@link #FIRST_STAGE} of its mastery on ({@link BankaiMastery}), and pressed while sneaking its last, from
 * {@link #LAST_STAGE}. Each is said aloud, paid for at once and has a wait of its own, which no seal shortens. What it has
 * out is the soul's {@link SoulData#cast}, so what takes the Bankai or the blade from him ends it.
 */
public final class BankaiArts {
    public static final int FIRST_STAGE = 2, LAST_STAGE = 3;

    private BankaiArts() {
    }

    /** The first or the last art of a Bankai of this ability, or null for one that has none. */
    @Nullable
    static BankaiArt of(ZanpakutoSpirit.BankaiAbility ability, boolean last) {
        return switch (ability) {
            case SERPENT -> last ? ZagaTeppo.ART : HigaZekko.ART;
            case TWO_CLOUDS -> last ? Senkei.ART : Gokei.ART;
            case GREAT_COLD -> last ? HyotenHyakkaso.ART : SennenHyoro.ART;
            case SPEED -> last ? Mugetsu.ART : KuroiGetsuga.ART;
            case WHITE_OUT -> last ? HakkaNoTogame.ZETTAI_REIDO : HakkaNoTogame.WHITE_OUT;
            case GOD_SPEAR -> last ? Korose.ART : Renjin.ART;
            case CATERPILLAR -> last ? KonjikiArt.MAKAI_FUKUIN_SHOTAI : KonjikiArt.TOTSUGEKI;
            case REMNANT_FLAME -> last ? ZankaArt.TENCHI_KAIJIN : ZankaArt.DEAD;
            case NOOSE -> last ? NooseArt.KOSHUKEI : NooseArt.KUSARI_ARASHI;
            case PLAY -> last ? KaramatsuAct.THREAD : KaramatsuAct.ABYSS;
            case CREST -> last ? RyumonArt.BLOOM : RyumonArt.DANCE;
            case GIANT -> last ? TengenArt.BARE : TengenArt.GRIP;
            case DOME -> last ? EnmaArt.TONE : EnmaArt.CUTS;
            case FLOWER -> last ? FusagariArt.FALL : FusagariArt.MAUL;
            case TROUPE -> last ? ButodanArt.LIFE : ButodanArt.FIRE;
            case FISTS -> last ? TekkenArt.RINGS : TekkenArt.BEAT;
            case DESIGNED -> last ? OwnBankai.PILLAR : OwnBankai.RING;
            case NONE -> null;
        };
    }

    /** The release key in Bankai: the art it asks for is called, or why not. The first check that fails wins. */
    static ShikaiEvents.Result call(Player wielder, SoulData data, boolean last, long now) {
        BankaiArt art = BankaiForms.held(wielder, data).map(ability -> of(ability, last)).orElse(null);
        if (art == null || !(wielder.level() instanceof ServerLevel level)) {
            return ShikaiEvents.Result.ALREADY;
        }
        if (BankaiMastery.stage(data) < (last ? LAST_STAGE : FIRST_STAGE)) {
            return ShikaiEvents.Result.UNMASTERED;
        }
        if (BakudoEffect.bound(wielder) || wielder.hasEffect(ModEffects.AMOR_ARM)) {
            return ShikaiEvents.Result.BOUND;
        }
        if (data.cast != null && data.cast.again(level, wielder, data, now)) {
            return ShikaiEvents.Result.ART;
        }
        if (data.cast != null || data.isGathering() || HollowCero.charging(data)) {
            return ShikaiEvents.Result.BUSY;
        }
        if (now < (last ? data.lastArtReadyAt : data.firstArtReadyAt)) {
            return ShikaiEvents.Result.RESTING;
        }
        float cost = (float) (art.cost() * data.maxReiryoku());
        if (data.reiryoku() - cost < ZanpakutoLogic.RESERVE) {
            return ShikaiEvents.Result.ART_TOO_WEAK;
        }
        ShikaiEvents.Result refused = art.refuses(wielder, data);
        if (refused != null) {
            return refused;
        }
        data.setReiryoku(data.reiryoku() - cost);
        if (last) {
            data.lastArtReadyAt = now + art.waitSeconds() * 20L;
        } else {
            data.firstArtReadyAt = now + art.waitSeconds() * 20L;
        }
        ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.bankai_art", art.title()));
        art.begin(level, wielder, data, now);
        if (wielder instanceof ServerPlayer player) {
            Milestones.grant(player, Milestones.BANKAI_ART);
        }
        return ShikaiEvents.Result.ART;
    }

    // ---- What closes in on a body ----

    /** What gathers round a body and then closes on whoever is in it: how it looks as it gathers, and what it does. */
    interface Shut {
        /** Blocks it goes after the body in a tick. */
        double follows();

        /** One tick of it round this middle, with so many left until it closes. */
        void gather(ServerLevel level, Vec3 at, double radius, long left);

        /** It closes on all of these. */
        void close(ServerLevel level, Player wielder, SoulData data, Vec3 at, double radius, List<LivingEntity> in);
    }

    /**
     * One of those out: about this middle, which follows this body more slowly than a sprint and through no wall, until it
     * closes at this game time. It is lost if its wielder comes to be this far from it, or nothing is loaded there.
     */
    record Closing(Shut art, Vec3 at, double radius, LivingEntity on, double lost, long closesAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            Vec3 next = at;
            if (on.isAlive() && on.level() == level) {
                Vec3 way = on.getBoundingBox().getCenter().subtract(at);
                Vec3 to = at.add(way.length() <= art.follows() ? way : way.normalize().scale(art.follows()));
                next = to.equals(at) || SpiritClip.clip(level, new ClipContext(at, to, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, wielder)).block().getType() != HitResult.Type.MISS ? at : to;
            }
            if (!level.isLoaded(BlockPos.containing(next)) || wielder.position().distanceTo(next) > lost) {
                Cloud.end(data, now, 0);
            } else if (now >= closesAt) {
                Cloud.end(data, now, 0);
                art.close(level, wielder, data, next, radius, within(level, wielder, next, radius));
            } else {
                data.cast = new Closing(art, next, radius, on, lost, closesAt);
                art.gather(level, next, radius, closesAt - now);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    /** The creature he looks at within this reach, whom he may strike, or null. */
    @Nullable
    static LivingEntity lookedAt(Player wielder, double reach) {
        return GintoSpells.look(wielder, reach) instanceof EntityHitResult seen
                ? SpiritProjectiles.bodyOf(seen.getEntity()) : null;
    }

    /** A radius about a body that leaves so much room at its sides. */
    static double about(LivingEntity body, double room) {
        return room + body.getBbWidth() / 2.0;
    }

    /** Those within this of here whom his Cero could strike, and whom neither stone nor a Dankū keeps from it. */
    static List<LivingEntity> within(ServerLevel level, Player wielder, Vec3 at, double radius) {
        return SpiritProjectiles.creaturesIn(level, new AABB(at, at).inflate(radius), each -> CeroBeam.mayStrike(wielder, each)
                && each.getBoundingBox().distanceToSqr(at) <= radius * radius
                && CeroBeam.inTheOpen(level, at, each.getBoundingBox())
                && !DankuWall.shelters(level, at, each.getBoundingBox().getCenter(), wielder, DankuWall.Art.GETSUGA));
    }

    /** One body struck in his name, from here, which is what a shield is asked. True if it was hurt. */
    static boolean strike(ServerLevel level, Player wielder, LivingEntity each, CeroBeam.Kind kind, Vec3 from, float harm) {
        Marker side = new Marker(EntityType.MARKER, level);
        side.setPos(from);
        return each.hurt(CeroBeam.sourceOf(level, wielder, side, kind), harm);
    }

    /** The same beside any other blow: one just before it does not keep it off, and it keeps off none that comes after. */
    static boolean strikeBeside(ServerLevel level, Player wielder, LivingEntity each, CeroBeam.Kind kind, Vec3 from, float harm) {
        LivingEntityAccessor last = (LivingEntityAccessor) each;
        int guarded = each.invulnerableTime;
        float by = last.bleach$getLastHurt();
        each.invulnerableTime = 0;
        boolean done = strike(level, wielder, each, kind, from, harm);
        each.invulnerableTime = guarded;
        last.bleach$setLastHurt(by);
        return done;
    }
}
