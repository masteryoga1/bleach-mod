package io.github.masteryoga1.bleach.entity;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Roka Paramia, the Arrancar who nurses the wounded in Las Noches' medical wing, whoever they are, as nobody has told her not
 * to. She lays a thread of hers on whoever asks, on as many at once as do, and it mends them by it, a little each second, as
 * long as they stay by her and nothing strikes them: their wounds, then one after another what ails them, and with them the
 * Fracción that follow them. She gives no reiryoku back and mends no tool, but she never sends one away for having come before.
 */
public class Roka extends Bystander {
    /** How far from her a thread holds, how often it mends, and how often it draws out one thing that ails a soul, in ticks. */
    public static final double NEAR = 16.0;
    public static final int MENDS = 20, DRAWS = 60;
    private static final EntityDataAccessor<Boolean> DATA_MENDS = SynchedEntityData.defineId(Roka.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions THREAD = new DustParticleOptions(new Vector3f(0.93F, 0.95F, 1.0F), 0.45F);

    /** One on a thread of hers: for how many ticks, and when, by its own, something last struck it before that. */
    private record Thread(int since, int struck) {
        Thread next() {
            return new Thread(since + 1, struck);
        }
    }

    /** Those on one. Server side. */
    private final Map<ServerPlayer, Thread> threads = new LinkedHashMap<>();

    public Roka(EntityType<? extends Roka> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MENDS, false);
    }

    /** Whether anyone is on a thread of hers now. Both sides. */
    public boolean mends() {
        return entityData.get(DATA_MENDS);
    }

    /** Whether this soul is. Server side. */
    public boolean mends(ServerPlayer soul) {
        return threads.containsKey(soul);
    }

    /** She lays a thread on it, or tells it that it needs none. */
    @Override
    public void asked(ServerPlayer visitor) {
        if (threads.containsKey(visitor)) {
            return;
        }
        if (!hurts(visitor)) {
            say(visitor, "whole");
            return;
        }
        say(visitor, switch (SoulLogic.get(visitor).state()) {
            case ARRANCAR -> "greets.arrancar";
            case HOLLOW -> "greets.hollow";
            default -> "greets.other";
        });
        threads.put(visitor, new Thread(0, visitor.getLastHurtByMobTimestamp()));
        entityData.set(DATA_MENDS, true);
        level().playSound(null, visitor.blockPosition(), SoundEvents.SPIDER_AMBIENT, SoundSource.NEUTRAL, 0.4F, 1.8F);
    }

    private static boolean hurts(ServerPlayer soul) {
        return soul.getHealth() < soul.getMaxHealth() || !ills(soul).isEmpty();
    }

    private static List<MobEffectInstance> ills(ServerPlayer soul) {
        return soul.getActiveEffects().stream().filter(ill -> ill.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).toList();
    }

    @Override
    public void tick() {
        super.tick();
        if (threads.isEmpty() || !(level() instanceof ServerLevel server)) {
            return;
        }
        for (Iterator<Map.Entry<ServerPlayer, Thread>> on = threads.entrySet().iterator(); on.hasNext(); ) {
            Map.Entry<ServerPlayer, Thread> each = on.next();
            ServerPlayer soul = each.getKey();
            each.setValue(each.getValue().next());
            String end = mend(server, soul, each.getValue());
            if (end != null) {
                on.remove();
                if (!soul.hasDisconnected()) {
                    say(soul, end);
                }
            }
        }
        if (!threads.isEmpty()) {
            getLookControl().setLookAt(threads.keySet().iterator().next(), 30.0F, 30.0F);
        }
        entityData.set(DATA_MENDS, !threads.isEmpty());
    }

    /** One more tick of this soul's on its thread: what she says as that ends, or null while it goes on. */
    @Nullable
    private String mend(ServerLevel server, ServerPlayer soul, Thread thread) {
        if (!soul.isAlive() || soul.isRemoved() || soul.level() != server || distanceTo(soul) > NEAR) {
            return "left";
        }
        if (soul.getLastHurtByMob() != null && soul.getLastHurtByMobTimestamp() != thread.struck()) {
            return "snaps";
        }
        int since = thread.since();
        if (since % 3 == 0) {
            Vec3 from = position().add(getForward().multiply(1.0, 0.0, 1.0).normalize().scale(0.5)).add(0.0, 1.1, 0.0),
                    to = soul.position().add(0.0, soul.getBbHeight() * 0.6, 0.0);
            double far = from.distanceTo(to);
            for (double at = 0.0; at < far; at += 0.4) { // It hangs a little.
                double share = at / far;
                Vec3 there = from.lerp(to, share).subtract(0.0, 0.4 * Math.sin(Math.PI * share), 0.0);
                SpiritSenses.particles(server, THREAD, there.x, there.y, there.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        if (since % MENDS == 0) {
            float health = (float) (double) BleachConfig.get(BleachConfig.ROKA_MENDS);
            soul.heal(health);
            server.getEntitiesOfClass(ArrancarNpc.class, getBoundingBox().inflate(NEAR), npc -> npc.isPledged() && npc.isAlive()
                    && soul.getUUID().equals(npc.leaderId())).forEach(npc -> npc.heal(health));
        }
        List<MobEffectInstance> ills = ills(soul);
        if (since % DRAWS == 0 && !ills.isEmpty()) {
            soul.removeEffect(ills.getFirst().getEffect());
            server.playSound(null, soul.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.NEUTRAL, 0.6F, 1.6F);
        }
        if (hurts(soul)) {
            return null;
        }
        BleachTriggers.SOUL_MILESTONE.get().trigger(soul, Milestones.ROKA);
        return "done";
    }
}
