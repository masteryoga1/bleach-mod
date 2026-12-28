package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.VisoredMask;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the shapes of the Visored's masks: which a soul's takes, when it is settled and told, that it is kept, on a
 * save and in what other players are sent, and the command that sets it. How each looks is the client smoke test's.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class VisoredMaskTests {
    private static final String SHAPED = "message.bleach.visored.mask.shape";

    private VisoredMaskTests() {
    }

    /** A Shinigami's soul with every skill at 5 but this one, at 9. */
    private static SoulData best(Stat best) {
        SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 900.0F);
        for (Stat stat : Stat.values()) {
            data.setLevel(stat, stat == best ? 9 : 5);
        }
        return data;
    }

    /** A joined soul best at Hakuda, its Hollow rooted, and beaten or not. */
    private static ServerPlayer joined(GameTestHelper helper, boolean beaten) {
        long now = HollowPlayerTests.now(helper);
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        SoulData data = best(Stat.HAKUDA);
        ShinigamiProgress.Visored record = VisoredLogic.record(data).withRootedAt(now - 24_000L);
        VisoredLogic.setRecord(data, beaten ? record.withSubduedAt(now - 1L) : record);
        player.setData(SoulAttachments.SOUL, data);
        return player;
    }

    private static Optional<VisoredMask> shape(ServerPlayer player) {
        return VisoredLogic.record(SoulLogic.get(player)).maskShape();
    }

    /** The shapes this player has been told its mask took. */
    private static List<Component> told(ServerPlayer player) {
        return TestPlayers.chat(player).stream().filter(line -> GateTests.says(line, SHAPED, -1)).toList();
    }

    /**
     * A soul's best skill gives its mask, one of the shapes that are that skill's, and every one of them comes to some soul;
     * between skills level in both level and experience its id picks, and a little experience settles it. Zangetsu's own
     * comes to his wielder alone, whatever it is best at, and only once it knows his name.
     */
    @GameTest(template = "empty")
    public static void theBestSkillGivesTheShape(GameTestHelper helper) {
        Set<VisoredMask> seen = EnumSet.noneOf(VisoredMask.class);
        for (Stat stat : Stat.values()) {
            SoulData data = best(stat);
            for (int soul = 0; soul < 200; soul++) {
                UUID id = new UUID(0L, soul);
                VisoredMask mask = VisoredMask.of(data, id);
                helper.assertTrue(mask.stat() == stat && mask == VisoredMask.of(data, id),
                        "a soul best at " + stat + " has the mask " + mask);
                seen.add(mask);
            }
        }
        helper.assertTrue(seen.equals(EnumSet.complementOf(EnumSet.of(VisoredMask.STRIPED))), "the skills give only " + seen);

        SoulData even = best(Stat.HOHO);
        even.setLevel(Stat.KIDO, 9);
        Set<Stat> picked = EnumSet.noneOf(Stat.class);
        for (int soul = 0; soul < 200; soul++) {
            picked.add(VisoredMask.of(even, new UUID(0L, soul)).stat());
        }
        helper.assertTrue(picked.equals(EnumSet.of(Stat.HOHO, Stat.KIDO)), "souls as good at two skills go by " + picked);
        even.addXp(Stat.KIDO, 1, 50);
        for (int soul = 0; soul < 200; soul++) {
            helper.assertTrue(VisoredMask.of(even, new UUID(0L, soul)).stat() == Stat.KIDO,
                    "a soul nearer its next Kidō level went by " + VisoredMask.of(even, new UUID(0L, soul)).stat());
        }

        SoulData ichigo = SoulLogic.get(ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU));
        ichigo.setLevel(Stat.KIDO, 40);
        SoulData renji = SoulLogic.get(ZanpakutoTests.named(helper, ZanpakutoSpirits.ZABIMARU));
        renji.setLevel(Stat.REIATSU_CONTROL, 40);
        SoulData unnamed = best(Stat.REIATSU_CONTROL);
        unnamed.setZanpakuto(unnamed.zanpakuto().withSpirit(Optional.of(ZanpakutoSpirits.ZANGETSU.location())));
        UUID id = new UUID(3L, 4L);
        helper.assertTrue(VisoredMask.of(ichigo, id) == VisoredMask.STRIPED && VisoredMask.of(renji, id) == VisoredMask.ONI
                        && VisoredMask.of(unnamed, id) == VisoredMask.ONI,
                "Zangetsu's, Zabimaru's and a nameless blade's wielders have the masks " + VisoredMask.of(ichigo, id) + ", "
                        + VisoredMask.of(renji, id) + " and " + VisoredMask.of(unnamed, id));
        helper.succeed();
    }

    /** The first mask called settles the shape and tells it once; the next has it still, though the soul is best elsewhere. */
    @GameTest(template = "empty")
    public static void theFirstMaskSettlesIt(GameTestHelper helper) {
        ServerPlayer player = joined(helper, true);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        helper.assertTrue(shape(player).isEmpty() && VisoredEvents.putOnMask(player, data, now, false)
                == VisoredEvents.MaskStart.PUT_ON, "a mask had a shape before it was worn, or was not put on");
        VisoredMask first = shape(player).orElse(null);
        int look = HollowPlayerLogic.hollowLook(data);
        helper.assertTrue(first == VisoredMask.of(data, player.getUUID()) && first.stat() == Stat.HAKUDA
                        && (look & HollowPlayerLogic.LOOK_MASK) != 0 && VisoredMask.inLook(look) == first,
                "the first mask of a soul best at Hakuda is " + first + ", seen as " + VisoredMask.inLook(look));
        helper.assertTrue(told(player).size() == 1, "it was told " + told(player));
        VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.TAKEN_OFF, now);
        data.setLevel(Stat.KIDO, 40);
        helper.assertTrue(VisoredEvents.putOnMask(player, data, now, true) == VisoredEvents.MaskStart.PUT_ON
                        && shape(player).equals(Optional.of(first)) && told(player).size() == 1,
                "the next mask is " + shape(player) + " after " + first + ", told " + told(player));
        VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.REMOVED, now);
        helper.succeed();
    }

    /** Half a mask, formed before the Hollow is beaten, is half of the soul's own already, and the whole one is the same. */
    @GameTest(template = "empty")
    public static void aTakeoverSettlesItToo(GameTestHelper helper) {
        ServerPlayer player = joined(helper, false);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        helper.assertTrue(VisoredEvents.startTakeover(player, data, false, now), "the Hollow did not seize the body");
        VisoredMask half = shape(player).orElse(null);
        int look = HollowPlayerLogic.hollowLook(data, now);
        helper.assertTrue(half != null && half.stat() == Stat.HAKUDA && told(player).size() == 1
                        && (look & HollowPlayerLogic.LOOK_TAKEN_OVER) != 0 && (look & HollowPlayerLogic.LOOK_MASK) == 0
                        && VisoredMask.inLook(look) == half,
                "the half mask is of " + half + ", seen as " + VisoredMask.inLook(look) + ", told " + told(player));
        VisoredEvents.endTakeover(player, data, VisoredEvents.TakeoverEnd.REMOVED, now);
        data.setLevel(Stat.KIDO, 40);
        VisoredEvents.subdue(player, data, now);
        VisoredEvents.putOnMask(player, data, now, true);
        helper.assertTrue(VisoredLogic.isMasked(data) && shape(player).equals(Optional.of(half)),
                "the whole mask is " + shape(player) + " after half of " + half);
        VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.REMOVED, now);
        helper.succeed();
    }

    /**
     * Every shape comes back from a save, a save from before the shapes has none, and a name that is none's reads as none
     * and costs the record nothing else. Each goes to other players and back beside every other bit of the look.
     */
    @GameTest(template = "empty")
    public static void everyShapeIsKeptAndSent(GameTestHelper helper) {
        ShinigamiProgress.Visored worn = new ShinigamiProgress.Visored(3, 1L, 2L, 1, 3L, 4L, 5L, 6L, 7L, 8L);
        CompoundTag old = (CompoundTag) ShinigamiProgress.Visored.CODEC.encodeStart(NbtOps.INSTANCE, worn).getOrThrow();
        helper.assertTrue(worn.maskShape().isEmpty() && !old.contains("mask_shape"), "a mask with no shape saved " + old);
        int others = (1 << HollowPlayerLogic.LOOK_SHAPE_SHIFT) - 1;
        for (VisoredMask mask : VisoredMask.values()) {
            ShinigamiProgress.Visored shaped = worn.withMaskShape(Optional.of(mask));
            ShinigamiProgress.Visored read = ShinigamiProgress.Visored.CODEC.parse(NbtOps.INSTANCE,
                    ShinigamiProgress.Visored.CODEC.encodeStart(NbtOps.INSTANCE, shaped).getOrThrow()).getOrThrow();
            helper.assertTrue(read.equals(shaped) && read.withMaskEndsAt(9L).withMaskTrainedTicks(1L).withLosses(2).maskShape()
                    .equals(Optional.of(mask)), "the record with the mask " + mask + " came back as " + read);
            helper.assertTrue((mask.lookBits() & ~HollowPlayerLogic.LOOK_SHAPE_MASK) == 0 && (mask.lookBits() & others) == 0,
                    "the bits of " + mask + " are " + Integer.toBinaryString(mask.lookBits()));
            ByteBuf buffer = Unpooled.buffer();
            try {
                SoulAppearance.STREAM_CODEC.encode(buffer, SoulAppearance.NONE.withHollowLook(others | mask.lookBits()));
                int look = SoulAppearance.STREAM_CODEC.decode(buffer).hollowLook();
                helper.assertTrue(VisoredMask.inLook(look) == mask && (look & others) == others,
                        mask + " came through the network as " + VisoredMask.inLook(look));
            } finally {
                buffer.release();
            }
        }
        helper.assertTrue(VisoredMask.inLook(others) == VisoredMask.STRIPED
                && VisoredMask.inLook(HollowPlayerLogic.LOOK_SHAPE_MASK) == VisoredMask.STRIPED,
                "a look with no shape, or one unknown, is not drawn as the striped skull");
        old.putString("mask_shape", "teapot");
        helper.assertTrue(ShinigamiProgress.Visored.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow().equals(worn),
                "a mask shaped as a teapot read as " + ShinigamiProgress.Visored.CODEC.parse(NbtOps.INSTANCE, old));
        helper.succeed();
    }

    /** {@code /bleach visored … shape} changes a mask that is on, refuses a shape there is none of and a soul with no power. */
    @GameTest(template = "empty")
    public static void theCommandSetsIt(GameTestHelper helper) {
        ServerPlayer player = joined(helper, true);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        String command = "bleach visored " + BossLedgerTests.named(player, "bleach_mask_shape") + " shape ";
        VisoredEvents.putOnMask(player, data, now, true);
        for (VisoredMask mask : VisoredMask.values()) {
            List<Component> said = GateTests.run(helper.getLevel(), command + mask.getSerializedName());
            helper.assertTrue(said.size() == 1 && GateTests.says(said.getFirst(), "commands.bleach.visored.success", -1)
                            && shape(player).equals(Optional.of(mask)) && VisoredLogic.isMasked(data),
                    "setting " + mask + " gave " + shape(player) + " and said " + said);
        }
        List<Component> unknown = GateTests.run(helper.getLevel(), command + "teapot");
        helper.assertTrue(unknown.size() == 1 && GateTests.says(unknown.getFirst(), "argument.enum.invalid", -1)
                && shape(player).equals(Optional.of(VisoredMask.ONI)), "a teapot gave " + shape(player) + " and said " + unknown);
        VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.REMOVED, now);
        player.setData(SoulAttachments.SOUL, ZanpakutoTests.soul(SoulState.PLUS, 100.0F));
        GateTests.run(helper.getLevel(), command + "oni");
        helper.assertTrue(shape(player).isEmpty(), "a Plus was given the mask " + shape(player));
        helper.succeed();
    }
}
