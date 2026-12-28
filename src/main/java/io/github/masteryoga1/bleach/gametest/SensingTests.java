package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.EspadaCreature;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what each soul feels like to one that senses it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SensingTests {
    private static final Vec3 HERE = new Vec3(8.5, 2.0, 2.5);

    private SensingTests() {
    }

    /** A mock soul in survival, of 100 maximum reiryoku. */
    private static Player soul(GameTestHelper helper, SoulState state) {
        return HollowPlayerTests.soulPlayer(helper, GameType.SURVIVAL, state, 100.0F, HERE);
    }

    /** Of all the creatures a soul can feel, only a Plus feels like a plain soul: a new one must be given its kind. */
    @GameTest(template = "empty")
    public static void everyCreatureHasItsKind(GameTestHelper helper) {
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if ((type.is(SoulLogic.SPIRITS) || type.is(SoulLogic.SPIRIT_SIGHTED))
                    && type.create(helper.getLevel()) instanceof LivingEntity each
                    && !(each instanceof EspadaCreature) && !(each instanceof LeftBody)) {
                helper.assertTrue((SoulKind.of(each) == SoulKind.SOUL) == (type == ModEntities.PLUS.get()),
                        type + " feels like " + SoulKind.of(each));
            }
        }
        helper.succeed();
    }

    /** What each kind of player feels like: of several powers the outermost, a mask above all. */
    @GameTest(template = "field")
    public static void aPlayerFeelsLikeWhatItIs(GameTestHelper helper) {
        Map.of(SoulState.HUMAN, SoulKind.HUMAN, SoulState.PLUS, SoulKind.SOUL, SoulState.RUKONGAI, SoulKind.SOUL,
                SoulState.SHINIGAMI, SoulKind.SHINIGAMI, SoulState.HOLLOW, SoulKind.HOLLOW).forEach((state, kind) ->
                helper.assertTrue(SoulKind.of(soul(helper, state)) == kind, state + " does not feel like " + kind));
        helper.assertTrue(SoulKind.of(ArrancarTests.arrancar(helper, HollowTier.ADJUCHAS, 400.0F, HERE)) == SoulKind.ARRANCAR,
                "an Arrancar does not feel like one");
        Player human = soul(helper, SoulState.HUMAN);
        SoulData data = SoulLogic.get(human);
        data.setTier(PowerPath.FULLBRING, 1);
        helper.assertTrue(SoulKind.of(human) == SoulKind.FULLBRINGER, "a Fullbringer feels like " + SoulKind.of(human));
        data.setTier(PowerPath.QUINCY, 1);
        helper.assertTrue(SoulKind.of(human) == SoulKind.QUINCY, "a Quincy feels like " + SoulKind.of(human));
        data.setTier(PowerPath.SHINIGAMI, 1);
        helper.assertTrue(SoulKind.of(human) == SoulKind.SHINIGAMI, "a Substitute feels like " + SoulKind.of(human));
        Player masked = VisoredHoldTests.masked(helper, 900.0F, 0L);
        helper.assertTrue(SoulKind.of(masked) == SoulKind.HOLLOW, "a masked Visored feels like " + SoulKind.of(masked));
        helper.succeed();
    }
}
