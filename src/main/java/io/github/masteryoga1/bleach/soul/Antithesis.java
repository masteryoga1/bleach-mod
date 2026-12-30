package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.quincy.Schrift;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * "A", The Antithesis: whatever has passed between two is turned round. The wounds a foe gave its bearer in the last few
 * seconds close, and open in the foe instead: the share of his life that they took, of its own. In Vollständig that goes for
 * every foe that wounded him, wherever he looks. What he did to them is left as it is, which is kinder than canon.
 */
public final class Antithesis implements SchriftArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_antithesis"));
    static final SchriftArt ART = new Antithesis();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** How far off a foe may be, and how much longer back the full form remembers. */
    private static final double REACH = 40.0, FULL_REMEMBERS = 1.5;
    private static final int MOTES = 14;

    /** One wound taken: from whom, what it took, and when. */
    record Wound(UUID from, float took, long at) {
    }

    private Antithesis() {
    }

    /** Remembers what this blow took from a bearer of the letter. */
    static void onHarmed(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player bearer) || bearer.level().isClientSide() || event.getNewDamage() <= 0.0F
                || !SoulLogic.hasSoul(bearer) || !(event.getSource().getEntity() instanceof LivingEntity foe) || foe == bearer) {
            return;
        }
        SoulData data = SoulLogic.get(bearer);
        if (SchriftLogic.bears(data, Schrift.ANTITHESIS)) {
            long now = bearer.level().getGameTime();
            forget(data, now, true);
            data.wounds.addLast(new Wound(foe.getUUID(), event.getNewDamage(), now));
        }
    }

    /** Lets go of the wounds from too long ago. */
    private static void forget(SoulData data, long now, boolean full) {
        double remembers = BleachConfig.get(BleachConfig.ANTITHESIS_REMEMBERS_SECONDS) * 20.0 * (full ? FULL_REMEMBERS : 1.0);
        Deque<Wound> wounds = data.wounds;
        while (!wounds.isEmpty() && now - wounds.peekFirst().at() > remembers) {
            wounds.removeFirst();
        }
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        forget(data, now, full);
        LivingEntity seen = BankaiArts.lookedAt(bearer, REACH);
        Map<LivingEntity, Float> turned = new LinkedHashMap<>();
        // The latest first: whoever he looks at, or else, if that is nobody, whoever wounded him last.
        for (var wounds = data.wounds.descendingIterator(); wounds.hasNext(); ) {
            Wound wound = wounds.next();
            if (level.getEntity(wound.from()) instanceof LivingEntity foe && CeroBeam.mayStrike(bearer, foe)
                    && foe.distanceTo(bearer) <= REACH && (full || foe == seen || seen == null
                    && (turned.isEmpty() || turned.containsKey(foe)))) {
                turned.merge(foe, wound.took(), Float::sum);
            }
        }
        if (turned.isEmpty()) {
            return seen == null ? Component.translatable("message.bleach.antithesis.nobody")
                    : Component.translatable("message.bleach.antithesis.nothing", seen.getDisplayName());
        }
        float healed = 0.0F;
        for (Map.Entry<LivingEntity, Float> each : turned.entrySet()) {
            if (turn(level, bearer, data, each.getKey(), each.getValue())) {
                healed += each.getValue();
            }
        }
        // None of them could be harmed just now: he keeps the wounds, and may call again.
        if (healed <= 0.0F) {
            return Component.translatable("message.bleach.antithesis.refused", turned.keySet().iterator().next().getDisplayName());
        }
        bearer.heal(healed);
        data.wounds.clear();
        SpiritSenses.play(bearer, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.0F, 1.6F, false);
        SpiritSenses.play(bearer, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.6F, false);
        return null;
    }

    /** His wounds from this foe become its own: as great a share of its life, up to so many times a blow of his. False if nothing can harm it now. */
    private static boolean turn(ServerLevel level, Player bearer, SoulData data, LivingEntity foe, float took) {
        float share = Math.min(1.0F, took / bearer.getMaxHealth());
        float harm = share * Math.min(foe.getMaxHealth() * SchriftLogic.strength(data),
                SchriftLogic.harm(data, BleachConfig.get(BleachConfig.ANTITHESIS_MOST_SHARE)));
        Vec3 his = bearer.getBoundingBox().getCenter(), its = foe.getBoundingBox().getCenter(), way = its.subtract(his);
        if (!BankaiArts.strikeBeside(level, bearer, foe, KIND, his, harm)) {
            return false;
        }
        // Two lines of motes that pass each other, white to the foe and dark to him.
        for (int i = 0; i < MOTES; i++) {
            double far = (i + 0.5) / MOTES, turns = far * Math.PI * 3.0;
            Vec3 aside = new Vec3(Math.cos(turns), Math.sin(turns), Math.sin(turns)).scale(0.35);
            Vec3 there = his.add(way.scale(far)).add(aside), back = his.add(way.scale(far)).subtract(aside);
            SpiritSenses.particles(level, ParticleTypes.END_ROD, there.x, there.y, there.z, 1, 0.0, 0.0, 0.0, 0.0);
            SpiritSenses.particles(level, ParticleTypes.SQUID_INK, back.x, back.y, back.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        return true;
    }
}
