package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.FullbringEvents;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Kūgo Ginjō's Cross of Scaffold, and what he is after: a Complete Fullbring. As he took Ichigo's, he takes that of the soul
 * he fights, and wears it. Struck hard enough he loses hold of it, and it lies on the stage as a light for a while: the soul
 * that gets to it has it back, and more. With half his health gone he calls on his Bankai, as the first Substitute he was.
 */
public final class CrossOfScaffold extends XcutionStyle {
    /** How long the light lies there before he has it again, and how long he stands dazed as he loses it. */
    public static final int LIES_TICKS = 260, DAZED = 80;
    /** The share of his health at which he first loses it, how much more each time after that, and at which he calls on his Bankai. */
    public static final float LOSES_AT = 0.7F, BANKAI_AT = 0.5F;
    private static final float AGAIN = 0.15F;
    /** What of a blow reaches him while he wears it, and what it adds to his own. */
    private static final float WEARS = 0.75F;
    private static final double STRONGER = 0.15, BANKAI_STRONGER = 0.1, BANKAI_BIGGER = 0.12;
    /** How near a soul must come to the light, how far off it falls, and what the soul has of it: health, reiryoku, and time in ticks. */
    private static final double NEAR = 1.8, FALLS = 13.0;
    private static final float HEALS = 0.4F, FILLS = 0.6F;
    private static final int ROUSED_TICKS = 400;
    private static final ResourceLocation TAKEN = BleachMod.id("taken_fullbring"), BANKAI = BleachMod.id("scaffold_bankai");
    private static final DustParticleOptions GLOW = new DustParticleOptions(Vec3.fromRGB24(0x9FE8FF).toVector3f(), 1.6F);

    /** Whose Fullbring he has taken, or had, in this game. */
    @Nullable
    private Player robbed;
    private boolean begun, wears, bankai;
    @Nullable
    private Vec3 light;
    private long liesUntil;
    private float losesAt = LOSES_AT;

    CrossOfScaffold(XcutionMember ginjo) {
        super(ginjo);
    }

    /** Whether he wears what he has taken. */
    public boolean wears() {
        return wears;
    }

    /** Where it lies, or null. */
    @Nullable
    public Vec3 light() {
        return light;
    }

    public boolean inBankai() {
        return bankai;
    }

    @Override
    void tick(ServerLevel level, Player foe) {
        if (!begun) {
            begun = true;
            SoulData data = SoulLogic.get(foe);
            // Out of its body, or with its Hollow at the reins, a soul can't draw it out; he takes it all the same.
            if (FullbringLogic.isComplete(data)) {
                robbed = foe;
                FullbringEvents.rob(foe, true);
                say("takes");
                show(word("taken").copy().withStyle(ChatFormatting.RED), word("taken.under"), 60);
                level.sendParticles(GLOW, foe.getX(), foe.getY() + 1.0, foe.getZ(), 60, 0.4, 0.8, 0.4, 0.0);
                wear(level);
            }
        }
        float health = member.getHealth() / member.getMaxHealth();
        if (!bankai && health <= BANKAI_AT) {
            bankai(level);
        }
        if (wears && health <= losesAt) {
            loses(level, foe);
        } else if (light != null) {
            shine(level, foe);
            Vec3 off = foe.position().subtract(light);
            if (off.horizontalDistance() < NEAR && Math.abs(off.y) < 2.5) {
                regain(level, foe);
            } else if (now() >= liesUntil) {
                light = null;
                // Struck while it lay there, he does not lose it again with the next breath.
                losesAt = Math.min(losesAt, health - AGAIN);
                say("again");
                show(word("again.title").copy().withStyle(ChatFormatting.RED), word("again.under"), 50);
                wear(level);
            }
        }
    }

