package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.guide.KeyBook;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Craft;
import io.github.masteryoga1.bleach.soul.FullbringArts;
import io.github.masteryoga1.bleach.soul.FullbringEvents;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.FullbringShare;
import io.github.masteryoga1.bleach.soul.OwnFullbrings;
import io.github.masteryoga1.bleach.soul.OwnMove;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ShareEvents;
import io.github.masteryoga1.bleach.soul.ShareLogic;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what a Fullbring of its bearer's own making does ({@link FullbringArts}): its move, and what that costs. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FullbringArtsTests {
    private static final Vec3 SPOT = new Vec3(8.5, 2.0, 3.5);

    private FullbringArtsTests() {
    }

    private static FullbringDesign doing(FullbringDesign.Move move) {
        return OwnFullbringTests.ONE.with(SwordDesign.Element.WIND).with(move);
    }

    private static String make(Player soul, FullbringDesign design) {
        return OwnFullbrings.make(soul, SoulLogic.get(soul), Optional.ofNullable(design));
    }

    private static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    /** Gives this body the soul of a Fullbringer of this tier, with what it cherishes in this slot, drawn out already or not. */
    private static SoulData cherishes(Player player, Item what, EquipmentSlot slot, int tier, boolean out) {
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 400.0F);
        UUID id = UUID.randomUUID();
        data.setFullbring(new FullbringProgress(true, Optional.of(id)));
        data.setTier(PowerPath.FULLBRING, tier);
        player.setData(SoulAttachments.SOUL, data);
        ItemStack object = new ItemStack(what);
        object.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(player.getUUID(), id, 20, out));
        player.setItemSlot(slot, object);
        return data;
    }

    /** A mock Fullbringer with its clock drawn out, who looks along the field and made this Fullbring. */
    private static Player bearer(GameTestHelper helper, FullbringDesign design, int tier) {
        Player player = QuincyTests.archer(helper, ShinigamiTests.soul(SoulState.HUMAN, 400.0F), SPOT.x, SPOT.z);
        cherishes(player, Items.CLOCK, EquipmentSlot.MAINHAND, tier, true);
        player.setYRot(0.0F);
        player.setYHeadRot(0.0F);
        player.setXRot(0.0F);
        helper.assertTrue(make(player, design) == null, "it may not be made");
        return player;
    }

    private static Husk foe(GameTestHelper helper, double x, double z, double stands) {
        Husk foe = WhirlTests.husk(helper, x, z);
        foe.setOnGround(true);
        foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(stands);
        return foe;
    }

    private static double hurt(Husk foe) {
        return foe.getMaxHealth() - foe.getHealth();
    }

    // ---- What is kept ----

    /** What it does is saved and sent with the design, and since when; a Fullbring from before it did anything reads as the plain one. */
    @GameTest(template = "empty")
    public static void whatAFullbringDoesIsKept(GameTestHelper helper) {
        FullbringDesign one = OwnFullbringTests.ONE.with(SwordDesign.Element.SHADOW).with(FullbringDesign.Move.MAGNET);
        CompoundTag saved = (CompoundTag) FullbringDesign.CODEC.encodeStart(NbtOps.INSTANCE, one).getOrThrow();
        helper.assertTrue(FullbringDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(one) && one.has(FullbringDesign.Move.MAGNET)
                && !one.has(FullbringDesign.Move.FIST), "it changed on its way");
        saved.getCompound("arts").putString("move", "teapot");
        helper.assertTrue(FullbringDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(one.with(FullbringDesign.Move.FIST)), "an unknown move spoils more");
        saved.remove("arts");
        helper.assertTrue(FullbringDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(one.doing(FullbringDesign.Arts.PLAIN)), "an old one does something else");
        FullbringProgress had = new FullbringProgress(true).withDesign(Optional.of(one)).withCraft(new Craft<>(Optional.of(one.arts()), 77L, 99L, 40)).withMastery(3).withRegained(true);
        CompoundTag record = (CompoundTag) FullbringProgress.CODEC.encodeStart(NbtOps.INSTANCE, had).getOrThrow();
        helper.assertTrue(had.craft().changedAt() == 77L && FullbringProgress.CODEC.parse(NbtOps.INSTANCE, record).getOrThrow().equals(had), "it came back as another");
        record.remove("design_craft");
        FullbringProgress old = FullbringProgress.CODEC.parse(NbtOps.INSTANCE, record).getOrThrow();
        helper.assertTrue(old.craft().equals(Craft.none()) && old.design().equals(Optional.of(one)), "one from before came to " + old);
        helper.succeed();
    }

    /** Every move has a name of its own, and words for what it does. */
    @GameTest(template = "empty")
    public static void allAFullbringDoesHasWords(GameTestHelper helper) {
        Set<String> names = new HashSet<>();
        for (FullbringDesign.Move move : FullbringDesign.Move.values()) {
            helper.assertTrue(Language.getInstance().has(move.key()) && Language.getInstance().has(move.key() + ".desc")
                    && names.add(Language.getInstance().getOrDefault(move.key())), "no words of its own: " + move.key());
        }
        helper.succeed();
    }

    /** What it does may change only some minutes after the last time, its looks at once; nobody gets around it by taking the old look back. */
    @GameTest(template = "field")
    public static void aFullbringKeepsItsPowerForAWhile(GameTestHelper helper) {
        FullbringDesign one = doing(FullbringDesign.Move.SPIN);
        Player player = bearer(helper, one, 1);
        SoulData data = SoulLogic.get(player);
        helper.assertTrue("rests".equals(make(player, one.with(FullbringDesign.Move.FIST))) && data.fullbring().design().equals(Optional.of(one)), "it does another thing already");
        helper.assertTrue(make(player, one.with(FullbringDesign.Form.BOOK).called("Page", "Read")) == null && make(player, null) == null, "its looks may not change");
        helper.assertTrue(!FullbringArts.press(player, data, now(helper)), "let go, it still does something");
        helper.assertTrue("rests".equals(make(player, one.with(FullbringDesign.Move.PARTY))) && make(player, one) == null, "the old one may not come back");
        data.setFullbring(data.fullbring().withCraft(new Craft<>(data.fullbring().craft().arts(), now(helper) - 1200L * BleachConfig.get(BleachConfig.OWN_FULLBRING_WAIT_MINUTES), 0L, 0)));
        helper.assertTrue(make(player, one.with(FullbringDesign.Move.PARTY)) == null, "it may still not change");
        OwnFullbrings.rested(data);
        helper.assertTrue(make(player, one) == null, "the command does not let it change");
        helper.succeed();
    }

    // ---- Its move ----

    /** Each move, asked first in the tick of its key or in the next as in a real game, does to whoever is near no more than its page says, and no more than a share of somebody else's; it costs reiryoku, and then rests. */
    @GameTest(template = "field", timeoutTicks = 800)
    public static void eachMoveOfAFullbringDoesItsShare(GameTestHelper helper) {
        GameTestSequence steps = helper.startSequence();
        for (FullbringDesign.Move move : FullbringDesign.Move.values()) {
            for (int tier = 1; tier <= 2; tier++) {
                boolean full = tier == 2;
                int of = tier;
                Player[] player = new Player[1];
                Husk[] foes = new Husk[2];
                steps.thenExecute(() -> {
                    player[0] = bearer(helper, doing(move), of);
                    foes[0] = foe(helper, 8.5, 6.5, 1.0);
                    foes[1] = foe(helper, 1.0, 3.0, 1.0);
                    player[0].lookAt(EntityAnchorArgument.Anchor.EYES, foes[0].getBoundingBox().getCenter());
                    SoulData data = SoulLogic.get(player[0]);
                    float had = data.reiryoku(), most = ShareLogic.harm(player[0], data, FullbringShare.CROSS_OF_SCAFFOLD, full);
                    helper.assertTrue(FullbringArts.harm(data, move.share) <= most, move + " does " + FullbringArts.harm(data, move.share) + ", more than Ginjō's share, " + most);
                    helper.assertTrue(FullbringArts.press(player[0], data, now(helper)), "no " + move);
                    QuincyTests.assertNear(helper, had - data.reiryoku(), move.cost * data.maxReiryoku(), "what " + move + " costs");
                    helper.assertTrue(!FullbringArts.press(player[0], data, now(helper)) && ShareLogic.record(data).readyAt() == now(helper) + 20L * move.seconds, "twice at once: " + move);
                }).thenIdle(tier - 1).thenExecuteFor(20, () -> OwnMove.tick(player[0], SoulLogic.get(player[0]), now(helper))).thenExecute(() -> {
                    SoulData data = SoulLogic.get(player[0]);
                    double did = hurt(foes[0]), due = FullbringArts.harm(data, move.share);
                    helper.assertTrue(did <= due * 1.01 && did >= due * 0.95 - 1.0E-3, move + " did " + did + ", not " + due);
                    helper.assertTrue(hurt(foes[1]) == 0.0 && !OwnMove.goesOn(data), move + " goes on, or struck one far beside it");
                    List.of(foes).forEach(Husk::discard);
                    player[0].discard();
                });
            }
        }
        steps.thenSucceed();
    }

    /** Whom the magnet meets comes nearer. */
    @GameTest(template = "field", timeoutTicks = 60)
    public static void aMagnetPulls(GameTestHelper helper) {
        Player player = bearer(helper, doing(FullbringDesign.Move.MAGNET).with(SwordDesign.Element.LIGHT), 1);
        Husk foe = foe(helper, 8.5, 12.0, 0.0);
        foe.setNoAi(false);
        double was = foe.distanceTo(player);
        helper.assertTrue(FullbringArts.press(player, SoulLogic.get(player), now(helper)) && foe.getDeltaMovement().z < -0.5, "it is not pulled: " + foe.getDeltaMovement());
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(foe.distanceTo(player) < was - 2.5 && foe.distanceTo(player) > 0.8, "it was " + was + " off, and is " + foe.distanceTo(player));
            helper.succeed();
        });
    }

    /** A party is for its bearer and the friends about it, and for nobody else. */
    @GameTest(template = "field")
    public static void aPartyIsForFriends(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, SPOT), friend = TestPlayers.join(helper, GameType.SURVIVAL, SPOT.add(3.0, 0.0, 0.0)),
                other = TestPlayers.join(helper, GameType.SURVIVAL, SPOT.add(-3.0, 0.0, 0.0));
        FriendsTests.team(helper, player, friend);
        SoulData data = cherishes(player, Items.CLOCK, EquipmentSlot.MAINHAND, 1, true);
        helper.assertTrue(make(player, doing(FullbringDesign.Move.PARTY)) == null && FullbringArts.press(player, data, now(helper)), "no party");
        for (ServerPlayer each : List.of(player, friend, other)) {
            boolean glad = each.hasEffect(MobEffects.MOVEMENT_SPEED) && each.hasEffect(MobEffects.DAMAGE_RESISTANCE);
            helper.assertTrue(glad == (each != other), (each == player ? "its bearer" : each == friend ? "its friend" : "a stranger") + (glad ? " is at the party" : " is not"));
        }
        helper.succeed();
    }

    /** This player has a Fullbring, drawn out, whose move is a party. */
    static void parties(GameTestHelper helper, ServerPlayer player) {
        cherishes(player, Items.CLOCK, EquipmentSlot.MAINHAND, 1, true);
        helper.assertTrue(make(player, doing(FullbringDesign.Move.PARTY)) == null, "no such Fullbring");
    }

    /** It draws it out, if that is sealed, and gives one. */
    static void party(GameTestHelper helper, ServerPlayer player) {
        ItemStack object = player.getMainHandItem();
        FullbringBond bond = object.get(ModComponents.FULLBRING_BOND.get());
        object.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(bond.owner(), bond.id(), bond.minutes(), true));
        SoulLogic.get(player).setReiryoku(SoulLogic.get(player).maxReiryoku());
        helper.assertTrue(FullbringArts.press(player, SoulLogic.get(player), now(helper)), "no party");
    }

    /**
     * The Technique key is its own while it is drawn out and no zanpakutō is in hand; it does nothing, for nothing, asleep, bound or
     * without reiryoku; it and a share of somebody else's have one rest; and sealed, it ends.
     */
    @GameTest(template = "field")
    public static void theKeyCallsOnAFullbring(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, SPOT);
        SoulData data = cherishes(player, Items.IRON_BOOTS, EquipmentSlot.FEET, 1, true);
        float had = data.reiryoku();
        helper.assertTrue(line(data, helper).filter(line -> !line.now()).isPresent(), "its keys say " + line(data, helper));
        press(player);
        helper.assertTrue(data.reiryoku() == had, "a plain Fullbring has a move");
        make(player, doing(FullbringDesign.Move.SPIN));
        helper.assertTrue(line(data, helper).filter(KeyBook.Line::now).isPresent(), "its keys do not tell of it");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
        press(player);
        helper.assertTrue(data.reiryoku() == had, "a zanpakutō's key is its own");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        press(player);
        helper.assertTrue(data.reiryoku() == had, "its bound arms did it");
        player.removeEffect(ModEffects.BAKUDO_BOUND);
        data.setReiryoku(5.0F);
        press(player);
        helper.assertTrue(data.reiryoku() == 5.0F && SchriftTests.said(player).equals("message.bleach.own_fullbring.reiryoku"), "without reiryoku it is told " + SchriftTests.said(player));
        data.setReiryoku(had);
        press(player);
        helper.assertTrue(data.reiryoku() < had && OwnMove.goesOn(data), "it is told " + SchriftTests.said(player));
        FullbringEvents.seal(player.getItemBySlot(EquipmentSlot.FEET));
        OwnMove.tick(player, data, now(helper));
        helper.assertTrue(!OwnMove.goesOn(data) && !FullbringArts.press(player, data, now(helper)) && SchriftTests.said(player).equals("message.bleach.own_fullbring.sealed"),
                "asleep it is told " + SchriftTests.said(player));
        press(player);
        helper.assertTrue(SchriftTests.said(player).equals("message.bleach.own_fullbring.sealed"), "asleep its key tells it " + SchriftTests.said(player));
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        boots.set(ModComponents.FULLBRING_BOND.get(), FullbringLogic.bond(boots).orElseThrow().withReleased(true));
        ShareTests.beats(player, Person.MOE);
        helper.assertTrue(!ShareEvents.press(player, data, now(helper)) && SchriftTests.said(player).equals("message.bleach.share.rests"), "a share is not at rest too, but tells " + SchriftTests.said(player));
        helper.succeed();
    }

    private static void press(ServerPlayer player) {
        ShikaiEvents.onKey(player, ZanpakutoKey.TECHNIQUE_PRESS);
    }

    private static Optional<KeyBook.Line> line(SoulData data, GameTestHelper helper) {
        return KeyBook.page(data, now(helper)).stream().filter(line -> line.id().equals("own_fullbring")).findFirst();
    }
}
