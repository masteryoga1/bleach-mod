package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.AaronieroArts;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.Result;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ObjLongConsumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Karamatsu Shinjū, Katen Kyōkotsu's Bankai, by a mock whose ticks are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class KaramatsuTests {
    private KaramatsuTests() {
    }

    /** A mock near the west side of the field, looking east, in the Bankai, whole and so far mastered. */
    private static Player kyoraku(GameTestHelper helper, int stage) {
        Player his = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.KATEN_KYOKOTSU, stage);
        BankaiSpiritTests.stand(helper, his, new Vec3(1.5, 2.0, 8.0));
        GrimmjowKitTests.face(his, -90.0F);
        his.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        his.setHealth(200.0F);
        return his;
    }

    private static GatherResult press(Player his) {
        SoulData data = SoulLogic.get(his);
        data.setReiryoku(data.maxReiryoku());
        return ShikaiEvents.gather(his);
    }

    /** Each tick, counted from now, in which this husk lost something, with what, in tenths. It is whole after each. */
    private static List<String> run(GameTestHelper helper, int first, int last, Husk foe, ObjLongConsumer<Husk> each) {
        List<String> log = new ArrayList<>();
        for (int tick = first; tick <= last; tick++) {
            each.accept(foe, helper.getLevel().getGameTime() + tick);
            int lost = lost(foe);
            if (lost != 0) {
                log.add(tick + "=" + lost);
            }
        }
        return log;
    }

    private static int lost(LivingEntity body) {
        int lost = Math.round(10.0F * (body.getMaxHealth() - body.getHealth()));
        body.setHealth(body.getMaxHealth());
        body.invulnerableTime = 0;
        return lost;
    }

    private static ObjLongConsumer<Husk> minds(GameTestHelper helper, Player his) {
        return (foe, now) -> ShikaiEvents.mindArts(helper.getLevel(), his, SoulLogic.get(his), now);
    }

    /**
     * The husk that wounds him bears six tenths of the wound a tick later, once, and nobody else does; a fall of his is
     * nobody's, another's games are as any wound, and sealed nothing is shared. Kills: a wound shared with all, or twice, or before armour; one shared in Shikai.
     */
    @GameTest(template = "field")
    public static void hisWoundsAreShared(GameTestHelper helper) {
        Husk foe = BankaiArtsTests.stout(helper, 5, 8), beside = BankaiArtsTests.stout(helper, 5, 10);
        Player his = kyoraku(helper, 1);
        minds(helper, his).accept(foe, helper.getLevel().getGameTime());
        List<Object> log = new ArrayList<>();
        DamageSource blow = foe.damageSources().mobAttack(foe), game = CeroBeam.sourceOf(helper.getLevel(), foe,
                AaronieroArts.standIn(helper.getLevel(), foe.position()), new CeroBeam.Kind(
                        ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("katen_kyokotsu")), true, 1));
        for (DamageSource each : List.of(blow, his.damageSources().fall(), game, blow)) {
            if (log.size() == 9) {
                ShikaiEvents.forceSeal(his, SoulLogic.get(his), null);
            }
            his.hurt(each, 40.0F);
            int wound = lost(his);
            List<String> ran = run(helper, 1, 5, foe, minds(helper, his));
            log.addAll(List.of(wound > 100, ran.size() == 1 && ran.getFirst().startsWith("1=")
                    && Math.abs(Integer.parseInt(ran.getFirst().substring(2)) - 0.6 * wound) < 2.0, ran.isEmpty()));
        }
        log.add(lost(beside));
        helper.assertTrue(log.equals(List.of(true, true, false, true, false, true, true, true, false, true, false, true, 0)), "the wounds gave " + log);
        helper.succeed();
    }

    /**
     * The key has the husk he looks at bleed 0.25 a second, eight times, whatever else strikes it, and refuses nobody
     * looked at and a second one within ten seconds. They go on though he puts the blade away for a moment, and a blow
     * after one is as if there had been none. The gloom weighs on it meanwhile. Kills: spots for ever, or each tick;
     * ones that a blow just before keeps off; a gloom on nobody.
     */
    @GameTest(template = "field")
    public static void theSpotsBleed(GameTestHelper helper) {
        Husk foe = BankaiArtsTests.stout(helper, 8, 8);
        Player his = kyoraku(helper, 1);
        minds(helper, his).accept(foe, helper.getLevel().getGameTime());
        GrimmjowKitTests.face(his, 90.0F);
        List<Object> log = new ArrayList<>(List.of(press(his)));
        BankaiArtsTests.face(his, foe);
        log.add(press(his));
        log.add(press(his));
        long from = helper.getLevel().getGameTime();
        log.add(run(helper, 0, 200, foe, (on, now) -> {
            if (now - from == 40) {
                on.hurt(on.damageSources().generic(), 12.0F);
            }
            on.invulnerableTime = 20;
            his.getInventory().selected = now - from == 50 ? 1 : 0; // For a moment he has something else in hand.
            minds(helper, his).accept(on, now);
            if (now - from == 40) {
                on.hurt(on.damageSources().generic(), 12.0F);
            }
        }));
        log.addAll(List.of(foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), foe.hasEffect(MobEffects.WEAKNESS)));
        helper.assertTrue(log.equals(List.of(GatherResult.NOBODY, GatherResult.GATHERING, GatherResult.COOLDOWN,
                List.of("20=98", "40=218", "60=98", "80=98", "100=98", "120=98", "140=98", "160=98"), true, true)),
                "the spots gave " + log);
        helper.succeed();
    }

    /**
     * The water drowns the husk he looks at four times for 0.5, and one beside it, holds both, and spares one further off.
     * The thread asks for one the play has begun for, and does 2 and 2 more an act: 6 after two of them; and then the play
     * is over for that one. Kills: a tick or a share off; a last act for a stranger, or one that forgets what was played.
     */
    @GameTest(template = "field")
    public static void theWaterAndTheThread(GameTestHelper helper) {
        Husk foe = BankaiArtsTests.stout(helper, 8, 8), beside = BankaiArtsTests.stout(helper, 8, 11),
                apart = BankaiArtsTests.stout(helper, 14, 14);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(900.0);
        foe.setHealth(900.0F);
        Player his = kyoraku(helper, 3);
        SoulData data = SoulLogic.get(his);
        ObjLongConsumer<Husk> ticks = (on, now) -> {
            minds(helper, his).accept(on, now);
            ShikaiEvents.tickArt(helper.getLevel(), his, data, now);
        };
        ticks.accept(foe, helper.getLevel().getGameTime());
        List<Object> log = new ArrayList<>();
        BankaiArtsTests.face(his, foe);
        his.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, his, Result.NO_ACT, "the thread before the play");
        his.setShiftKeyDown(false);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the water");
        log.addAll(List.of(run(helper, 0, 70, foe, ticks), lost(beside), lost(apart), foe.hasEffect(ModEffects.BAKUDO_HELD),
                beside.hasEffect(ModEffects.BAKUDO_HELD), press(his), run(helper, 0, 1, foe, ticks)));
        data.setReiryoku(data.maxReiryoku());
        his.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, his, Result.ART, "the thread");
        his.setShiftKeyDown(false);
        log.add(run(helper, 2, 60, foe, ticks));
        ShikaiEvents.forgetWaits(data);
        data.setReiryoku(data.maxReiryoku());
        his.setShiftKeyDown(true);
        BankaiArtsTests.comesTo(helper, his, Result.NO_ACT, "the thread once the play is over");
        helper.assertTrue(log.equals(List.of(List.of("15=195", "30=195", "45=195", "60=195"), 782, 0, true, true,
                GatherResult.GATHERING, List.of(), List.of("20=98", "30=2346"))), "the acts gave " + log);
        helper.succeed();
    }
}
