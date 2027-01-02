package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HeiligPfeil;
import io.github.masteryoga1.bleach.entity.LetztPfeil;
import io.github.masteryoga1.bleach.entity.SeeleSchneiderPfeil;
import io.github.masteryoga1.bleach.guide.FunBook;
import io.github.masteryoga1.bleach.guide.FunThing;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.soul.OwnBows;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.QuincyProgress;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the spirit bows that Quincy make up: what is kept of one, who may make one, and what others see of it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class OwnBowTests {
    static final BowDesign ONE = new BowDesign("Rosenherz", new BowDesign.Look(0x112233, 0xFF2080, 0x778899, BowDesign.Shape.HEART, BowDesign.Charm.RIBBON,
            BowDesign.Arrow.STAR));

    private OwnBowTests() {
    }

    private static String make(Player soul, BowDesign design) {
        return OwnBows.make(soul, SoulLogic.get(soul), Optional.ofNullable(design));
    }

    /** A design is saved and sent whole; one with parts missing or unknown keeps the rest, and ones by chance are all in order. */
    @GameTest(template = "empty")
    public static void aBowDesignIsKept(GameTestHelper helper) {
        CompoundTag saved = (CompoundTag) BowDesign.CODEC.encodeStart(NbtOps.INSTANCE, ONE).getOrThrow();
        ByteBuf wire = Unpooled.buffer();
        BowDesign.STREAM_CODEC.encode(wire, ONE);
        helper.assertTrue(BowDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(ONE) && BowDesign.STREAM_CODEC.decode(wire).equals(ONE)
                && wire.readableBytes() == 0, "it changed on its way");
        saved.getCompound("look").putString("shape", "teapot");
        saved.getCompound("look").remove("arrow");
        saved.putString("name", "\u00A7kHidden");
        BowDesign read = BowDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(read.equals(ONE.with(BowDesign.Shape.LONG).with(BowDesign.Arrow.NEEDLE).called("kHidden")), "a broken one came to " + read);
        helper.assertTrue(ONE.called("!").name().equals(BowDesign.PLAIN.name()) && ONE.has(BowDesign.Charm.RIBBON) && !ONE.has(BowDesign.Charm.GEM)
                && ONE.in(1, 0xFF000002, 3).look().light() == 2, "its parts are " + ONE);
        for (int i = 0; i < 300; i++) {
            BowDesign any = BowDesign.random(helper.getLevel().random);
            helper.assertTrue(SwordNames.clean(any.name(), "").equals(any.name()), "one by chance is " + any);
        }
        helper.succeed();
    }

    /** It is saved with the soul, whose record from before reads as one that made none. Kills: an old save that is lost. */
    @GameTest(template = "empty")
    public static void aBowStaysWithItsSoul(GameTestHelper helper) {
        SoulData data = QuincyTests.quincy(Bloodline.ECHT, 2, 200.0F);
        CompoundTag before = (CompoundTag) QuincyProgress.CODEC.encodeStart(NbtOps.INSTANCE, data.quincy()).getOrThrow();
        helper.assertTrue(!before.contains("bow") && QuincyProgress.CODEC.parse(NbtOps.INSTANCE, before).getOrThrow().equals(data.quincy()),
                "a soul without one is saved as " + before);
        data.setQuincy(data.quincy().withBow(Optional.of(ONE)).withTraining(77).withReishi(12.5F).withPoison(3.0F).withDestroyed(4).withTornApart(true)
                .withDecided(true).withSchrift(data.quincy().schrift()).withTeaching(data.quincy().teaching()).withArts(data.quincy().arts())
                .withBlut(data.quincy().blut()).withBloodline(Bloodline.GEMISCHT));
        SoulData loaded = SoulData.CODEC.parse(NbtOps.INSTANCE, SoulData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow()).getOrThrow();
        helper.assertTrue(loaded.quincy().equals(data.quincy()) && loaded.quincy().bow().equals(Optional.of(ONE)), "it came back as " + loaded.quincy());
        helper.succeed();
    }

    /**
     * Who may make one: a Quincy whose bow has come, but none whose blood still sleeps, none that fights a duel, and none while the
     * world has it turned off; and whoever did may take it back.
     */
    @GameTest(template = "empty")
    public static void whoMayMakeABow(GameTestHelper helper) {
        Player latent = ZanpakutoTests.mock(helper, QuincyTests.quincy(Bloodline.ECHT, 0, 200.0F)), archer = QuincyTests.archer(helper, 3.5, 3.5);
        helper.assertTrue("no_bow".equals(make(latent, ONE)) && SoulLogic.get(latent).quincy().bow().isEmpty(), "one without a bow made one");
        archer.setData(SoulAttachments.BEFORE_DUEL, new CompoundTag());
        String dueling = make(archer, ONE);
        archer.removeData(SoulAttachments.BEFORE_DUEL);
        KidoTests.withConfig(BleachConfig.OWN_BOWS, false, () -> helper.assertTrue("off".equals(make(archer, ONE)), "it may while it is off"));
        helper.assertTrue("not_here".equals(dueling) && SoulLogic.get(archer).quincy().bow().isEmpty(), "in a duel it is told " + dueling);
        helper.assertTrue(make(archer, ONE) == null && SoulLogic.get(archer).quincy().bow().equals(Optional.of(ONE))
                && make(archer, ONE.with(BowDesign.Shape.WEB)) == null && make(archer, null) == null && SoulLogic.get(archer).quincy().bow().isEmpty(),
                "it may not change its mind");
        helper.succeed();
    }

    /** Others are told how it looks, and no longer than its soul can draw a bow. */
    @GameTest(template = "empty")
    public static void othersSeeAnOwnBow(GameTestHelper helper) {
        SoulData data = QuincyTests.quincy(Bloodline.ECHT, 1, 200.0F);
        helper.assertTrue(SoulAppearance.of(data).ownBow().isEmpty(), "one that made none shows one");
        data.setQuincy(data.quincy().withBow(Optional.of(ONE)));
        SoulAppearance look = SoulAppearance.of(data);
        ByteBuf wire = Unpooled.buffer();
        SoulAppearance.STREAM_CODEC.encode(wire, look);
        helper.assertTrue(look.ownBow().equals(Optional.of(ONE.look())) && SoulAppearance.STREAM_CODEC.decode(wire).equals(look) && wire.readableBytes() == 0,
                "others are told " + look);
        SoulData latent = QuincyTests.quincy(Bloodline.ECHT, 0, 200.0F);
        latent.setQuincy(data.quincy());
        helper.assertTrue(SoulAppearance.of(latent).ownBow().isEmpty(), "one that can draw none shows one");
        helper.succeed();
    }

    /** All that such a bow looses is its own to look at, but for a Seele Schneider, which is a blade; any other bow's is as it was. */
    @GameTest(template = "empty")
    public static void itsArrowsAreItsOwn(GameTestHelper helper) {
        Player archer = QuincyTests.archer(helper, 2.5, 3.5);
        Vec3 from = archer.getEyePosition(), up = new Vec3(0.0, 1.0, 0.0);
        HeiligPfeil plain = HeiligPfeil.launch(helper.getLevel(), archer, from, up, 1.0F, 1.0F, 0, 1.0F, 0.0F);
        helper.assertTrue(plain.ownArrow() == null && plain.tint().equals(PowerTint.REISHI), "a plain bow's arrow is " + plain.ownArrow());
        make(archer, ONE);
        HeiligPfeil full = HeiligPfeil.launch(helper.getLevel(), archer, from, up, 1.0F, 1.0F, 0, 1.0F, 0.0F);
        HeiligPfeil stream = HeiligPfeil.launchVolley(helper.getLevel(), archer, from, up, 1.0F, 1.0F, 0.0F, 5);
        HeiligPfeil great = LetztPfeil.launch(helper.getLevel(), archer, from, up, 1.0F, 0, 1.0F);
        HeiligPfeil blade = SeeleSchneiderPfeil.launch(helper.getLevel(), archer, from, up, 1.0F, 0, 1.0F);
        List<HeiligPfeil> own = List.of(full, stream, great);
        helper.assertTrue(own.stream().allMatch(arrow -> arrow.ownArrow() == BowDesign.Arrow.STAR && arrow.tint().equals(PowerTint.of(0xFF2080))), "its arrows are not its own");
        helper.assertTrue(blade.ownArrow() == null, "the blade on the string is " + blade.ownArrow());
        List.of(plain, full, stream, great, blade).forEach(HeiligPfeil::discard);
        helper.succeed();
    }

    /** Fun things has it for a Quincy, and for one that may become one, who reads how; nobody else is shown a row it can do nothing with. */
    @GameTest(template = "empty")
    public static void onlyQuincyAreToldOfIt(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 3.5));
        helper.assertTrue(row(player).isEmpty(), "a soul with no such blood is told of it");
        SoulData data = SoulLogic.get(player), latent = QuincyTests.quincy(Bloodline.ECHT, 0, 200.0F);
        SoulLogic.changeState(data, latent.state());
        data.setQuincy(latent.quincy());
        helper.assertTrue(row(player).filter(row -> !row.may() && row.notes().size() == 1).isPresent(), "one whose blood sleeps reads " + row(player));
        data.setTier(PowerPath.QUINCY, 1);
        helper.assertTrue(QuincyLogic.isAwakened(data) && row(player).filter(FunBook.Row::may).isPresent(), "a Quincy reads " + row(player));
        helper.succeed();
    }

    private static Optional<FunBook.Row> row(ServerPlayer player) {
        return FunBook.page(player).stream().filter(row -> row.thing() == FunThing.BOW).findFirst();
    }

    /** Every part that can be chosen has a name, and none has the name of another of its kind. */
    @GameTest(template = "empty")
    public static void everyPartOfABowHasAName(GameTestHelper helper) {
        for (BowDesign.Part[] kind : List.<BowDesign.Part[]>of(BowDesign.Shape.values(), BowDesign.Charm.values(), BowDesign.Arrow.values())) {
            Set<String> names = new HashSet<>();
            for (BowDesign.Part part : kind) {
                helper.assertTrue(Language.getInstance().has(part.key()) && names.add(Language.getInstance().getOrDefault(part.key())), "no name of its own: " + part.key());
            }
        }
        helper.succeed();
    }
}
