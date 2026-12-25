package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Suzumebachi's crests. A blow of the released blade leaves one on that side of the body, which opens a second later; the
 * next on an open one is Nigeki Kessatsu. A soul has one crest out at a time, and two souls each their own, though on one
 * body. It is no {@link SpiritArt}: the Technique key does nothing for this blade.
 */
public final class Crests {
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("suzumebachi"));
    /** What the second sting costs, of maximum reiryoku, and the least harm of a blow that pierced the skin. */
    private static final float COST = 0.05F, LEAST_HARM = 1.0F;
    private static final Vec3 AMBER = Vec3.fromRGB24(0xE2B93B);

    /** A quarter of a body, as it is turned: each a quarter turn to its right from the one before. */
    public enum Side {
        FRONT, RIGHT, BACK, LEFT;

        /** The one this spot is on, by the trunk and not the head, about the middle of the whole body, a giant's too. */
        public static Side of(LivingEntity body, Vec3 from) {
            double round = Math.toDegrees(Math.atan2(body.getX() - from.x, from.z - body.getZ())) - body.yBodyRot;
            return values()[Mth.floor(round / 90.0 + 0.5) & 3];
        }

        /** What a body is wary of a crest there by, for as long as that side is bare, whoever stung it. */
        private String bare() {
            return "suzumebachi_" + ordinal();
        }
    }

    /** One out, by its body, its side, the stings in it, and the game times from which it is open and is gone. */
    record Crest(LivingEntity on, Side side, int stings, long opens, long ends) {
        private Crest(LivingEntity on, Side side, int stings, long now) {
            this(on, side, stings, now + BleachConfig.get(BleachConfig.SUZUMEBACHI_OPENS_TICKS),
                    now + 20L * BleachConfig.get(BleachConfig.SUZUMEBACHI_LASTS_SECONDS));
        }
    }

    /** A blow as its harm landed, since by its end the body may have turned or gone. */
    record Blow(LivingEntity on, Side side, float harm, long at) {
    }

    private Crests() {
    }

    /** A melee blow of the released blade did harm. The first of an attack is what it was aimed at, the rest its sweep's. */
    static void landed(Player wielder, LivingEntity on, float harm) {
        SoulData data = SoulLogic.get(wielder);
        long now = wielder.level().getGameTime();
        if (data.blow == null || data.blow.at() != now) {
            data.blow = new Blow(on, Side.of(on, wielder.position()), harm, now);
        }
    }

    /**
     * What an attack leaves on the body it was aimed at, once vanilla is done with its harm ({@code Item.hurtEnemy}). Not
     * from the damage event: a body that a hurt kills inside another hurt dies twice, to all that hears of a death.
     */
    public static void sting(ServerLevel level, Player wielder, LivingEntity on, long now) {
        SoulData data = SoulLogic.get(wielder);
        Blow blow = data.blow;
        data.blow = null;
        if (blow == null || blow.on() != on || blow.harm() < LEAST_HARM || !CeroBeam.mayStrike(wielder, on)) {
            return;
        }
        Side side = blow.side();
        Crest crest = data.crest;
        if (crest == null || now >= crest.ends() || crest.on() != on || crest.side() != side) {
            if (!KidoLogic.wary(on, side.bare(), now)) {
                data.crest = new Crest(on, side, 1, now);
            }
        } else if (now >= crest.opens()) {
            if (side == Side.FRONT && crest.stings() == 1) {
                data.crest = new Crest(on, side, 2, now); // Where a foe looks it takes a third, and opens anew for it.
            } else {
                nigekiKessatsu(level, wielder, data, crest, now);
            }
        }
    }

    /** The second sting, on top of the blow that brought it. Too poor for it, or it refused, and the crest stays. */
    private static void nigekiKessatsu(ServerLevel level, Player wielder, SoulData data, Crest crest, long now) {
        float cost = COST * data.maxReiryoku();
        if (data.reiryoku() - cost < ZanpakutoLogic.RESERVE) {
            ShikaiEvents.tell(wielder, ShikaiEvents.GatherResult.TOO_WEAK.messageKey());
            return;
        }
        LivingEntity on = crest.on();
        int before = on.invulnerableTime;
        on.invulnerableTime = 0; // The blow has only now begun it.
        if (!on.hurt(CeroBeam.sourceOf(level, wielder, null, new CeroBeam.Kind(DAMAGE, true, 1)), ZanpakutoLogic.artDamage(
                data, BleachConfig.get(BleachConfig.SUZUMEBACHI_SECOND_STING_SHARE), BankaiForms.inBankai(wielder, data)))) {
            on.invulnerableTime = before;
            return;
        }
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost));
        data.crest = null;
        // A body is wary for twice the ticks given, so 10 make a second.
        KidoLogic.markWary(on, crest.side().bare(), now, 10 * BleachConfig.get(BleachConfig.SUZUMEBACHI_SIDE_REST_SECONDS));
        ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.nigeki_kessatsu"));
        SpiritSenses.play(on, SoundEvents.BEE_STING, SoundSource.PLAYERS, 1.0F, 0.8F, false);
    }

    /** One tick of the crest a soul has out: it goes with its time or its body, clicks as it opens, and is seen meanwhile. */
    public static void tick(ServerLevel level, SoulData data, long now) {
        Crest crest = data.crest;
        LivingEntity on = crest.on();
        if (now >= crest.ends() || !on.isAlive() || on.level() != level) {
            data.crest = null;
            return;
        }
        if (now == crest.opens()) {
            SpiritSenses.play(on, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, 0.8F, 1.8F, false);
            // Nobody sees his own back.
            if (on instanceof Player marked && SoulLogic.seesSpirits(marked)) {
                marked.displayClientMessage(Component.translatable("message.bleach.crest."
                        + crest.side().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GOLD), true);
            }
        }
        if (now % 5L == 0L) {
            Vec3 at = on.position().add(Vec3.directionFromRotation(0.0F, on.yBodyRot + 90.0F * crest.side().ordinal())
                    .scale(on.getBbWidth() / 2.0 + 0.1)).add(0.0, Math.min(1.3, 0.6 * on.getBbHeight()), 0.0);
            SpiritSenses.particles(level, new DustParticleOptions(AMBER.toVector3f(), now < crest.opens() ? 0.5F : 1.0F),
                    at.x, at.y, at.z, 3, 0.07, 0.07, 0.07, 0.0);
        }
    }
}
