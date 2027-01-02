package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HeiligPfeil;
import io.github.masteryoga1.bleach.guide.KeyBook;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BowArts;
import io.github.masteryoga1.bleach.soul.Craft;
import io.github.masteryoga1.bleach.soul.OwnBows;
import io.github.masteryoga1.bleach.soul.OwnMove;
import io.github.masteryoga1.bleach.soul.QuincyArtsLogic;
import io.github.masteryoga1.bleach.soul.QuincyEvents;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.QuincyProgress;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what a spirit bow of its Quincy's own making does ({@link BowArts}): its draw, its arrows and its move. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BowArtsTests {
    private static final Vec3 SPOT = new Vec3(8.5, 2.0, 3.5);

    private BowArtsTests() {
    }

    private static BowDesign doing(SwordDesign.Part... parts) {
        BowDesign design = OwnBowTests.ONE.with(SwordDesign.Element.WIND);
        for (SwordDesign.Part part : parts) {
            design = design.with(part);
        }
        return design;
    }

    private static String make(Player player, BowDesign design) {
        return OwnBows.make(player, SoulLogic.get(player), Optional.ofNullable(design));
    }

    private static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    /** A mock Quincy of the second tier, its Cross in hand and its reishi full, who looks along the field and made this bow. */
    private static Player archer(GameTestHelper helper, BowDesign design) {
        SoulData data = QuincyTests.quincy(Bloodline.ECHT, 2, 400.0F);
        Player player = QuincyTests.archer(helper, data, SPOT.x, SPOT.z);
        player.setYRot(0.0F);
        player.setYHeadRot(0.0F);
        player.setXRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.QUINCY_CROSS.get()));
        QuincyLogic.setReishi(data, QuincyLogic.maxReishi(data));
        helper.assertTrue(make(player, design) == null, "it may not be made");
        return player;
    }

    private static Husk foe(GameTestHelper helper, double x, double z) {
        Husk foe = WhirlTests.husk(helper, x, z);
        foe.setOnGround(true);
        foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        return foe;
    }

    private static double hurt(Husk foe) {
        return foe.getMaxHealth() - foe.getHealth();
    }

    private static List<HeiligPfeil> arrows(GameTestHelper helper, Player archer) {
        return helper.getLevel().getEntitiesOfClass(HeiligPfeil.class, archer.getBoundingBox().inflate(40.0), arrow -> arrow.getOwner() == archer);
    }

    // ---- What is kept ----

    /** What it does is saved and sent with the design, and since when; a bow from before it did anything reads as the plain one. */
    @GameTest(template = "empty")
    public static void whatABowDoesIsKept(GameTestHelper helper) {
        BowDesign one = doing(SwordDesign.Element.SHADOW, BowDesign.Draw.HEAVY, BowDesign.Shot.GROW, BowDesign.Move.GIANT);
        CompoundTag saved = (CompoundTag) BowDesign.CODEC.encodeStart(NbtOps.INSTANCE, one).getOrThrow();
        helper.assertTrue(BowDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(one), "it changed on its way");
        saved.getCompound("arts").putString("move", "teapot");
        helper.assertTrue(BowDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(one.with(BowDesign.Move.VOLLEY)), "an unknown move spoils more");
        saved.remove("arts");
        helper.assertTrue(BowDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(one.doing(BowDesign.Arts.PLAIN)), "an old one does something else");
        for (SwordDesign.Part part : List.of(SwordDesign.Element.ICE, BowDesign.Draw.FAR, BowDesign.Shot.SEEK, BowDesign.Move.WALL)) {
            helper.assertTrue(one.with(part).has(part) && !one.has(part), "it does not take " + part);
        }
        SoulData data = QuincyTests.quincy(Bloodline.ECHT, 1, 200.0F);
        data.setQuincy(data.quincy().withBow(Optional.of(one)).withCraft(new Craft<>(Optional.of(one.arts()), 77L, 99L, 40)).withReishi(3.0F));
        CompoundTag record = (CompoundTag) QuincyProgress.CODEC.encodeStart(NbtOps.INSTANCE, data.quincy()).getOrThrow();
        helper.assertTrue(QuincyProgress.CODEC.parse(NbtOps.INSTANCE, record).getOrThrow().equals(data.quincy()), "it came back as another");
        record.remove("bow_craft");
        QuincyProgress old = QuincyProgress.CODEC.parse(NbtOps.INSTANCE, record).getOrThrow();
        helper.assertTrue(old.craft().equals(Craft.none()) && old.bow().equals(Optional.of(one)), "a bow from before came to " + old);
        helper.succeed();
    }

    /** All that it can do has a name of its own, and words for what it does. */
    @GameTest(template = "empty")
    public static void allABowDoesHasWords(GameTestHelper helper) {
        for (SwordDesign.Part[] kind : List.<SwordDesign.Part[]>of(BowDesign.Draw.values(), BowDesign.Shot.values(), BowDesign.Move.values())) {
            Set<String> names = new HashSet<>();
            for (SwordDesign.Part part : kind) {
                helper.assertTrue(Language.getInstance().has(part.key()) && Language.getInstance().has(part.key() + ".desc")
                        && names.add(Language.getInstance().getOrDefault(part.key())), "no words of its own: " + part.key());
            }
        }
        helper.succeed();
    }

    /** What it does may change only some minutes after the last time, its looks at once; nobody gets around it by taking the old bow back. */
    @GameTest(template = "field")
    public static void aBowKeepsItsPowerForAWhile(GameTestHelper helper) {
        BowDesign one = doing(BowDesign.Move.RAIN);
        Player player = archer(helper, one);
        SoulData data = SoulLogic.get(player);
        helper.assertTrue("rests".equals(make(player, one.with(BowDesign.Draw.QUICK))) && data.quincy().bow().equals(Optional.of(one)), "it does another thing already");
        helper.assertTrue(make(player, one.with(BowDesign.Shape.WEB).called("Spinne")) == null && make(player, null) == null, "its looks may not change");
        helper.assertTrue(!BowArts.press(player, data, now(helper)), "let go, it still does something");
        helper.assertTrue("rests".equals(make(player, one.with(BowDesign.Move.WALL))) && make(player, one) == null, "the old one may not come back");
        data.setQuincy(data.quincy().withCraft(new Craft<>(data.quincy().craft().arts(), now(helper) - 1200L * BleachConfig.get(BleachConfig.OWN_BOW_WAIT_MINUTES), 0L, 0)));
        helper.assertTrue(make(player, one.with(BowDesign.Move.WALL)) == null, "it may still not change");
        OwnBows.rested(data);
        helper.assertTrue(make(player, one) == null, "the command does not let it change");
        // One of a world from before it could do anything: a new name is no new power, and a first power does not have to wait.
        data.setQuincy(data.quincy().withCraft(Craft.none()));
        helper.assertTrue(make(player, one.called("Spinne")) == null && OwnBows.rests(data, now(helper)) == 0L, "a new name has to wait");
        helper.assertTrue(make(player, one.with(BowDesign.Move.WALL)) == null && OwnBows.rests(data, now(helper)) > 0L, "the first power has to wait");
        helper.succeed();
    }

    // ---- The draw ----

    /** A quicker bow does less with each arrow and a slower one more, none more than another in the same time; others see how it is drawn. */
    @GameTest(template = "field")
    public static void noDrawIsTheBest(GameTestHelper helper) {
        for (BowDesign.Draw draw : BowDesign.Draw.values()) {
            for (int plain : new int[]{10, 15, 20, 40}) {
                // Two ticks go by between one arrow and the next draw, whatever the bow.
                double pace = draw.share(plain) * (plain + 2.0) / (draw.ticks(plain) + 2.0);
                helper.assertTrue(pace > 0.9 && pace < 1.03, draw + " does " + pace + " times as much as a bow of " + plain + " ticks");
            }
            Player player = archer(helper, doing(draw));
            SoulData data = SoulLogic.get(player);
            int ticks = QuincyArtsLogic.drawTicks(data), look = QuincyArtsLogic.quincyLook(data);
            helper.assertTrue(ticks == draw.ticks(QuincyLogic.FULL_DRAW_TICKS) && QuincyArtsLogic.drawTicksForLook(look) == ticks && QuincyArtsLogic.letterOf(look) == null,
                    draw + " takes " + ticks + ", and looks like " + look);
            float had = QuincyLogic.reishi(data);
            QuincyEvents.release(player, ticks);
            QuincyTests.assertNear(helper, had - QuincyLogic.reishi(data), QuincyLogic.shotCost(1.0F) * draw.share(QuincyLogic.FULL_DRAW_TICKS), "what " + draw + " costs");
            arrows(helper, player).forEach(HeiligPfeil::discard);
            player.discard();
        }
        helper.succeed();
    }

    // ---- Its arrows ----

    /** One drawn all the way does what was chosen, in all no more than a plain one and its like; a tap is a plain arrow. */
    @GameTest(template = "field")
    public static void eachShotIsWorthAnother(GameTestHelper helper) {
        for (BowDesign.Shot shot : BowDesign.Shot.values()) {
            Player player = archer(helper, doing(shot));
            SoulData data = SoulLogic.get(player);
            float plain = QuincyLogic.arrowDamage(data, 1.0F);
            QuincyEvents.fire(player, data, 1.0F);
            List<HeiligPfeil> loosed = arrows(helper, player);
            helper.assertTrue(loosed.size() == (shot == BowDesign.Shot.FAN ? 3 : 1), shot + " loosed " + loosed.size());
            double most = loosed.stream().mapToDouble(HeiligPfeil::damage).max().orElse(0.0);
            QuincyTests.assertNear(helper, most, plain * 0.93 * shot.share, "what " + shot + " does");
            loosed.forEach(HeiligPfeil::discard);
            QuincyEvents.fire(player, data, 0.5F);
            loosed = arrows(helper, player);
            helper.assertTrue(loosed.size() == 1 && loosed.getFirst().damage() == QuincyLogic.arrowDamage(data, 0.5F), "a tap of " + shot + " is " + loosed);
            loosed.forEach(HeiligPfeil::discard);
            make(player, null);
            QuincyEvents.fire(player, data, 1.0F);
            loosed = arrows(helper, player);
            helper.assertTrue(loosed.size() == 1 && loosed.getFirst().damage() == plain, "without it, its bow looses " + loosed);
            loosed.forEach(HeiligPfeil::discard);
            player.discard();
        }
        helper.succeed();
    }

    /** One that bursts hurts who stands beside whom it strikes, one that grows does more far off, and one that seeks turns to who is near its way. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void arrowsBurstGrowAndSeek(GameTestHelper helper) {
        GameTestSequence steps = helper.startSequence();
        shoots(helper, steps, BowDesign.Shot.BURST, 0.0F, () -> List.of(foe(helper, 8.5, 9.0), foe(helper, 10.0, 9.0)), (plain, foes) ->
                hurt(foes.get(0)) > 0.0 && hurt(foes.get(1)) > 0.0 && hurt(foes.get(1)) < hurt(foes.get(0)));
        shoots(helper, steps, BowDesign.Shot.PIERCE, 0.0F, () -> List.of(foe(helper, 8.5, 9.0), foe(helper, 10.0, 9.0)), (plain, foes) ->
                hurt(foes.get(0)) > 0.0 && hurt(foes.get(1)) == 0.0);
        shoots(helper, steps, BowDesign.Shot.GROW, 0.0F, () -> List.of(foe(helper, 8.5, 5.0)), (plain, foes) ->
                hurt(foes.getFirst()) > plain * 0.5 && hurt(foes.getFirst()) < plain * 0.8);
        shoots(helper, steps, BowDesign.Shot.GROW, 0.0F, () -> List.of(foe(helper, 8.5, 15.0)), (plain, foes) -> hurt(foes.getFirst()) > plain * 0.82);
        shoots(helper, steps, BowDesign.Shot.SEEK, 10.0F, () -> List.of(foe(helper, 8.5, 14.5)), (plain, foes) -> hurt(foes.getFirst()) > 0.0);
        shoots(helper, steps, BowDesign.Shot.PIERCE, 10.0F, () -> List.of(foe(helper, 8.5, 14.5)), (plain, foes) -> hurt(foes.getFirst()) == 0.0);
        steps.thenSucceed();
    }

    private interface Check {
        boolean holds(double plain, List<Husk> foes);
    }

    /** Looses one full draw turned aside by so many degrees at these, and judges some ticks later what it did. */
    private static void shoots(GameTestHelper helper, GameTestSequence steps, BowDesign.Shot shot, float aside, Supplier<List<Husk>> foes, Check check) {
        Player[] player = new Player[1];
        List<Husk>[] stood = new List[1];
        steps.thenExecute(() -> {
            player[0] = archer(helper, doing(shot));
            player[0].setYRot(aside);
            player[0].setYHeadRot(aside);
            stood[0] = foes.get();
            QuincyEvents.fire(player[0], SoulLogic.get(player[0]), 1.0F);
        }).thenExecuteAfter(12, () -> {
            double plain = QuincyLogic.arrowDamage(SoulLogic.get(player[0]), 1.0F);
            List<Double> hurt = stood[0].stream().map(BowArtsTests::hurt).toList();
            helper.assertTrue(check.holds(plain, stood[0]), shot + " did " + hurt + ", and a plain one does " + plain);
            stood[0].forEach(Husk::discard);
            arrows(helper, player[0]).forEach(HeiligPfeil::discard);
            player[0].discard();
        });
    }

    /** One that bounces comes off a wall at the angle it met it, and strikes who stands round the corner; any other ends there. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void arrowsGlanceOffWalls(GameTestHelper helper) {
        for (int z = 6; z < 16; z++) {
            for (int y = 2; y < 6; y++) {
                helper.setBlock(12, y, z, Blocks.STONE);
            }
        }
        GameTestSequence steps = helper.startSequence();
        // From x 8.5 at 45 degrees it meets the wall's face (x 12) 3.5 on, and would be back at x 8.5 after 7.
        shoots(helper, steps, BowDesign.Shot.BOUNCE, -45.0F, () -> List.of(foe(helper, 9.5, 9.5)), (plain, foes) -> hurt(foes.getFirst()) > 0.0);
        shoots(helper, steps, BowDesign.Shot.PIERCE, -45.0F, () -> List.of(foe(helper, 9.5, 9.5)), (plain, foes) -> hurt(foes.getFirst()) == 0.0);
        steps.thenSucceed();
    }

    // ---- Its move ----

    /** Each move, asked first in the tick after its key as in a real game, does to whoever is before it no more than its page says, and but for the wall something; it costs reishi, and then rests. */
    @GameTest(template = "field", timeoutTicks = 600)
    public static void eachMoveOfABowDoesItsShare(GameTestHelper helper) {
        GameTestSequence steps = helper.startSequence();
        for (BowDesign.Move move : BowDesign.Move.values()) {
            Player[] player = new Player[1];
            Husk[] foes = new Husk[2];
            steps.thenExecute(() -> {
                player[0] = archer(helper, doing(move));
                foes[0] = foe(helper, 8.5, 9.5);
                foes[1] = foe(helper, 1.5, 14.5);
                player[0].lookAt(EntityAnchorArgument.Anchor.EYES, foes[0].getBoundingBox().getCenter());
                SoulData data = SoulLogic.get(player[0]);
                float had = QuincyLogic.reishi(data);
                helper.assertTrue(BowArts.press(player[0], data, now(helper)), "no " + move);
                QuincyTests.assertNear(helper, had - QuincyLogic.reishi(data), move.cost * QuincyLogic.shotCost(1.0F), "what " + move + " costs");
                helper.assertTrue(!BowArts.press(player[0], data, now(helper)) && data.quincy().craft().readyAt() == now(helper) + 20L * move.seconds, "twice at once: " + move);
            }).thenIdle(1).thenExecuteFor(50, () -> OwnMove.tick(player[0], SoulLogic.get(player[0]), now(helper))).thenExecute(() -> {
                double did = hurt(foes[0]), full = QuincyLogic.arrowDamage(SoulLogic.get(player[0]), 1.0F);
                helper.assertTrue(did <= full * move.share * 1.01 && did >= full * move.share * 0.95 - 1.0E-3, move + " did " + did / full + " full draws, not " + move.share);
                helper.assertTrue(hurt(foes[1]) == 0.0, move + " struck one far beside it");
                helper.assertTrue(foes[0].hasEffect(ModEffects.BAKUDO_HELD) == (move == BowDesign.Move.CAGE) || move == BowDesign.Move.CAGE, move + " holds it");
                arrows(helper, player[0]).forEach(HeiligPfeil::discard);
                List.of(foes).forEach(Husk::discard);
                player[0].discard();
            });
        }
        steps.thenSucceed();
    }

    /** Its wall takes half of what comes from before it, as long as the Cross is in hand; and its net holds. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void aWallOfLightStands(GameTestHelper helper) {
        Player player = archer(helper, doing(BowDesign.Move.WALL));
        SoulData data = SoulLogic.get(player);
        Husk foe = foe(helper, 8.5, 6.0);
        float plain = blow(player, foe);
        helper.assertTrue(BowArts.press(player, data, now(helper)), "no wall");
        float behind = blow(player, foe);
        foe.moveTo(helper.absoluteVec(new Vec3(8.5, 2.0, 1.0)));
        float back = blow(player, foe);
        foe.moveTo(helper.absoluteVec(new Vec3(8.5, 2.0, 6.0)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        OwnMove.tick(player, data, now(helper) + 1L);
        float after = blow(player, foe);
        helper.assertTrue(plain > 0.0F && Math.abs(behind - plain / 2.0F) < 0.05F && Math.abs(back - plain) < 0.05F && Math.abs(after - plain) < 0.05F,
                "a blow of " + plain + " does " + behind + " through it, " + back + " from behind and " + after + " after it");
        player.discard();
        Player other = archer(helper, doing(BowDesign.Move.CAGE));
        helper.assertTrue(BowArts.press(other, SoulLogic.get(other), now(helper)) && foe.hasEffect(ModEffects.BAKUDO_HELD), "its net does not hold");
        helper.succeed();
    }

    private static float blow(Player on, Husk from) {
        on.setHealth(on.getMaxHealth());
        on.invulnerableTime = 0;
        on.hurt(on.damageSources().mobAttack(from), 6.0F);
        return on.getMaxHealth() - on.getHealth();
    }

    /** The Technique key is its own with the Cross in hand alone, and it does nothing, for nothing, bound, sealed away or without reishi. Without the Cross it is told to take it. */
    @GameTest(template = "field")
    public static void theKeyCallsOnItsMove(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, SPOT);
        SoulData data = QuincyTests.quincy(Bloodline.ECHT, 2, 400.0F);
        player.setData(SoulAttachments.SOUL, data);
        QuincyLogic.setReishi(data, QuincyLogic.maxReishi(data));
        float full = QuincyLogic.reishi(data);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.QUINCY_CROSS.get()));
        helper.assertTrue(line(data, helper).filter(line -> !line.now()).isPresent(), "its keys say " + line(data, helper));
        ShikaiEvents.onKey(player, ZanpakutoKey.TECHNIQUE_PRESS);
        helper.assertTrue(QuincyLogic.reishi(data) == full, "a plain bow has a move");
        make(player, doing(BowDesign.Move.WALL));
        helper.assertTrue(line(data, helper).filter(KeyBook.Line::now).isPresent(), "its keys do not tell of it");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ShikaiEvents.onKey(player, ZanpakutoKey.TECHNIQUE_PRESS);
        helper.assertTrue(QuincyLogic.reishi(data) == full && SchriftTests.said(player).equals("message.bleach.own_bow.cross"), "without its Cross it is told " + SchriftTests.said(player));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.QUINCY_CROSS.get()));
        player.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        ShikaiEvents.onKey(player, ZanpakutoKey.TECHNIQUE_PRESS);
        helper.assertTrue(QuincyLogic.reishi(data) == full, "its bound arms did it");
        player.removeEffect(ModEffects.BAKUDO_BOUND);
        QuincyLogic.setReishi(data, 2.0F);
        ShikaiEvents.onKey(player, ZanpakutoKey.TECHNIQUE_PRESS);
        helper.assertTrue(QuincyLogic.reishi(data) == 2.0F && SchriftTests.said(player).equals("message.bleach.own_bow.reishi"), "without reishi it is told " + SchriftTests.said(player));
        QuincyLogic.setReishi(data, full);
        ShikaiEvents.onKey(player, ZanpakutoKey.TECHNIQUE_PRESS);
        helper.assertTrue(QuincyLogic.reishi(data) < full && data.quincy().craft().readyAt() > now(helper), "it is told " + SchriftTests.said(player));
        helper.assertTrue(OwnMove.goesOn(data), "its wall does not stand");
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(player, Level.OVERWORLD, Level.NETHER));
        helper.assertTrue(!OwnMove.goesOn(data), "its move goes on in another world");
        helper.succeed();
    }

    private static Optional<KeyBook.Line> line(SoulData data, GameTestHelper helper) {
        return KeyBook.page(data, now(helper)).stream().filter(line -> line.id().equals("own_bow")).findFirst();
    }
}
