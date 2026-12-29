package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Katen Kyōkotsu: Karamatsu Shinjū, a play of two lovers who die, that everyone near it is in. A gloom lies about its
 * wielder, in which his foes are slow and faint. The first act runs by itself: whoever wounds him bears the wound too. The
 * second is the Technique key's: black spots come out on whom he looks at, and bleed. The third and the last are his
 * mastery's ({@link KaramatsuAct}). Which acts have been played on whom is kept, as the last is worse for each.
 */
final class Karamatsu {
    /** How far the gloom goes, and how far off he may look at whom an act is played on. */
    static final double GLOOM = 16.0;
    /** The acts, as bits. */
    static final int WOUNDS = 1, SPOTS = 2, ABYSS = 4;
    static final float COST = 0.08F;
    /** Ticks between two bleedings of the spots, and how many there are. */
    private static final int BLEEDS_EACH = 20, BLEEDS = 8;
    private static final DustParticleOptions BLACK = new DustParticleOptions(new Vec3(0.05, 0.04, 0.08).toVector3f(), 1.1F);

    private Karamatsu() {
    }

    static void register(IEventBus bus) {
        bus.addListener(Karamatsu::onDamaged);
    }

    /** Whether a wound of some play is opening now. Server thread. */
    private static boolean opens;

    /** What one soul's Bankai has played so far: the acts on each, who still bleeds and since when, and the wounds it owes. */
    static final class Play {
        final Map<LivingEntity, Integer> acts = new HashMap<>();
        final Map<LivingEntity, Long> bleeds = new HashMap<>();
        final Map<LivingEntity, Float> owed = new HashMap<>();

        void act(LivingEntity on, int which) {
            acts.merge(on, which, (before, now) -> before | now);
        }

        int played(LivingEntity on) {
            return Integer.bitCount(acts.getOrDefault(on, 0));
        }

        private void forget(ServerLevel level) {
            acts.keySet().removeIf(each -> !each.isAlive() || each.level() != level);
            bleeds.keySet().retainAll(acts.keySet());
            owed.keySet().retainAll(acts.keySet());
        }
    }

    /** One tick of a soul that may hold the Bankai. */
    static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        if (!data.isBankaiActive()) {
            data.play = null;
            return;
        }
        if (!BankaiForms.play(wielder, data)) {
            return; // The blade is out of his hand for a moment: the play waits for it.
        }
        if (data.play == null) {
            data.play = new Play();
            ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.karamatsu.first"));
        }
        Play play = data.play;
        play.forget(level);
        Map<LivingEntity, Float> owed = new HashMap<>(play.owed);
        play.owed.clear();
        owed.forEach((foe, harm) -> {
            wound(level, wielder, foe, harm);
            Vec3 at = foe.getBoundingBox().getCenter();
            SpiritSenses.particles(level, ParticleTypes.DAMAGE_INDICATOR, at.x, at.y, at.z, 4, 0.2, 0.3, 0.2, 0.1);
        });
        for (Map.Entry<LivingEntity, Long> each : Map.copyOf(play.bleeds).entrySet()) {
            long since = now - each.getValue();
            if (since > 0L && since % BLEEDS_EACH == 0L) {
                wound(level, wielder, each.getKey(),
                        ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.KARAMATSU_SPOTS_SHARE), true));
            }
            if (since >= BLEEDS_EACH * BLEEDS) {
                play.bleeds.remove(each.getKey());
            }
            LivingEntity foe = each.getKey();
            SpiritSenses.particles(level, BLACK, foe.getX(), foe.getY(0.5), foe.getZ(), 3, foe.getBbWidth() * 0.4,
                    foe.getBbHeight() * 0.3, foe.getBbWidth() * 0.4, 0.0);
        }
        if (now % 20L == 0L) {
            gloom(level, wielder, play);
        }
    }

    /** Those of his foes who are in the gloom are slow and faint in it; whoever an act was played on is a foe, as is any monster. */
    private static void gloom(ServerLevel level, Player wielder, Play play) {
        for (LivingEntity each : BankaiArts.within(level, wielder, wielder.getEyePosition(), GLOOM)) {
            if (each instanceof Enemy || play.acts.containsKey(each)) {
                each.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 0, true, false, true), wielder);
                each.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0, true, false, true), wielder);
                each.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, true, false, true), wielder);
            }
        }
        SpiritSenses.particles(level, ParticleTypes.SMOKE, wielder.getX(), wielder.getY() + 2.0, wielder.getZ(), 90, 6.0, 1.5,
                6.0, 0.0);
        SpiritSenses.particles(level, ParticleTypes.ASH, wielder.getX(), wielder.getY() + 2.0, wielder.getZ(), 160, 7.0, 2.0,
                7.0, 0.0);
    }

    /** The second act, on this one. */
    static void spots(Player wielder, SoulData data, LivingEntity foe, long now) {
        if (data.play == null) {
            return;
        }
        data.play.act(foe, SPOTS);
        data.play.bleeds.put(foe, now);
        ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.karamatsu.second"));
        SpiritSenses.play(foe, SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1.6F, 0.5F, false);
    }

    /** What opens on a body by itself: from over its head, so that no shield is in the way, and beside any other blow. */
    static boolean wound(ServerLevel level, Player wielder, LivingEntity foe, float harm) {
        boolean before = opens;
        opens = true;
        try {
            return BankaiArts.strikeBeside(level, wielder, foe, Katen.KIND,
                    new Vec3(foe.getX(), foe.getEyeY() + 1.0, foe.getZ()), harm);
        } finally {
            opens = before;
        }
    }

    /** The first act: who wounds him bears a share of it, from the next tick on. A wound of a play itself is not shared again. */
    private static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player wielder) || wielder.level().isClientSide() || !(event.getNewDamage() > 0.0F)
                || !(event.getSource().getEntity() instanceof LivingEntity striker) || striker == wielder
                || opens || !CeroBeam.mayStrike(wielder, striker)
                || striker.distanceToSqr(wielder) > GLOOM * GLOOM) {
            return;
        }
        SoulData data = SoulLogic.get(wielder);
        if (data.play != null && BankaiForms.play(wielder, data)) {
            data.play.act(striker, WOUNDS);
            data.play.owed.merge(striker,
                    event.getNewDamage() * (float) BleachConfig.get(BleachConfig.KARAMATSU_WOUND_SHARE), Float::sum);
        }
    }
}
