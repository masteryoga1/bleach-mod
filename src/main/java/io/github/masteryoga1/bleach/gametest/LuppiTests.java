package io.github.masteryoga1.bleach.gametest;

import java.util.ArrayList;
import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Luppi;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of how Luppi fights with his eight tentacles, and of when he has Grimmjow's post. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class LuppiTests extends NamedEspadaSupport {
    private LuppiTests() {
    }

    private static void ticks(FormerEspada.ArtGoal goal, int count) {
        for (int i = 0; i < count; i++) {
            goal.tick();
        }
    }

    /**
     * Test U1. His three spears strike where his foe was a moment ago: all three land on one who stands, and none on one who
     * keeps walking across. Released he fights with these, and sealed with his blade alone.
     */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisSpearsFollowOneWhoStands(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> spearsFollowOneWhoStands(helper));
    }

    private static void spearsFollowOneWhoStands(GameTestHelper helper) {
        Luppi body = (Luppi) FormerEspadaTests.ready(helper, ModEntities.LUPPI.get(), Luppi.LANZA);
        LivingEntity foe = MenosTests.husk(helper, 8, 10);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        FormerEspada.ArtGoal goal = FormerEspadaTests.goal(body, Luppi.LANZA);
        for (boolean walks : new boolean[] {true, false}) {
            HarribelArtsTests.stand(foe, body.position(), walks ? -5.0 : 0.0, 0.0, 8.0);
            foe.setHealth(foe.getMaxHealth());
            int landed = 0;
            goal.start();
            for (int i = 0; i < Luppi.LANZA.tell() + Luppi.LANZA.lasts() - 1; i++) {
                if (walks) {
                    foe.setPos(foe.position().add(0.2, 0.0, 0.0));
                }
                float before = foe.getHealth();
                foe.invulnerableTime = 0;
                goal.tick();
                landed += foe.getHealth() < before ? 1 : 0;
            }
            goal.stop();
            helper.assertTrue(landed == (walks ? 0 : Luppi.SPEARS), landed + " spears landed on one who " + (walks ? "walks" : "stands"));
        }
        helper.assertTrue(new Vec3(body.spot()).distanceTo(new Vec3(0.0, 1.0, 14.0)) < 1.5, "the last is drawn to " + body.spot());
        helper.succeed();
    }

    /**
     * Test U2. His cage stands where his foe was as its aim was locked: it holds whoever is in it, squeezes it, and pierces it
     * at last through its shield; it is empty if they stepped out; and it lets go of one as soon as he is hurt enough.
     */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisCageHoldsOneInIt(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> cageHoldsOneInIt(helper));
    }

    private static void cageHoldsOneInIt(GameTestHelper helper) {
        Luppi body = (Luppi) FormerEspadaTests.ready(helper, ModEntities.LUPPI.get(), Luppi.JAULA);
        LivingEntity foe = MenosTests.husk(helper, 8, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        FormerEspada.ArtGoal goal = FormerEspadaTests.goal(body, Luppi.JAULA);
        int told = Luppi.JAULA.tell();
        for (int way = 0; way < 3; way++) { // Stepped out, held to the end, and freed.
            foe.setHealth(foe.getMaxHealth());
            foe.removeAllEffects();
            HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 6.0);
            goal.start();
            ticks(goal, told - FormerEspada.LOCK_TICKS);
            HarribelArtsTests.stand(foe, body.position(), way == 0 ? 2.6 : 1.0, 0.0, 6.0);
            // Pushed after one who has stepped out, he does not take the cage with him.
            Vec3 stood = body.position();
            body.setPos(stood.add(way == 0 ? 1.5 : 0.0, 0.0, 0.0));
            ticks(goal, FormerEspada.LOCK_TICKS + 1);
            body.setPos(stood);
            helper.assertTrue(body.caged().contains(foe) != (way == 0) && foe.hasEffect(ModEffects.BAKUDO_HELD) != (way == 0),
                    "way " + way + ": it holds " + body.caged());
            if (way == 2) {
                body.setHealth(body.getHealth() - Luppi.LOOSES_AT);
                goal.tick();
                helper.assertTrue(body.caged().isEmpty() && foe.getHealth() == foe.getMaxHealth(), "hurt, he does not let go");
                ticks(goal, 10);
            } else if (way == 1) {
                ticks(goal, Luppi.EVERY - 1);
                float squeezed = foe.getMaxHealth() - foe.getHealth();
                ticks(goal, Luppi.SPIKES - Luppi.EVERY - 1);
                float before = foe.getHealth();
                foe.invulnerableTime = 0;
                goal.tick();
                helper.assertTrue(squeezed > 0.0F && before - foe.getHealth() > 2.0F * squeezed, "it squeezes for " + squeezed
                        + " and pierces for " + (before - foe.getHealth()));
                goal.stop();
                continue;
            } else {
                ticks(goal, 10);
            }
            helper.assertTrue(body.art() == null && !goal.canContinueToUse(), "way " + way + ": empty, it still stands");
            goal.stop();
        }
        helper.succeed();
    }

    /** Test U3. Whirling, his tentacles strike all about him and turn arrows aside; before and after, an arrow lands. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisWhirlTurnsArrows(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> whirlTurnsArrows(helper));
    }

    private static void whirlTurnsArrows(GameTestHelper helper) {
        Luppi body = (Luppi) FormerEspadaTests.ready(helper, ModEntities.LUPPI.get(), Luppi.HELICE);
        LivingEntity foe = MenosTests.husk(helper, 8, 6), behind = MenosTests.husk(helper, 12, 2);
        Player shooter = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER,
                helper.absoluteVec(new Vec3(8.5, 2.0, 10.5)), new ArrayList<>());
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe, behind));
        DamageSource shot = helper.getLevel().damageSources().arrow(new Arrow(EntityType.ARROW, helper.getLevel()), shooter);
        helper.assertTrue(strike(body, shot, 2.0F), "at rest he turned an arrow");
        body.setLastHurtByMob(behind);
        body.setTarget(foe);
        FormerEspada.ArtGoal goal = FormerEspadaTests.goal(body, Luppi.HELICE);
        goal.start();
        ticks(goal, Luppi.HELICE.tell());
        helper.assertTrue(foe.getHealth() < foe.getMaxHealth() && behind.getHealth() < behind.getMaxHealth(),
                "it does not strike all about him");
        helper.assertTrue(!strike(body, shot, 2.0F) && strike(body, shooter, 2.0F), "whirling, an arrow lands or a blade does not");
        goal.stop();
        helper.assertTrue(strike(body, shot, 2.0F), "it is over, and he still turns arrows");
        helper.succeed();
    }

    /**
     * Test U4. He has the Sexta's post only from a day after Grimmjow's fall till he is back, and only while no soul has won
     * his seat; he gives no seat himself; and with Grimmjow there he may not be summoned to it.
     */
    @GameTest(template = "empty", batch = "former_espada")
    public static void heSitsWhileGrimmjowIsAway(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger ledger = BossLedger.get(server);
        EspadaKeeper his = EspadaKeeper.LUPPI, grimmjow = EspadaKeeper.GRIMMJOW;
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            ledger.reset(his.id());
            ledger.reset(grimmjow.id());
        });
        ledger.reset(his.id());
        ledger.reset(grimmjow.id());
        long now = BossLedger.now(server), day = BossLedger.TICKS_PER_DAY;
        int days = grimmjow.returnDays();
        helper.assertTrue(his.standsFor() == grimmjow && his.ground() == grimmjow.ground() && his.seat() == 0
                && EspadaKeeper.ofSeat(6) == grimmjow && days >= 2, "he stands for another, or has a seat");
        helper.assertFalse(his.mayCome(server, now), "he comes with Grimmjow about");
        ledger.markAway(grimmjow.id(), now, days, List.of());
        helper.assertFalse(his.mayCome(server, now), "he comes as Grimmjow falls");
        helper.assertTrue(his.mayCome(server, now + day) && his.mayCome(server, now + days * day - 1L), "he does not come for days");
        helper.assertFalse(his.mayCome(server, now + days * day), "he comes as Grimmjow does");
        ledger.markAway(his.id(), now + day, 1, List.of());
        helper.assertTrue(!his.mayCome(server, now + day) && his.mayCome(server, now + 2L * day), "his own wait is not kept");
        helper.succeed();
    }

    /** Test U5. The moment Grimmjow is back at his post Luppi, kept there, is gone, beaten by nobody; one summoned stays. */
    @GameTest(template = "field", batch = "former_espada", timeoutTicks = 200)
    public static void grimmjowThrowsHimOut(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        List<Entity> made = new ArrayList<>();
        BossLedger ledger = BossLedger.get(server);
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            sweep(helper, made.toArray(new Entity[0]));
            ledger.reset("luppi");
            ledger.reset("grimmjow");
        });
        ledger.reset("luppi");
        ledger.reset("grimmjow");
        Luppi kept = (Luppi) keptBody(helper, made, ModEntities.LUPPI.get(), "luppi", 4, 8);
        Luppi other = (Luppi) espada(helper, ModEntities.LUPPI.get(), 12, 2, 8);
        made.add(other);
        kept.tickCount = other.tickCount = 10;
        kept.customServerAiStep();
        helper.assertFalse(kept.isRemoved(), "he goes though Grimmjow is away");
        NamedEspada back = keptBody(helper, made, ModEntities.GRIMMJOW.get(), "grimmjow", 8, 4);
        helper.assertTrue(back.isAlive() && EspadaKeeper.LUPPI.summon(server, null) != null, "he is summoned beside Grimmjow");
        kept.customServerAiStep();
        other.customServerAiStep();
        helper.assertTrue(kept.isRemoved() && !other.isRemoved() && ledger.waitLeft("luppi", BossLedger.now(server)) == 0L,
                "he stays with Grimmjow back, or is marked beaten, or one summoned goes too");
        helper.succeed();
    }
}
