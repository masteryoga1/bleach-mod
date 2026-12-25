package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.entity.PersonSpirit;
import io.github.masteryoga1.bleach.entity.Tenshintai;
import io.github.masteryoga1.bleach.entity.UraharaCounter;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BankaiLogic;
import io.github.masteryoga1.bleach.soul.BankaiRecord;
import io.github.masteryoga1.bleach.soul.BankaiTrial;
import io.github.masteryoga1.bleach.soul.Cloud;
import io.github.masteryoga1.bleach.soul.JinzenLogic;
import io.github.masteryoga1.bleach.soul.KidoWard;
import io.github.masteryoga1.bleach.soul.Materialisation;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SlowRoad;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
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

    /** This soul, stood here on the field, its eyes on this point, calls Senbonzakura Kageyoshi and sends its petals out. */
    private static <T extends Player> T kageyoshi(GameTestHelper helper, T player, Vec3 at, Vec3 seen) {
        BankaiSpiritTests.stand(helper, player, at);
        QuincyArtsTests.face(player, seen);
        BankaiReleaseTests.toBankai(helper, player);
        helper.assertTrue(ShikaiEvents.gather(player) == ShikaiEvents.GatherResult.GATHERING
                && Cloud.placesOf(SoulLogic.get(player)).size() == 2, "no two clouds of petals left his empty hand");
        return player;
    }

    /** These ticks of his petals, from this one to this one, with none of these foes spared for the last cut. */
    private static void fly(GameTestHelper helper, Player byakuya, List<Husk> foes, int from, int to) {
        for (int tick = from; tick <= to; tick++) {
            foes.forEach(foe -> foe.invulnerableTime = 0);
            ShikaiEvents.tickArt(helper.getLevel(), byakuya, SoulLogic.get(byakuya),
                    helper.getLevel().getGameTime() + tick);
        }
    }

    /** What is left of these foes' health, in tenths. */
    private static List<Integer> left(List<Husk> foes) {
        return foes.stream().map(foe -> Math.round(10.0F * foe.getHealth())).toList();
    }

    /**
     * In Bankai his petals are two clouds, to each side of the husk he looks at. At 0.8 a tick they are at it on their 8th,
     * and cut it, once though it stands in both, and the husks 2 blocks to its right and its left, but not one 5 off. Then
     * they follow at Shikai's 0.12, 7.6 blocks from his hand as they cut again on their 18th, and have cost what one does.
     * Taken from him, his Bankai takes them with it. A stone in the way of one holds that one alone. Kills: one cloud, or two
     * in one place; a cut by each; Shikai's pace, or in a cut their own pace's share, which outruns a sprint; a cost by
     * the cloud; petals that outlast their Bankai; both stopped by one stone.
     */
    @GameTest(template = "field")
    public static void inBankaiTwoCloudsCut(GameTestHelper helper) {
        List<Husk> foes = List.of(MenosTests.husk(helper, 9, 8), MenosTests.husk(helper, 9, 10),
                MenosTests.husk(helper, 9, 6), MenosTests.husk(helper, 9, 3));
        Vec3 at = new Vec3(1.5, 3.0, 8.5), seen = foes.getFirst().getBoundingBox().getCenter();
        Player byakuya = kageyoshi(helper, BankaiReleaseTests.reached(helper, ZanpakutoSpirits.SENBONZAKURA), at, seen);
        SoulData data = SoulLogic.get(byakuya);
        Vec3 hilt = Cloud.placeOf(data);
        float full = data.reiryoku();
        List<List<Integer>> seenLeft = new ArrayList<>();
        int[] cuts = {0};
        Consumer<LivingIncomingDamageEvent> count = event -> cuts[0] += event.getEntity() == foes.getFirst() ? 1 : 0;
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingIncomingDamageEvent.class, count);
        try {
            for (int[] ticks : new int[][]{{1, 7}, {8, 8}, {9, 17}, {18, 18}}) {
                fly(helper, byakuya, foes, ticks[0], ticks[1]);
                seenLeft.add(left(foes));
            }
        } finally {
            NeoForge.EVENT_BUS.unregister(count);
        }
        List<Integer> once = List.of(123, 123, 123, 200);
        helper.assertTrue(seenLeft.equals(List.of(List.of(200, 200, 200, 200), once, once, List.of(46, 46, 46, 200)))
                && cuts[0] == 2, "after 7, 8, 17 and 18 ticks two clouds had left " + seenLeft + ", the one between struck "
                + cuts[0] + " times");
        List<Vec3> places = Cloud.placesOf(data);
        helper.assertTrue(places.stream().allMatch(each -> Math.abs(hilt.distanceTo(each) - 7.6) < 0.01)
                && Math.abs(full - data.reiryoku() - 18.36F) < 0.01F, "after two cuts they are at " + places + " from " + hilt
                + ", for " + (full - data.reiryoku()));
        ShikaiEvents.endBankai(byakuya, data, null);
        helper.assertTrue(Cloud.placesOf(data).isEmpty() && ZanpakutoTests.model(byakuya.getMainHandItem()) == 7,
                "his Bankai taken from him, he still has petals out at " + Cloud.placesOf(data));

        helper.setBlock(5, 3, 9, Blocks.STONE);
        foes.forEach(foe -> foe.setHealth(20.0F));
        Player barred = kageyoshi(helper, BankaiReleaseTests.reached(helper, ZanpakutoSpirits.SENBONZAKURA), at, seen);
        fly(helper, barred, foes, 1, 8);
        List<Vec3> parted = Cloud.placesOf(SoulLogic.get(barred));
        helper.assertTrue(left(foes).equals(List.of(123, 200, 123, 200)) && Math.abs(hilt.distanceTo(parted.getFirst()) - 3.2)
                < 0.01 && Math.abs(hilt.distanceTo(parted.getLast()) - 6.4) < 0.01, "with a stone in the way of the right one"
                + " they are at " + parted + " and have left " + left(foes));
        helper.succeed();
    }

    /** A foe's Cero of 8, half a block wide to each side, 6 blocks long to the west from here. */
    private static void cero(GameTestHelper helper, Player foe, Vec3 from) {
        CeroBeam.fire(helper.getLevel(), foe, null, from, new Vec3(-1.0, 0.0, 0.0),
                new CeroBeam.Spec(8.0F, 6.0, 0.5F, 0.0F, 0.0F, 0, 0.0F, 0, 1, 0, false));
    }

    /**
     * Two clouds at rest to each side of the stone he looks at. A blast through one takes that one alone: he is not told, and
     * the other goes where he looks itself; a blast through that too leaves him none for a while. One down the middle takes
     * both at once. Kills: both gone for one; the first out of a blast's reach, or the second; a word or a wait too soon, or
     * none; the one left kept to its side.
     */
    @GameTest(template = "field")
    public static void aBlastTakesOnlyTheCloudItMeets(GameTestHelper helper) {
        helper.setBlock(8, 3, 8, Blocks.STONE);
        Vec3 at = new Vec3(1.5, 2.0, 8.5), stone = helper.absoluteVec(new Vec3(8.5, 3.5, 8.5));
        Player foe = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU);
        ServerPlayer byakuya = kageyoshi(helper,
                BankaiReleaseTests.joined(helper, ZanpakutoSpirits.SENBONZAKURA, at), at, stone);
        SoulData data = SoulLogic.get(byakuya);
        fly(helper, byakuya, List.of(), 1, 12);
        List<Vec3> two = Cloud.placesOf(data);
        cero(helper, foe, two.getFirst().add(5.0, 0.0, 0.0));
        List<Vec3> one = Cloud.placesOf(data);
        Component said = Component.translatable("message.bleach.art.scattered").withStyle(ChatFormatting.GRAY);
        boolean told = TestPlayers.actionBar(byakuya).contains(said);
        fly(helper, byakuya, List.of(), 13, 13);
        List<Vec3> moved = Cloud.placesOf(data);
        helper.assertTrue(two.size() == 2 && one.equals(List.of(two.getLast())) && !told && moved.size() == 1
                && Math.abs(moved.getFirst().distanceTo(one.getFirst()) - 0.8) < 0.01, "a blast through one of " + two
                + " left " + one + ", then at " + moved + ", and he was told: " + told);
        cero(helper, foe, moved.getFirst().add(5.0, 0.0, 0.0));
        ServerPlayer other = kageyoshi(helper,
                BankaiReleaseTests.joined(helper, ZanpakutoSpirits.SENBONZAKURA, at), at, stone);
        fly(helper, other, List.of(), 1, 12);
        cero(helper, foe, helper.absoluteVec(new Vec3(13.3, 4.6, 8.5)));
        for (ServerPlayer soul : List.of(byakuya, other)) {
            helper.assertTrue(Cloud.placesOf(SoulLogic.get(soul)).isEmpty() && TestPlayers.actionBar(soul).contains(said)
                    && ShikaiEvents.gather(soul) == ShikaiEvents.GatherResult.COOLDOWN, "blasts through his last one, or down"
                    + " the middle of two, left " + Cloud.placesOf(SoulLogic.get(soul)) + ", or no word or no wait");
        }
        helper.succeed();
    }

    /**
     * A shield turned to him takes every cut, though petals come to rest in its bearer's middle; and in Bankai too, though
     * one of two goes by him to rest behind him, beside the husk they are sent at. Kills: cuts from where petals are.
     */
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
            foe.setPos(foe.position().add(0.0, 0.0, 0.9));
            List<Husk> foes = List.of(MenosTests.husk(helper, 10, 4), foe);
            fly(helper, kageyoshi(helper, BankaiReleaseTests.reached(helper, ZanpakutoSpirits.SENBONZAKURA),
                    new Vec3(1.5, 3.0, 4.5), foes.getFirst().getBoundingBox().getCenter()), foes, 1, 30);
            helper.assertTrue(left(foes).equals(List.of(46, 200)), "two clouds left the husk they are sent at, and the one"
                    + " behind its shield, " + left(foes));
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
    static int blown(GameTestHelper helper, SoulData data, Player shooter, double aside, double past, float charge,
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
     * In Bankai the wall stands all round him: 4 of 10 land from before, beside and straight behind him, whichever way he
     * faces. A spell still lands whole. Kills: Shikai's 130 degrees; a wall that takes everything.
     */
    @GameTest(template = "field")
    public static void inBankaiTheWallStandsAllRound(GameTestHelper helper) {
        Player byakuya = BankaiReleaseTests.reached(helper, ZanpakutoSpirits.SENBONZAKURA);
        Player foe = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZABIMARU);
        BankaiReleaseTests.toBankai(helper, byakuya);
        byakuya.setShiftKeyDown(true);
        ShikaiEvents.GatherResult up = ShikaiEvents.gather(byakuya);
        helper.startSequence().thenExecuteAfter(6, () -> {
            List<Integer> lost = new ArrayList<>();
            for (float yaw = -180.0F; yaw < 180.0F; yaw += 30.0F) {
                byakuya.setYHeadRot(yaw);
                lost.addAll(List.of(cost(byakuya, foe, 0.0F, 2.0), cost(byakuya, foe, 90.0F, 2.0),
                        cost(byakuya, foe, 180.0F, 2.0)));
            }
            int spell = cost(byakuya, foe.damageSources().indirectMagic(foe, foe), 10.0F);
            helper.assertTrue(up == ShikaiEvents.GatherResult.GATHERING && lost.stream().allMatch(each -> each == 40)
                    && spell == 100, "blows cost, in tenths, " + lost + ", and a spell " + spell);
        }).thenSucceed();
    }

    /** This spirit is the masked warrior, by the sword in its hand and its bar; beaten, it yields its soul his Bankai. */
    private static void yieldsHisBankai(GameTestHelper helper, Player soul, String road) {
        BankaiTrial.Trial trial = BankaiTrial.trial(soul.getUUID());
        helper.assertTrue(trial != null && trial.spirit() instanceof PersonSpirit, "by the " + road + " came " + trial);
        PersonSpirit spirit = (PersonSpirit) trial.spirit();
        ItemStack sword = spirit.getMainHandItem();
        helper.assertTrue(spirit.shown().equals(Optional.of(ZanpakutoSpirits.SENBONZAKURA.location()))
                        && ZanpakutoTests.model(sword) == 6 && Double.isNaN(BankaiReleaseTests.damageOf(sword))
                        && BankaiTrialTests.clock(spirit, "zanpakuto.bleach.senbonzakura", BankaiTrial.boutSeconds()),
                "by the " + road + " he is " + spirit.shown() + " with " + sword + ", his bar "
                        + spirit.bar().event().getName());
        spirit.hurt(helper.getLevel().damageSources().playerAttack(soul), 10_000.0F);
        Materialisation.upkeep(spirit);
        BankaiRecord record = BankaiTrialTests.record(soul);
        helper.assertTrue(record.achieved() && BankaiSpiritTests.gone(soul, spirit)
                && Optional.of(record.name()).equals(BankaiLogic.nameOf(
                        ZanpakutoTests.spirit(helper, ZanpakutoSpirits.SENBONZAKURA))),
                "beaten by the " + road + ", he left " + record);
    }

    /**
     * Drawn out by the Tenshintai Urahara sells his soul, or stepping out of the blade past the slow road's gates, his spirit
     * is a warrior with a plain sword that adds nothing to its blow, and fights a plain bout. Beaten by either road it yields
     * Senbonzakura Kageyoshi. Kills: Zangetsu's body for all; a body that does not say whose it is, so another's skin; a bar
     * with no name of its own; a sword's harm on top of its blow; a test asked of his soul that he has not.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void hisSpiritStandsOutAndMayBeWon(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        Player byakuya = ZanpakutoTests.named(helper, ZanpakutoSpirits.SENBONZAKURA);
        Player sitter = ZanpakutoTests.named(helper, ZanpakutoSpirits.SENBONZAKURA);
        BankaiSpiritTests.stand(helper, byakuya, BankaiTrialTests.MIDDLE);
        BankaiSpiritTests.stand(helper, sitter, BankaiTrialTests.FLOOR);
        if (BankaiTrialTests.refusedOnPeaceful(helper, byakuya, now)) {
            return;
        }
        BankaiFormTests.asset(helper, "textures/entity/senbonzakura_spirit.png");
        HihioZabimaruTests.clearingOnFailure(() -> SlowRoadTests.clear(byakuya, sitter), () -> {
            Tenshintai doll = TenshintaiTests.setDown(helper, byakuya, TenshintaiTests.DOLL);
            BankaiReleaseTests.released(helper, byakuya, ShikaiEvents.Result.RELEASED, "Senbonzakura's Shikai");
            TenshintaiTests.struck(helper, byakuya, doll);
            yieldsHisBankai(helper, byakuya, "doll");
            SlowRoadTests.pass(SoulLogic.get(sitter), SlowRoad.hoursTicks());
            sitter.setShiftKeyDown(true);
            sitter.setOnGround(true);
            SlowRoadTests.sit(sitter, now);
            yieldsHisBankai(helper, sitter, "slow road");
            SlowRoadTests.clear(byakuya, sitter);
        });
        helper.succeed();
    }

    /**
     * In Senbonzakura Kageyoshi his hand is empty: the blade has model 20, which is drawn at no size in a hand, with petals
     * in its slot, and he wears nothing for it. His blow is 4.5 all the same, at Shikai's speed, and a cut of his petals is
     * half again Shikai's: 7.820, of which a husk's armour lets 7.694 by. Sealed, it is the sealed blade again. Kills: a hilt
     * in the hand; a model the client lacks; empty hands that hit as a bare one does; Shikai's harm in Bankai.
     */
    @GameTest(template = "field")
    public static void hisBankaiEmptiesHisHand(GameTestHelper helper) {
        Husk foe = MenosTests.husk(helper, 9, 4);
        Player byakuya = BankaiReleaseTests.reached(helper, ZanpakutoSpirits.SENBONZAKURA);
        BankaiSpiritTests.stand(helper, byakuya, new Vec3(1.5, 3.0, 4.5));
        QuincyArtsTests.face(byakuya, foe.getBoundingBox().getCenter());
        BankaiReleaseTests.toBankai(helper, byakuya);
        ItemStack blade = byakuya.getMainHandItem();
        double speed = BankaiReleaseTests.modifier(blade, Attributes.ATTACK_SPEED, Item.BASE_ATTACK_SPEED_ID);
        helper.assertTrue(BankaiLook.worn(byakuya) == BankaiLook.SENBONZAKURA_KAGEYOSHI
                        && ZanpakutoTests.model(blade) == BankaiLook.SENBONZAKURA_KAGEYOSHI.model()
                        && Math.abs(BankaiReleaseTests.damageOf(blade) - 3.5) < 0.001 && Math.abs(speed + 2.4) < 0.001,
                "his hand shows " + BankaiLook.worn(byakuya) + ", and adds " + BankaiReleaseTests.damageOf(blade) + " and "
                        + speed);
        String models = "models/item/", petals = "senbonzakura_kageyoshi";
        JsonObject drawn = JsonParser.parseString(new String(BankaiFormTests.asset(helper, models + "asauchi.json"),
                StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("overrides").get(19).getAsJsonObject();
        String shown = new String(BankaiFormTests.asset(helper, models + petals + ".json"), StandardCharsets.UTF_8);
        BankaiFormTests.asset(helper, "textures/item/" + petals + ".png");
        helper.assertTrue(drawn.toString().equals("{\"predicate\":{\"custom_model_data\":20},\"model\":\"bleach:item/"
                + petals + "\"}") && shown.contains("\"thirdperson_righthand\": {\"scale\": [0, 0, 0]}")
                && shown.contains("\"thirdperson_lefthand\": {\"scale\": [0, 0, 0]}"), "it is drawn by " + drawn + shown);

        SoulData data = SoulLogic.get(byakuya);
        helper.assertTrue(ShikaiEvents.gather(byakuya) == ShikaiEvents.GatherResult.GATHERING, "no petals came in Bankai");
        for (int tick = 1; tick <= 25 && foe.getHealth() == 20.0F; tick++) {
            ShikaiEvents.tickArt(helper.getLevel(), byakuya, data, helper.getLevel().getGameTime() + tick);
        }
        helper.assertTrue(Math.abs(foe.getHealth() - 12.306F) < 0.01F, "a cut in Bankai left a husk " + foe.getHealth());
        helper.assertTrue(ShikaiEvents.seal(byakuya) == ShikaiEvents.Result.SEALED && ZanpakutoTests.model(blade) == 6
                && Cloud.placeOf(data) == null, "sealed, his blade has model " + ZanpakutoTests.model(blade));
        helper.succeed();
    }

    /**
     * Urahara sells no Tenshintai to a soul whose spirit gives no Bankai; Senbonzakura's he sells one. In Jinzen the slow
     * road is closed to it, and the visit ends on that; its time in Shikai is counted all the same. Senbonzakura's road asks
     * his soul for its hours. Kills: the doll kept from all, or from none; a silent visit; the hours stopped.
     */
    @GameTest(template = "empty")
    public static void aSpiritWithNoBankaiIsToldSo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        Player byakuya = ZanpakutoTests.named(helper, ZanpakutoSpirits.SENBONZAKURA);
        Player soiFon = ZanpakutoTests.named(helper, ZanpakutoSpirits.SUZUMEBACHI);
        SoulData data = SoulLogic.get(soiFon), his = SoulLogic.get(byakuya);
        helper.assertTrue(!UraharaCounter.waresFor(data, now, level).contains(ModItems.TENSHINTAI.get())
                && UraharaCounter.waresFor(his, now, level).contains(ModItems.TENSHINTAI.get())
                && SlowRoad.gate(level, his, now) == SlowRoad.Gate.HOURS, "Urahara sells Suzumebachi's soul a doll, or"
                + " Senbonzakura's none, or his road is " + SlowRoad.gate(level, his, now));
        soiFon.setShiftKeyDown(true);
        JinzenLogic.begin(soiFon, data, now);
        JinzenLogic.tick(soiFon, data, soiFon.getMainHandItem(), JinzenLogic.SETTLE_TICKS, now);
        List<Component> page = data.jinzen().page().lines();
        JinzenLogic.end(soiFon, data);
        BankaiReleaseTests.released(helper, soiFon, ShikaiEvents.Result.RELEASED, "Suzumebachi's Shikai");
        for (int tick = 0; tick < 20; tick++) {
            SlowRoad.count(soiFon, data, now);
        }
        String said = "jinzen.bleach.road.no_bankai";
        helper.assertTrue(page.getLast().equals(Component.translatable(said)) && Language.getInstance().has(said)
                && SlowRoad.ticks(data) == 20L, "the visit says " + page + ", and " + SlowRoad.ticks(data) + " ticks count");
        helper.succeed();
    }
}
