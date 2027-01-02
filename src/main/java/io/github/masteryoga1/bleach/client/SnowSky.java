package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.snow.SnowCourse;
import io.github.masteryoga1.bleach.snow.SnowGround;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The sky over Karakura Town on a snow day: flakes fall on the town, whatever the weather elsewhere, drawn as the game draws its own
 * snow, and the sky is pale. All of it fades with the distance from the town.
 */
public final class SnowSky {
    /** How far from the town the last of it is seen. */
    private static final float FADES = 40.0F;
    private static final Vec3 PALE = new Vec3(0.74, 0.79, 0.86);

    private SnowSky() {
    }

    /** How near somebody who looks from here is, 1 in the town and 0 far from it. */
    private static float near(SnowGround.Fall fall, double x, double z) {
        return Mth.clamp(1.0F - (fall.out(Mth.floor(x), Mth.floor(z)) - KarakuraPlan.MARGIN) / FADES, 0.0F, 1.0F);
    }

    private static float age(SnowGround.Fall fall, Level level, float partial) {
        return fall.age(level) + partial;
    }

    /** How hard it seems to rain or snow here: as hard as the world's weather, or as the town's snow if that is more. */
    public static float fall(ClientLevel level, float rain, float partial) {
        SnowGround.Fall fall = SnowGround.in(level);
        if (fall == null) {
            return rain;
        }
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        return Math.max(rain, near(fall, eye.x, eye.z) * SnowCourse.flakes(age(fall, level, partial)));
    }

    /** Whether the town's snow falls on this column. */
    public static boolean falls(int x, int z) {
        ClientLevel level = Minecraft.getInstance().level;
        SnowGround.Fall fall = level == null ? null : SnowGround.in(level);
        return fall != null && fall.out(x, z) <= SnowCourse.REACH && SnowCourse.flakes(fall.age(level)) > 0.0F;
    }

    /** What falls on this column, where the world's own weather has this. */
    public static Precipitation what(Precipitation own, int x, int z) {
        if (falls(x, z)) {
            return Precipitation.SNOW;
        }
        ClientLevel level = Minecraft.getInstance().level;
        // It is fair but for the town's snow, which does not fall here.
        return level != null && level.getRainLevel(1.0F) <= 0.0F && SnowGround.in(level) != null ? Precipitation.NONE : own;
    }

    /** This colour of the sky, paler by as much as it snows. */
    public static Vec3 pale(ClientLevel level, Vec3 colour, float partial, float most) {
        SnowGround.Fall fall = SnowGround.in(level);
        if (fall == null) {
            return colour;
        }
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        float much = most * near(fall, eye.x, eye.z) * SnowCourse.gloom(age(fall, level, partial));
        float light = Mth.clamp(Mth.cos(level.getTimeOfDay(partial) * Mth.TWO_PI) * 2.0F + 0.5F, 0.06F, 1.0F);
        return much <= 0.0F ? colour : colour.lerp(PALE.scale(light), much);
    }

    static void onFog(ViewportEvent.ComputeFogColor event) {
        // For who can hardly see it stays black.
        if (event.getCamera().getEntity() instanceof LivingEntity eye && (eye.hasEffect(MobEffects.BLINDNESS) || eye.hasEffect(MobEffects.DARKNESS))) {
            return;
        }
        if (event.getCamera().getEntity() != null && event.getCamera().getEntity().level() instanceof ClientLevel level && SnowGround.in(level) != null && !event.getCamera().getBlockAtCamera().liquid()) {
            Vec3 colour = pale(level, new Vec3(event.getRed(), event.getGreen(), event.getBlue()), (float) event.getPartialTick(), 0.8F);
            event.setRed((float) colour.x);
            event.setGreen((float) colour.y);
            event.setBlue((float) colour.z);
        }
    }
}
