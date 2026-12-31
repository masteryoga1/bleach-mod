package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.soul.DevourEvents;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowMutation;
import io.github.masteryoga1.bleach.soul.HollowMutations;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the body parts a Hollow player grows from the Hollows it devours: how they are earned, worn, saved and lost,
 * when they sleep, and what each does. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HollowMutationTests {
    private static final float EPSILON = 1.0E-3F;
    private static final Vec3 SPOT = new Vec3(8.5, 2.0, 8.5);

    private HollowMutationTests() {
    }

    /** A mock Hollow in survival with these parts grown, each worn if its place is free. */
    private static Player hollow(GameTestHelper helper, Vec3 at, HollowMutation... parts) {
        Player player = HollowPlayerTests.soulPlayer(helper, GameType.SURVIVAL, SoulState.HOLLOW, 100.0F, at);
        HollowBody.ensureHunger(SoulLogic.get(player));
        for (HollowMutation part : parts) {
            HollowMutations.grow(player, SoulLogic.get(player), part);
        }
        HollowBody.reconcile(player, SoulLogic.get(player));
        player.setHealth(player.getMaxHealth());
        return player;
    }

    private static HollowProgress.Mutations own(Player player) {
        return SoulLogic.get(player).hollow().mutations();
    }

    private static void devour(Player player, HollowKind kind, int times) {
        for (int i = 0; i < times; i++) {
            DevourEvents.reward(player, SoulLogic.get(player), new DevourLogic.Meal(DevourLogic.Prey.HOLLOW, kind, 10.0F, 5.0F,
                    1, 0, true), player.level().getGameTime());
        }
    }

    /**
     * The fifth Hollow of a kind grows its part, worn at once; another part for the same place waits to be chosen, and
     * takes the first one's place. It is all saved, a kind that gives nothing gives nothing, and purification takes it all.
     */
    @GameTest(template = "empty")
    public static void devouringAKindGrowsItsPart(GameTestHelper helper) {
        Player player = hollow(helper, new Vec3(1.5, 2.0, 1.5));
        SoulData data = SoulLogic.get(player);
        int needed = HollowMutations.needed();
        devour(player, HollowKind.SPIDER, needed - 1);
        devour(player, HollowKind.GILLIAN, needed);
        helper.assertTrue(own(player).earned().isEmpty() && own(player).fed(HollowKind.SPIDER) == needed - 1,
                "a part grew too soon: " + own(player));
        devour(player, HollowKind.SPIDER, 1);
        helper.assertTrue(own(player).wears(HollowMutation.SPIDER_LEGS), "no legs after " + needed + " spiders");
        devour(player, HollowKind.HOUND, needed);
        helper.assertTrue(own(player).has(HollowMutation.HOUND_LEGS) && !own(player).wears(HollowMutation.HOUND_LEGS),
                "the second pair of legs took the first's place unasked");
        helper.assertTrue(HollowMutations.wear(player, data, HollowMutation.HOUND_LEGS, true)
                        && own(player).worn().equals(Set.of(HollowMutation.HOUND_LEGS)), "the chosen legs are not worn alone");
        helper.assertFalse(HollowMutations.wear(player, data, HollowMutation.WINGS, true), "it put on wings it never grew");
        // The Body page's clicks: on, away, and what no page would send.
        HollowMutations.pick(player, data, HollowMutation.SPIDER_LEGS.ordinal());
        helper.assertTrue(own(player).worn().equals(Set.of(HollowMutation.SPIDER_LEGS)), "a click did not change the legs");
        for (int number : new int[] {HollowMutation.SPIDER_LEGS.ordinal(), HollowMutation.WINGS.ordinal(), -1, 99}) {
            HollowMutations.pick(player, data, number);
        }
        helper.assertTrue(own(player).worn().isEmpty(), "after the clicks it wears " + own(player).worn());
        var tag = HollowProgress.CODEC.encodeStart(NbtOps.INSTANCE, data.hollow()).getOrThrow();
        helper.assertTrue(HollowProgress.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow().equals(data.hollow()),
                "the parts were not saved");
        // A save from before the parts: what it ate counts, but for the last bite, and one more grows the part. One since is kept as it is.
        CompoundTag old = ((CompoundTag) tag).copy();
        old.remove("mutations");
        HollowProgress before = HollowProgress.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow();
        int eaten = data.hollow().hollows(HollowKind.SPIDER);
        helper.assertTrue(eaten >= 5 && before.mutations().fed(HollowKind.SPIDER) == 4 && before.mutations().earned().isEmpty()
                && before.withMutations(data.hollow().mutations()).equals(data.hollow()), "of " + eaten
                + " spiders eaten before there were parts " + before.mutations() + " count");
        HollowProgress none = data.hollow().withMutations(HollowProgress.Mutations.NONE);
        helper.assertTrue(HollowProgress.CODEC.parse(NbtOps.INSTANCE, HollowProgress.CODEC.encodeStart(NbtOps.INSTANCE, none)
                .getOrThrow()).getOrThrow().equals(none), "a soul with no parts was given meals");
        HollowProgress.Mutations unsound = new HollowProgress.Mutations(Map.of(), Set.of(HollowMutation.SPIDER_LEGS,
                HollowMutation.HOUND_LEGS), Set.of(HollowMutation.values()), HollowProgress.NEVER);
        helper.assertTrue(unsound.worn().equals(Set.of(HollowMutation.SPIDER_LEGS)), "it wears " + unsound.worn());
        int climbed = data.hollow().evolution().tierHollows();
        devour(player, HollowKind.LIZARD, 1);
        helper.assertTrue(own(player).fed(HollowKind.LIZARD) == 1 && data.hollow().evolution().tierHollows() == climbed,
                "a lizard is a step on the road as a Menos");
        HollowBody.purify(data);
        helper.assertTrue(own(player).equals(HollowProgress.Mutations.NONE), "a purified soul kept its parts");
        helper.succeed();
    }

    /** A Gillian that grows a part, asleep until it rises, is told so with it; an Adjuchas is not. */
    @GameTest(template = "empty")
    public static void aGillianIsToldThatItsNewPartSleeps(GameTestHelper helper) {
        for (HollowTier tier : new HollowTier[] {HollowTier.GILLIAN, HollowTier.ADJUCHAS}) {
            List<Component> told = new ArrayList<>();
            Player menos = NamedEspadaSupport.soul(helper.getLevel(), GameType.SURVIVAL, SoulState.HOLLOW, 500.0F,
                    helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)), told);
            SoulLogic.get(menos).setTier(PowerPath.HOLLOW, tier.tier());
            for (HollowMutation part : new HollowMutation[] {HollowMutation.SPIDER_LEGS, HollowMutation.HOUND_LEGS}) {
                told.clear();
                HollowMutations.grow(menos, SoulLogic.get(menos), part);
                helper.assertTrue(told.size() == 1 && GateTests.says(told.getFirst(), "message.bleach.mutation.asleep", -1)
                        == (tier == HollowTier.GILLIAN), tier + " with new " + part + " was told " + told);
            }
        }
        helper.succeed();
    }

    /** The shell armours, the hound's legs quicken and the fists sharpen; a Gillian's sleep, and are not seen. */
    @GameTest(template = "empty")
    public static void partsChangeTheBodyAndSleepInAGillian(GameTestHelper helper) {
        Vec3 at = new Vec3(1.5, 2.0, 1.5);
        Player plain = hollow(helper, at);
        Player grown = hollow(helper, at, HollowMutation.CARAPACE, HollowMutation.HOUND_LEGS, HollowMutation.FISTS,
                HollowMutation.FEELERS);
        SoulData data = SoulLogic.get(grown);
        double shell = grown.getAttributeValue(Attributes.ARMOR) - plain.getAttributeValue(Attributes.ARMOR);
        helper.assertTrue(Math.abs(shell - BleachConfig.get(BleachConfig.CARAPACE_ARMOR)) < EPSILON, "the shell gives " + shell);
        double speed = grown.getAttributeValue(Attributes.MOVEMENT_SPEED) / plain.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(Math.abs(speed - 1.0 - BleachConfig.get(BleachConfig.HOUND_LEGS_SPEED)) < EPSILON,
                "the legs run at " + speed);
        float claws = HollowPlayerLogic.clawBonus(data) / HollowPlayerLogic.clawBonus(SoulLogic.get(plain));
        helper.assertTrue(Math.abs(claws - BleachConfig.get(BleachConfig.FISTS_MULTIPLIER)) < EPSILON, "the fists strike " + claws);
        HollowBody.setSatiety(data, 100.0F);
        HollowBody.setSatiety(SoulLogic.get(plain), 100.0F);
        helper.assertTrue(HollowBody.scentRange(SoulLogic.get(plain)) == 0.0 && HollowBody.scentRange(data)
                == 2.0 * BleachConfig.get(BleachConfig.SCENT_RANGE), "well fed, the feelers smell " + HollowBody.scentRange(data));
        long now = grown.level().getGameTime();
        helper.assertTrue((HollowPlayerLogic.hollowLook(data, now) & HollowMutation.LOOK_MASK) != 0, "its parts are not seen");
        data.setTier(PowerPath.HOLLOW, HollowTier.GILLIAN.tier());
        HollowBody.reconcile(grown, data);
        helper.assertTrue((HollowPlayerLogic.hollowLook(data, now) & HollowMutation.LOOK_MASK) == 0
                && !HollowMutations.out(grown, HollowMutation.CARAPACE)
                && grown.getAttribute(Attributes.ARMOR).getModifier(HollowMutations.CARAPACE_ID) == null,
                "a Gillian's parts are awake");
        SoulLogic.changeState(data, SoulState.RUKONGAI);
        HollowBody.reconcile(grown, data);
        helper.assertTrue(grown.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(HollowMutations.HOUND_ID) == null,
                "no longer a Hollow, it runs on a hound's legs");
        helper.succeed();
    }

    /** Claws poison with a serpent's tail, on which no poison takes; a shell's spines hurt the hand that strikes it. */
    @GameTest(template = "field")
    public static void theVenomTailPoisonsAndTheShellPricks(GameTestHelper helper) {
        Player player = hollow(helper, SPOT, HollowMutation.VENOM_TAIL, HollowMutation.CARAPACE);
        Cow cow = HollowPlayerTests.placed(helper, EntityType.COW, 8, 10);
        cow.hurt(player.damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(cow.hasEffect(MobEffects.POISON), "the claws did not poison");
        helper.assertFalse(player.addEffect(new MobEffectInstance(MobEffects.POISON, 100)) || player.hasEffect(MobEffects.POISON),
                "poison took in a serpent's tail");
        Husk husk = HollowPlayerTests.placed(helper, EntityType.HUSK, 8, 7);
        player.hurt(husk.damageSources().mobAttack(husk), 4.0F);
        float pricked = husk.getMaxHealth() - husk.getHealth();
        helper.assertTrue(pricked > 0.0F, "the spines did not prick");
        Husk far = HollowPlayerTests.placed(helper, EntityType.HUSK, 8, 1);
        player.invulnerableTime = 0;
        player.hurt(far.damageSources().mobAttack(far), 4.0F);
        helper.assertTrue(far.getHealth() == far.getMaxHealth(), "the spines pricked one far off");
        helper.succeed();
    }

    /** A blow that would leave it near death is halved as the tail comes off; the next one is not, till it has grown back. */
    @GameTest(template = "field")
    public static void theLizardTailComesOffOnce(GameTestHelper helper) {
        Husk husk = HollowPlayerTests.placed(helper, EntityType.HUSK, 8, 7);
        Player plain = hollow(helper, SPOT);
        Player tailed = hollow(helper, SPOT, HollowMutation.CAST_TAIL);
        float[] lost = new float[4];
        Player[] order = {plain, tailed, tailed, tailed};
        long now = helper.getLevel().getGameTime();
        for (int i = 0; i < order.length; i++) {
            Player player = order[i];
            if (i == 3) {
                // Two blows on, long enough has passed.
                SoulData data = SoulLogic.get(player);
                data.setHollow(data.hollow().withMutations(own(player).withTailReadyAt(now)));
            }
            player.setHealth(player.getMaxHealth() * 0.4F);
            player.invulnerableTime = 0;
            float before = player.getHealth();
            player.hurt(husk.damageSources().mobAttack(husk), 6.0F);
            lost[i] = before - player.getHealth();
            boolean shown = (HollowPlayerLogic.hollowLook(SoulLogic.get(player), now) & HollowMutation.CAST_TAIL.lookBit()) != 0;
            helper.assertFalse(shown, "blow " + i + " left its tail on");
        }
        helper.assertTrue(lost[0] > 0.0F && Math.abs(lost[1] - lost[0] * 0.5F) < EPSILON,
                "a plain Hollow lost " + lost[0] + ", one with a tail " + lost[1]);
        helper.assertTrue(Math.abs(lost[2] - lost[0]) < EPSILON, "with its tail gone it lost " + lost[2]);
        helper.assertTrue(Math.abs(lost[3] - lost[1]) < EPSILON, "with its tail grown back it lost " + lost[3]);
        helper.assertTrue(tailed.hasEffect(MobEffects.MOVEMENT_SPEED), "it does not bolt");
        helper.succeed();
    }

    /**
     * No fall harms it with a bat's wings; sneaking as it lands on a Brute's fists, it strikes all about with a share of its
     * whole blow, though none behind a wall, and rests between.
     */
    @GameTest(template = "field")
    public static void wingsCatchAFallAndFistsSlam(GameTestHelper helper) {
        Player plain = hollow(helper, SPOT);
        Player winged = hollow(helper, SPOT, HollowMutation.WINGS);
        plain.causeFallDamage(20.0F, 1.0F, plain.damageSources().fall());
        winged.causeFallDamage(20.0F, 1.0F, winged.damageSources().fall());
        helper.assertTrue(plain.getHealth() < plain.getMaxHealth() && winged.getHealth() == winged.getMaxHealth(),
                "after the fall the plain one has " + plain.getHealth() + " and the winged one " + winged.getHealth());
        Player fists = hollow(helper, SPOT, HollowMutation.FISTS, HollowMutation.VENOM_TAIL);
        SoulLogic.get(fists).setLevel(Stat.HAKUDA, 40);
        Cow near = HollowPlayerTests.placed(helper, EntityType.COW, 8, 10), far = HollowPlayerTests.placed(helper, EntityType.COW, 8, 14);
        Cow walled = HollowPlayerTests.placed(helper, EntityType.COW, 5, 8);
        near.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
        near.setHealth(100.0F);
        for (int y = 2; y < 5; y++) {
            helper.setBlock(7, y, 8, Blocks.STONE);
        }
        fists.causeFallDamage(4.0F, 1.0F, fists.damageSources().fall());
        helper.assertTrue(near.getHealth() == near.getMaxHealth(), "it slams without sneaking");
        fists.setShiftKeyDown(true);
        fists.causeFallDamage(4.0F, 1.0F, fists.damageSources().fall());
        helper.assertTrue(near.getHealth() < near.getMaxHealth() && far.getHealth() == far.getMaxHealth(),
                "after the slam the near cow has " + near.getHealth() + " and the far one " + far.getHealth());
        double blow = fists.getAttributeValue(Attributes.ATTACK_DAMAGE) + SoulLogic.hakudaBonus(SoulLogic.get(fists));
        helper.assertTrue(Math.abs(100.0 - near.getHealth() - blow * BleachConfig.get(BleachConfig.FISTS_SLAM_SHARE)) < 0.01,
                "a blow of " + blow + " slammed for " + (100.0F - near.getHealth()));
        helper.assertTrue(walled.getHealth() == walled.getMaxHealth() && !near.hasEffect(MobEffects.POISON),
                "the slam goes through a wall, or poisons");
        Cow next = HollowPlayerTests.placed(helper, EntityType.COW, 10, 8);
        fists.causeFallDamage(4.0F, 1.0F, fists.damageSources().fall());
        helper.assertTrue(next.getHealth() == next.getMaxHealth(), "it slams again at once");
        helper.succeed();
    }

    /** A spider's legs climb the wall it walks into, and cling to it sneaking; not one it only brushes, nor thin air. */
    @GameTest(template = "field")
    public static void spiderLegsClimbTheWallAhead(GameTestHelper helper) {
        helper.setBlock(8, 2, 9, Blocks.STONE);
        helper.setBlock(8, 3, 9, Blocks.STONE);
        // Facing south, its box a hair from the wall.
        Vec3 at = new Vec3(8.5, 2.0, 8.69);
        Player climber = hollow(helper, at, HollowMutation.SPIDER_LEGS);
        Player plain = hollow(helper, at);
        climber.horizontalCollision = true;
        plain.horizontalCollision = true;
        helper.assertTrue(climber.onClimbable() && !plain.onClimbable(), "the wall is no ladder to it, or is to anyone");
        climber.setYRot(90.0F);
        helper.assertFalse(climber.onClimbable(), "it climbs a wall it only brushes");
        climber.setYRot(0.0F);
        climber.horizontalCollision = false;
        helper.assertFalse(climber.onClimbable(), "it climbs without walking into the wall");
        climber.setShiftKeyDown(true);
        climber.setOnGround(false);
        helper.assertTrue(climber.onClimbable(), "it does not cling to the wall");
        climber.moveTo(helper.absoluteVec(new Vec3(8.5, 2.0, 7.5)));
        helper.assertFalse(climber.onClimbable(), "it clings to thin air");
        helper.succeed();
    }
}
