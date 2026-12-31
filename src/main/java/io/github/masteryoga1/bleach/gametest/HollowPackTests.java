package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.BruteHollow;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowPack;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ReiatsuEvents;
import io.github.masteryoga1.bleach.soul.ReiatsuFleeGoal;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the pack of a player who stays a Hollow ({@link HollowPack}). */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HollowPackTests {
    private static final Vec3 SPOT = new Vec3(8.5, 2.0, 3.5);

    private HollowPackTests() {
    }

    private static ServerPlayer leader(GameTestHelper helper, HollowTier tier) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, SPOT);
        SoulData data = ShinigamiTests.soul(SoulState.HOLLOW, 900.0F);
        data.setTier(PowerPath.HOLLOW, tier.tier());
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

    private static Hollow hollow(GameTestHelper helper, EntityType<? extends Hollow> type, double x, double z, float share) {
        Hollow hollow = helper.spawnWithNoFreeWill(type, new Vec3(x, 2.0, z));
        hollow.setHealth(hollow.getMaxHealth() * share);
        return hollow;
    }

    private static void point(GameTestHelper helper, ServerPlayer player, Entity at) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, at.getBoundingBox().getCenter());
        press(player, helper);
    }

    static void press(ServerPlayer player, GameTestHelper helper) {
        ArrancarEvents.onKey(player, soul(player), ZanpakutoKey.TECHNIQUE_PRESS, HollowPlayerTests.now(helper));
    }

    /** One beaten to half its health kneels, is healed and stronger, and is saved so; a proud one does not, nor a third for an Adjuchas. */
    @GameTest(template = "field")
    public static void aBeatenHollowKneels(GameTestHelper helper) {
        ServerPlayer player = leader(helper, HollowTier.ADJUCHAS);
        SoulData data = soul(player);
        Hollow spider = hollow(helper, ModEntities.SPIDER_HOLLOW.get(), 6.5, 8.5, 0.8F);
        double bare = spider.getMaxHealth(), bite = spider.getAttributeValue(Attributes.ATTACK_DAMAGE);
        point(helper, player, spider);
        helper.assertTrue(spider.packOf() == null && HollowPack.size(data) == 0, "a proud one knelt");
        spider.setHealth((float) bare * 0.4F);
        point(helper, player, spider);
        helper.assertTrue(player.getUUID().equals(spider.packOf()) && HollowPack.size(data) == 1, "it did not kneel");
        helper.assertTrue(spider.getMaxHealth() > bare && spider.getHealth() == spider.getMaxHealth() && spider.getAttributeValue(Attributes.ATTACK_DAMAGE) > bite,
                "it is no stronger: " + spider.getHealth() + " of " + spider.getMaxHealth());
        helper.assertTrue(!spider.canAttack(player) && spider.isAlliedTo(player) && !spider.removeWhenFarAway(10_000.0) && spider.requiresCustomPersistence(),
                "it would turn on its leader, or go");
        CompoundTag tag = spider.saveWithoutId(new CompoundTag());
        Hollow read = ModEntities.SPIDER_HOLLOW.get().create(helper.getLevel());
        read.load(tag);
        helper.assertTrue(player.getUUID().equals(read.packOf()), "it was not saved");
        point(helper, player, hollow(helper, ModEntities.HOUND_HOLLOW.get(), 11.5, 8.5, 0.4F));
        Hollow third = hollow(helper, ModEntities.HOUND_HOLLOW.get(), 13.5, 5.5, 0.4F);
        point(helper, player, third);
        helper.assertTrue(HollowPack.size(data) == 2 && third.packOf() == null, "an Adjuchas leads " + HollowPack.size(data));
        // One that is gone gives its place up.
        spider.discard();
        point(helper, player, third);
        helper.assertTrue(HollowPack.size(data) == 2 && player.getUUID().equals(third.packOf()), "a lost one keeps its place");
        // One that has come to raid the town is not here to stay.
        third.discard();
        Hollow raider = hollow(helper, ModEntities.HOUND_HOLLOW.get(), 13.5, 5.5, 0.4F);
        raider.setRaider();
        point(helper, player, raider);
        helper.assertTrue(raider.packOf() == null, "a raider left its raid for a pack");
        helper.succeed();
    }

    /** It goes for whom its leader points at or strikes, and for nobody else; bites are its leader's, and prey is left alive to be devoured. */
    @GameTest(template = "field")
    public static void aPackFightsItsLeadersFoe(GameTestHelper helper) {
        ServerPlayer player = leader(helper, HollowTier.VASTO_LORDE);
        SoulData data = soul(player);
        Hollow hound = hollow(helper, ModEntities.HOUND_HOLLOW.get(), 7.0, 5.5, 0.4F);
        HollowPack.join(player, data, hound);
        Husk foe = WhirlTests.husk(helper, 8.5, 10.5), other = WhirlTests.husk(helper, 13.5, 8.5);
        hound.setTarget(other);
        helper.assertTrue(hound.getTarget() == null && !hound.canAttack(other), "it goes for one nobody pointed at");
        point(helper, player, foe);
        HollowPack.tick(hound);
        helper.assertTrue(hound.getTarget() == foe, "it goes for " + hound.getTarget());
        helper.assertTrue(hound.doHurtTarget(foe) && foe.getHealth() < 100.0F && foe.getLastHurtByMob() == player, "it did not bite as its leader's");
        float heavy = SoulLogic.reiatsu(hound) * 8.0F;
        data.setMaxReiryoku(Math.max(data.maxReiryoku(), heavy));
        helper.assertTrue(SoulLogic.applyPressure(hound, heavy) == 0, "its leader's reiatsu does not shelter it");
        ReiatsuEvents.frighten(hound, foe, helper.getLevel().getGameTime() + 100L);
        helper.assertFalse(ReiatsuFleeGoal.isFleeing(hound), "it runs from its leader's foe");
        other.hurt(player.damageSources().playerAttack(player), 1.0F);
        HollowPack.tick(hound);
        helper.assertTrue(hound.getTarget() == other, "struck by its leader, it does not go for " + hound.getTarget());
        // Prey: down to where it can be devoured, and no further.
        Hollow prey = hollow(helper, ModEntities.SPIDER_HOLLOW.get(), 4.5, 9.5, 1.0F);
        point(helper, player, prey);
        for (int i = 0; i < 60; i++) {
            HollowPack.tick(hound);
            hound.doHurtTarget(prey);
        }
        helper.assertTrue(prey.isAlive() && DevourLogic.weakEnough(prey) && hound.getTarget() == null, "the prey has " + prey.getHealth());
        // A Brute's slam is its leader's blow too, and strikes the foe alone.
        BruteHollow brute = ModEntities.BRUTE_HOLLOW.get().create(helper.getLevel());
        brute.moveTo(foe.position().add(1.5, 0.0, 0.0));
        helper.getLevel().addFreshEntity(brute);
        brute.setNoAi(true);
        HollowPack.join(player, data, brute);
        Husk beside = WhirlTests.husk(helper, 10.5, 12.0);
        point(helper, player, foe);
        HollowPack.tick(brute);
        float before = foe.getHealth();
        helper.assertTrue(brute.slam() == 1 && foe.getHealth() < before && beside.getHealth() == 100.0F && foe.getLastHurtByMob() == player,
                "the slam struck " + foe.getHealth() + " and " + beside.getHealth());
        helper.succeed();
    }

    /** It is wild again when its leader lets it go, dies, or is a Hollow no more, and forgotten when it dies. */
    @GameTest(template = "field")
    public static void aPackIsLetGo(GameTestHelper helper) {
        ServerPlayer player = leader(helper, HollowTier.VASTO_LORDE);
        SoulData data = soul(player);
        Hollow hound = hollow(helper, ModEntities.HOUND_HOLLOW.get(), 7.0, 6.5, 0.4F), spider = hollow(helper, ModEntities.SPIDER_HOLLOW.get(), 10.0, 6.5, 0.4F);
        double bare = hound.getMaxHealth();
        HollowPack.join(player, data, hound);
        HollowPack.join(player, data, spider);
        spider.kill();
        helper.assertTrue(HollowPack.size(data) == 1, "the dead one still counts");
        player.setShiftKeyDown(true);
        point(helper, player, hound);
        player.setShiftKeyDown(false);
        HollowPack.tick(hound);
        helper.assertTrue(HollowPack.size(data) == 0 && hound.packOf() == null && hound.getMaxHealth() == bare && hound.getHealth() <= bare, "it was not let go");
        HollowPack.join(player, data, hound);
        HollowBody.leaveBody(player, data);
        HollowPack.tick(hound);
        helper.assertTrue(hound.packOf() == null, "it follows one that is no Hollow");
        helper.succeed();
    }
}
