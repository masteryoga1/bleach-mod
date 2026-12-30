package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.RisenDead;
import io.github.masteryoga1.bleach.quincy.Schrift;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.joml.Vector3f;

/**
 * "Z", The Zombie: its bearer splashes some of his own blood over the foes before him. Whoever dies with it on them, by
 * whatever hand, gets up again as one of the {@link RisenDead} and fights for him. In Vollständig the blood flies to all
 * sides, and he may have twice as many.
 */
public final class TheZombie implements SchriftArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_zombie"));
    static final SchriftArt ART = new TheZombie();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** How far the blood flies, and how near the way he looks a foe must be, as a cosine. */
    private static final double REACH = 8.0, FULL_REACH = 10.0, AHEAD = 0.6;
    /** What it costs him, of his whole life; it never takes the last of it. */
    private static final float BLOOD = 0.08F;
    /** The largest that gets up again. */
    private static final float WIDEST = 2.6F, TALLEST = 4.5F;
    private static final double ABOUT = 64.0;

    private TheZombie() {
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        Vec3 from = bearer.getEyePosition().add(0.0, -0.3, 0.0), look = bearer.getLookAngle();
        List<LivingEntity> wetted = BankaiArts.within(level, bearer, from, full ? FULL_REACH : REACH).stream().filter(each -> full
                || each.getBoundingBox().inflate(0.3).contains(from) || each.getBoundingBox().getCenter().subtract(from).normalize().dot(look) >= AHEAD).toList();
        if (wetted.isEmpty()) {
            return Component.translatable("message.bleach.zombie.nobody");
        }
        bearer.setHealth(Math.max(Math.min(1.0F, bearer.getHealth()), bearer.getHealth() - bearer.getMaxHealth() * BLOOD));
        data.bloodied.values().removeIf(until -> until < now);
        float harm = SchriftLogic.harm(data, BleachConfig.get(BleachConfig.ZOMBIE_SPLASH_SHARE));
        long until = now + Math.round(BleachConfig.get(BleachConfig.ZOMBIE_BLOOD_SECONDS) * 20.0);
        for (LivingEntity each : wetted) {
            // Before the blow, which may be its last.
            data.bloodied.put(each.getUUID(), until);
            Vec3 to = each.getBoundingBox().getCenter(), way = to.subtract(from);
            for (double far = 0.1; far <= 1.0; far += 0.1) {
                drops(level, from.add(way.scale(far)).add(0.0, Math.sin(far * Math.PI) * 0.5, 0.0), 2, 0.12);
            }
            drops(level, to, 14, 0.35);
            BankaiArts.strikeBeside(level, bearer, each, KIND, from, harm);
        }
        SpiritSenses.play(bearer, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F, false);
        return null;
    }

    private static void drops(ServerLevel level, Vec3 at, int many, double spread) {
        SpiritSenses.particles(level, new DustParticleOptions(new Vector3f(0.62F, 0.02F, 0.08F), 1.2F), at.x, at.y, at.z, many, spread, spread, spread, 0.0);
    }

    /** One dies: if his blood was on it, it is his. The first of two who wetted it has it. */
    static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (event.isCanceled() || !(dead.level() instanceof ServerLevel level) || dead instanceof Player || dead.getBbWidth() > WIDEST
                || dead.getBbHeight() > TALLEST) {
            return;
        }
        long now = level.getGameTime();
        for (ServerPlayer bearer : level.players()) {
            if (!SoulLogic.hasSoul(bearer)) {
                continue;
            }
            SoulData data = SoulLogic.get(bearer);
            Long until = data.bloodied.remove(dead.getUUID());
            if (until != null && now <= until && bearer.isAlive() && SchriftLogic.bears(data, Schrift.ZOMBIE) && QuincyLogic.canUsePowers(data)) {
                raise(level, bearer, data, dead);
                return;
            }
        }
    }

    private static void raise(ServerLevel level, Player bearer, SoulData data, LivingEntity dead) {
        boolean full = QuincyArtsLogic.inVollstandig(data);
        int most = BleachConfig.get(BleachConfig.ZOMBIE_MOST) * (full ? 2 : 1);
        List<RisenDead> his = his(level, bearer);
        if (most < 1) {
            return;
        }
        // The oldest make room.
        his.stream().sorted(Comparator.comparingInt((RisenDead each) -> each.tickCount).reversed()).limit(Math.max(0, his.size() - most + 1))
                .forEach(each -> each.fall(level));
        RisenDead.raise(level, bearer, dead, (int) (BleachConfig.get(BleachConfig.ZOMBIE_SECONDS) * 20.0) + RisenDead.RISES,
                (in, foe) -> BankaiArts.strikeBeside(in, bearer, foe, KIND, foe.getBoundingBox().getCenter(),
                        SchriftLogic.harm(SoulLogic.get(bearer), BleachConfig.get(BleachConfig.ZOMBIE_BLOW_SHARE))));
        SpiritSenses.play(level, dead.getX(), dead.getY(), dead.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 0.6F, 0.6F, false);
    }

    /** Those of the risen that are this one's, about him. */
    public static List<RisenDead> his(ServerLevel level, Player bearer) {
        return level.getEntitiesOfClass(RisenDead.class, new AABB(bearer.blockPosition()).inflate(ABOUT), each -> each.master() == bearer);
    }
}
