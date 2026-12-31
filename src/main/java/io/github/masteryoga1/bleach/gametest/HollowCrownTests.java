package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.DevourEvents;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowCero;
import io.github.masteryoga1.bleach.soul.HollowCrown;
import io.github.masteryoga1.bleach.soul.HollowKey;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.HollowPack;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowPowers;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.MenosEvolution;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.Regrowth;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the crown of Hueco Mundo and its Cero ({@link HollowCrown}). */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HollowCrownTests {
    private static final Vec3 SPOT = new Vec3(8.5, 2.0, 3.5);

    private HollowCrownTests() {
    }

    private static ServerPlayer lorde(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, SPOT);
        SoulData data = ShinigamiTests.soul(SoulState.HOLLOW, 900.0F);
        data.setTier(PowerPath.HOLLOW, HollowTier.VASTO_LORDE.tier());
        data.setHollow(data.hollow().withEvolution(data.hollow().evolution().startedAt(HollowTier.VASTO_LORDE.tier())));
        player.setData(SoulAttachments.SOUL, data);
        HollowBody.setSatiety(data, 90.0F);
        HollowBody.reconcile(player, data);
        player.setHealth(player.getMaxHealth());
        data.setReiryoku(data.maxReiryoku());
        return player;
    }

    private static SoulData soul(ServerPlayer player) {
        return player.getData(SoulAttachments.SOUL);
    }

    /** It takes the meals, one of its own kind among them, and the old king's fall; then the crown is there for good, but sleeps in any lesser form. */
    @GameTest(template = "field")
    public static void aVastoLordeWinsTheCrown(GameTestHelper helper) {
        ServerPlayer player = lorde(helper);
        SoulData data = soul(player);
        int hollows = BleachConfig.get(BleachConfig.CROWN_HOLLOWS), worth = BleachConfig.get(BleachConfig.VASTO_LORDE_DEVOUR_COUNT);
        data.setHollow(data.hollow().withEvolution(data.hollow().evolution().withTierHollows(hollows - worth)));
        Milestones.grant(player, Milestones.BARAGGAN);
        player.tickCount = 0;
        HollowCrown.tick(player, data);
        helper.assertFalse(HollowCrown.wears(data), "crowned while hungry");
        Hollow other = HollowPlayerTests.placed(helper, ModEntities.VASTO_LORDE.get(), 8, 12);
        MenosEvolution.afterMeal(player, data, DevourLogic.meal(player, other), HollowPlayerTests.now(helper));
        other.discard();
        helper.assertTrue(data.hollow().evolution().tierMenos() == 1 && HollowCrown.fed(data), "the meals are " + data.hollow().evolution());
        float health = player.getMaxHealth(), claws = HollowPlayerLogic.clawBonus(data);
        int rest = Regrowth.restTicks(data, false);
        HollowCrown.tick(player, data);
        helper.assertTrue(HollowCrown.wears(data) && Milestones.has(player, Milestones.CROWN), "it is no king");
        helper.assertTrue(player.getMaxHealth() == health + 20.0F && HollowPlayerLogic.clawBonus(data) > claws * 1.2F && Regrowth.restTicks(data, false) < rest
                && HollowPack.most(data) == BleachConfig.get(BleachConfig.CROWN_PACK), "the crown gives too little: " + player.getMaxHealth());
        HollowPowers read = HollowPowers.CODEC.parse(NbtOps.INSTANCE, HollowPowers.CODEC.encodeStart(NbtOps.INSTANCE, data.hollow().powers()).getOrThrow()).getOrThrow();
        helper.assertTrue(read.equals(data.hollow().powers()) && read.crowned(), "saved as " + read);
        HollowCrown.uncrown(player, data);
        HollowCrown.tick(player, data);
        helper.assertFalse(HollowCrown.wears(data), "a crown taken came back by itself");
        HollowCrown.crown(player, data);
        data.setTier(PowerPath.HOLLOW, HollowTier.ADJUCHAS.tier());
        helper.assertFalse(HollowCrown.wears(data), "an Adjuchas is king");
        helper.succeed();
    }

    /** Without the old king's fall there is no crown. */
    @GameTest(template = "field")
    public static void theOldKingMustFallFirst(GameTestHelper helper) {
        ServerPlayer player = lorde(helper);
        SoulData data = soul(player);
        data.setHollow(data.hollow().withEvolution(data.hollow().evolution().withTierHollows(500).withTierMenos(5)));
        player.tickCount = 0;
        HollowCrown.tick(player, data);
        helper.assertFalse(HollowCrown.wears(data), "it is king beside the king");
        helper.succeed();
    }

    /** No common Hollow hunts its king, not even one it drew, but strikes back; a whole one kneels at once. */
    @GameTest(template = "field")
    public static void hollowsKnowTheirKing(GameTestHelper helper) {
        ServerPlayer player = lorde(helper);
        SoulData data = soul(player);
        Hollow hound = helper.spawnWithNoFreeWill(ModEntities.HOUND_HOLLOW.get(), new Vec3(8.5, 2.0, 8.5));
        hound.setDrawer(player.getUUID());
        helper.assertTrue(HollowLogic.isPreyFor(hound, player), "it does not hunt its rival");
        HollowCrown.crown(player, data);
        helper.assertFalse(HollowLogic.isPreyFor(hound, player) || hound.canAttack(player), "it hunts its king");
        player.lookAt(EntityAnchorArgument.Anchor.EYES, hound.getBoundingBox().getCenter());
        HollowPackTests.press(player, helper);
        helper.assertTrue(player.getUUID().equals(hound.packOf()), "a whole one does not kneel to its king");
        // With no place left, its pack goes for a whole one.
        for (int i = 1; i < HollowPack.most(data); i++) {
            HollowPack.join(player, data, helper.spawnWithNoFreeWill(ModEntities.HOUND_HOLLOW.get(), new Vec3(2.0 + 2.0 * i, 2.0, 13.5)));
        }
        Hollow spider = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), new Vec3(4.5, 2.0, 6.5));
        player.lookAt(EntityAnchorArgument.Anchor.EYES, spider.getBoundingBox().getCenter());
        HollowPackTests.press(player, helper);
        helper.assertTrue(spider.packOf() == null && HollowPack.fights(hound, spider), "a full pack does not go for it");
        helper.succeed();
    }

    /** Sneaking, the king's Cero key gathers the Cero Astado: full or nothing, three Ceros strong, for two fifths of its reiryoku, and not again for a minute. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theHornedCeroFires(GameTestHelper helper) {
        ServerPlayer player = lorde(helper);
        SoulData data = soul(player);
        HollowCrown.crown(player, data);
        Husk foe = WhirlTests.husk(helper, 8.5, 12.5);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
        foe.setHealth(1_000.0F);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getBoundingBox().getCenter());
        float whole = data.reiryoku(), harm = HollowCrown.damage(data);
        helper.assertTrue(harm > 2.5F * HollowCero.damage(data, HollowTier.VASTO_LORDE), "it does only " + harm);
        helper.startSequence()
                .thenExecute(() -> DevourEvents.onKey(player, HollowKey.GRAN_REY_CERO, -1))
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(HollowCero.charging(data), "nothing gathers");
                    DevourEvents.onKey(player, HollowKey.CERO_RELEASE, -1);
                    helper.assertTrue(!HollowCero.charging(data) && foe.getHealth() == 1_000.0F && data.reiryoku() >= whole, "half of one fired");
                    DevourEvents.onKey(player, HollowKey.GRAN_REY_CERO, -1);
                })
                .thenIdle(BleachConfig.get(BleachConfig.ASTADO_GATHER_TICKS) + 5)
                .thenExecute(() -> {
                    player.tickCount = 1;
                    HollowCero.tick(player, data, HollowPlayerTests.now(helper));
                    float hurt = 1_000.0F - foe.getHealth();
                    helper.assertTrue(hurt > harm * 0.8F, "it did " + hurt + " of " + harm);
                    helper.assertTrue(data.reiryoku() < whole * 0.65F && HollowCrown.secondsLeft(data, HollowPlayerTests.now(helper)) > 50L, "it is unpaid: " + data.reiryoku());
                    helper.assertTrue(Milestones.has(player, Milestones.CERO_ASTADO), "it counts for nothing");
                    data.setReiryoku(whole);
                    DevourEvents.onKey(player, HollowKey.GRAN_REY_CERO, -1);
                    helper.assertFalse(HollowCero.charging(data), "another at once");
                })
                .thenSucceed();
    }
}
