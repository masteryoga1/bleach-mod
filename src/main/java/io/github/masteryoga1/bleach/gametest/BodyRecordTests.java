package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.SpiritEvents;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the record of where a soul's body is: how it is saved, whom it suits, and what it makes of the soul. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BodyRecordTests {
    private static final BodyRecord.Place PLACE =
            new BodyRecord.Place(Level.OVERWORLD, new Vec3(12.25, -59.5, -340.75));
    /** Reiryoku of a soul too weak to see spirits. */
    private static final float UNAWARE = 5.0F;

    private BodyRecordTests() {
    }

    private static BodyRecord left() {
        return BodyRecord.left(PLACE, 45.0F, 0.5F, true);
    }

    private static BodyRecord gigai() {
        return BodyRecord.gigai(PLACE, -90.0F, 0.75F, false);
    }

    private static SoulData with(SoulData data, BodyRecord body) {
        data.setBody(body);
        return data;
    }

    private static SoulData saved(CompoundTag tag) {
        return SoulData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    /** The record is saved whole beside the two that share its slot; an older save has none, and a bad one spoils only itself. */
    @GameTest(template = "empty")
    public static void theBodyIsSavedWithTheSoul(GameTestHelper helper) {
        SoulData data = with(ShinigamiTests.substitute(80.0F), left());
        data.setHollow(HollowProgress.NONE.withSouls(7));
        data.setFullbring(new FullbringProgress(true));
        CompoundTag tag = (CompoundTag) SoulData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        SoulData loaded = saved(tag);
        helper.assertTrue(loaded.body().equals(left()) && loaded.hollow().souls() == 7 && loaded.fullbring().born(),
                "the soul came back with " + loaded.body());
        helper.assertTrue(data.copy().body().equals(left()) && data.forClient().body().equals(left()),
                "a copy of the soul lost its body");

        CompoundTag older = tag.copy();
        older.remove("body");
        helper.assertTrue(saved(older).body().equals(BodyRecord.NONE) && saved(older).hollow().souls() == 7
                && saved(older).fullbring().born(), "a save from before the record came back wrong");
        CompoundTag bad = tag.copy();
        bad.getCompound("body").putString("at", "nowhere");
        helper.assertTrue(saved(bad).body().equals(BodyRecord.NONE) && saved(bad).fullbring().born(),
                "a body that is nowhere came back as " + saved(bad).body());
        // A Human's own body is no Shinigami's: a save edited so has none.
        CompoundTag edited = tag.copy();
        edited.putString("state", "shinigami");
        helper.assertTrue(saved(edited).body().equals(BodyRecord.NONE), "a Shinigami came back out of a living body");
        helper.succeed();
    }

    /** Only the living leave a body, and only a Shinigami or a soul that has passed on has a gigai. */
    @GameTest(template = "empty")
    public static void eachBodySuitsItsSoul(GameTestHelper helper) {
        for (SoulState state : SoulState.values()) {
            boolean gigai = state == SoulState.SHINIGAMI || state == SoulState.RUKONGAI;
            SoulData data = ShinigamiTests.soul(state, 80.0F);
            helper.assertTrue(with(data, left()).body().equals(state == SoulState.HUMAN ? left() : BodyRecord.NONE),
                    state + " left a body: " + data.body());
            for (BodyRecord record : new BodyRecord[] {gigai(), BodyRecord.WORN}) {
                helper.assertTrue(with(data, record).body().equals(gigai ? record : BodyRecord.NONE),
                        state + " has " + data.body());
            }
        }
        helper.succeed();
    }

    /** A soul is a spirit out of its body and none in a gigai, on the server and as other clients are told. */
    @GameTest(template = "empty")
    public static void leavingABodyMakesASpirit(GameTestHelper helper) {
        SoulData human = ShinigamiTests.soul(SoulState.HUMAN, UNAWARE);
        helper.assertFalse(human.isSpirit() || SoulLogic.isAware(human), "a weak Human in its body is a spirit, or aware");
        helper.assertTrue(with(human, left()).isSpirit() && SoulLogic.isAware(human) && human.state() == SoulState.HUMAN,
                "out of its body it is no spirit, sees none or is no Human");
        SoulData shinigami = ShinigamiTests.soul(SoulState.SHINIGAMI, UNAWARE);
        helper.assertTrue(shinigami.isSpirit() && with(shinigami, gigai()).isSpirit(), "beside a gigai it is no spirit");
        helper.assertTrue(!with(shinigami, BodyRecord.WORN).isSpirit() && SoulLogic.isAware(shinigami),
                "in a gigai it is a spirit, or sees none");

        for (SoulState state : SoulState.values()) {
            for (BodyRecord record : new BodyRecord[] {BodyRecord.NONE, left(), gigai(), BodyRecord.WORN}) {
                SoulData data = with(ShinigamiTests.soul(state, 80.0F), record);
                SoulAppearance look = SoulAppearance.of(data).withHollowLook(3).withGoteiLook(5);
                ByteBuf buffer = Unpooled.buffer();
                try {
                    SoulAppearance.STREAM_CODEC.encode(buffer, look);
                    SoulAppearance read = SoulAppearance.STREAM_CODEC.decode(buffer);
                    helper.assertTrue(read.equals(look) && read.isSpirit() == data.isSpirit(),
                            state + " with " + data.body() + " was told as " + read);
                } finally {
                    buffer.release();
                }
            }
        }
        helper.succeed();
    }

    /** The unaware pass through a soul out of its body and meet one in a gigai. */
    @GameTest(template = "empty")
    public static void theUnawareTouchBodiesAlone(GameTestHelper helper) {
        Player unaware = HollowTests.soulPlayer(helper, SoulState.HUMAN, UNAWARE);
        Player human = HollowTests.soulPlayer(helper, SoulState.HUMAN, 80.0F);
        Player shinigami = HollowTests.soulPlayer(helper, SoulState.SHINIGAMI, 80.0F);
        helper.assertTrue(!SpiritEvents.passesThrough(unaware, human) && SpiritEvents.passesThrough(unaware, shinigami),
                "in their usual bodies they meet the unaware wrongly");
        human.getData(SoulAttachments.SOUL).setBody(left());
        shinigami.getData(SoulAttachments.SOUL).setBody(BodyRecord.WORN);
        helper.assertTrue(SpiritEvents.passesThrough(unaware, human) && !SpiritEvents.passesThrough(unaware, shinigami),
                "the unaware meet a soul out of its body, or pass through a gigai");
        helper.succeed();
    }

    /** The Chain of Fate shows whole on a plain living soul out of its body, and never on a Substitute. */
    @GameTest(template = "empty")
    public static void theChainTiesALivingSoul(GameTestHelper helper) {
        SoulData human = ShinigamiTests.soul(SoulState.HUMAN, 80.0F);
        helper.assertTrue(SoulAppearance.of(human).chainFraction() == 0.0F, "a Human in its body shows a chain");
        helper.assertTrue(SoulAppearance.of(with(human, left())).chainFraction() == 1.0F, "a soul out of its body has no chain");
        helper.assertTrue(SoulAppearance.of(with(ShinigamiTests.substitute(80.0F), left())).chainFraction() == 0.0F,
                "a Substitute out of its body shows a chain");
        helper.succeed();
    }

    /**
     * A new state keeps only a body it can have: a graduate its gigai, and nobody else's soul any. Death takes the body a soul
     * was out of or the gigai it was in, whatever it becomes, and leaves a gigai that stands elsewhere.
     */
    @GameTest(template = "empty")
    public static void changeAndDeathTakeTheBody(GameTestHelper helper) {
        SoulData student = with(ShinigamiTests.student(80.0F), BodyRecord.WORN);
        ShinigamiLogic.graduate(student);
        helper.assertTrue(student.body().equals(BodyRecord.WORN), "a graduate lost its gigai: " + student.body());
        SoulLogic.changeState(student, SoulState.HOLLOW);
        helper.assertTrue(student.body().equals(BodyRecord.NONE) && student.isSpirit(), "a Hollow kept " + student.body());

        SoulData substitute = SoulLogic.afterDeath(with(ShinigamiTests.substitute(80.0F), left()));
        helper.assertTrue(substitute.state() == SoulState.SHINIGAMI && substitute.body().equals(BodyRecord.NONE),
                "a Substitute that died out of its body is " + substitute.state() + " with " + substitute.body());
        SoulData plus = SoulLogic.afterDeath(with(ShinigamiTests.soul(SoulState.HUMAN, 80.0F), left()));
        helper.assertTrue(plus.state() == SoulState.PLUS && plus.body().equals(BodyRecord.NONE), "a Plus kept " + plus.body());
        SoulData worn = SoulLogic.afterDeath(with(ShinigamiTests.soul(SoulState.SHINIGAMI, 80.0F), BodyRecord.WORN));
        SoulData standing = SoulLogic.afterDeath(with(ShinigamiTests.soul(SoulState.SHINIGAMI, 80.0F), gigai()));
        helper.assertTrue(worn.body().equals(BodyRecord.NONE) && standing.body().equals(gigai()),
                "after death the gigais are " + worn.body() + " and " + standing.body());
        helper.succeed();
    }
}
