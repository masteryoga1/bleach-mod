package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.BankaiForms;
import io.github.masteryoga1.bleach.soul.Cloud;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.Result;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the arts a mastered Bankai gives on the release key, called by a mock and moved by the tick the game gives. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BankaiArtsTests {
    private BankaiArtsTests() {
    }

    /** A mock stood at the field's west side in this spirit's Bankai, mastered to this stage and settled, its bar full. */
    static Player wielder(GameTestHelper helper, ResourceKey<ZanpakutoSpirit> key, int stage) {
        return wielder(helper, BankaiReleaseTests.reached(helper, key), stage);
    }

    private static <T extends Player> T wielder(GameTestHelper helper, T player, int stage) {
        BankaiSpiritTests.stand(helper, player, new Vec3(1.5, 2.0, 4.5));
        BankaiReleaseTests.toBankai(helper, player);
        player.tickCount += ShikaiEvents.SETTLE_TICKS;
        BankaiMasteryTests.master(player, stage);
        SoulData data = SoulLogic.get(player);
        data.setReiryoku(data.maxReiryoku());
        return player;
    }

    /** A husk with 200 health and no armour, so that what strikes it can be read. */
    static Husk stout(GameTestHelper helper, int x, int z) {
        Husk husk = MenosTests.husk(helper, x, z);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        husk.setHealth(200.0F);
        return husk;
    }

    static void face(Player player, LivingEntity on) {
        QuincyArtsTests.face(player, on.getBoundingBox().getCenter());
    }

    static void comesTo(GameTestHelper helper, Player player, Result expected, String what) {
        BankaiReleaseTests.released(helper, player, expected, what);
    }

    static void lost(GameTestHelper helper, LivingEntity body, double harm, String what) {
        float lost = body.getMaxHealth() - body.getHealth();
        helper.assertTrue(Math.abs(lost - harm) < 0.05, what + " lost " + lost + ", not " + harm);
    }

    /**
     * The release key in Hihiō Zabimaru asks for its first art, and is refused in turn, with nothing paid: short of the
     * second stage, with bound arms, short of its 15%, and with nobody before him; sneaking asks for its last art,
     * which opens a stage later. Called, it costs its share at once; it is one art at a time, and rests after, whether sealed or not.
     */
    @GameTest(template = "field")
    public static void theReleaseKeyInBankaiCallsItsArt(GameTestHelper helper) {
        Player renji = wielder(helper, ZanpakutoSpirits.ZABIMARU, 1);
        SoulData data = SoulLogic.get(renji);
        Husk foe = stout(helper, 8, 4);
        face(renji, foe);
        comesTo(helper, renji, Result.UNMASTERED, "the key at the first stage");
        BankaiMasteryTests.master(renji, 2);
        renji.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 20));
        comesTo(helper, renji, Result.BOUND, "the key with bound arms");
        renji.removeEffect(ModEffects.BAKUDO_BOUND);
        data.setReiryoku(data.maxReiryoku() * 0.15F);
        comesTo(helper, renji, Result.ART_TOO_WEAK, "the key short of its cost");
        data.setReiryoku(data.maxReiryoku());
        QuincyArtsTests.face(renji, renji.getEyePosition().add(0.0, 5.0, 0.0));
        comesTo(helper, renji, Result.NO_TARGET, "the key with nobody in sight");
        face(renji, foe);
        renji.setShiftKeyDown(true);
        comesTo(helper, renji, Result.UNMASTERED, "the key while sneaking");
        renji.setShiftKeyDown(false);
        helper.assertTrue(data.reiryoku() == data.maxReiryoku(), "the refusals cost " + (data.maxReiryoku() - data.reiryoku()));

        comesTo(helper, renji, Result.ART, "the key");
        helper.assertTrue(Math.abs(data.reiryoku() / data.maxReiryoku() - 0.85F) < 1.0E-3, "it left " + data.reiryoku()
                + " of " + data.maxReiryoku());
        comesTo(helper, renji, Result.BUSY, "the key with the fangs out");
        ShikaiEvents.tickArt(helper.getLevel(), renji, data, helper.getLevel().getGameTime() + 24);
        comesTo(helper, renji, Result.RESTING, "the key once they have closed");
        ShikaiEvents.forceSeal(renji, data, null);
        renji.tickCount += ShikaiEvents.SETTLE_TICKS;
        data.setReiryoku(data.maxReiryoku());
        BankaiReleaseTests.toBankai(helper, renji);
        renji.tickCount += ShikaiEvents.SETTLE_TICKS;
        comesTo(helper, renji, Result.RESTING, "the key in the next Bankai");
        for (String art : List.of("higa_zekko", "zaga_teppo", "kuroi_getsuga", "mugetsu", "gokei", "senkei", "hakuteiken",
                "sennen_hyoro", "hyoten_hyakkaso", "hakka_no_togame", "zettai_reido", "buto_renjin",
                "korose", "totsugeki", "makai_fukuin_shotai", "kaka_jumanokushi_daisojin",
                "tenchi_kaijin", "kusari_arashi", "koshukei",
                "dangyo_no_fuchi", "itokiribasami_chizome_no_nodobue", "tsuki_tsuki_no_mai", "ryumon_kaika",
                "nigiri_tsubushi", "dangai_joe", "mumyo", "tsui_no_ne", "tomogui", "rakka", "prometheus", "ein_heldenleben",
                "sandbag_beat", "danchi")) {
            helper.assertTrue(Language.getInstance().has("bankai_art.bleach." + art), art + " has no name");
        }
        helper.succeed();
    }

    /**
     * Higa Zekkō: its fangs hang about the husk he looks at for 24 ticks and then stab, once, it and a second within two
     * blocks of it, for 1.5 of a Getsuga Tenshō before its charge and half again in Bankai, 58.64 at a maximum of 510; one
     * further off is spared. Who runs, a sprint's 0.28 a tick, is out of them, and who walks, 0.2, is not. Sealed in that
     * time, they stab nobody, nor while the world is frozen. Meanwhile his reach is not the serpent's.
     */
    @GameTest(template = "field")
    public static void fangsStabFromAllSidesWhoDoesNotRun(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        double harm = 1.5 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0));
        Husk foe = stout(helper, 8, 4), beside = stout(helper, 8, 6), apart = stout(helper, 8, 9);
        Player renji = wielder(helper, ZanpakutoSpirits.ZABIMARU, 2);
        double reach = renji.entityInteractionRange();
        for (double pace : new double[] {0.0, 0.2, 0.28}) {
            Player caller = pace == 0.0 ? renji : wielder(helper, ZanpakutoSpirits.ZABIMARU, 2);
            SoulData data = SoulLogic.get(caller);
            Vec3 stood = foe.position();
            foe.setHealth(200.0F);
            face(caller, foe);
            comesTo(helper, caller, Result.ART, "Higa Zekkō");
            helper.assertTrue(Math.abs(reach - caller.entityInteractionRange() - 9.0) < 1.0E-3,
                    "with the serpent apart he reaches " + caller.entityInteractionRange() + ", not 9 less than " + reach);
            for (int tick = 1; tick <= 24; tick++) {
                lost(helper, foe, 0.0, "before the fangs close, the husk");
                foe.setPos(foe.position().add(pace, 0.0, 0.0));
                ShikaiEvents.tickArt(helper.getLevel(), caller, data, now + tick);
            }
            lost(helper, foe, pace > 0.25 ? 0.0 : harm, "at a pace of " + pace + " the husk");
            foe.setPos(stood);
            foe.invulnerableTime = 0;
        }
        lost(helper, beside, harm, "the husk beside it");
        lost(helper, apart, 0.0, "the husk further off");

        Player sealed = wielder(helper, ZanpakutoSpirits.ZABIMARU, 2);
        foe.setHealth(200.0F);
        face(sealed, foe);
        comesTo(helper, sealed, Result.ART, "Higa Zekkō");
        TickRateManager clock = helper.getLevel().tickRateManager();
        clock.setFrozen(true);
        clock.tick(); // As the server's next tick does, which is when a freeze takes hold.
        try {
            ShikaiEvents.tickArt(helper.getLevel(), sealed, SoulLogic.get(sealed), now + 24);
        } finally {
            clock.setFrozen(false);
            clock.tick();
        }
        lost(helper, foe, 0.0, "in a frozen world, the husk");
        ShikaiEvents.forceSeal(sealed, SoulLogic.get(sealed), null);
        ShikaiEvents.tickArt(helper.getLevel(), sealed, SoulLogic.get(sealed), now + 24);
        lost(helper, foe, 0.0, "after a seal, the husk");
        helper.assertTrue(!BankaiForms.serpentine(sealed, SoulLogic.get(sealed)), "the seal left the serpent");
        helper.succeed();
    }

    /**
     * Gōkei: a ball of petals 5 blocks to each side closes up about the husk he looks at, stays there, and 40 ticks on cuts
     * all in it for 2 of a Getsuga Tenshō before its charge and half again in Bankai, 78.2 at 510. One that walks out before
     * then is cut as it goes, once, for half, and one that comes in is cut with the rest. A blast through its middle, from
     * within it too, scatters it, and one 4½ blocks aside of its middle does not.
     */
    @GameTest(template = "field")
    public static void petalsCloseUpAndCutFromEverySide(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        double harm = 2.0 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0));
        Husk foe = stout(helper, 8, 4), leaves = stout(helper, 8, 7), enters = stout(helper, 8, 13);
        Player byakuya = wielder(helper, ZanpakutoSpirits.SENBONZAKURA, 2);
        SoulData data = SoulLogic.get(byakuya);
        face(byakuya, foe);
        comesTo(helper, byakuya, Result.ART, "Gōkei");
        helper.assertTrue(ShikaiEvents.gather(byakuya) == ShikaiEvents.GatherResult.COOLDOWN, "his petals are free");
        for (int tick = 1; tick <= 40; tick++) {
            lost(helper, foe, 0.0, "before the ball closes, the husk");
            lost(helper, leaves, tick > 20 ? harm / 2.0 : 0.0, "at tick " + tick + " the one that leaves");
            if (tick == 20) {
                leaves.setPos(leaves.position().add(0.0, 0.0, 4.0));
            } else if (tick == 30) {
                enters.setPos(enters.position().add(0.0, 0.0, -5.0));
            }
            ShikaiEvents.tickArt(helper.getLevel(), byakuya, data, now + tick);
        }
        lost(helper, foe, harm, "the husk in the ball");
        lost(helper, enters, harm, "the one that came in");
        lost(helper, leaves, harm / 2.0, "the one that left");
        comesTo(helper, byakuya, Result.RESTING, "the key once it has closed");

        ServerPlayer joined = wielder(helper, BankaiReleaseTests.joined(helper, ZanpakutoSpirits.SENBONZAKURA,
                new Vec3(1.5, 2.0, 4.5)), 2);
        face(joined, foe);
        comesTo(helper, joined, Result.ART, "a joined soul's Gōkei");
        Player ichigo = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU);
        Vec3 middle = foe.getBoundingBox().getCenter();
        SenbonzakuraTests.cero(helper, ichigo, middle.add(5.0, 0.0, 4.5));
        comesTo(helper, joined, Result.BUSY, "the key after a blast past its middle");
        SenbonzakuraTests.cero(helper, ichigo, middle);
        comesTo(helper, joined, Result.RESTING, "the key after a blast from its middle");
        helper.succeed();
    }

    /**
     * Sennen Hyōrō: pillars gather about the husk he looks at, and 50 ticks on shut on it and on one within two and a half
     * blocks of it, for 1.25 of a Getsuga Tenshō before its charge and half again in Bankai, 48.9 at 510, and hold them for 4
     * seconds. One already wary of the ice is given two coats instead. Who walks, at 0.2 a tick, is caught, and who runs is
     * not, unless three coats take a third of his pace.
     */
    @GameTest(template = "field")
    public static void pillarsShutOnWhomRimeHasSlowed(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        double harm = 1.25 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0));
        double[] paces = {0.0, 0.0, 0.19, 0.28, 0.28 * 0.64};
        for (int run = 0; run < paces.length; run++) {
            Husk foe = stout(helper, 6, 4), beside = stout(helper, 6, 6);
            Player toshiro = wielder(helper, ZanpakutoSpirits.HYORINMARU, 2);
            face(toshiro, foe);
            if (run == 1) {
                KidoLogic.markWary(foe, "sennen_hyoro", now, 200);
            }
            comesTo(helper, toshiro, Result.ART, "Sennen Hyōrō");
            for (int tick = 1; tick <= 50; tick++) {
                lost(helper, foe, 0.0, "before the pillars shut, the husk");
                foe.setPos(foe.position().add(0.0, 0.0, tick <= 40 ? paces[run] : 0.0));
                ShikaiEvents.tickArt(helper.getLevel(), toshiro, SoulLogic.get(toshiro), now + tick);
            }
            boolean caught = run != 3;
            lost(helper, foe, caught ? harm : 0.0, "at a pace of " + paces[run] + " the husk");
            MobEffectInstance held = foe.getEffect(ModEffects.BAKUDO_HELD);
            helper.assertTrue(caught && run != 1 ? held != null && held.getDuration() == 80
                    : held == null && RimeEffect.of(foe) == (caught ? 2 : 0), "in run " + run + " the husk is held by " + held
                    + ", with " + RimeEffect.of(foe) + " coats");
            if (run == 0) {
                lost(helper, beside, harm, "the husk beside it");
            }
            foe.discard();
            beside.discard();
        }
        helper.succeed();
    }

    /**
     * The black Getsuga held on Tensa Zangetsu: a full swing bursts on the husk it meets and on one two blocks beside it, for
     * a quarter of a Getsuga Tenshō and half again in Bankai, 9.8 at 510, on top of the blow; one further off is spared, and
     * a swing hurried after the first bursts nothing. The Technique key sends it off the blade at once, as a crescent
     * gathered in full. It is gone from the blade after 160 ticks.
     */
    @GameTest(template = "field")
    public static void getsugaHeldOnTheBladeBurstsWithEachBlow(GameTestHelper helper) {
        ServerPlayer ichigo = wielder(helper, BankaiReleaseTests.joined(helper, ZanpakutoSpirits.ZANGETSU,
                new Vec3(1.5, 2.0, 4.5)), 2);
        double harm = 0.25 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0));
        Husk foe = stout(helper, 3, 4), beside = stout(helper, 5, 4), apart = stout(helper, 8, 4);
        float[] bare = new float[1];
        helper.startSequence().thenExecuteAfter(30, () -> {
            swing(ichigo, foe);
            bare[0] = 200.0F - foe.getHealth();
            lost(helper, beside, 0.0, "from a bare blow the husk behind");
            foe.setHealth(200.0F);
            comesTo(helper, ichigo, Result.ART, "the key");
            helper.assertTrue(HellGateTests.done(ichigo, "bankai_art"), "the first art called has no advancement");
        }).thenExecuteAfter(30, () -> {
            swing(ichigo, foe);
            lost(helper, foe, bare[0] + harm, "the husk struck");
            lost(helper, beside, harm, "the husk behind it");
            lost(helper, apart, 0.0, "the husk further off");
            swing(ichigo, foe);
            lost(helper, beside, harm, "after a hurried swing the husk behind it");
        }).thenExecuteAfter(30, () -> {
            long now = helper.getLevel().getGameTime();
            helper.assertTrue(ShikaiEvents.gather(ichigo) == ShikaiEvents.GatherResult.GATHERING
                    && ShikaiEvents.fire(ichigo) == null, "the key sent nothing off, or left it gathered too");
            List<GetsugaTensho> crescents = helper.getLevel().getEntitiesOfClass(GetsugaTensho.class,
                    ichigo.getBoundingBox().inflate(3.0));
            helper.assertTrue(crescents.size() == 1 && crescents.getFirst().charge() == 1.0F, "it came off as " + crescents);
            crescents.getFirst().discard();
            swing(ichigo, foe);
            lost(helper, beside, harm, "with the crescent loosed the husk behind it");
            Player other = wielder(helper, ZanpakutoSpirits.ZANGETSU, 2);
            comesTo(helper, other, Result.ART, "another's key");
            ShikaiEvents.tickArt(helper.getLevel(), other, SoulLogic.get(other), now + 159);
            comesTo(helper, other, Result.BUSY, "the key a tick before it is gone");
            ShikaiEvents.tickArt(helper.getLevel(), other, SoulLogic.get(other), now + 160);
            comesTo(helper, other, Result.RESTING, "the key once it is gone");
        }).thenSucceed();
    }

    /**
     * Hakka no Togame's white-out called again falls as the first does, 40 ticks on, for its own harm, and thaws as long,
     * with no other art till then. Zettai Reido: four waves of cold, a second apart, on all within 3½ blocks of her as she
     * goes, each for three quarters of a Getsuga Tenshō and half again in Bankai, 29.3 at 510, and three coats, which hold a
     * body; then she thaws twice as long, but not if she is sealed before the last.
     */
    @GameTest(template = "field")
    public static void whiteOutAgainAndAbsoluteZero(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        double root = 1.5 * (8.0 + 0.8 * Math.sqrt(510.0));
        Husk foe = stout(helper, 8, 4);
        Player rukia = wielder(helper, ZanpakutoSpirits.SODE_NO_SHIRAYUKI, 3);
        SoulData data = SoulLogic.get(rukia);
        Cloud.end(data, now, 0); // The one that came with the call.
        face(rukia, foe);
        comesTo(helper, rukia, Result.ART, "Hakka no Togame");
        ShikaiEvents.tickArt(level, rukia, data, now + 39);
        lost(helper, foe, 0.0, "a tick before the white-out the husk");
        ShikaiEvents.tickArt(level, rukia, data, now + 40);
        lost(helper, foe, 1.2 * root, "in the white-out the husk");
        data.setReiryoku(data.maxReiryoku());
        rukia.setShiftKeyDown(true);
        comesTo(helper, rukia, Result.RESTING, "the last art while she thaws");

        Player other = wielder(helper, ZanpakutoSpirits.SODE_NO_SHIRAYUKI, 3);
        SoulData hers = SoulLogic.get(other);
        Cloud.end(hers, now, 0);
        other.setShiftKeyDown(true);
        foe.setHealth(200.0F);
        Husk near = stout(helper, 4, 4);
        comesTo(helper, other, Result.ART, "Zettai Reido");
        for (int tick = 1; tick <= 80; tick++) {
            if (tick == 70) {
                BankaiSpiritTests.stand(helper, other, new Vec3(6.5, 2.0, 4.5)); // Now the further one is near too.
            }
            near.invulnerableTime = foe.invulnerableTime = 0;
            ShikaiEvents.tickArt(level, other, hers, now + tick);
            lost(helper, near, tick / 20 * 0.75 * root, "at tick " + tick + " the husk near her");
            lost(helper, foe, tick < 80 ? 0.0 : 0.75 * root, "at tick " + tick + " the husk further off");
        }
        helper.assertTrue(near.hasEffect(ModEffects.BAKUDO_HELD), "absolute zero held nobody");
        helper.assertTrue(other.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(BankaiForms.THAW_ID),
                "she does not thaw after it");
        comesTo(helper, other, Result.RESTING, "the last art again");
        helper.succeed();
    }

    /**
     * Mugetsu: asked for while sneaking and at the last stage alone, for half his reiryoku; 40 ticks on it strikes all before
     * him to 40 blocks and 25 degrees to each side, for 8 of a Getsuga Tenshō and half again in Bankai, 312.8 at 510, and
     * takes his power, so that no release answers for 10 minutes; then it is his again. Sealed before then, he strikes
     * nobody and keeps it.
     */
    @GameTest(template = "field")
    public static void mugetsuTakesHisPowerWithIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        Husk foe = stout(helper, 13, 4), aside = stout(helper, 3, 13);
        for (Husk each : new Husk[] {foe, aside}) {
            each.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
            each.setHealth(1_000.0F);
        }
        Player early = wielder(helper, ZanpakutoSpirits.ZANGETSU, 2);
        early.setShiftKeyDown(true);
        comesTo(helper, early, Result.UNMASTERED, "the last art at the second stage");
        for (boolean seals : new boolean[] {true, false}) {
            Player ichigo = wielder(helper, ZanpakutoSpirits.ZANGETSU, 3);
            SoulData data = SoulLogic.get(ichigo);
            face(ichigo, foe);
            ichigo.setShiftKeyDown(true);
            comesTo(helper, ichigo, Result.ART, "Mugetsu");
            data.setReiatsuReleased(true);
            ShikaiEvents.tickArt(level, ichigo, data, now + 39);
            lost(helper, foe, 0.0, "a tick before it the husk");
            if (seals) {
                ShikaiEvents.forceSeal(ichigo, data, null);
            }
            ShikaiEvents.tickArt(level, ichigo, data, now + 40);
            lost(helper, foe, seals ? 0.0 : 8.0 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0)), "the husk before him");
            lost(helper, aside, 0.0, "the husk beside him");
            helper.assertTrue(ShinigamiLogic.isPowerLent(data, now + 40) == !seals && !data.isBankaiActive()
                    && !ShinigamiLogic.isPowerLent(data, now + 40 + 12_000), "sealed first: " + seals + ", his power is gone: "
                    + ShinigamiLogic.isPowerLent(data, now + 40) + ", his Bankai is on: " + data.isBankaiActive());
            helper.assertTrue(data.isReiatsuReleased() == seals, "his reiatsu still weighs on all, or a seal held it in");
            ichigo.tickCount += ShikaiEvents.SETTLE_TICKS;
            float most = data.maxReiryoku();
            helper.assertTrue(seals || ShikaiEvents.release(ichigo) == Result.LENT
                    && ShinigamiLogic.endLoanIfDue(data, now + 40 + 12_000) && data.maxReiryoku() == most,
                    "the release answers, or his power does not come back whole");
        }
        helper.succeed();
    }

    /**
     * Zaga Teppō: the hand holds the husk he looks at for 30 ticks, and 20 ticks on the fang does it 5 of a Getsuga Tenshō
     * and half again in Bankai, 195.5 at 510, and one within 2½ blocks of it 0.4 of that; one more than 12 blocks off by then is spared. There is no serpent to call the first art with till 40 ticks later.
     */
    @GameTest(template = "field")
    public static void theBaboonHoldsAndTheSnakeBites(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        double harm = 5.0 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0));
        Husk foe = stout(helper, 7, 4), beside = stout(helper, 7, 6);
        for (boolean goes : new boolean[] {false, true}) {
            Player renji = wielder(helper, ZanpakutoSpirits.ZABIMARU, 3);
            SoulData data = SoulLogic.get(renji);
            face(renji, foe);
            renji.setShiftKeyDown(true);
            comesTo(helper, renji, Result.ART, "Zaga Teppō");
            helper.assertTrue(goes || foe.getEffect(ModEffects.BAKUDO_HELD).getDuration() == 30, "the hand holds nobody");
            ShikaiEvents.tickArt(level, renji, data, now + 19);
            lost(helper, foe, 0.0, "a tick before the fang the husk");
            if (goes) {
                foe.setPos(foe.position().add(8.0, 0.0, 0.0));
            }
            ShikaiEvents.tickArt(level, renji, data, now + 20);
            lost(helper, foe, goes ? 0.0 : harm, "the husk in the hand");
            lost(helper, beside, goes ? 0.0 : 0.4 * harm, "the husk beside it");
            renji.setShiftKeyDown(false);
            data.setReiryoku(data.maxReiryoku());
            comesTo(helper, renji, Result.BUSY, "the first art while the serpent draws back");
            foe.setHealth(200.0F);
            beside.setHealth(200.0F);
        }
        helper.succeed();
    }

    /**
     * Senkei: each second one sword flies at the husk in the ring that he looks at, and no other, for 0.3 of a Getsuga
     * Tenshō and half again in Bankai, 11.7 at 510, and three cut the one that goes out of the ring. The release key again
     * is Hakuteiken: 15 ticks on, a thrust 16 blocks long through all before him, for 3.5 of it, 136.8, and the ring is
     * gone. Left alone the ring goes after 200 ticks.
     */
    @GameTest(template = "field")
    public static void aThousandSwordsAndThenOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        double sword = 0.3 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0)), thrust = 3.5 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0));
        Husk foe = stout(helper, 7, 4), behind = stout(helper, 10, 4), leaves = stout(helper, 4, 9);
        Player byakuya = wielder(helper, ZanpakutoSpirits.SENBONZAKURA, 3);
        SoulData data = SoulLogic.get(byakuya);
        face(byakuya, foe);
        byakuya.setShiftKeyDown(true);
        comesTo(helper, byakuya, Result.ART, "Senkei");
        for (int tick = 1; tick <= 60; tick++) {
            if (tick == 50) {
                leaves.setPos(leaves.position().add(12.0, 0.0, 6.0));
            }
            foe.invulnerableTime = 0;
            ShikaiEvents.tickArt(level, byakuya, data, now + tick);
            lost(helper, foe, tick / 20 * sword, "at tick " + tick + " the husk he looks at");
        }
        lost(helper, behind, 0.0, "the husk he does not look at");
        lost(helper, leaves, 3.0 * sword, "the one that went out");
        foe.setHealth(200.0F);
        foe.invulnerableTime = 0;
        byakuya.setShiftKeyDown(false);
        float left = data.reiryoku();
        comesTo(helper, byakuya, Result.ART, "the key again");
        helper.assertTrue(data.reiryoku() == left, "Hakuteiken cost " + (left - data.reiryoku()));
        comesTo(helper, byakuya, Result.BUSY, "the key a third time");
        ShikaiEvents.tickArt(level, byakuya, data, now + 14);
        lost(helper, foe, 0.0, "a tick before the thrust the husk");
        ShikaiEvents.tickArt(level, byakuya, data, now + 15);
        lost(helper, foe, thrust, "the husk before him");
        lost(helper, behind, thrust, "the husk behind that");
        byakuya.setShiftKeyDown(true);
        comesTo(helper, byakuya, Result.RESTING, "Senkei again");

        Player other = wielder(helper, ZanpakutoSpirits.SENBONZAKURA, 3);
        other.setShiftKeyDown(true);
        comesTo(helper, other, Result.ART, "another's Senkei");
        ShikaiEvents.tickArt(level, other, SoulLogic.get(other), now + 200);
        comesTo(helper, other, Result.RESTING, "the key once the ring is gone");
        helper.succeed();
    }

    /**
     * Hyōten Hyakkasō: a flower a second opens on each body in the snow, and after the eighth they freeze: the husk that
     * stood there throughout for 5 of a Getsuga Tenshō and half again in Bankai, 195.5 at 510, and is held for 4 seconds,
     * and the one that left after two for a quarter of that, though it is out of the snow; one that was never in it takes
     * nothing. Sealed before the last, it freezes nobody.
     */
    @GameTest(template = "field")
    public static void aHundredFlowersFreezeAtOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        double harm = 5.0 * 1.5 * (8.0 + 0.8 * Math.sqrt(510.0));
        Husk foe = stout(helper, 5, 4), leaves = stout(helper, 5, 6), apart = stout(helper, 15, 4);
        apart.setPos(apart.position().add(4.0, 0.0, 0.0));
        for (boolean seals : new boolean[] {true, false}) {
            Player toshiro = wielder(helper, ZanpakutoSpirits.HYORINMARU, 3);
            SoulData data = SoulLogic.get(toshiro);
            Vec3 stood = leaves.position();
            face(toshiro, foe);
            toshiro.setShiftKeyDown(true);
            comesTo(helper, toshiro, Result.ART, "Hyōten Hyakkasō");
            for (int tick = 1; tick <= 160; tick++) {
                if (tick == 50) {
                    leaves.setPos(leaves.position().add(12.0, 0.0, 0.0));
                }
                lost(helper, foe, 0.0, "before the last flower the husk");
                if (tick == 160 && seals) {
                    ShikaiEvents.forceSeal(toshiro, data, null);
                }
                ShikaiEvents.tickArt(level, toshiro, data, now + tick);
            }
            lost(helper, foe, seals ? 0.0 : harm, "the husk that stood in the snow");
            lost(helper, leaves, seals ? 0.0 : 0.25 * harm, "the one that left");
            lost(helper, apart, 0.0, "the one that was never in it");
            MobEffectInstance held = foe.getEffect(ModEffects.BAKUDO_HELD);
            helper.assertTrue(seals || held != null && held.getDuration() == 80 && !leaves.hasEffect(ModEffects.BAKUDO_HELD),
                    "the ice holds the first by " + held + ", the other by " + leaves.getEffect(ModEffects.BAKUDO_HELD));
            leaves.setPos(stood);
            foe.removeAllEffects(); // Its rime, which more of it would make the hold.
            leaves.removeAllEffects();
        }
        helper.succeed();
    }

    private static void swing(Player player, Husk foe) {
        foe.invulnerableTime = 0;
        player.setOnGround(true);
        player.attack(foe);
    }
}
