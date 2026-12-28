package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for a soul out of its body: leaving it and who may not, going back in with the worse of two sets of wounds, and the
 * body laid out again by its soul's ticks.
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
        String refusal = SoulForm.leave(soul);
        LeftBody body = LeftBody.standing(soul.getUUID());
        helper.assertTrue(refusal == null && body != null && body.isOf(soul), "the soul did not leave its body: " + refusal);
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
                        && (SoulAppearance.of(soul, data).bodyLook() & BodyRecord.LOOK_OUT) != 0,
                "a soul out of its body is no spirit, its body is one, or it does not show");
        helper.assertTrue("already".equals(SoulForm.leave(soul)), "a soul out of its body left it again");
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
        for (Map.Entry<String, SoulData> each : Map.of("none", ShinigamiTests.soul(SoulState.SHINIGAMI, 80.0F),
                "unaware", ShinigamiTests.soul(SoulState.HUMAN, 5.0F)).entrySet()) {
            String said = SoulForm.leave(mock(helper, each.getValue()));
            helper.assertTrue(each.getKey().equals(said), "a soul to be told " + each.getKey() + " was told " + said);
        }
        Player soul = mock(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        soul.setOnGround(false);
        helper.assertTrue("unsteady".equals(SoulForm.leave(soul)), "a soul in the air left its body");
        soul.setOnGround(true);
        KidoTests.withConfig(BleachConfig.SOUL_FORM_ENABLED, false,
                () -> helper.assertTrue("disabled".equals(SoulForm.leave(soul)), "a soul left its body with it turned off"));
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
        first.setHealth(15.0F);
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
        data.setBody(BodyRecord.NONE);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(second.isRemoved(), "a body with its soul back in it still lies there");
            helper.assertTrue(!ModEntities.LEFT_BODY.get().canSerialize(), "a body would be saved with its chunk");
            helper.succeed();
        });
    }
}
