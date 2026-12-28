package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.EspadaCreature;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.Pesquisa;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.Sensing;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for spiritual sensing: whom the Sense key feels, from how far, as what, and what a press costs. Those that feel for
 * souls are in a batch of their own, as they reach past this structure into any test beside it.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SensingTests {
    private static final Vec3 HERE = new Vec3(8.5, 2.0, 2.5);

    private SensingTests() {
    }

    /** A mock living Human or other soul in survival, of this much maximum reiryoku, so many blocks south of the one that feels. */
    private static Player soul(GameTestHelper helper, SoulState state, float maxReiryoku, double off) {
        return HollowPlayerTests.soulPlayer(helper, GameType.SURVIVAL, state, maxReiryoku, HERE.add(0.0, 0.0, off));
    }

    /** Fails unless this soul feels that one so far off, and no further. */
    private static void feltFrom(GameTestHelper helper, Player player, Player target, double blocks, String who) {
        long now = HollowPlayerTests.now(helper);
        // From its feet to the nearest face of the other's box, 0.3 before its middle.
        for (double off : new double[] {blocks - 0.5, blocks + 0.5}) {
            Vec3 at = helper.absoluteVec(HERE.add(0.0, 0.0, off + 0.3));
            target.moveTo(at.x, at.y, at.z);
            helper.assertTrue(Sensing.senses(player, target, now) == off < blocks,
                    who + (off < blocks ? " is not" : " is") + " felt from " + off + " blocks");
        }
    }

    /**
     * Through stone a Human feels a creature of each of five kinds, each as what it is, and no cow; through Sekkiseki it feels none. It is
     * told each kind once, and how the strongest stands.
     */
    @GameTest(template = "field", batch = "sensing")
    public static void aSoulFeelsEachKindThroughWalls(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player human = soul(helper, SoulState.HUMAN, 400.0F, 0.0);
        Map<SoulKind, Mob> placed = new EnumMap<>(SoulKind.class);
        placed.put(SoulKind.SOUL, HollowPlayerTests.placed(helper, ModEntities.PLUS.get(), 2, 11));
        placed.put(SoulKind.HOLLOW, HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 5, 11));
        placed.put(SoulKind.ARRANCAR, HollowPlayerTests.placed(helper, ModEntities.ARRANCAR.get(), 8, 11));
        placed.put(SoulKind.SHINIGAMI, HollowPlayerTests.placed(helper, ModEntities.DUTY_SHINIGAMI.get(), 11, 11));
        placed.put(SoulKind.QUINCY, HollowPlayerTests.placed(helper, ModEntities.QUINCY_HUNTER.get(), 13, 11));
        Mob cow = HollowPlayerTests.placed(helper, EntityType.COW, 9, 4);
        for (var wall : List.of(Blocks.STONE, ModBlocks.SEKKISEKI.get())) {
            for (int x = 0; x < 16; x++) {
                for (int y = 2; y <= 6; y++) {
                    helper.setBlock(x, y, 7, wall);
                }
            }
            List<LivingEntity> sensed = Sensing.sense(human, now).sensed();
            helper.assertFalse(sensed.contains(cow), "it felt a cow");
            placed.forEach((kind, mob) -> helper.assertTrue(sensed.contains(mob) == (wall == Blocks.STONE)
                    && SoulKind.of(mob) == kind, "through " + wall + " it felt " + sensed + ", and " + mob + " as " + SoulKind.of(mob)));
        }
        Mob strongest = placed.get(SoulKind.ARRANCAR);
        Pesquisa.Reading reading = new Pesquisa.Reading(24.0, List.copyOf(placed.values()), strongest, 1_000.0F);
        Component told = Sensing.describe(human, reading);
        String line = told.getString();
        helper.assertTrue(GateTests.says(told, "message.bleach.sensing.found", -1) && line.startsWith(
                        "Arrancar, Hollow, Shinigami, Quincy, Soul. Strongest 10 blocks") && line.endsWith(", far stronger"),
                "it was told: " + line);
        Mob plus = placed.get(SoulKind.SOUL);
        line = Sensing.describe(human, new Pesquisa.Reading(24.0, List.of(plus, plus), plus, 12.0F)).getString();
        helper.assertTrue(line.startsWith("Soul ×2. Strongest 10 blocks"), "of two souls it was told: " + line);
        placed.values().forEach(Entity::discard);
        cow.discard();
        helper.succeed();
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
                helper.assertTrue(SoulKind.of(soul(helper, state, 100.0F, 0.0)) == kind, state + " does not feel like " + kind));
        helper.assertTrue(SoulKind.of(ArrancarTests.arrancar(helper, HollowTier.ADJUCHAS, 400.0F, HERE)) == SoulKind.ARRANCAR,
                "an Arrancar does not feel like one");
        Player human = soul(helper, SoulState.HUMAN, 100.0F, 0.0);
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

    /**
     * It feels 24 blocks off, half a block more a level and at most 64; twice as far one far stronger, or whose reiatsu is let
     * loose, sneaking or not; half as far one that sneaks, however strong. A Pesquisa feels the far stronger from twice
     * its 32 too, sneaking or not.
     */
    @GameTest(template = "field", batch = "sensing")
    public static void reiatsuLetLooseIsFeltFurtherAndHeldInLess(GameTestHelper helper) {
        Player player = soul(helper, SoulState.SHINIGAMI, 100.0F, 0.0);
        SoulData data = SoulLogic.get(player);
        Player equal = soul(helper, SoulState.HUMAN, 100.0F, 5.0);
        feltFrom(helper, player, equal, 24.0, "an equal");
        equal.setShiftKeyDown(true);
        feltFrom(helper, player, equal, 12.0, "an equal that sneaks");
        SoulLogic.get(equal).setReiatsuReleased(true);
        feltFrom(helper, player, equal, 48.0, "an equal that sneaks with its reiatsu let loose");
        Player captain = soul(helper, SoulState.SHINIGAMI, 201.0F, 5.0);
        feltFrom(helper, player, captain, 48.0, "a far stronger soul");
        captain.setShiftKeyDown(true);
        feltFrom(helper, player, captain, 12.0, "a far stronger soul that sneaks");
        data.setLevel(Stat.REIATSU_CONTROL, 20);
        HollowPlayerTests.assertClose(helper, Sensing.range(data), 34.0, "the reach at Reiatsu Control 20");
        data.setLevel(Stat.REIATSU_CONTROL, 100);
        HollowPlayerTests.assertClose(helper, Sensing.range(data), 64.0, "the reach at Reiatsu Control 100");

        Player caster = ArrancarTests.arrancar(helper, HollowTier.VASTO_LORDE, 400.0F, HERE);
        for (int off : new int[] {31, 33, 63, 65}) {
            Vec3 at = helper.absoluteVec(HERE.add(0.0, 0.0, off + 0.3));
            captain.moveTo(at.x, at.y, at.z);
            for (float strength : new float[] {201.0F, 801.0F}) {
                SoulLogic.get(captain).setMaxReiryoku(strength);
                helper.assertTrue(Pesquisa.senses(caster, captain, HollowPlayerTests.now(helper))
                        == off < (strength > 800.0F ? 64 : 32), "a Pesquisa at 400 got one of " + strength + ", " + off + " off, wrong");
            }
        }
        helper.succeed();
    }

    /**
     * A press takes 3% of the reiryoku, trains Reiatsu Control and gives the advancement if it feels anyone, and the next waits
     * ten seconds. One without the reiryoku, unaware or in a gigai is refused and pays nothing. An Arrancar's press begins
     * its Pesquisa, and letting go ends it.
     */
    @GameTest(template = "field", batch = "sensing", timeoutTicks = 40)
    public static void aPressCostsAndWaits(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        ServerPlayer human = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 100.0F));
        SoulData data = SoulLogic.get(human);
        AdvancementHolder earned = helper.getLevel().getServer().getAdvancements().get(BleachMod.id("sensed"));
        helper.assertTrue(earned != null, "the advancement did not load");
        Mob plus = HollowPlayerTests.placed(helper, ModEntities.PLUS.get(), 12, 12);
        Sensing.onKey(human, true);
        helper.assertTrue(data.xp(Stat.REIATSU_CONTROL) == 2 && human.getAdvancements().getOrStartProgress(earned).isDone(),
                "a press that felt a Plus trained " + data.xp(Stat.REIATSU_CONTROL) + ", or gave no advancement");
        HollowPlayerTests.assertClose(helper, data.reiryoku(), 97.0, "the reiryoku after a press");
        helper.assertTrue(Sensing.press(human, data, now + 199L) == Sensing.Refusal.COOLDOWN, "the next did not wait");
        plus.discard();
        helper.assertTrue(Sensing.press(human, data, now + 200L) == null, "the next was refused after its wait");
        data.setReiryoku(3.0F);
        helper.assertTrue(Sensing.press(human, data, now + 400L) == Sensing.Refusal.TOO_WEAK, "it felt with 3 reiryoku");

        Player unaware = soul(helper, SoulState.HUMAN, 5.0F, 0.0);
        helper.assertTrue(Sensing.press(unaware, SoulLogic.get(unaware), now) == Sensing.Refusal.UNAWARE
                && SoulLogic.get(unaware).reiryoku() == 5.0F, "an unaware Human felt for souls");
        Player hidden = soul(helper, SoulState.SHINIGAMI, 100.0F, 0.0);
        SoulLogic.get(hidden).setBody(BodyRecord.WORN);
        helper.assertTrue(Sensing.press(hidden, SoulLogic.get(hidden), now) == Sensing.Refusal.GIGAI
                && !Sensing.senses(human, hidden, now), "one in a gigai felt for souls, or was felt");

        Player arrancar = ArrancarTests.arrancar(helper, HollowTier.ADJUCHAS, 400.0F, HERE);
        Sensing.onKey(arrancar, true);
        helper.assertTrue(Pesquisa.focusing(SoulLogic.get(arrancar)), "an Arrancar's Sense key began no Pesquisa");
        Sensing.onKey(arrancar, false);
        helper.assertFalse(Pesquisa.focusing(SoulLogic.get(arrancar)), "letting go did not end it");
        helper.succeed();
    }
}
