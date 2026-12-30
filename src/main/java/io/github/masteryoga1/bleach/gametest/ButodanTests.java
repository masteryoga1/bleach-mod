package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DeathTroupe;
import io.github.masteryoga1.bleach.entity.MaskDeMasculine;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Butodan;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.Result;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Kinshara Butōdan, Kinshara's Bankai ({@link Butodan}), on empty fields; its music is heard no further than these. Losses
 * are in tenths, of bodies that wear nothing.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ButodanTests {
    private static final double HEARD = 7.0;

    private ButodanTests() {
    }

    /** A soul in his Bankai in the middle of the field, at this stage of his mastery, that looks at this one. */
    private static Player rose(GameTestHelper helper, int stage, LivingEntity on) {
        Player rose = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.KINSHARA, stage);
        BankaiSpiritTests.stand(helper, rose, new Vec3(8.0, 2.0, 8.0));
        BankaiArtsTests.face(rose, on);
        run(helper, rose, 1, 5, List.of()); // Who hears it is known by one of these.
        return rose;
    }

    /** Each tick, counted from now, in which one of these lost something, with what each did. They are whole after each. */
    private static List<String> run(GameTestHelper helper, Player rose, int first, int last, List<? extends LivingEntity> foes) {
        List<String> log = new ArrayList<>();
        KidoTests.withConfig(BleachConfig.KINSHARA_HEARD, HEARD, () -> {
            for (int tick = first; tick <= last; tick++) {
                long now = helper.getLevel().getGameTime() + tick;
                ShikaiEvents.tickArt(helper.getLevel(), rose, SoulLogic.get(rose), now);
                ShikaiEvents.mindArts(helper.getLevel(), rose, SoulLogic.get(rose), now);
                List<Integer> lost = foes.stream().map(ButodanTests::lost).toList();
                if (lost.stream().anyMatch(gone -> gone != 0)) {
                    log.add(tick + "=" + lost);
                }
            }
        });
        return log;
    }

    private static int lost(LivingEntity foe) {
        int gone = Math.round(10.0F * (foe.getMaxHealth() - foe.getHealth()));
        foe.setHealth(foe.getMaxHealth());
        foe.invulnerableTime = 0;
        return gone;
    }

    private static List<DeathTroupe> troupes(GameTestHelper helper, Player rose) {
        return helper.getLevel().getEntities(ModEntities.DEATH_TROUPE.get(), rose.getBoundingBox().inflate(40.0),
                (DeathTroupe troupe) -> troupe.owner() == rose && Butodan.dances(rose, troupe))
                .stream().map(DeathTroupe.class::cast).toList();
    }

    /**
     * Sea Drift opens under whom he looks at, and eight times strikes whoever is in it and hears it, drags them to its middle and takes
     * their breath; one that hears nothing is not wetted by it, nor one out of it. The dancers go round it, and home again.
     * Kills: a sea about him; one that drowns the deaf; a troupe that stays there, or comes twice.
     */
    @GameTest(template = "field")
    public static void onlyWhoHearsItDrowns(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 12, 8), BankaiArtsTests.stout(helper, 12, 10),
                BankaiArtsTests.stout(helper, 13, 7), BankaiArtsTests.stout(helper, 4, 8));
        foes.get(2).addEffect(new MobEffectInstance(ModEffects.SENSELESS, 2000));
        Player rose = rose(helper, 1, foes.getFirst());
        List<Object> log = new ArrayList<>(List.of(KazeshiniTests.press(rose, false).getFirst()));
        log.add(run(helper, rose, 0, 40, foes));
        log.add(troupes(helper, rose).stream().map(troupe -> troupe.program() + " " + (troupe.place().distanceTo(
                foes.getFirst().position()) < 1.0)).toList());
        log.add(foes.stream().map(foe -> foe.getAirSupply() < 200).toList());
        log.add(foes.stream().map(foe -> foe.getDeltaMovement().horizontalDistance() > 0.05).toList());
        log.add(run(helper, rose, 41, 100, foes));
        log.add(troupes(helper, rose).stream().map(DeathTroupe::program).toList());
        log.add(KazeshiniTests.press(rose, false).getFirst());
        helper.assertTrue(log.equals(List.of(GatherResult.GATHERING,
                List.of("12=[78, 78, 0, 0]", "22=[78, 78, 0, 0]", "32=[78, 78, 0, 0]"), List.of("SEA true"),
                List.of(true, true, false, false), List.of(false, true, false, false),
                List.of("42=[78, 78, 0, 0]", "52=[78, 78, 0, 0]", "62=[78, 78, 0, 0]", "72=[78, 78, 0, 0]", "82=[78, 78, 0, 0]"),
                List.of(DeathTroupe.Program.REST), GatherResult.COOLDOWN)), "it gave " + log);
        helper.succeed();
    }

    /**
     * Whoever is too strong for a bind of his is not wetted by the sea, nor heard of by the fire. Kills: music for whoever
     * he may strike.
     */
    @GameTest(template = "field")
    public static void whoIsTooStrongHearsNothing(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 12, 8), BankaiArtsTests.stout(helper, 12, 10));
        foes.getFirst().getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024.0);
        foes.getFirst().setHealth(1024.0F);
        Player rose = rose(helper, 2, foes.getFirst());
        SoulLogic.get(rose).setMaxReiryoku(450.0F); // To its 1024: under half.
        run(helper, rose, 1, 5, List.of());
        BankaiArtsTests.comesTo(helper, rose, Result.NOBODY_HEARS, "Prometheus for one who is too strong");
        KazeshiniTests.press(rose, false);
        List<String> log = run(helper, rose, 0, 15, foes);
        helper.assertTrue(log.equals(List.of("12=[0, 75]")), "the sea did " + log);
        helper.succeed();
    }

    /**
     * Mask De Masculine hears the music for three seconds from its first blow, and then never again: for him the sea is over,
     * and the first art finds nobody who hears it. Kills: a wrestler who listens on; one who hears the next program.
     */
    @GameTest(template = "field")
    public static void theWrestlerWouldRatherBeDeaf(GameTestHelper helper) {
        MaskDeMasculine mask = ModEntities.MASK_DE_MASCULINE.get().create(helper.getLevel());
        mask.moveTo(helper.absoluteVec(new Vec3(12.0, 2.0, 8.0)));
        mask.setNoAi(true);
        mask.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        helper.getLevel().addFreshEntity(mask);
        Player rose = rose(helper, 2, mask);
        KazeshiniTests.press(rose, false);
        List<String> log = run(helper, rose, 0, 100, List.of(mask)).stream().map(each -> each.substring(0, each.indexOf('='))).toList();
        helper.assertTrue(log.equals(List.of("12", "22", "32", "42", "52", "62")), "he was struck at " + log);
        BankaiArtsTests.comesTo(helper, rose, Result.NOBODY_HEARS, "Prometheus for one who hears nothing");
        helper.succeed();
    }

    /**
     * Prometheus gathers about whom he looks at, and burns that one and who stands by it, once, but not who stands off or
     * hears nothing. Kills: a fire at once; one on everybody who hears; one that goes by who is near.
     */
    @GameTest(template = "field")
    public static void prometheusBurnsOneAndHisNeighbour(GameTestHelper helper) {
        List<Husk> foes = List.of(BankaiArtsTests.stout(helper, 11, 8), BankaiArtsTests.stout(helper, 11, 10),
                BankaiArtsTests.stout(helper, 12, 7), BankaiArtsTests.stout(helper, 4, 8));
        foes.get(2).addEffect(new MobEffectInstance(ModEffects.SENSELESS, 2000));
        Player rose = rose(helper, 2, foes.getFirst());
        BankaiArtsTests.comesTo(helper, rose, Result.ART, "Prometheus");
        List<String> log = run(helper, rose, 0, 60, foes);
        List<Boolean> burning = foes.stream().map(foe -> foe.getRemainingFireTicks() > 0).toList();
        helper.assertTrue(log.equals(List.of("24=[626, 626, 0, 0]")) && burning.equals(List.of(true, true, false, false)),
                "they lost " + log + " and burn " + burning);
        helper.succeed();
    }

    /**
     * Ein Heldenleben is refused where nobody hears it; else it holds everybody who does until it is over, and strikes them
     * all once, wherever they stand. Kills: one that wants a foe in sight; one that lets them go, or strikes who is deaf.
     */
    @GameTest(template = "field")
    public static void aLifeForWhoeverHearsIt(GameTestHelper helper) {
        Husk deaf = BankaiArtsTests.stout(helper, 11, 8);
        deaf.addEffect(new MobEffectInstance(ModEffects.SENSELESS, 2000));
        Player rose = rose(helper, 3, deaf);
        rose.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, rose, Result.NOBODY_HEARS, "Ein Heldenleben for nobody");
        List<Husk> foes = List.of(deaf, BankaiArtsTests.stout(helper, 4, 8), BankaiArtsTests.stout(helper, 8, 13));
        run(helper, rose, 6, 10, foes);
        BankaiArtsTests.comesTo(helper, rose, Result.ART, "Ein Heldenleben");
        List<String> log = run(helper, rose, 0, 40, foes);
        List<Boolean> held = foes.stream().map(foe -> foe.hasEffect(ModEffects.BAKUDO_HELD)).toList();
        log.addAll(run(helper, rose, 41, 80, foes));
        helper.assertTrue(log.equals(List.of("50=[0, 977, 977]")) && held.equals(List.of(false, true, true)),
                "they lost " + log + ", held " + held);
        helper.succeed();
    }
}
