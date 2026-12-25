package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.entity.UraharaCounter;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Cloud;
import io.github.masteryoga1.bleach.soul.JinzenLogic;
import io.github.masteryoga1.bleach.soul.KidoWard;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SlowRoad;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Senbonzakura's petals, sent out by a mock and moved by the tick the game gives a soul with an art out. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SenbonzakuraTests {
    private SenbonzakuraTests() {
    }

    /** A mock a block above the floor at its west side, its eyes on this husk's middle, Senbonzakura released and out. */
    private static Player petals(GameTestHelper helper, Husk foe) {
        Player player = ZanpakutoTests.named(helper, ZanpakutoSpirits.SENBONZAKURA);
        BankaiSpiritTests.stand(helper, player, new Vec3(1.5, 3.0, 4.5));
        QuincyArtsTests.face(player, foe.getBoundingBox().getCenter());
        helper.assertTrue(ShikaiEvents.release(player) == ShikaiEvents.Result.RELEASED
                && ZanpakutoTests.model(player.getMainHandItem()) == 7
                && ShikaiEvents.gather(player) == ShikaiEvents.GatherResult.GATHERING, "no petals left Senbonzakura's hilt");
        return player;
    }

    /**
     * At 0.3 a tick the petals reach a husk 8 blocks off on their 22nd tick, then follow at 0.12, and cut each half second:
     * 5.213, of which its armour lets 5.130 by. It is gone from them after the second cut, and they are slow all the same.
     * Spared are one in their way 1.7 from him, and one over stone, which his eyes see and they do not. They cost 4% a second
     * till let go, then fly home, free, and the next must wait. A soul gone to another world, or sealed, has none. Kills: an
     * art its gate forgets; no ring; sight from his eyes; a cut each tick; no drag, or one that ends as a body leaves; petals
     * that never come home or are paid for on the way; a wait but of 20 ticks; and any out past either end.
     */
    @GameTest(template = "field")
    public static void petalsCutWhereHeLooksAndNeverBesideHim(GameTestHelper helper) {
        helper.setBlock(10, 3, 4, Blocks.STONE);
        Husk foe = MenosTests.husk(helper, 9, 4), near = MenosTests.husk(helper, 3, 4), over = MenosTests.husk(helper, 10, 4);
        over.setPos(over.position().add(0.0, 2.0, 0.0));
        Player byakuya = petals(helper, foe), gone = petals(helper, foe), sealed = petals(helper, foe);
        Player rested = petals(helper, foe);
        SoulData data = SoulLogic.get(byakuya);
        Vec3 hilt = Cloud.placeOf(data);
        float full = data.reiryoku();
        String cuts = "";
        for (int tick = 1; tick <= 50; tick++) {
            float health = foe.getHealth();
            foe.invulnerableTime = 0;
            ShikaiEvents.tickArt(helper.getLevel(), byakuya, data, helper.getLevel().getGameTime() + tick);
            cuts += foe.getHealth() < health ? tick + " " : "";
            foe.setPos(foe.position().add(0.0, 0.0, tick == 32 ? 6.0 : 0.0));
            helper.assertTrue(tick != 34 || Math.abs(hilt.distanceTo(Cloud.placeOf(data)) - 8.04) < 0.01,
                    "after two cuts the petals flew to " + Cloud.placeOf(data) + " from " + hilt);
            helper.assertTrue(tick != 36 || ShikaiEvents.fire(byakuya) == null && Cloud.placeOf(data) != null,
                    "the key let go loosed a crescent, or left no petals to fly home");
        }
        helper.assertTrue(cuts.equals("22 32 ") && Math.abs(foe.getHealth() - 9.74F) < 0.01F
                && near.getHealth() == 20.0F && over.getHealth() == 20.0F, "the petals cut at " + cuts + "and left "
                + foe.getHealth() + ", " + near.getHealth() + " beside him and " + over.getHealth() + " over stone");
        helper.assertTrue(Cloud.placeOf(data) == null && Math.abs(full - data.reiryoku() - 36.72F) < 0.01F,
                "36 ticks held cost " + (full - data.reiryoku()) + ", or the petals are out still");
        for (int home = 20; home >= 19; home--) {
            ShikaiEvents.fire(rested);
            ShikaiEvents.tickArt(helper.getLevel(), rested, SoulLogic.get(rested), helper.getLevel().getGameTime() - home);
            helper.assertTrue(ShikaiEvents.gather(rested) == (home == 20 ? ShikaiEvents.GatherResult.GATHERING
                    : ShikaiEvents.GatherResult.COOLDOWN), home + " ticks at home are too few, or enough, for the petals");
        }
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(gone, Level.OVERWORLD, Level.NETHER));
        ShikaiEvents.forceSeal(sealed, SoulLogic.get(sealed), null);
        helper.assertTrue(Cloud.placeOf(SoulLogic.get(gone)) == null && Cloud.placeOf(SoulLogic.get(sealed)) == null,
                "petals outlasted their wielder's world, or his seal");
        helper.succeed();
    }

    /** A shield turned to him takes every cut, though petals come to rest in its bearer's middle. Kills: cuts from there. */
    @GameTest(template = "field")
    public static void aShieldFacingHimTakesEveryCut(GameTestHelper helper) {
        Husk foe = MenosTests.husk(helper, 9, 4);
        GrimmjowKitTests.face(foe, 90.0F);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            Player byakuya = petals(helper, foe);
            SoulData data = SoulLogic.get(byakuya);
            for (int tick = 1; tick <= 45; tick++) {
                foe.invulnerableTime = 0;
                ShikaiEvents.tickArt(helper.getLevel(), byakuya, data, helper.getLevel().getGameTime() + tick);
            }
            helper.assertTrue(foe.isBlocking() && foe.getHealth() == 20.0F
                    && Cloud.placeOf(data).distanceTo(foe.getBoundingBox().getCenter()) < 0.01,
                    "behind its shield a husk has " + foe.getHealth() + " health left");
            helper.succeed();
        });
    }

    /** A joined soul's petals, as a blast looks for wielders among the level's players, flown 6 blocks east of him. */
    private static ServerPlayer flown(GameTestHelper helper) {
        ServerPlayer player = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        ZanpakutoEvents.learnName(player, SoulLogic.get(player), ZanpakutoSpirits.SENBONZAKURA.location(),
                ZanpakutoTests.spirit(helper, ZanpakutoSpirits.SENBONZAKURA), player.getMainHandItem());
        BankaiSpiritTests.stand(helper, player, new Vec3(1.5, 2.0, 12.5));
        QuincyArtsTests.face(player, player.getEyePosition().add(1.0, 0.0, 0.0));
        BankaiReleaseTests.released(helper, player, ShikaiEvents.Result.RELEASED, "Senbonzakura's Shikai");
        ShikaiEvents.gather(player);
        for (int tick = 1; tick <= 20; tick++) {
            ShikaiEvents.tickArt(helper.getLevel(), player, SoulLogic.get(player), helper.getLevel().getGameTime() + tick);
        }
        return player;
    }

    /** On which of its first 5 ticks a crescent, flying south from so far aside and past these petals, scatters them. */
    private static int blown(GameTestHelper helper, SoulData data, Player shooter, double aside, double past, float charge,
                             float harm) {
        GetsugaTensho crescent = GetsugaTensho.launch(helper.getLevel(), shooter, Cloud.placeOf(data).add(aside, 0.0, past),
                new Vec3(0.0, 0.0, 1.0), charge, harm, 25, ItemStack.EMPTY, 0);
        int gone = 0;
        for (int tick = 1; tick <= 5 && gone == 0; tick++) {
            crescent.tick();
            gone = Cloud.placeOf(data) == null ? tick : 0;
        }
        crescent.discard();
        return gone;
    }

    /**
     * Petals are blown apart by another's crescent of 8, on its third tick, as it comes to them, but not by their
     * wielder's own, one of 7.9, a tap's 3 blocks aside, one swung from 2 past them, a teammate's with friendly fire off,
     * or one that a stone stops just short of them; and by a Cero through them, not one that ends short or whose edge alone
     * comes past a stone. Their wielder is told, and has none for 3 seconds. Kills: any of those eight; a crescent taken for
     * an endless line, or for its middle; either hook left out; no word; the rest of petals come home.
     */
    @GameTest(template = "field")
    public static void aGetsugaBlowsThePetalsApart(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer byakuya = flown(helper);
        Player foe = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU);
        SoulData data = SoulLogic.get(byakuya);
        List<Integer> blown = new ArrayList<>(List.of(blown(helper, data, byakuya, 0.0, -8.0, 1.0F, 20.0F),
                blown(helper, data, foe, 0.0, -8.0, 1.0F, 7.9F), blown(helper, data, foe, 3.0, -8.0, 0.0F, 20.0F),
                blown(helper, data, foe, 0.0, 2.0, 1.0F, 20.0F)));
        PlayerTeam team = level.getScoreboard().addPlayerTeam("bleach_petals_test");
        try {
            team.setAllowFriendlyFire(false);
            level.getScoreboard().addPlayerToTeam(byakuya.getScoreboardName(), team);
            level.getScoreboard().addPlayerToTeam(foe.getScoreboardName(), team);
            blown.add(blown(helper, data, foe, 0.0, -8.0, 1.0F, 20.0F));
        } finally {
            level.getScoreboard().removePlayerTeam(team);
        }
        blown.add(blown(helper, data, foe, 0.0, -8.0, 1.0F, 8.0F));
        SoulData next = SoulLogic.get(flown(helper));
        Vec3 at = Cloud.placeOf(next);
        BlockPos wall = BlockPos.containing(at.add(0.0, 0.0, -4.0)), stone = wall.south(2);
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        blown.add(blown(helper, next, foe, 0.0, -5.0, 1.0F, 20.0F));
        level.removeBlock(wall, false);
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        for (double range : new double[]{10.0, 4.0, 10.0}) {
            CeroBeam.fire(level, foe, null, at.add(0.0, 0.0, -8.0), new Vec3(0.0, 0.0, 1.0),
                    new CeroBeam.Spec(8.0F, range, 2.0F, 0.0F, 0.0F, 0, 0.0F, 0, 1, 0, false));
            blown.add(Cloud.placeOf(next) == null ? 1 : 0);
            level.removeBlock(stone, false);
        }
        String said = "message.bleach.art.scattered";
        helper.assertTrue(blown.equals(List.of(0, 0, 0, 0, 0, 3, 0, 0, 0, 1)) && Language.getInstance().has(said)
                && TestPlayers.actionBar(byakuya).contains(Component.translatable(said).withStyle(ChatFormatting.GRAY)),
                "his own, a weak, a wide, a parting, a friend's, a foe's and a stopped crescent, and a Cero past a stone, a"
                        + " short and a long one scattered petals on ticks " + blown + ", or he was not told");
        helper.startSequence().thenExecuteAfter(55, () -> helper.assertTrue(ShikaiEvents.gather(byakuya)
                        == ShikaiEvents.GatherResult.COOLDOWN, "petals blown apart were out again within 55 ticks"))
                .thenExecuteAfter(6, () -> helper.assertTrue(ShikaiEvents.gather(byakuya)
                        == ShikaiEvents.GatherResult.GATHERING, "3 seconds on, his blade has not gathered again"))
                .thenSucceed();
    }

    /** What this blow costs this wielder, made whole for it, in tenths. */
    private static int cost(Player wielder, DamageSource source, float harm) {
        wielder.setHealth(20.0F);
        wielder.invulnerableTime = 0;
        wielder.hurt(source, harm);
        return Math.round(10.0F * (20.0F - wielder.getHealth()));
    }

    /** What 10 from this foe's hand cost him, struck so many degrees to the right of where he faces and so far off. */
    private static int cost(Player wielder, Player foe, float degrees, double off) {
        foe.setPos(wielder.position().add(Vec3.directionFromRotation(0.0F, wielder.getYHeadRot() + degrees).scale(off)));
        return cost(wielder, foe.damageSources().playerAttack(foe), 10.0F);
    }

    /**
     * Petals held sneaking are a wall 6 ticks later: 4 of 10 land from the front, from 55 degrees off it, and of an arrow
     * nobody shot. Whole are a blow as it rises, from 75 degrees, from behind, from within his own box, a spell, one on
     * bound arms and one once the key is up. A Kidō shield takes a blow first: 5 more than it can hold cost 2. It is paid
     * for as the cloud is. Kills: no wall, or one at once; 65 or 180 degrees for 130; its box, magic or a bind not asked;
     * a shooter needed; the wall before the shield; a free wall; one kept after the key.
     */
    @GameTest(template = "field")
    public static void theWallHoldsInFrontOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player byakuya = ZanpakutoTests.named(helper, ZanpakutoSpirits.SENBONZAKURA);
        Player foe = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZABIMARU);
        SoulData data = SoulLogic.get(byakuya);
        QuincyArtsTests.face(byakuya, byakuya.getEyePosition().add(1.0, 0.0, 0.0));
        BankaiReleaseTests.released(helper, byakuya, ShikaiEvents.Result.RELEASED, "Senbonzakura's Shikai");
        byakuya.setShiftKeyDown(true);
        helper.assertTrue(ShikaiEvents.gather(byakuya) == ShikaiEvents.GatherResult.GATHERING && Cloud.placeOf(data) == null,
                "sneaking, he sent out the cloud, or nothing");
        List<Integer> lost = new ArrayList<>(List.of(cost(byakuya, foe, 0.0F, 2.0)));
        float full = data.reiryoku();
        for (int tick = 1; tick <= 10; tick++) {
            ShikaiEvents.tickArt(level, byakuya, data, level.getGameTime() + tick);
        }
        float paid = full - data.reiryoku();
        helper.startSequence().thenExecuteAfter(6, () -> {
            lost.addAll(List.of(cost(byakuya, foe, 75.0F, 2.0), cost(byakuya, foe, 180.0F, 2.0),
                    cost(byakuya, foe, 0.0F, 0.2), cost(byakuya, foe, -55.0F, 2.0), cost(byakuya, foe, 0.0F, 2.0)));
            Arrow arrow = EntityType.ARROW.create(level);
            arrow.setPos(foe.position());
            lost.add(cost(byakuya, foe.damageSources().arrow(arrow, null), 10.0F));
            lost.add(cost(byakuya, foe.damageSources().indirectMagic(foe, foe), 10.0F));
            KidoWard.raise(byakuya, data, KidoTests.spells(helper).getOrThrow(KidoSpell.ENKOSEN), 1.0F, level.getGameTime());
            lost.add(cost(byakuya, foe.damageSources().playerAttack(foe), KidoWard.shield(data).strength() + 5.0F));
            byakuya.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
            lost.add(cost(byakuya, foe, 0.0F, 2.0));
            byakuya.removeEffect(ModEffects.BAKUDO_BOUND);
            ShikaiEvents.fire(byakuya);
            lost.add(cost(byakuya, foe, 0.0F, 2.0));
            helper.assertTrue(lost.equals(List.of(100, 100, 100, 100, 40, 40, 40, 100, 20, 100, 100))
                    && Math.abs(paid - 10.2F) < 0.01F, "blows cost, in tenths, " + lost + ", and 10 ticks of it " + paid);
        }).thenSucceed();
    }

    /**
     * Urahara sells no Tenshintai to a soul whose spirit gives no Bankai; Zangetsu's he sells one. In Jinzen the slow road
     * is closed to it, and the visit ends on that; its time in Shikai is counted all the same. Kills: the doll kept from
     * all, or from none; a silent visit; the hours stopped.
     */
    @GameTest(template = "empty")
    public static void aSpiritWithNoBankaiIsToldSo(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        Player byakuya = ZanpakutoTests.named(helper, ZanpakutoSpirits.SENBONZAKURA);
        Player ichigo = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU);
        SoulData data = SoulLogic.get(byakuya);
        helper.assertTrue(!UraharaCounter.waresFor(data, now, helper.getLevel()).contains(ModItems.TENSHINTAI.get())
                && UraharaCounter.waresFor(SoulLogic.get(ichigo), now, helper.getLevel()).contains(ModItems.TENSHINTAI.get()),
                "Urahara sells Senbonzakura's soul a doll, or Zangetsu's none");
        byakuya.setShiftKeyDown(true);
        JinzenLogic.begin(byakuya, data, now);
        JinzenLogic.tick(byakuya, data, byakuya.getMainHandItem(), JinzenLogic.SETTLE_TICKS, now);
        List<Component> page = data.jinzen().page().lines();
        JinzenLogic.end(byakuya, data);
        BankaiReleaseTests.released(helper, byakuya, ShikaiEvents.Result.RELEASED, "Senbonzakura's Shikai");
        for (int tick = 0; tick < 20; tick++) {
            SlowRoad.count(byakuya, data, now);
        }
        String said = "jinzen.bleach.road.no_bankai";
        helper.assertTrue(page.getLast().equals(Component.translatable(said)) && Language.getInstance().has(said)
                && SlowRoad.ticks(data) == 20L, "the visit says " + page + ", and " + SlowRoad.ticks(data) + " ticks count");
        helper.succeed();
    }
}
