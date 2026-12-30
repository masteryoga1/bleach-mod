package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.VisoredMember.Person;
import io.github.masteryoga1.bleach.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * The mask of one of the Visored in a fight on their stage. With some of its health gone it puts it on, and is stronger and
 * faster and has a Cero for as long as it wears it. The blows it takes meanwhile crack the mask. Once that breaks, its wearer
 * stands there dazed for a moment, and blows do more to it. After a rest it puts it on again. Each of the eight has a trick
 * to it of its own.
 */
public final class WornMask {
    /** The share of its health at which it first puts it on, and the share of it in harm that breaks it. */
    public static final float ON_AT = 0.75F, HOLDS = 0.12F;
    /** How long it lasts, how long it rests between two, and how long it stands dazed once it breaks, in ticks. */
    public static final int LASTS = 500, REST = 300, DAZED = 70;
    /** What a blow does to it while it is dazed. */
    private static final float OPEN = 1.5F;
    /** What the mask adds to its blow and to its pace, and Shinji's to the harm of a Cero. */
    private static final double STRONGER = 0.25, FASTER = 0.2, SHINJIS_CERO = 1.35;
    private static final ResourceLocation MASK = BleachMod.id("worn_mask");
    private static final DustParticleOptions DARK = new DustParticleOptions(Vec3.fromRGB24(0x24101C).toVector3f(), 1.4F);

    private final VisoredMember member;
    private long endsAt, nextAt, openUntil;
    private float cracks;
    private boolean warded;

    WornMask(VisoredMember member) {
        this.member = member;
    }

    // ---- The trick each of them has to it ----

    /** Hers is back soonest. */
    private int rest() {
        return member.person() == Person.HIYORI ? REST / 2 : REST;
    }

    /** Rose's costs him the least, so it lasts longer, and Mashiro's never comes off by itself. */
    private int lasts() {
        return switch (member.person()) {
            case MASHIRO -> Integer.MAX_VALUE;
            case ROSE -> LASTS * 2;
            default -> LASTS;
        };
    }

    /** The harm it holds: Kensei's holds the most. */
    public float holds() {
        return member.getMaxHealth() * HOLDS * (member.person() == Person.KENSEI ? 1.6F : 1.0F);
    }

    private double stronger() {
        return member.person() == Person.LOVE ? STRONGER * 1.6 : STRONGER;
    }

    private double faster() {
        return member.person() == Person.LISA ? FASTER * 2.0 : FASTER;
    }

    /** What its Cero does, of any other's. */
    double cero() {
        return member.person() == Person.SHINJI ? SHINJIS_CERO : 1.0;
    }

    // ---- On and off ----

    void tick(ServerLevel level) {
        if (member.masked()) {
            if (now() >= endsAt) {
                off();
            } else if (member.tickCount % 3 == 0) {
                level.sendParticles(DARK, member.getX(), member.getY() + 1.0, member.getZ(), 2, 0.3, 0.6, 0.3, 0.0);
            }
        } else if (now() >= nextAt && !dazed() && !member.telling() && member.getHealth() <= member.getMaxHealth() * ON_AT) {
            on(level);
        }
    }

    /** It draws the mask over its face. */
    public void on(ServerLevel level) {
        member.setMasked(true);
        cracks = 0.0F;
        endsAt = now() + lasts();
        warded = member.person() == Person.HACHIGEN;
        add(member.getAttribute(Attributes.ATTACK_DAMAGE), stronger());
        add(member.getAttribute(Attributes.MOVEMENT_SPEED), faster());
        level.sendParticles(DARK, member.getX(), member.getEyeY(), member.getZ(), 50, 0.4, 0.5, 0.4, 0.0);
        level.playSound(null, member.blockPosition(), ModSounds.HOLLOW_MASK.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        show("on", ChatFormatting.RED);
    }

    private static void add(AttributeInstance to, double share) {
        to.addOrUpdateTransientModifier(new AttributeModifier(MASK, share, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Off it comes, and rests. */
    void off() {
        member.setMasked(false);
        member.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(MASK);
        member.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(MASK);
        nextAt = now() + rest();
    }

    private void breaks(ServerLevel level) {
        off();
        openUntil = now() + DAZED;
        nextAt += DAZED;
        level.sendParticles(ParticleTypes.WHITE_ASH, member.getX(), member.getEyeY(), member.getZ(), 80, 0.4, 0.4, 0.4, 0.1);
        level.sendParticles(ParticleTypes.CRIT, member.getX(), member.getEyeY(), member.getZ(), 40, 0.3, 0.3, 0.3, 0.4);
        level.playSound(null, member.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0F, 0.7F);
        show("broken", ChatFormatting.GREEN);
    }

    private void show(String line, ChatFormatting colour) {
        XcutionStyle.show(member.foe(), Component.translatable(member.stageWords() + line).withStyle(colour),
                Component.translatable(member.stageWords() + line + ".under"), 40);
    }

    // ---- Blows ----

    /** Whether it stands there and does nothing, its mask just broken. */
    public boolean dazed() {
        return now() < openUntil;
    }

    /** Whether this blow of its foe's does nothing: Hachigen has a barrier over his mask as he puts it on, for one. */
    boolean wards(ServerLevel level) {
        if (!warded || !member.masked()) {
            return false;
        }
        warded = false;
        level.sendParticles(ParticleTypes.END_ROD, member.getX(), member.getY() + 1.2, member.getZ(), 40, 0.7, 0.9, 0.7, 0.02);
        level.playSound(null, member.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.5F, 1.2F);
        return true;
    }

    /** What a blow of its foe's that would do this much does to it. */
    float taken(float harm) {
        return dazed() ? harm * OPEN : harm;
    }

    /** Its foe has struck it, and this much of its health is gone. */
    void struck(ServerLevel level, float lost) {
        if (!member.masked() || member.beaten() || member.foe() == null) {
            return;
        }
        cracks += lost;
        if (cracks >= holds()) {
            breaks(level);
        } else {
            level.playSound(null, member.blockPosition(), SoundEvents.CALCITE_BREAK, SoundSource.PLAYERS, 1.2F, 1.0F);
        }
    }

    /** What stands by its name over its health: how whole the mask is, or that it is broken. */
    Component named(Component name) {
        if (dazed()) {
            return Component.translatable("bossbar.bleach.visored.dazed", name);
        }
        int whole = Mth.clamp((int) Math.ceil(5.0F * (1.0F - cracks / holds())), 1, 5);
        return member.masked() ? Component.translatable("bossbar.bleach.visored.masked", name, XcutionStyle.marks(whole)) : name;
    }

    private long now() {
        return member.level().getGameTime();
    }
}
