package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.guide.FunBook;
import io.github.masteryoga1.bleach.guide.FunThing;
import io.github.masteryoga1.bleach.soul.FullbringEvents;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.OwnFullbrings;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ShareRecord;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Fullbrings that players make up: what is kept of one, who may make one, what others see of it, and when it shows. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class OwnFullbringTests {
    static final FullbringDesign ONE = new FullbringDesign("Thunder Song", "Get loud", new FullbringDesign.Look(0x112233, 0xFF2080, 0x778899, FullbringDesign.Form.GUITAR,
            FullbringDesign.Boots.ROCKETS));

    private OwnFullbringTests() {
    }

    private static String make(Player soul, FullbringDesign design) {
        return OwnFullbrings.make(soul, SoulLogic.get(soul), Optional.ofNullable(design));
    }

    /** A living soul born with it, awakened or not. */
    private static SoulData soul(int tier) {
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        data.setFullbring(new FullbringProgress(true));
        data.setTier(PowerPath.FULLBRING, tier);
        return data;
    }

    /** A design is saved and sent whole; one with parts missing or unknown keeps the rest, and ones by chance are all in order. */
    @GameTest(template = "empty")
    public static void aFullbringDesignIsKept(GameTestHelper helper) {
        CompoundTag saved = (CompoundTag) FullbringDesign.CODEC.encodeStart(NbtOps.INSTANCE, ONE).getOrThrow();
        ByteBuf wire = Unpooled.buffer();
        FullbringDesign.STREAM_CODEC.encode(wire, ONE);
        helper.assertTrue(FullbringDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(ONE) && FullbringDesign.STREAM_CODEC.decode(wire).equals(ONE)
                && wire.readableBytes() == 0, "it changed on its way");
        saved.getCompound("look").putString("form", "teapot");
        saved.getCompound("look").remove("boots");
        saved.putString("name", "\u00A7kHidden");
        FullbringDesign read = FullbringDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(read.equals(ONE.with(FullbringDesign.Form.SWORD).with(FullbringDesign.Boots.GREAVES).called("kHidden", "Get loud")), "a broken one came to " + read);
        helper.assertTrue(ONE.called("!", "?").name().equals(FullbringDesign.PLAIN.name()) && ONE.has(FullbringDesign.Form.GUITAR) && !ONE.has(FullbringDesign.Form.FAN)
                && ONE.in(1, 0xFF000002, 3).look().trim() == 2, "its parts are " + ONE);
        for (int i = 0; i < 300; i++) {
            FullbringDesign any = FullbringDesign.random(helper.getLevel().random);
            helper.assertTrue(SwordNames.clean(any.name(), "").equals(any.name()) && SwordNames.clean(any.call(), "").equals(any.call()), "one by chance is " + any);
        }
        helper.succeed();
    }

    /** It is saved with the soul, and every change to the rest leaves it; a record from before reads as one that made none. Kills: an old save that is lost. */
    @GameTest(template = "empty")
    public static void aFullbringStaysWithItsSoul(GameTestHelper helper) {
        SoulData data = soul(1);
        CompoundTag before = (CompoundTag) FullbringProgress.CODEC.encodeStart(NbtOps.INSTANCE, data.fullbring()).getOrThrow();
        helper.assertTrue(!before.contains("design") && FullbringProgress.CODEC.parse(NbtOps.INSTANCE, before).getOrThrow().equals(data.fullbring()),
                "a soul without one is saved as " + before);
        data.setFullbring(data.fullbring().withDesign(Optional.of(ONE)).withBorn(true).withCherished(UUID.randomUUID()).withMastery(33).withShares(ShareRecord.NONE).withRegained(true));
        SoulData loaded = SoulData.CODEC.parse(NbtOps.INSTANCE, SoulData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow()).getOrThrow();
        helper.assertTrue(loaded.fullbring().equals(data.fullbring()) && loaded.fullbring().design().equals(Optional.of(ONE)), "it came back as " + loaded.fullbring());
        helper.succeed();
    }

    /**
     * Who may make one: a Fullbringer whose Fullbring has awakened, but none that fights a duel, and none while the world has it turned
     * off; and whoever did may take it back.
     */
    @GameTest(template = "empty")
    public static void whoMayMakeAFullbring(GameTestHelper helper) {
        Player latent = ZanpakutoTests.mock(helper, soul(0)), awake = ZanpakutoTests.mock(helper, soul(1));
        helper.assertTrue("no_fullbring".equals(make(latent, ONE)) && SoulLogic.get(latent).fullbring().design().isEmpty(), "one whose Fullbring sleeps made one");
        awake.setData(SoulAttachments.BEFORE_DUEL, new CompoundTag());
        String dueling = make(awake, ONE);
        awake.removeData(SoulAttachments.BEFORE_DUEL);
        KidoTests.withConfig(BleachConfig.OWN_FULLBRINGS, false, () -> helper.assertTrue("off".equals(make(awake, ONE)), "it may while it is off"));
        helper.assertTrue("not_here".equals(dueling) && SoulLogic.get(awake).fullbring().design().isEmpty(), "in a duel it is told " + dueling);
        helper.assertTrue(make(awake, ONE) == null && SoulLogic.get(awake).fullbring().design().equals(Optional.of(ONE))
                && make(awake, ONE.with(FullbringDesign.Form.BOOK)) == null && make(awake, null) == null && SoulLogic.get(awake).fullbring().design().isEmpty(),
                "it may not change its mind");
        helper.succeed();
    }

    /** Others are told how it looks, and no longer than its soul has a Fullbring. */
    @GameTest(template = "empty")
    public static void othersSeeAnOwnFullbring(GameTestHelper helper) {
        SoulData data = soul(1);
        helper.assertTrue(SoulAppearance.of(data).ownFullbring().isEmpty(), "one that made none shows one");
        data.setFullbring(data.fullbring().withDesign(Optional.of(ONE)));
        SoulAppearance look = SoulAppearance.of(data);
        ByteBuf wire = Unpooled.buffer();
        SoulAppearance.STREAM_CODEC.encode(wire, look);
        helper.assertTrue(look.ownFullbring().equals(Optional.of(ONE.look())) && SoulAppearance.STREAM_CODEC.decode(wire).equals(look) && wire.readableBytes() == 0,
                "others are told " + look);
        SoulData asleep = soul(0);
        asleep.setFullbring(data.fullbring());
        helper.assertTrue(SoulAppearance.of(asleep).ownFullbring().isEmpty(), "one whose Fullbring sleeps shows one");
        helper.succeed();
    }

    /** Only the cherished object shows it, only while its soul is out, and only with whoever cherishes it; and its bearer calls it by its name. */
    @GameTest(template = "empty")
    public static void itShowsWhileItIsOut(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 3.5));
        UUID id = UUID.randomUUID();
        SoulData data = soul(1);
        data.setFullbring(data.fullbring().withCherished(id));
        player.setData(SoulAttachments.SOUL, data);
        ItemStack clock = new ItemStack(Items.CLOCK);
        FullbringBondTests.bond(clock, player, id);
        player.setItemSlot(EquipmentSlot.MAINHAND, clock);
        make(player, ONE);
        helper.assertTrue(!OwnFullbrings.isOut(player, clock), "it shows asleep");
        FullbringEvents.onKey(player, data, ZanpakutoKey.RELEASE);
        Component said = TestPlayers.actionBar(player).getLast();
        helper.assertTrue(FullbringLogic.isReleased(clock) && said.getString().equals("Get loud! Thunder Song!"), "it was called with " + said.getString());
        Player other = ZanpakutoTests.mock(helper, soul(1));
        helper.assertTrue(OwnFullbrings.isOut(player, clock) && !OwnFullbrings.isOut(other, clock) && !OwnFullbrings.isOut(player, new ItemStack(Items.CLOCK)), "it shows at the wrong time");
        FullbringEvents.onKey(player, data, ZanpakutoKey.SEAL);
        helper.assertTrue(!OwnFullbrings.isOut(player, clock) && TestPlayers.actionBar(player).getLast().getString().equals("Thunder Song sleeps again"), "sealed, it shows still");
        helper.succeed();
    }

    /** Fun things has it for who was born with one, who reads how while it sleeps; nobody else is shown a row it can do nothing with. */
    @GameTest(template = "empty")
    public static void onlyFullbringersAreToldOfIt(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 3.5));
        helper.assertTrue(row(player).isEmpty(), "a soul that was not born with it is told of it");
        player.setData(SoulAttachments.SOUL, soul(0));
        helper.assertTrue(row(player).filter(row -> !row.may() && row.notes().size() == 1).isPresent(), "one whose Fullbring sleeps reads " + row(player));
        SoulLogic.get(player).setTier(PowerPath.FULLBRING, 1);
        helper.assertTrue(row(player).filter(FunBook.Row::may).isPresent(), "a Fullbringer reads " + row(player));
        helper.succeed();
    }

    private static Optional<FunBook.Row> row(ServerPlayer player) {
        return FunBook.page(player).stream().filter(row -> row.thing() == FunThing.FULLBRING).findFirst();
    }

    /** Every part that can be chosen has a name, and none has the name of another of its kind. */
    @GameTest(template = "empty")
    public static void everyPartOfAFullbringHasAName(GameTestHelper helper) {
        for (FullbringDesign.Part[] kind : List.<FullbringDesign.Part[]>of(FullbringDesign.Form.values(), FullbringDesign.Boots.values())) {
            Set<String> names = new HashSet<>();
            for (FullbringDesign.Part part : kind) {
                helper.assertTrue(Language.getInstance().has(part.key()) && names.add(Language.getInstance().getOrDefault(part.key())), "no name of its own: " + part.key());
            }
        }
        helper.succeed();
    }
}
