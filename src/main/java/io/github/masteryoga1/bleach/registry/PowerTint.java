package io.github.masteryoga1.bleach.registry;

import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;

/** The colour of a power and the colour of its core, which the mod's particles are drawn in. */
public record PowerTint(int colour, int core) {
    /** The rim of black reiatsu: a masked Visored's, or Tensa Zangetsu's. */
    public static final int BLOOD = 0xE0182C;
    /** What a Quincy's reishi and arrows glow in. */
    public static final PowerTint REISHI = of(0x3FA9FF);
    /** The black reiatsu, with a red rim. */
    public static final PowerTint BLACK = black(BLOOD);
    /** What a step leaves behind. */
    public static final PowerTint STEP = of(0xB9D3F2);
    /** What a Hollow's or an Arrancar's step leaves behind. */
    public static final PowerTint SONIDO = black(0x8E9A86);

    private static final float CORE_LIGHT = 0.62F;
    private static final int CORE_BLACK = 0x07040A;

    /** This colour, with a core nearly white. A pale colour's rim is deepened, or it could not be told from the core. */
    public static PowerTint of(int colour) {
        int red = colour >> 16 & 0xFF, green = colour >> 8 & 0xFF, blue = colour & 0xFF;
        int most = Math.max(red, Math.max(green, blue)), least = Math.min(red, Math.min(green, blue));
        float deeper = most == least ? 1.0F : Math.clamp(0.66F * most / (most - least), 1.0F, 2.6F);
        int rim = FastColor.ARGB32.color(0, deepened(red, most, deeper), deepened(green, most, deeper), deepened(blue, most, deeper));
        return new PowerTint(rim, FastColor.ARGB32.lerp(CORE_LIGHT, rim, 0xFFFFFF) & 0xFFFFFF);
    }

    private static int deepened(int part, int most, float deeper) {
        return Math.max(0, Math.round(most - (most - part) * deeper));
    }

    /** Black, with a rim of this colour. */
    public static PowerTint black(int rim) {
        return new PowerTint(rim & 0xFFFFFF, CORE_BLACK);
    }

    /** What this zanpakutō's power looks like: its spirit's colour, but black in Tensa Zangetsu. */
    public static PowerTint blade(ItemStack blade) {
        return BankaiLook.of(blade) == BankaiLook.TENSA_ZANGETSU ? BLACK : of(ZanpakutoItem.blade(blade).colour());
    }

    public PowerParticle wisp(float size, int life) {
        return of(ModParticles.WISP.get(), size, life);
    }

    public PowerParticle glow(float size, int life) {
        return of(ModParticles.GLOW.get(), size, life);
    }

    public PowerParticle spark(float size, int life) {
        return of(ModParticles.SPARK.get(), size, life);
    }

    public PowerParticle ring(float radius, int life) {
        return of(ModParticles.RING.get(), radius, life);
    }

    public PowerParticle slash(float size, int life) {
        return of(ModParticles.SLASH.get(), size, life);
    }

    public PowerParticle bolt(float width, int life) {
        return of(ModParticles.BOLT.get(), width, life);
    }

    public PowerParticle fist(float size, int life) {
        return of(ModParticles.FIST.get(), size, life);
    }

    public PowerParticle star(float size, int life) {
        return of(ModParticles.STAR.get(), size, life);
    }

    /** A bone of this colour, so tall: its light side is the core's. */
    public static PowerParticle spike(int bone, float tall, int life) {
        return new PowerTint(bone, FastColor.ARGB32.lerp(CORE_LIGHT, bone | 0xFF000000, 0xFFFFFFFF)).of(ModParticles.SPIKE.get(), tall / 2.0F, life);
    }

    public PowerParticle of(PowerParticle.Kind kind, float size, int life) {
        return new PowerParticle(kind, colour, core, size, life);
    }
}
