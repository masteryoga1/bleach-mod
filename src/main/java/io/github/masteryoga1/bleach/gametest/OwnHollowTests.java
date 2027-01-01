package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.GranReyCero;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.OwnHollows;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Hollows that players make up: what is kept of one, who may make one, and who sees it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class OwnHollowTests {
    private static final HollowDesign ONE = new HollowDesign("Yoru Kiba", "Howl", new HollowDesign.Look(0x112233, 0x445566, 0x778899, 0xFFEEDD,
            HollowDesign.Mask.DRAGON, HollowDesign.Horns.DEER, HollowDesign.Marks.HEART, HollowDesign.Hide.SCALES, HollowDesign.Back.WINGS,
            HollowDesign.Rest.GLASSES, HollowDesign.Hole.BELLY));

    private OwnHollowTests() {
    }

    private static Player soul(GameTestHelper helper, SoulState state) {
        return ZanpakutoTests.mock(helper, ZanpakutoTests.soul(state, 500.0F));
    }

    private static String make(Player soul, HollowDesign design) {
        return OwnHollows.make(soul, SoulLogic.get(soul), Optional.ofNullable(design));
    }

    /** A design is saved and sent whole; one with parts missing or unknown keeps the rest, and ones by chance are all in order. */
    @GameTest(template = "empty")
    public static void aHollowDesignIsKept(GameTestHelper helper) {
        CompoundTag saved = (CompoundTag) HollowDesign.CODEC.encodeStart(NbtOps.INSTANCE, ONE).getOrThrow();
        ByteBuf wire = Unpooled.buffer();
        HollowDesign.STREAM_CODEC.encode(wire, ONE);
        helper.assertTrue(HollowDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(ONE)
                && HollowDesign.STREAM_CODEC.decode(wire).equals(ONE) && wire.readableBytes() == 0, "it changed on its way");
        saved.getCompound("look").putString("mask", "teapot");
        saved.getCompound("look").remove("back");
        saved.putString("name", "\u00A7kHidden");
        HollowDesign read = HollowDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(read.equals(ONE.with(HollowDesign.Mask.SKULL).with(HollowDesign.Back.NONE).called("kHidden", "Howl")),
                "a broken one came to " + read);
        helper.assertTrue(ONE.called("", "Rise, now!! ").call().equals("Rise, now") && ONE.called("", "!").name().equals(HollowDesign.PLAIN.name()),
                "no name is " + ONE.called("", "!"));
        helper.assertTrue(ONE.has(HollowDesign.Rest.GLASSES) && !ONE.has(HollowDesign.Rest.JAW) && ONE.in(1, 2, 3, 0xFF000004).look().power() == 4,
                "its parts are " + ONE);
        for (int i = 0; i < 300; i++) {
            HollowDesign any = HollowDesign.random(helper.getLevel().random);
            helper.assertTrue(SwordNames.clean(any.name(), "").equals(any.name()) && SwordNames.clean(any.call(), "").equals(any.call()),
                    "one by chance is " + any);
        }
        helper.succeed();
    }

    /**
     * It is saved with the soul, whose record from before reads as one that made none; and a soul that is purified and falls
     * again has it still. Kills: an old save that is lost, and a design that is lost with the mask.
     */
    @GameTest(template = "empty")
    public static void aHollowDesignStaysWithItsSoul(GameTestHelper helper) {
        SoulData data = ZanpakutoTests.soul(SoulState.HOLLOW, 500.0F);
        CompoundTag before = (CompoundTag) HollowProgress.CODEC.encodeStart(NbtOps.INSTANCE, data.hollow()).getOrThrow();
        helper.assertTrue(!before.contains("design") && HollowProgress.CODEC.parse(NbtOps.INSTANCE, before).getOrThrow().equals(data.hollow()),
                "a soul without one is saved as " + before);
        data.setHollow(data.hollow().withDesign(Optional.of(ONE)).withSouls(4).withSatiety(30.0F));
        SoulData loaded = SoulData.CODEC.parse(NbtOps.INSTANCE, SoulData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow()).getOrThrow();
        helper.assertTrue(loaded.hollow().equals(data.hollow()) && loaded.hollow().design().equals(Optional.of(ONE)), "it came back as " + loaded.hollow());
        helper.assertTrue(data.hollow().restarted().design().equals(Optional.of(ONE)) && data.hollow().restarted().souls() == 0,
                "purified, it is " + data.hollow().restarted());
        helper.succeed();
    }

    /**
     * Who may make one: a Hollow, an Arrancar and a Visored, but no other soul, none that fights a duel, and none while the world
     * has it turned off; and whoever did may take it back.
     */
    @GameTest(template = "empty")
    public static void whoMayMakeAHollow(GameTestHelper helper) {
        for (SoulState state : SoulState.values()) {
            boolean may = state == SoulState.HOLLOW || state == SoulState.ARRANCAR;
            Player soul = soul(helper, state);
            String no = make(soul, ONE);
            helper.assertTrue(may ? no == null : "no_hollow".equals(no), "a " + state + " is told " + no);
            helper.assertTrue(SoulLogic.get(soul).hollow().design().isPresent() == may, "a " + state + " has " + SoulLogic.get(soul).hollow());
        }
        Player visored = soul(helper, SoulState.SHINIGAMI);
        long now = helper.getLevel().getGameTime();
        VisoredLogic.setRecord(SoulLogic.get(visored), VisoredLogic.record(SoulLogic.get(visored)).withRootedAt(now - 1L).withSubduedAt(now));
        helper.assertTrue(make(visored, ONE) == null, "a Visored may not");
        Player hollow = soul(helper, SoulState.HOLLOW);
        hollow.setData(SoulAttachments.BEFORE_DUEL, new CompoundTag());
        String dueling = make(hollow, ONE);
        hollow.removeData(SoulAttachments.BEFORE_DUEL);
        KidoTests.withConfig(BleachConfig.OWN_HOLLOWS, false, () -> helper.assertTrue("off".equals(make(hollow, ONE)), "it may while it is off"));
        helper.assertTrue("not_here".equals(dueling) && SoulLogic.get(hollow).hollow().design().isEmpty(), "in a duel it is told " + dueling);
        helper.assertTrue(make(hollow, ONE) == null && make(hollow, ONE.with(HollowDesign.Mask.CAT)) == null && make(hollow, null) == null
                && SoulLogic.get(hollow).hollow().design().isEmpty(), "it may not change its mind");
        helper.succeed();
    }

    /** Others are told how it looks while its soul has a Hollow, and no longer, and nothing of its words. */
    @GameTest(template = "empty")
    public static void othersSeeAnOwnHollow(GameTestHelper helper) {
        List<SoulState> seen = Arrays.stream(SoulState.values()).filter(state -> {
            SoulData data = ZanpakutoTests.soul(state, 500.0F);
            data.setHollow(data.hollow().withDesign(Optional.of(ONE)));
            SoulAppearance look = SoulAppearance.of(data);
            ByteBuf wire = Unpooled.buffer();
            SoulAppearance.STREAM_CODEC.encode(wire, look);
            helper.assertTrue(SoulAppearance.STREAM_CODEC.decode(wire).equals(look) && wire.readableBytes() == 0, "a " + state + " changed on its way");
            helper.assertTrue(look.withBodyLook(1).withGoteiLook(2).withHollowLook(3).ownHollow().equals(look.ownHollow()), "a " + state + " lost it");
            return look.ownHollow().equals(Optional.of(ONE.look()));
        }).toList();
        helper.assertTrue(seen.equals(List.of(SoulState.HOLLOW, SoulState.ARRANCAR)) || seen.equals(List.of(SoulState.ARRANCAR, SoulState.HOLLOW)),
                "it is seen on " + seen);
        helper.assertTrue(SoulAppearance.of(ZanpakutoTests.soul(SoulState.HOLLOW, 500.0F)).ownHollow().isEmpty(), "one that made none shows one");
        helper.succeed();
    }

    /** Every part that can be chosen has a name, and none has the name of another of its kind. */
    @GameTest(template = "empty")
    public static void everyPartOfAHollowHasAName(GameTestHelper helper) {
        for (HollowDesign.Part[] kind : List.<HollowDesign.Part[]>of(HollowDesign.Mask.values(), HollowDesign.Horns.values(), HollowDesign.Marks.values(),
                HollowDesign.Hide.values(), HollowDesign.Back.values(), HollowDesign.Rest.values(), HollowDesign.Hole.values())) {
            Set<String> names = new HashSet<>();
            for (HollowDesign.Part part : kind) {
                helper.assertTrue(Language.getInstance().has(part.key()) && names.add(Language.getInstance().getOrDefault(part.key())), "no name of its own: " + part.key());
            }
        }
        helper.succeed();
    }

    /**
     * What is sealed in an Arrancar's blade is the Hollow it made up: the blade bears its name and its colour, and so does its
     * release, and both go back to what its id gives once it is let go; the blade stays the same one. Kills: a blade that is made anew.
     */
    @GameTest(template = "empty")
    public static void anArrancarsBladeIsNamedAfterItsOwnHollow(GameTestHelper helper) {
        Player soul = soul(helper, SoulState.ARRANCAR);
        SoulData data = SoulLogic.get(soul);
        data.setHollow(data.hollow().withArrancar(data.hollow().arrancar().withForging(1)));
        ItemStack blade = ArrancarEvents.forgeBlade(soul, data);
        soul.getInventory().setItem(3, blade);
        Component first = blade.getHoverName();
        ArrancarLogic.Blade born = ArrancarLogic.blade(soul.getUUID());
        helper.assertTrue(OwnHollows.called(soul).equals(new OwnHollows.Called(born.displayName(), born.command(), born.colour())), "it is born with " + OwnHollows.called(soul));
        make(soul, ONE);
        ArrancarEvents.reconcileBlades(soul, data, helper.getLevel().getGameTime());
        helper.assertTrue(soul.getInventory().getItem(3) == blade && blade.getHoverName().getString().equals("Yoru Kiba") && ZanpakutoItem.blade(blade).colour() == 0xFFEEDD
                && ArrancarLogic.isOwnBlade(blade, soul) && GranReyCero.colour(soul) == 0xFFEEDD && OwnHollows.called(soul).call().getString().equals("Howl"),
                "its blade is " + blade.getHoverName() + " " + ZanpakutoItem.blade(blade));
        make(soul, null);
        ArrancarEvents.reconcileBlades(soul, data, helper.getLevel().getGameTime());
        helper.assertTrue(blade.getHoverName().equals(first) && ZanpakutoItem.blade(blade).colour() == born.colour(), "let go, it is " + blade.getHoverName());
        helper.succeed();
    }
}