    private void wear(ServerLevel level) {
        wears = true;
        member.setClad(true);
        member.getAttribute(Attributes.ATTACK_DAMAGE).addOrUpdateTransientModifier(
                new AttributeModifier(TAKEN, STRONGER, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        level.sendParticles(GLOW, member.getX(), member.getY() + 1.0, member.getZ(), 60, 0.5, 0.9, 0.5, 0.0);
        level.playSound(null, member.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1.5F, 0.7F);
    }

    private void unclad() {
        wears = false;
        member.setClad(false);
        member.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(TAKEN);
    }

    /** It is struck out of him, and lies on the stage, over the soul from him. */
    private void loses(ServerLevel level, Player foe) {
        unclad();
        losesAt -= AGAIN;
        light = falls(level, foe);
        liesUntil = now() + LIES_TICKS;
        open(DAZED, true);
        say("loses");
        show(word("light").copy().withStyle(ChatFormatting.AQUA), word("light.under"), 60);
        level.playSound(null, light.x, light.y, light.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 1.4F);
    }

    private Vec3 falls(ServerLevel level, Player foe) {
        Vec3 way = foe.position().subtract(member.position()).multiply(1.0, 0.0, 1.0);
        way = way.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : way.normalize();
        if (member.stage() == null) {
            return foe.position().add(way.scale(4.0));
        }
        AABB room = member.stage().room().deflate(4.0, 0.0, 4.0);
        // Ahead of the soul, or if there is a wall, to one side of it, whichever is farthest.
        Vec3 best = foe.position();
        for (int turn = 0; turn < 8; turn++) {
            Vec3 at = foe.position().add(way.yRot(turn * Mth.PI / 4.0F).scale(FALLS));
            Vec3 in = new Vec3(Mth.clamp(at.x, room.minX, room.maxX), room.minY + 1.0, Mth.clamp(at.z, room.minZ, room.maxZ));
            Vec3 spot = SafeLanding.landingSpot(foe, level, in);
            if (spot != null && spot.distanceTo(foe.position()) > best.distanceTo(foe.position()) + 2.0) {
                best = spot;
            }
        }
        return best;
    }

    /** A pillar of light, to be seen from all over the stage. */
    private void shine(ServerLevel level, Player foe) {
        if (member.tickCount % 2 != 0 || !(foe instanceof ServerPlayer soul)) {
            return;
        }
        for (ParticleOptions each : new ParticleOptions[] {GLOW, ParticleTypes.END_ROD}) {
            level.sendParticles(soul, each, true, light.x, light.y + 3.0, light.z, 16, 0.2, 2.2, 0.2, 0.0);
        }
        level.sendParticles(soul, GLOW, true, light.x, light.y + 0.2, light.z, 10, 0.8, 0.05, 0.8, 0.0);
    }

    /** It is the soul's own again, and it comes back with a will. */
    private void regain(ServerLevel level, Player foe) {
        level.sendParticles(ParticleTypes.END_ROD, light.x, light.y + 1.0, light.z, 60, 0.4, 0.8, 0.4, 0.15);
        level.playSound(null, light.x, light.y, light.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
        light = null;
        FullbringEvents.rob(foe, false);
        SoulData data = SoulLogic.get(foe);
        data.setReiryoku(Math.max(data.reiryoku(), data.maxReiryoku() * FILLS));
        foe.heal(foe.getMaxHealth() * HEALS);
        foe.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ROUSED_TICKS));
        say("regained");
        show(word("yours").copy().withStyle(ChatFormatting.GREEN), word("yours.under", Component.keybind("key.bleach.zanpakuto_release")), 60);
    }

    private void bankai(ServerLevel level) {
        bankai = true;
        member.getAttribute(Attributes.SCALE).addOrUpdateTransientModifier(
                new AttributeModifier(BANKAI, BANKAI_BIGGER, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        member.getAttribute(Attributes.ATTACK_DAMAGE).addOrUpdateTransientModifier(
                new AttributeModifier(BANKAI, BANKAI_STRONGER, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        level.sendParticles(ParticleTypes.LARGE_SMOKE, member.getX(), member.getY() + 1.0, member.getZ(), 50, 0.6, 1.0, 0.6, 0.05);
        level.playSound(null, member.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 1.4F);
        say("bankai");
    }

    @Override
    float taken(float harm) {
        return super.taken(harm) * (wears ? WEARS : 1.0F);
    }

    @Override
    MutableComponent named(Component name) {
        return wears ? Component.translatable("bossbar.bleach.xcution.ginjo", name) : super.named(name);
    }

    /** However the game ends, a soul has what is its own. */
    @Override
    void end() {
        if (robbed != null) {
            FullbringEvents.rob(robbed, false);
            robbed = null;
        }
        light = null;
        unclad();
        member.getAttribute(Attributes.SCALE).removeModifier(BANKAI);
        member.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(BANKAI);
    }
}
