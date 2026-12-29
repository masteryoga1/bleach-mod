package io.github.masteryoga1.bleach.gametest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Apacci;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Fraccion;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.MilaRose;
import io.github.masteryoga1.bleach.entity.SungSun;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of an Espada's own Fracción: what they share, how they come to him and fight before him, and their arts. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FraccionTests extends NamedEspadaSupport {
    private FraccionTests() {
    }

    /** Test FR1. Each has all that is drawn, said and read of it, a number and no seat, and leads no one. */
    @GameTest(template = "field")
    public static void eachIsWholeAndANumero(GameTestHelper helper) {
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        for (EntityType<? extends Fraccion> type : ModEntities.fraccion()) {
            Fraccion body = espada(helper, type, 8, 2, 8);
            String id = EntityType.getKey(type).getPath();
            helper.assertTrue(body.rank().kind() == ArrancarRank.Kind.NUMERO && body.rank().seat() == 0 && !body.isLeader()
                    && body.master() == null && body.mayFight(), id + " holds " + body.rank() + ", leads or waits");
            for (String path : List.of(body.look().uniform().texture(false).getPath(), body.look().uniform().texture(true).getPath(),
                    body.look().releasedUniform().texture(false).getPath(), body.look().releasedUniform().texture(true).getPath(),
                    "textures/entity/" + id + ".png", "textures/entity/" + id + "_look.png")) {
                BankaiFormTests.asset(helper, path);
            }
            String blade = "arrancar_blade.bleach." + body.look().blade();
            for (String key : List.of("entity.bleach." + id, "bossbar.bleach." + id, "bossbar.bleach." + id + ".released",
                    body.line("challenge"), body.line("taunt"), body.line("fall"), blade, blade + ".command")) {
                helper.assertTrue(lang.contains("\"" + key + "\": "), "the lang has no " + key);
            }
            for (FormerEspada.Art art : body.arts()) {
                helper.assertTrue((art.sealed() || art.released()) && art.tell() > FormerEspada.LOCK_TICKS && art.near() < art.far(),
                        id + "'s " + art + " can never strike, or is told too late to step from");
            }
            body.discard();
        }
        helper.succeed();
    }

    /** Test FR2. Each art, begun at a foe near by, harms it as it strikes and not while it is told, and is over then. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void eachArtIsToldThenStrikes(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> FormerEspadaTests.toldThenStrikes(helper, ModEntities.fraccion()));
    }

    /**
     * Test FR3. They come to one body of their Espada's once each, on her side. While one stands unbeaten she only watches,
     * unless struck just now; one beaten earns who struck it its advancement, kneels, goes, and does not come again; and when
     * she is gone so are they.
     */
    @GameTest(template = "field", batch = "fraccion", timeoutTicks = 400)
    public static void theyFightBeforeHer(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> fightBeforeHer(helper));
    }

    private static void fightBeforeHer(GameTestHelper helper) {
        Harribel her = espada(helper, ModEntities.HARRIBEL.get(), 10, 2, 8);
        List<Entity> made = new ArrayList<>(List.of(her));
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 2.5, 8.5);
        her.setTarget(striker);
        helper.assertTrue(her.mayFight(), "alone, she waits");
        Vec3 about = her.position();
        her.retinue.gather(helper.getLevel(), about);
        her.retinue.gather(helper.getLevel(), about);
        List<Fraccion> hers = new ArrayList<>(her.retinue.standing());
        hers.forEach(one -> made.add(QuincyTests.still(one)));
        helper.assertTrue(hers.size() == 3 && hers.stream().allMatch(one -> one.master() == her
                && one.position().distanceTo(about) < 6.0), "they are " + hers);
        helper.assertTrue(!her.mayFight() && hers.getFirst().mayFight(), "she does not watch, or they do not fight");
        her.setLastHurtByMob(striker);
        helper.assertTrue(her.mayFight(), "struck, she still watches");
        her.setLastHurtByMob(null);
        for (Fraccion one : hers) {
            helper.assertFalse(her.mayFight(), "she fights before they are beaten");
            helper.assertTrue(fell(one, striker.damageSources().playerAttack(striker)) && one.isBeaten()
                    && one.getPose() == Pose.CROUCHING && DangaiTests.earned(striker, "tres_bestias"), one + " is not beaten");
        }
        helper.assertTrue(her.mayFight() && her.retinue.standing().isEmpty(), "she watches alone");
        helper.startSequence().thenIdle(Fraccion.KNEELS + 5).thenExecute(() -> {
            helper.assertTrue(hers.stream().allMatch(Entity::isRemoved), "one still kneels");
            her.retinue.gather(helper.getLevel(), about);
            helper.assertTrue(her.retinue.standing().isEmpty(), "one beaten came again");
            Harribel next = espada(helper, ModEntities.HARRIBEL.get(), 10, 2, 8);
            made.add(next);
            next.retinue.gather(helper.getLevel(), about);
            hers.clear();
            hers.addAll(next.retinue.standing());
            helper.assertTrue(hers.size() == 3, "none came to her next body");
            next.discard();
        }).thenIdle(3).thenExecute(() -> helper.assertTrue(hers.stream().allMatch(Entity::isRemoved), "they stay without her"))
                .thenSucceed();
    }

    /** Test FR4. Apacci's charge ends at the first she catches, who is thrown up; and her ring strikes going out and back. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void apacciTossesAndThrows(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> tossesAndThrows(helper));
    }

    private static void tossesAndThrows(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.APACCI.get(), Apacci.ARO);
        LivingEntity foe = MenosTests.husk(helper, 8, 6);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 5.0);
        FormerEspadaTests.foe(body, foe);
        FormerEspada.ArtGoal throwing = FormerEspadaTests.goal(body, Apacci.ARO);
        throwing.start();
        float whole = foe.getHealth();
        GantenbainneTests.ticks(throwing, Apacci.ARO.tell());
        float once = foe.getHealth();
        foe.invulnerableTime = 0;
        GantenbainneTests.ticks(throwing, Apacci.RETURN);
        helper.assertTrue(once < whole && foe.getHealth() < once, "her ring did not strike both ways: " + once + ", " + foe.getHealth());
        throwing.stop();
        body.release(0);
        foe.invulnerableTime = 0;
        FormerEspada.ArtGoal charging = FormerEspadaTests.goal(body, Apacci.CORNADA);
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 2.5);
        charging.start();
        GantenbainneTests.ticks(charging, Apacci.CORNADA.tell());
        helper.assertTrue(body.harmed().contains(foe) && foe.getDeltaMovement().y > 0.5, "it is not thrown up but goes "
                + foe.getDeltaMovement());
        charging.stop();
        helper.succeed();
    }

    /** Test FR5. A soul their Espada spares they let be, target or not; and once it strikes one of them, all are after it. */
    @GameTest(template = "field", batch = "fraccion_mercy", timeoutTicks = 200)
    public static void whomSheSparesTheySpare(GameTestHelper helper) {
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 6.5, 8.5);
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        helper.startSequence().thenIdle(62).thenExecute(() -> {
            Harribel her = espada(helper, ModEntities.HARRIBEL.get(), 10, 2, 8);
            made.add(her);
            her.retinue.gather(helper.getLevel(), her.position());
            List<Fraccion> hers = her.retinue.standing();
            hers.forEach(one -> made.add(QuincyTests.still(one)));
            for (Fraccion one : hers) {
                one.setTarget(soul);
                one.setLastHurtByMob(soul);
                helper.assertTrue(CeroBeam.mayStrike(one, soul), one + " may not strike it before");
            }
            soul.hurt(her.damageSources().mobAttack(her), 1000.0F);
            helper.assertTrue(soul.getHealth() == 2.0F && !her.canAttack(soul), "it is not spared, but has " + soul.getHealth());
            for (Fraccion one : hers) {
                helper.assertTrue(one.getTarget() == null && !one.canAttack(soul) && !CeroBeam.mayStrike(one, soul),
                        one + " is after it still");
            }
            helper.assertTrue(strike(hers.getFirst(), soul, 8.0F) && her.canAttack(soul)
                    && hers.stream().allMatch(one -> one.canAttack(soul)), "it strikes them and is let be");
        }).thenSucceed();
    }

    /** Test FR6. Once one of Harribel's three releases, the others who stand do too, one after the other, however whole. */
    @GameTest(template = "field", batch = "fraccion", timeoutTicks = 200)
    public static void oneReleasesAndAllDo(GameTestHelper helper) {
        Harribel her = espada(helper, ModEntities.HARRIBEL.get(), 10, 2, 8);
        List<Entity> made = new ArrayList<>(List.of(her));
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        FormerEspadaTests.onShownField(helper, () -> {
            her.retinue.gather(helper.getLevel(), her.position());
            her.retinue.standing().forEach(one -> made.add(QuincyTests.still(one)));
            ((Fraccion) made.get(2)).release(0);
            helper.assertTrue(released(made) == 1, "all release at once");
        });
        helper.succeedWhen(() -> helper.assertTrue(made.size() == 4 && released(made) == 3, "only " + released(made) + " are released"));
    }

    private static long released(List<Entity> made) {
        return made.stream().filter(one -> one instanceof Fraccion sister && sister.isReleased()).count();
    }

    /** Test FR7. Sung-Sun's second snake goes where her foe has stepped since the first; and her coils hold who is near. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void herSecondSnakeFollows(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> secondSnakeFollows(helper));
    }

    private static void secondSnakeFollows(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.SUNG_SUN.get(), SungSun.SERPIENTES);
        LivingEntity foe = MenosTests.husk(helper, 8, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 7.0);
        FormerEspadaTests.foe(body, foe);
        FormerEspada.ArtGoal striking = FormerEspadaTests.goal(body, SungSun.SERPIENTES);
        striking.start();
        GantenbainneTests.ticks(striking, SungSun.SERPIENTES.tell());
        float once = foe.getHealth();
        HarribelArtsTests.stand(foe, body.position(), 4.0, 0.0, 6.0); // Whole again.
        GantenbainneTests.ticks(striking, SungSun.SECOND - 1);
        helper.assertTrue(once < foe.getMaxHealth() && foe.getHealth() == foe.getMaxHealth(), "the first missed, or the second came at once");
        GantenbainneTests.ticks(striking, 1);
        helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "her second snake went where it had stood");
        helper.assertTrue(Math.abs(Mth.wrapDegrees(body.yBodyRot - (float) (Mth.atan2(foe.getZ() - body.getZ(), foe.getX() - body.getX()) * Mth.RAD_TO_DEG) + 90.0F)) < 5.0F, "her body did not turn to it");
        striking.stop();
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 2.0);
        FormerEspada.ArtGoal holding = FormerEspadaTests.goal(body, SungSun.ABRAZO);
        holding.start();
        GantenbainneTests.ticks(holding, SungSun.ABRAZO.tell());
        helper.assertTrue(foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "her coils do not hold it");
        holding.stop();
        helper.succeed();
    }

    /** Test FR8. Mila Rose's leap strikes all about her once she is down, and nobody before. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void herLeapBreaksTheGround(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> leapBreaksTheGround(helper));
    }

    private static void leapBreaksTheGround(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.MILA_ROSE.get(), MilaRose.SALTO);
        LivingEntity foe = MenosTests.husk(helper, 8, 9), behind = MenosTests.husk(helper, 10, 3);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe, behind));
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 9.0);
        FormerEspadaTests.foe(body, foe);
        FormerEspada.ArtGoal leaping = FormerEspadaTests.goal(body, MilaRose.SALTO);
        leaping.start();
        GantenbainneTests.ticks(leaping, MilaRose.SALTO.tell());
        helper.assertTrue(body.getDeltaMovement().y > 0.4, "she does not leap but goes " + body.getDeltaMovement());
        for (int i = 1; i < MilaRose.LEAP && foe.getHealth() == foe.getMaxHealth(); i++) {
            body.setNoAi(false);
            body.travel(Vec3.ZERO);
            body.setNoAi(true);
            helper.assertTrue(i < 10 || body.distanceTo(foe) < 5.0, "she falls short: " + body.distanceTo(foe));
            GantenbainneTests.ticks(leaping, 1);
        }
        helper.assertTrue(foe.getHealth() < foe.getMaxHealth() && body.onGround() && body.distanceTo(foe) < 2.5
                && behind.getHealth() == behind.getMaxHealth(), "she lands " + body.distanceTo(foe) + " off and harms nobody, or one far off");
        leaping.stop();
        helper.succeed();
    }
}
