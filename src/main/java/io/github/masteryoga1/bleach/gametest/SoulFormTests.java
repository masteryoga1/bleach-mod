package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.FullbringEvents;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for a soul out of its body: leaving it and who may not, going back in with the worse of two sets of wounds, the
 * body laid out again by its soul's ticks, who can harm it, and what its death makes of its soul.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SoulFormTests {
    /** Where a test's soul leaves its body, and where it goes from there: on the field's floor. */
    static final Vec3 HERE = new Vec3(8.25, 2.0, 8.75), THERE = new Vec3(11.5, 2.0, 5.5);

    private SoulFormTests() {
    }

    // ---- Helpers ----

    /** A soul stood at {@link #HERE} on the floor, its body, if it leaves one, cleared away as the test ends. */
    static <T extends Player> T stood(GameTestHelper helper, T player, SoulData soul) {
        player.setData(SoulAttachments.SOUL, soul);
        Vec3 at = helper.absoluteVec(HERE);
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setOnGround(true);
        ChunkPos chunk = new ChunkPos(BlockPos.containing(at));
        ShakonmakuTests.hold(helper, helper.getLevel(), chunk.x, chunk.z).atEnd(() -> {
            LeftBody body = LeftBody.standing(player.getUUID());
            if (body != null) {
                body.discard();
            }
        });
        return player;
    }

    static Player mock(GameTestHelper helper, SoulData soul) {
        return stood(helper, helper.makeMockPlayer(GameType.SURVIVAL), soul);
    }

    static ServerPlayer joined(GameTestHelper helper, SoulData soul) {
        return stood(helper, TestPlayers.join(helper, GameType.SURVIVAL, HERE), soul);
    }

    /** This soul leaves its body, or the test fails saying why it could not; the body. */
    static LeftBody left(GameTestHelper helper, Player soul) {
        String refusal = SoulForm.leave(soul, false);
        LeftBody body = LeftBody.standing(soul.getUUID());
        helper.assertTrue(refusal == null && body != null && body.isOf(soul), "the soul did not leave its body: " + refusal);
        body.tickCount = LeftBody.SETTLE_TICKS;
        return body;
    }

    /** A name tag with another name on it. */
    private static ItemStack tag() {
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("Aizen"));
        return tag;
    }

    static BodyRecord record(Player soul) {
        return SoulLogic.get(soul).body();
    }

    // ---- Tests ----

    /**
     * A Substitute leaves its body, which lies where it stood with its share of health, plain flesh to all; the soul is a
     * spirit, shown so, still a living Human with its power. Another's hand on the body does nothing. Its own puts it back
     * where the body lay, as hurt as the worse hurt of the two, and the body is gone.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void aSoulLeavesItsBodyAndGoesBack(GameTestHelper helper) {
        ServerPlayer soul = joined(helper, ShinigamiTests.substitute(80.0F));
        Player other = mock(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        soul.setHealth(15.0F);
        LeftBody body = left(helper, soul);
        Vec3 lay = body.position();
        SoulData data = SoulLogic.get(soul);
        helper.assertTrue(lay.distanceTo(helper.absoluteVec(HERE)) < 0.01 && Math.abs(body.healthShare() - 0.75F) < 0.01F,
                "the body lay at " + lay + " with " + body.healthShare() + " of its health");
        helper.assertTrue(body.getBbHeight() < 0.5F, "the body is " + body.getBbHeight() + " blocks high, lying down");
        helper.assertTrue(SoulLogic.isSpirit(soul) && !SoulLogic.isSpirit(body) && data.state() == SoulState.HUMAN
                        && SoulAppearance.of(soul, data).bodyLook() == (BodyRecord.LOOK_OUT | BodyRecord.LOOK_GARB)
                        && SoulAppearance.of(soul, data).chainFraction() == 0.0F,
                "a soul out of its body is no spirit, its body is one, or it does not show in its uniform");
        helper.assertTrue("already".equals(SoulForm.leave(soul, false)), "a soul out of its body left it again");
        other.setItemInHand(InteractionHand.MAIN_HAND, tag());
        other.interactOn(body, InteractionHand.MAIN_HAND);
        helper.assertTrue(other.getMainHandItem().getCount() == 1 && body.getName().equals(soul.getName()),
                "a name tag renamed the body " + body.getName().getString());
        helper.assertTrue(record(soul).kind() == BodyRecord.Kind.LEFT && body.isAlive(), "another's hand moved the soul");
        soul.teleportTo(helper.absoluteVec(THERE).x, lay.y, helper.absoluteVec(THERE).z);
        body.setHealth(6.0F);
        soul.interactOn(body, InteractionHand.MAIN_HAND);
        helper.assertTrue(record(soul).equals(BodyRecord.NONE) && body.isRemoved() && !SoulLogic.isSpirit(soul),
                "the soul did not go back in: " + record(soul));
        helper.assertTrue(soul.position().distanceTo(lay) < 0.01 && Math.abs(soul.getHealth() - 6.0F) < 0.01F,
                "the soul got up at " + soul.position() + " with " + soul.getHealth() + " health");
        // The other way about: the soul was hurt, the body was not.
        soul.setOnGround(true);
        soul.setHealth(20.0F);
        body = left(helper, soul);
        soul.setHealth(4.0F);
        helper.assertTrue(SoulForm.goBack(soul, body) == null && Math.abs(soul.getHealth() - 4.0F) < 0.01F,
                "a hurt soul healed by going back in: " + soul.getHealth());
        helper.succeed();
    }

    /** Only a living soul that knows of spirits leaves its body, from firm ground, held by nothing, where soul form is on. */
    @GameTest(template = "field")
    public static void whoCannotLeaveTheirBody(GameTestHelper helper) {
        for (Map.Entry<String, SoulData> each : Map.of("none", ShinigamiTests.soul(SoulState.PLUS, 80.0F),
                "gigai.outside", ShinigamiTests.soul(SoulState.SHINIGAMI, 80.0F),
                "unaware", ShinigamiTests.soul(SoulState.HUMAN, 5.0F)).entrySet()) {
            String said = SoulForm.leave(mock(helper, each.getValue()), false);
            helper.assertTrue(each.getKey().equals(said), "a soul to be told " + each.getKey() + " was told " + said);
        }
        Player soul = mock(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        soul.setOnGround(false);
        helper.assertTrue("unsteady".equals(SoulForm.leave(soul, false)), "a soul in the air left its body");
        soul.setOnGround(true);
        KidoTests.withConfig(BleachConfig.SOUL_FORM_ENABLED, false,
                () -> helper.assertTrue("disabled".equals(SoulForm.leave(soul, false)), "a soul left its body with it turned off"));
        helper.assertTrue(record(soul).equals(BodyRecord.NONE), "a refused soul has a body somewhere: " + record(soul));
        left(helper, soul);
        helper.succeed();
    }

    /**
     * The record is the truth: a body taken from the world, by the kill command too, is laid out again by its soul's tick
     * where it lay and as hurt as it was; one its record no longer names goes; one shoved along lies there from then on.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void aBodyIsLaidOutAgain(GameTestHelper helper) {
        Player soul = mock(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        SoulData data = SoulLogic.get(soul);
        LeftBody first = left(helper, soul);
        first.hurt(helper.getLevel().damageSources().lava(), 5.0F);
        Vec3 moved = helper.absoluteVec(THERE);
        first.moveTo(moved.x, moved.y, moved.z);
        LeftBody.keep(soul, data);
        first.kill();
        helper.assertTrue(first.isRemoved() && record(soul).kind() == BodyRecord.Kind.LEFT
                && data.state() == SoulState.HUMAN, "the kill command did more than clear the body away");
        LeftBody.keep(soul, data);
        LeftBody second = LeftBody.standing(soul.getUUID());
        helper.assertTrue(second != null && second != first && second.isOf(soul)
                        && second.position().distanceTo(moved) < 0.01 && Math.abs(second.getHealth() - 15.0F) < 0.01F,
                "the body was not laid out again as it lay: " + second);
        helper.assertTrue(SoulForm.recall(soul) && Math.abs(soul.getHealth() - 15.0F) < 0.01F && !SoulForm.recall(soul),
                "called back, the soul has " + soul.getHealth() + " health");
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(second.isRemoved(), "a body with its soul back in it still lies there");
            helper.succeed();
        });
    }

    /**
     * Its own soul cannot harm a body, nor a fall, water or potions; another's blow can, unless bodies cannot
     * die or nothing hurts its soul.
     */
    @GameTest(template = "field")
    public static void whoCanHarmABody(GameTestHelper helper) {
        Player soul = mock(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        Player other = mock(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        LeftBody body = left(helper, soul);
        DamageSources sources = helper.getLevel().damageSources();
        for (DamageSource harmless : List.of(sources.playerAttack(soul), sources.fall(), sources.drown(), sources.inWall())) {
            helper.assertTrue(!body.hurt(harmless, 4.0F), "a body was hurt by " + harmless.getMsgId());
        }
        KidoTests.withConfig(BleachConfig.SOUL_FORM_BODY_CAN_DIE, false, () -> helper.assertTrue(
                !body.hurt(sources.playerAttack(other), 4.0F), "a body that cannot die was hurt"));
        soul.getAbilities().invulnerable = true;
        helper.assertTrue(!body.hurt(sources.lava(), 4.0F), "a body was hurt while nothing hurts its soul");
        soul.getAbilities().invulnerable = false;
        helper.assertTrue(!body.isAffectedByPotions(), "a splash potion works on a body");
        helper.assertTrue(body.hurt(sources.playerAttack(other), 4.0F) && record(soul).health() < 1.0F,
                "another's blow did not hurt the body, or its soul's record does not know: " + record(soul).health());
        helper.succeed();
    }

    /**
     * Out of its body a soul's reiryoku refills faster; it can bond with nothing and draw out no Fullbring, and is told so;
     * it feels its body hurt, once in a while, and its screen says where the body is and how hurt.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void beingOutOfTheBody(GameTestHelper helper) {
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 80.0F);
        data.setTier(PowerPath.FULLBRING, 1);
        ServerPlayer soul = joined(helper, data);
        FullbringBond bond = FullbringBond.start(soul.getUUID(), UUID.randomUUID());
        data.setFullbring(data.fullbring().withBorn(true).withCherished(bond.id()));
        ItemStack cherished = new ItemStack(Items.IRON_SWORD);
        cherished.set(ModComponents.FULLBRING_BOND.get(), bond.withMinutes(FullbringLogic.bondMinutes()));
        soul.setItemInHand(InteractionHand.MAIN_HAND, cherished);
        long now = helper.getLevel().getGameTime();
        double inside = ShinigamiLogic.regenMultiplier(soul, data, now);
        helper.assertTrue(FullbringLogic.canBond(data) && FullbringLogic.canRelease(data)
                && SoulForm.screenLine(data, helper.getLevel().dimension()) == null, "in its body it is no Fullbringer");
        LeftBody body = left(helper, soul);
        helper.assertTrue(Math.abs(ShinigamiLogic.regenMultiplier(soul, data, now) - inside * 1.25) < 1.0E-6,
                "out of its body it refills " + ShinigamiLogic.regenMultiplier(soul, data, now) + " times as fast");
        helper.assertTrue(!FullbringLogic.canBond(data) && !FullbringLogic.canRelease(data)
                        && FullbringEvents.onKey(soul, data, ZanpakutoKey.RELEASE)
                        && shown(soul, "message.bleach.fullbring.out_of_body") == 1 && !FullbringLogic.isReleased(cherished),
                "out of its body it drew out its Fullbring, or was not told why not: " + TestPlayers.actionBar(soul));
        for (int blow = 0; blow < 2; blow++) {
            body.invulnerableTime = 0;
            body.hurt(helper.getLevel().damageSources().lava(), 4.0F);
        }
        helper.assertTrue(shown(soul, "message.bleach.body.hurt") == 1, "hurt twice at once, the body told its soul "
                + shown(soul, "message.bleach.body.hurt") + " times");
        BlockPos at = body.blockPosition();
        String here = String.valueOf(SoulForm.screenLine(data, helper.getLevel().dimension()));
        helper.assertTrue(here.contains("screen.bleach.soul.body.at") && here.contains(String.valueOf(at.getX()))
                && here.contains("60") && String.valueOf(SoulForm.screenLine(data, Level.NETHER)).contains("body.away"),
                "the screen says " + here);
        helper.succeed();
    }

    /** How often this soul was shown this line on its action bar. */
    private static long shown(ServerPlayer soul, String key) {
        return TestPlayers.actionBar(soul).stream().filter(line -> GateTests.says(line, key, -1)).count();
    }

    /**
     * A body killed leaves its soul nothing to go back to: at once, with no death, a Substitute is a Shinigami and another
     * Human a Plus with a chain; an awakened Quincy, whose blood would have it wake alive, dies.
     */
    @GameTest(template = "field")
    public static void aDeadBodyPassesItsSoulOn(GameTestHelper helper) {
        Map<SoulData, SoulState> made = Map.of(ShinigamiTests.substitute(80.0F), SoulState.SHINIGAMI,
                ShinigamiTests.soul(SoulState.HUMAN, 80.0F), SoulState.PLUS);
        made.forEach((soul, state) -> {
            Player player = mock(helper, soul);
            left(helper, player).hurt(helper.getLevel().damageSources().lava(), 100.0F);
            helper.assertTrue(player.isAlive() && soul.state() == state && soul.body().equals(BodyRecord.NONE)
                    && soul.chainMaxTicks() > 0 == (state == SoulState.PLUS), "a soul to be a " + state + " is a "
                    + soul.state() + ", alive: " + player.isAlive());
        });
        Player quincy = mock(helper, QuincyTests.quincy(Bloodline.ECHT, 1, 80.0F));
        left(helper, quincy).hurt(helper.getLevel().damageSources().lava(), 100.0F);
        helper.assertTrue(quincy.isDeadOrDying() && record(quincy).equals(BodyRecord.NONE),
                "a Quincy whose body died lives on, " + SoulLogic.get(quincy).state());
        helper.succeed();
    }

    /** The commands: out, not out twice, and back in from anywhere, each said. */
    @GameTest(template = "field")
    public static void theBodyCommands(GameTestHelper helper) {
        ServerPlayer soul = joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        String tag = "soul_form_commands", who = "@a[tag=" + tag + ",limit=1]";
        soul.addTag(tag);
        for (String[] each : new String[][] {{"leave", "commands.bleach.body.leave"}, {"leave", "commands.bleach.body.refused"},
                {"return", "commands.bleach.body.return"}, {"return", "commands.bleach.body.not_out"}}) {
            List<Component> said = GateTests.run(helper.getLevel(), "bleach body " + who + " " + each[0]);
            helper.assertTrue(said.stream().anyMatch(line -> GateTests.says(line, each[1], -1)),
                    "body " + each[0] + " did not say " + each[1] + " but " + said);
        }
        helper.assertTrue(record(soul).equals(BodyRecord.NONE), "the soul is still out: " + record(soul));
        helper.assertTrue(!ModEntities.LEFT_BODY.get().canSerialize(), "a body would be saved with its chunk");
        helper.succeed();
    }
}
