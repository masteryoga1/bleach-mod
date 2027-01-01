package io.github.masteryoga1.bleach.registry;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.food.Meal;
import io.github.masteryoga1.bleach.food.MealEffect;
import io.github.masteryoga1.bleach.soul.AmorEffect;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.BrittleEffect;
import io.github.masteryoga1.bleach.soul.DollEffect;
import io.github.masteryoga1.bleach.soul.DoseEffect;
import io.github.masteryoga1.bleach.soul.FearEffect;
import io.github.masteryoga1.bleach.soul.GritzEffect;
import io.github.masteryoga1.bleach.soul.HushEffect;
import io.github.masteryoga1.bleach.soul.InvertedEffect;
import io.github.masteryoga1.bleach.soul.LiquidEffect;
import io.github.masteryoga1.bleach.soul.NumbEffect;
import io.github.masteryoga1.bleach.soul.OldFriendEffect;
import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.SaketsuEffect;
import io.github.masteryoga1.bleach.soul.SenselessEffect;
import io.github.masteryoga1.bleach.soul.ShadeEffect;
import io.github.masteryoga1.bleach.soul.WeightEffect;
import io.github.masteryoga1.bleach.soul.YearsEffect;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's mob effects. Their icons are in {@code textures/mob_effect} (the Bakudō effects have none: they are hidden,
 * see {@code BleachClient}).
 */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, BleachMod.MODID);

    /** Gritz, the Gintō spell that binds. See {@link GritzEffect}. */
    public static final DeferredHolder<MobEffect, GritzEffect> GRITZ = EFFECTS.register("gritz", GritzEffect::new);
    /** The arms bound behind the back by a Bakudō such as Sai: no blow, item or hand art. See {@link BakudoEffect}. */
    public static final DeferredHolder<MobEffect, BakudoEffect> BAKUDO_BOUND =
            EFFECTS.register("bakudo_bound", () -> new BakudoEffect(false));
    /** The body held where it stands by a Bakudō such as Hainawa, the arms left free. See {@link BakudoEffect}. */
    public static final DeferredHolder<MobEffect, BakudoEffect> BAKUDO_HELD =
            EFFECTS.register("bakudo_held", () -> new BakudoEffect(true));
    /** The leg one of Zommari's eyes has taken, hidden as the binds are. See {@link AmorEffect}. */
    public static final DeferredHolder<MobEffect, AmorEffect> AMOR_LEG =
            EFFECTS.register("amor_leg", () -> new AmorEffect(false));
    /** The blade hand one of them has taken, hidden too. See {@link AmorEffect}. */
    public static final DeferredHolder<MobEffect, AmorEffect> AMOR_ARM =
            EFFECTS.register("amor_arm", () -> new AmorEffect(true));
    /** Baraggan's ring on one who stands in it, hidden too. See {@link HushEffect}. */
    public static final DeferredHolder<MobEffect, HushEffect> HUSH = EFFECTS.register("hush", HushEffect::new);
    /** No sense but touch, in the dome of Enma Kōrogi, hidden too: who has it sees enough of it. See {@link SenselessEffect}. */
    public static final DeferredHolder<MobEffect, SenselessEffect> SENSELESS =
            EFFECTS.register("senseless", SenselessEffect::new);
    /** The inverted world of Sakanade, hidden too: who is in it sees enough of it. See {@link InvertedEffect}. */
    public static final DeferredHolder<MobEffect, InvertedEffect> INVERTED = EFFECTS.register("inverted", InvertedEffect::new);
    /** Baraggan's years, one a level, shown to who carries them. See {@link YearsEffect}. */
    public static final DeferredHolder<MobEffect, YearsEffect> YEARS = EFFECTS.register("senescencia", YearsEffect::new);
    /** Hyōrinmaru's coats of rime, one a level, shown to who wears them. See {@link RimeEffect}. */
    public static final DeferredHolder<MobEffect, RimeEffect> RIME = EFFECTS.register("rime", RimeEffect::new);
    /** Wabisuke's weight, one a level, shown to who bears it. See {@link WeightEffect}. */
    public static final DeferredHolder<MobEffect, WeightEffect> WEIGHT = EFFECTS.register("weight", WeightEffect::new);
    /** The shadow a sword of a player's own making leaves, which makes blows softer. See {@link ShadeEffect}. */
    public static final DeferredHolder<MobEffect, ShadeEffect> SHADE = EFFECTS.register("shade", ShadeEffect::new);
    /** Äs Nödt's fear, one step a level, shown to who is afraid. See {@link FearEffect}. */
    public static final DeferredHolder<MobEffect, FearEffect> FEAR = EFFECTS.register("fear", FearEffect::new);
    /** Askin's Deathdealing, one step a level, shown to who bears it. See {@link DoseEffect}. */
    public static final DeferredHolder<MobEffect, DoseEffect> DOSE = EFFECTS.register("lethal_dose", DoseEffect::new);
    /** Bones that Gremmy has imagined to be cookies. See {@link BrittleEffect}. */
    public static final DeferredHolder<MobEffect, BrittleEffect> BRITTLE = EFFECTS.register("brittle", BrittleEffect::new);
    /** The legs or the arms Ashisogi Jizō has cut, each shown to who has lost the use of them. See {@link NumbEffect}. */
    public static final DeferredHolder<MobEffect, NumbEffect> NUMB_LEGS =
            EFFECTS.register("numb_legs", () -> new NumbEffect(false));
    public static final DeferredHolder<MobEffect, NumbEffect> NUMB_ARMS =
            EFFECTS.register("numb_arms", () -> new NumbEffect(true));

    /** A body Ashisogi Jizō has turned to liquid, shown to whose it is. See {@link LiquidEffect}. */
    public static final DeferredHolder<MobEffect, LiquidEffect> LIQUID = EFFECTS.register("liquid", LiquidEffect::new);

    /** A Saketsu and Hakusui pierced by Senka, shown to who bears it. See {@link SaketsuEffect}. */
    public static final DeferredHolder<MobEffect, SaketsuEffect> SAKETSU = EFFECTS.register("saketsu", SaketsuEffect::new);

    /** A body Riruka has stamped as cute, shown to whose it is. See {@link DollEffect}. */
    public static final DeferredHolder<MobEffect, DollEffect> DOLL = EFFECTS.register("doll", DollEffect::new);

    /** A soul that remembers Tsukishima as an old friend, shown to whose it is. See {@link OldFriendEffect}. */
    public static final DeferredHolder<MobEffect, OldFriendEffect> OLD_FRIEND = EFFECTS.register("old_friend", OldFriendEffect::new);

    /** What the mod's dishes do for who ate them, one at a time. See {@link Meal}. */
    public static final Map<Meal, DeferredHolder<MobEffect, MealEffect>> MEALS = new EnumMap<>(Meal.class);

    static {
        for (Meal meal : Meal.values()) {
            MEALS.put(meal, EFFECTS.register("meal_" + meal.getSerializedName(), () -> new MealEffect(meal)));
        }
    }

    private ModEffects() {
    }
}
