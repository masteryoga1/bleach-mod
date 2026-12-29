package io.github.masteryoga1.bleach.gametest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Apacci;
import io.github.masteryoga1.bleach.entity.Ayon;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.Bestia;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Charlotte;
import io.github.masteryoga1.bleach.entity.Edrad;
import io.github.masteryoga1.bleach.entity.Findorr;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Fraccion;
import io.github.masteryoga1.bleach.entity.Ggio;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.Loly;
import io.github.masteryoga1.bleach.entity.Menoly;
import io.github.masteryoga1.bleach.entity.MilaRose;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Nakeem;
import io.github.masteryoga1.bleach.entity.Nirgge;
import io.github.masteryoga1.bleach.entity.Poww;
import io.github.masteryoga1.bleach.entity.Shawlong;
import io.github.masteryoga1.bleach.entity.SungSun;
import io.github.masteryoga1.bleach.entity.Yylfordt;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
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
        for (EntityType<? extends Fraccion> type : withAyon()) {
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
            for (String key : List.of("entity.bleach." + id, "bossbar.bleach." + id, body.line("challenge"), body.line("taunt"),
                    body.line("fall"), blade)) {
                helper.assertTrue(lang.contains("\"" + key + "\": "), "the lang has no " + key);
            }
            for (String key : List.of("bossbar.bleach." + id + ".released", blade + ".command")) {
                helper.assertTrue(lang.contains("\"" + key + "\": ") == body.releases(), "the lang is wrong about " + key);
            }
            for (FormerEspada.Art art : body.arts()) {
                helper.assertTrue(art.sealed() || body.releases(), id + " never comes to " + art);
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
        FormerEspadaTests.onShownField(helper, () -> FormerEspadaTests.toldThenStrikes(helper, withAyon()));
    }

    /** Every one of the Fracción, and Ayon, who is a servant as they are. */
    private static List<EntityType<? extends Fraccion>> withAyon() {
        List<EntityType<? extends Fraccion>> all = new ArrayList<>(ModEntities.fraccion());
        all.add(ModEntities.AYON.get());
        return all;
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
        helper.assertTrue(once < foe.getMaxHealth() && foe.getHealth() == foe.getMaxHealth(),
                "the first missed, or the second came at once");
        GantenbainneTests.ticks(striking, 1);
        helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "her second snake went where it had stood");
        Vec3 off = foe.position().subtract(body.position());
        double yaw = Mth.atan2(off.z, off.x) * Mth.RAD_TO_DEG - 90.0;
        helper.assertTrue(Math.abs(Mth.wrapDegrees(body.yBodyRot - yaw)) < 5.0, "her body did not turn to it");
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
                && behind.getHealth() == behind.getMaxHealth(),
                "she lands " + body.distanceTo(foe) + " off and harms nobody, or one far off");
        leaping.stop();
        helper.succeed();
    }

    /**
     * Test FR9. The blow that would beat the first of the three, all released, has them give their left arms for Ayon in its
     * place. Unseen and untouched while it is made, it then fights before them, who hold back with her till it is beaten; and
     * then a like blow beats one, as no second is made.
     */
    @GameTest(template = "field", batch = "fraccion", timeoutTicks = 400)
    public static void theirArmsMakeAyon(GameTestHelper helper) {
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 2.5, 8.5);
        List<Bestia> three = new ArrayList<>();
        Harribel[] hers = new Harribel[1];
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            Harribel her = hers[0] = espada(helper, ModEntities.HARRIBEL.get(), 10, 2, 8);
            made.add(her);
            her.retinue.gather(helper.getLevel(), her.position());
            her.retinue.standing().forEach(one -> {
                made.add(QuincyTests.still(one));
                three.add((Bestia) one);
            });
            three.forEach(one -> one.release(0));
            helper.assertTrue(three.size() == 3 && fell(three.getFirst(), striker.damageSources().playerAttack(striker))
                    && !three.getFirst().isBeaten() && beast(her) != null, "she is beaten, or they make nothing");
            made.add(QuincyTests.still(beast(her)));
            helper.assertTrue(beast(her).bodiless() && three.stream().allMatch(NamedEspada::isImmobile)
                    && !strike(three.getFirst(), striker, 50.0F) && !strike(beast(her), striker, 50.0F), "a blow lands as they make it");
        }).thenIdle(Ayon.COMES + 2).thenExecute(() -> {
            Ayon it = beast(hers[0]);
            helper.assertTrue(!it.bodiless() && it.getBbHeight() > 4.0F && it.mayFight()
                    && it.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 1.0 && three.stream().allMatch(one ->
                    one.armless() && !one.mayFight() && !one.isImmobile()) && !hers[0].mayFight(), "it does not fight before them");
            it.release(0);
            helper.assertTrue(fell(it, striker.damageSources().playerAttack(striker)) && it.isBeaten()
                    && DangaiTests.earned(striker, "ayon"), "it is not beaten");
            helper.assertTrue(three.stream().allMatch(NamedEspada::mayFight) && !hers[0].mayFight(), "they do not fight on after it");
            Bestia last = three.getLast();
            last.invulnerableTime = 0;
            helper.assertTrue(fell(last, striker.damageSources().playerAttack(striker)) && last.isBeaten(), "a second is made");
        }).thenSucceed();
    }

    /** What her three have made, or null. */
    private static Ayon beast(Harribel her) {
        return her.retinue.standing().stream().filter(Ayon.class::isInstance).map(Ayon.class::cast).findFirst().orElse(null);
    }

    /** Test FR10. El Martillo strikes three times, and turns after a foe who has stepped aside between two of its blows. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void itsHammerFollows(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> hammerFollows(helper));
    }

    private static void hammerFollows(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.AYON.get(), Ayon.MARTILLO);
        LivingEntity foe = MenosTests.husk(helper, 8, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 4.0);
        FormerEspadaTests.foe(body, foe);
        FormerEspada.ArtGoal pounding = FormerEspadaTests.goal(body, Ayon.MARTILLO);
        pounding.start();
        GantenbainneTests.ticks(pounding, Ayon.MARTILLO.tell());
        for (int blow = 0; blow < 3; blow++) {
            helper.assertTrue(foe.getHealth() < foe.getMaxHealth() && foe.getDeltaMovement().y > 0.3, "blow " + blow + " misses");
            HarribelArtsTests.stand(foe, body.position(), blow == 0 ? 6.0 : -6.0, 0.0, 2.0);
            GantenbainneTests.ticks(pounding, Ayon.EVERY - 1);
            helper.assertTrue(foe.getHealth() == foe.getMaxHealth(), "a blow lands between two");
            GantenbainneTests.ticks(pounding, 1);
            if (blow == 1) {
                break;
            }
        }
        helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "its third misses");
        pounding.stop();
        helper.succeed();
    }

    /** Test FR11. Baraggan's come two at a time, in their order, each as one before it falls; and he waits till the last has. */
    @GameTest(template = "field", batch = "fraccion", timeoutTicks = 400)
    public static void theKingsComeTwoAtATime(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> comeTwoAtATime(helper));
    }

    private static void comeTwoAtATime(GameTestHelper helper) {
        Baraggan king = espada(helper, ModEntities.BARAGGAN.get(), 14, 4, 8);
        List<Entity> made = new ArrayList<>(List.of(king));
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 2.5, 8.5);
        List<EntityType<?>> came = new ArrayList<>();
        do {
            king.retinue.gather(helper.getLevel(), king.position());
            king.retinue.gather(helper.getLevel(), king.position());
            List<Fraccion> stand = new ArrayList<>(king.retinue.standing());
            stand.sort(Comparator.comparingInt(one -> king.served().indexOf(one.getType())));
            stand.forEach(one -> {
                made.add(QuincyTests.still(one));
                if (!came.contains(one.getType())) {
                    came.add(one.getType());
                }
            });
            helper.assertTrue(came.equals(king.served().subList(0, came.size())), "they came as " + came);
            helper.assertTrue(stand.size() == Math.min(2, king.served().size() - came.size() + stand.size()) && !king.mayFight(),
                    stand + " stand, or he does not wait");
            helper.assertTrue(fell(stand.getFirst(), striker.damageSources().playerAttack(striker))
                    && DangaiTests.earned(striker, "baraggan_fraccion"), stand.getFirst() + " is not beaten");
        } while (king.retinue.waits() || !king.retinue.standing().isEmpty());
        helper.assertTrue(came.equals(king.served()) && king.mayFight(), "only " + came + " came, or he waits still");
        helper.succeed();
    }

    /** Test FR13. With a soul near enough to get him up he keeps his seat while one of his stands, or is to come yet. */
    @GameTest(template = "field", batch = "fraccion", timeoutTicks = 400)
    public static void heSitsTillTheLast(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> sitsTillTheLast(helper));
    }

    private static void sitsTillTheLast(GameTestHelper helper) {
        Baraggan king = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 13, 2, 8);
        List<Entity> made = new ArrayList<>(List.of(king));
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.5, 8.5);
        king.seat = king.position();
        king.setNoAi(false);
        Runnable gathers = () -> {
            king.retinue.gather(helper.getLevel(), king.position().add(0.0, 2.0, 0.0));
            king.retinue.standing().forEach(one -> made.add(QuincyTests.still(one)));
        };
        gathers.run();
        helper.startSequence().thenExecuteAfter(30, () -> {
            helper.assertTrue(king.act() == Baraggan.SEATED, "he is up, doing " + king.act());
            for (int i = 0; i < king.served().size(); i++) {
                fell(king.retinue.standing().getFirst(), soul.damageSources().playerAttack(soul));
                if (i < king.served().size() - 1) {
                    gathers.run();
                }
            }
        }).thenExecuteAfter(3, () -> helper.assertTrue(king.act() == Baraggan.RISES, "alone he does " + king.act()))
                .thenSucceed();
    }

    /** Test FR12. An art laid on the ground strikes where its foe stood as its place was fixed: one who stayed, no other. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void strikesWhereItStood(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            whereItStood(helper, ModEntities.CHARLOTTE.get(), Charlotte.ROSA, Charlotte.GROW, Charlotte.THORNS);
            whereItStood(helper, ModEntities.EDRAD.get(), Edrad.ERUPCION, Edrad.FIXED, Edrad.BURSTS);
            helper.succeed();
        });
    }

    private static void whereItStood(GameTestHelper helper, EntityType<? extends FormerEspada> type, FormerEspada.Art art, int fixed, double about) {
        FormerEspada body = FormerEspadaTests.ready(helper, type, art);
        LivingEntity foe = MenosTests.husk(helper, 8, 9);
        try {
            FormerEspadaTests.foe(body, foe);
            for (boolean stays : new boolean[] {false, true}) {
                HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 7.0);
                FormerEspada.ArtGoal laying = FormerEspadaTests.goal(body, art);
                laying.start();
                GantenbainneTests.ticks(laying, art.tell() - fixed);
                HarribelArtsTests.stand(foe, body.position(), stays ? 1.0 : about + 1.5, 0.0, 7.0);
                GantenbainneTests.ticks(laying, fixed);
                helper.assertTrue(foe.getHealth() < foe.getMaxHealth() == stays, art + (stays ? " lets it go" : " meets one who stepped out"));
                helper.assertTrue(foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) == (stays && art == Charlotte.ROSA), art + " holds it, or does not");
                laying.stop();
            }
        } finally {
            sweep(helper, body, foe);
        }
    }

    /** Test FR14. A piece of Findorr's mask breaks at each step of his hurt, and all three as he releases; each adds harm. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisMaskBreaksPieceByPiece(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> breaksPieceByPiece(helper));
    }

    private static void breaksPieceByPiece(GameTestHelper helper) {
        Findorr body = (Findorr) FormerEspadaTests.ready(helper, ModEntities.FINDORR.get(), Findorr.TAJO);
        LivingEntity foe = MenosTests.husk(helper, 8, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        double[] harms = new double[Findorr.PIECES + 1];
        for (int gone = 0; gone <= Findorr.PIECES; gone++) {
            body.setHealth(body.getMaxHealth() * (0.95F - 0.13F * gone));
            body.tick();
            body.tick();
            helper.assertTrue(body.state() == gone, body.state() + " pieces are gone, not " + gone);
            foe.setHealth(foe.getMaxHealth());
            HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 2.0);
            FormerEspada.ArtGoal cutting = FormerEspadaTests.goal(body, Findorr.TAJO);
            cutting.start();
            GantenbainneTests.ticks(cutting, Findorr.TAJO.tell());
            harms[gone] = foe.getMaxHealth() - foe.getHealth();
            cutting.stop();
            foe.invulnerableTime = 0;
        }
        for (int gone = 1; gone <= Findorr.PIECES; gone++) {
            helper.assertTrue(harms[gone] > harms[gone - 1] + 0.1, "his cuts do " + Arrays.toString(harms));
        }
        Findorr other = (Findorr) FormerEspadaTests.ready(helper, ModEntities.FINDORR.get(), Findorr.CHORRO);
        other.tick();
        other.tick();
        other.tick();
        helper.assertTrue(other.isReleased() && other.state() == Findorr.PIECES, "released he keeps " + other.state());
        other.discard();
        helper.succeed();
    }

    /** Test FR15. Findorr's jet goes from his left to his right: who stands at either edge is met only in its turn. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void theJetGoesAcross(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> goesAcross(helper));
    }

    private static void goesAcross(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.FINDORR.get(), Findorr.CHORRO);
        LivingEntity foe = MenosTests.husk(helper, 8, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        for (int side : new int[] {1, 0, -1}) { // his left, before him, his right
            foe.setHealth(foe.getMaxHealth());
            foe.invulnerableTime = 0;
            HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 7.0);
            FormerEspada.ArtGoal spraying = FormerEspadaTests.goal(body, Findorr.CHORRO);
            spraying.start();
            GantenbainneTests.ticks(spraying, Findorr.CHORRO.tell() - 1);
            Vec3 way = body.getForward().multiply(1.0, 0.0, 1.0).normalize().yRot((float) Math.toRadians(side * 28.0)).scale(7.0);
            HarribelArtsTests.stand(foe, body.position(), way.x, 0.0, way.z);
            int met = 0;
            while (foe.getHealth() == foe.getMaxHealth() && met <= Findorr.SPRAYS) {
                GantenbainneTests.ticks(spraying, 1);
                met++;
            }
            int first = side > 0 ? 1 : side == 0 ? 5 : 9, last = side > 0 ? 3 : side == 0 ? 8 : Findorr.SPRAYS;
            helper.assertTrue(met >= first && met <= last, "at side " + side + " it meets it on tick " + met);
            spraying.stop();
        }
        helper.succeed();
    }

    /** Test FR16. Poww swells to his released size bit by bit, but no further than there is room for him. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void heGrowsAsFarAsThereIsRoom(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> growsAsFar(helper));
    }

    private static void growsAsFar(GameTestHelper helper) {
        for (boolean roof : new boolean[] {true, false}) {
            Poww body = (Poww) FormerEspadaTests.ready(helper, ModEntities.POWW.get(), Poww.PALMADA);
            BlockPos over = body.blockPosition().above(3);
            Runnable open = () -> helper.getLevel().setBlockAndUpdate(over, Blocks.AIR.defaultBlockState());
            GrimmjowFallTests.Ends.atEnd(helper, () -> {
                open.run();
                sweep(helper, body);
            });
            helper.assertTrue(Math.abs(body.getScale() - Poww.SIZE) < 0.01, "sealed he is " + body.getScale());
            if (roof) {
                helper.getLevel().setBlockAndUpdate(over, Blocks.STONE.defaultBlockState());
            }
            body.release(0);
            for (int i = 0; i < 30; i++) {
                body.tick();
            }
            helper.assertTrue(roof ? body.getBbHeight() > 2.7F && body.getBbHeight() <= 3.0F : Math.abs(body.getScale() - Poww.GREAT) < 0.01,
                    (roof ? "under a roof" : "in the open") + " he is " + body.getBbHeight() + " high");
            open.run();
            body.discard();
        }
        helper.succeed();
    }

    /** Test FR17. Each run of Zarpazo strikes a foe who is still before him, three in all; badly hurt he is El Sable, larger. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void heRunsThreeTimesAndSwells(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> runsThreeTimes(helper));
    }

    private static void runsThreeTimes(GameTestHelper helper) {
        Ggio body = (Ggio) FormerEspadaTests.ready(helper, ModEntities.GGIO.get(), Ggio.ZARPAZO);
        LivingEntity foe = MenosTests.husk(helper, 8, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 2.6);
        FormerEspada.ArtGoal running = FormerEspadaTests.goal(body, Ggio.ZARPAZO);
        running.start();
        GantenbainneTests.ticks(running, Ggio.ZARPAZO.tell() - 1);
        for (int run = 0; run < 3; run++) {
            GantenbainneTests.ticks(running, Ggio.RUNS);
            helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "run " + run + " misses");
            // Now at one side of him, now at the other: only one who aims anew strikes it again.
            HarribelArtsTests.stand(foe, body.position(), run == 0 ? -2.6 : 2.6, 0.0, 0.0);
            GantenbainneTests.ticks(running, Ggio.EVERY - Ggio.RUNS);
        }
        running.stop();
        helper.assertTrue(!body.wants(Ggio.MORDISCO, foe) && body.wants(Ggio.COLMILLOS, foe), "he pounces already");
        body.setHealth(body.getMaxHealth() * Ggio.SABLE_SHARE);
        for (int i = 0; i < 30; i++) {
            body.tick();
        }
        helper.assertTrue(body.state() == Ggio.SABLE && Math.abs(body.getScale() - Ggio.GREAT) < 0.01
                && body.wants(Ggio.MORDISCO, foe) && !body.wants(Ggio.COLMILLOS, foe), "hurt, he is no El Sable but " + body.getScale());
        helper.succeed();
    }

    /** Test FR18. Nirgge's stamp heaves in rings: who is off the ground is let be, and each distance has its own. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void theGroundHeavesInRings(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> heavesInRings(helper));
    }

    private static void heavesInRings(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.NIRGGE.get(), Nirgge.TEMBLOR);
        LivingEntity foe = MenosTests.husk(helper, 8, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        for (int ring = 0; ring <= 3; ring++) {
            HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 6.0);
            FormerEspada.ArtGoal stamping = FormerEspadaTests.goal(body, Nirgge.TEMBLOR);
            stamping.start();
            GantenbainneTests.ticks(stamping, Nirgge.TEMBLOR.tell() - 1);
            HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, ring < 3 ? Nirgge.WIDER * ring + 2.0 : 5.0);
            foe.setOnGround(ring < 3);
            int met = -1;
            for (int tick = 0; tick <= 2 * Nirgge.EVERY; tick++) {
                GantenbainneTests.ticks(stamping, 1);
                if (foe.getHealth() < foe.getMaxHealth()) {
                    helper.assertTrue(met < 0, "ring " + ring + " meets it twice");
                    met = tick;
                    foe.setHealth(foe.getMaxHealth());
                }
            }
            helper.assertTrue(met == (ring < 3 ? ring * Nirgge.EVERY : -1), "ring " + ring + " meets it on tick " + met);
            stamping.stop();
        }
        helper.succeed();
    }

    /** Test FR19. Nirgge's charge ends at a wall, which dazes him: he begins nothing till it is over. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void aWallDazesHim(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> wallDazes(helper));
    }

    private static void wallDazes(GameTestHelper helper) {
        Nirgge body = (Nirgge) FormerEspadaTests.ready(helper, ModEntities.NIRGGE.get(), Nirgge.COLMILLADA);
        LivingEntity foe = MenosTests.husk(helper, 8, 12);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        FormerEspada.ArtGoal charging = FormerEspadaTests.goal(body, Nirgge.COLMILLADA);
        charging.start();
        GantenbainneTests.ticks(charging, Nirgge.COLMILLADA.tell() + 5);
        helper.assertTrue(!body.dazed() && body.getDeltaMovement().horizontalDistance() > 0.8, "he does not charge");
        body.horizontalCollision = true;
        GantenbainneTests.ticks(charging, 1);
        helper.assertTrue(body.dazed() && body.isImmobile() && body.getDeltaMovement().horizontalDistance() < 0.01,
                "the wall does not daze him");
        body.setState(0); // As the daze ends: the charge is over all the same.
        GantenbainneTests.ticks(charging, 3);
        helper.assertTrue(body.getDeltaMovement().horizontalDistance() < 0.01, "after it he runs on");
        charging.stop();
        helper.succeed();
    }

    /** Test FR20. A slab in his way is a step to one who charges, and no wall. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void aSlabIsAStep(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> slabIsAStep(helper));
    }

    private static void slabIsAStep(GameTestHelper helper) {
        Nirgge body = (Nirgge) FormerEspadaTests.ready(helper, ModEntities.NIRGGE.get(), Nirgge.COLMILLADA);
        LivingEntity foe = MenosTests.husk(helper, 8, 14);
        List<BlockPos> slabs = new ArrayList<>();
        BlockPos.betweenClosed(body.blockPosition().offset(-3, 0, 4), body.blockPosition().offset(3, 0, 4)).forEach(at -> slabs.add(at.immutable()));
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            slabs.forEach(at -> helper.getLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState()));
            sweep(helper, body, foe);
        });
        slabs.forEach(at -> helper.getLevel().setBlockAndUpdate(at, Blocks.STONE_SLAB.defaultBlockState()));
        FormerEspadaTests.foe(body, foe);
        double from = body.getZ();
        FormerEspada.ArtGoal charging = FormerEspadaTests.goal(body, Nirgge.COLMILLADA);
        charging.start();
        GantenbainneTests.ticks(charging, Nirgge.COLMILLADA.tell() - 1);
        for (int i = 0; i < 9 && body.getZ() < from + 6.0; i++) {
            GantenbainneTests.ticks(charging, 1);
            body.setNoAi(false);
            body.travel(Vec3.ZERO);
            body.setNoAi(true);
        }
        helper.assertTrue(!body.dazed() && body.getZ() >= from + 6.0, "he comes only " + (body.getZ() - from) + " far, dazed: " + body.dazed());
        charging.stop();
        helper.succeed();
    }

    /** Test FR21. Nakeem steps behind his foe and strikes it from there; with a wall at its back he stays where he is. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void heStepsBehindIt(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> stepsBehind(helper));
    }

    private static void stepsBehind(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.NAKEEM.get(), Nakeem.ESPALDA);
        LivingEntity foe = MenosTests.husk(helper, 8, 9);
        Vec3 from = body.position();
        List<BlockPos> wall = new ArrayList<>();
        BlockPos.betweenClosed(body.blockPosition().offset(-2, 0, 6), body.blockPosition().offset(2, 3, 6)).forEach(at -> wall.add(at.immutable()));
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            wall.forEach(at -> helper.getLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState()));
            sweep(helper, body, foe);
        });
        FormerEspadaTests.foe(body, foe);
        for (boolean walled : new boolean[] {false, true}) {
            if (walled) {
                wall.forEach(at -> helper.getLevel().setBlockAndUpdate(at, Blocks.STONE.defaultBlockState()));
            }
            body.moveTo(from.x, from.y, from.z);
            HarribelArtsTests.stand(foe, from, 0.0, 0.0, 4.0);
            foe.setYRot(180.0F); // It faces him.
            FormerEspada.ArtGoal stepping = FormerEspadaTests.goal(body, Nakeem.ESPALDA);
            stepping.start();
            GantenbainneTests.ticks(stepping, Nakeem.ESPALDA.tell());
            helper.assertTrue(walled ? body.position().distanceTo(from) < 0.01 : body.getZ() > foe.getZ() + 2.0,
                    "walled " + walled + ", he stands at " + body.position().subtract(from));
            helper.assertTrue(foe.getHealth() == foe.getMaxHealth(), "he strikes as he steps");
            GantenbainneTests.ticks(stepping, Nakeem.LATER);
            helper.assertTrue(walled || foe.getHealth() < foe.getMaxHealth(), "he does not strike from behind");
            stepping.stop();
        }
        helper.succeed();
    }

    /** Test FR22. One without a release fights on past half of its health as it was, and is beaten so. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void someNeverRelease(GameTestHelper helper) {
        Fraccion body = espada(helper, ModEntities.DI_ROY.get(), 8, 2, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 2.5, 8.5);
        body.setHealth(body.getMaxHealth() * 0.3F);
        body.hurt(striker.damageSources().playerAttack(striker), 1.0F);
        helper.assertTrue(!body.releases() && !body.isReleased() && !body.isBeaten(), "hurt, he is " + body.form());
        helper.assertTrue(fell(body, striker.damageSources().playerAttack(striker)) && body.isBeaten() && !body.isReleased()
                && DangaiTests.earned(striker, "grimmjow_fraccion"), "he is not beaten");
        helper.succeed();
    }

    /** Test FR23. Yylfordt runs at his foe twice, and the second time at where it is by then. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void heRunsAtItAgain(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> runsAgain(helper));
    }

    private static void runsAgain(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.YYLFORDT.get(), Yylfordt.EMBESTIDA);
        LivingEntity foe = MenosTests.husk(helper, 8, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 2.6);
        FormerEspada.ArtGoal running = FormerEspadaTests.goal(body, Yylfordt.EMBESTIDA);
        running.start();
        GantenbainneTests.ticks(running, Yylfordt.EMBESTIDA.tell() + Yylfordt.RUNS);
        helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "the first run misses");
        HarribelArtsTests.stand(foe, body.position(), 2.6, 0.0, 0.0);
        GantenbainneTests.ticks(running, Yylfordt.TURNS - Yylfordt.RUNS - 1);
        helper.assertTrue(foe.getHealth() == foe.getMaxHealth(), "he strikes as he turns");
        GantenbainneTests.ticks(running, 2);
        helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "the second run misses");
        running.stop();
        helper.succeed();
    }

    /** Test FR24. Shawlong's five cuts lie apart: who stands in one is struck once, who stands between two is not. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void fiveCutsLieApart(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> cutsLieApart(helper));
    }

    private static void cutsLieApart(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.SHAWLONG.get(), Shawlong.CINCO);
        LivingEntity foe = MenosTests.husk(helper, 8, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        for (float turned : new float[] {0.0F, 0.5F, 1.0F}) {
            HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 9.0);
            FormerEspada.ArtGoal cutting = FormerEspadaTests.goal(body, Shawlong.CINCO);
            cutting.start();
            GantenbainneTests.ticks(cutting, Shawlong.CINCO.tell() - 1);
            Vec3 at = new Vec3(0.0, 0.0, 9.0).yRot((float) Math.toRadians(Shawlong.APART * turned));
            HarribelArtsTests.stand(foe, body.position(), at.x, 0.0, at.z);
            GantenbainneTests.ticks(cutting, 1);
            helper.assertTrue(foe.getHealth() < foe.getMaxHealth() == (turned != 0.5F), "it stands " + turned + " of the way to the next, at "
                    + foe.getHealth());
            cutting.stop();
        }
        helper.succeed();
    }

    /** Test FR25. Loly's pool seethes where her foe stood as she fixed it, burns and poisons who stays, and nobody who has left. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void herPoolStaysWhereItWasLaid(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> poolStays(helper));
    }

    private static void poolStays(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.LOLY.get(), Loly.VENENO);
        // No undead: poison takes hold.
        LivingEntity foe = QuincyTests.still(helper.spawn(EntityType.VINDICATOR, new BlockPos(8, 2, 9)));
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        for (boolean leaves : new boolean[] {true, false}) {
            HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 6.0);
            foe.removeAllEffects();
            FormerEspada.ArtGoal seething = FormerEspadaTests.goal(body, Loly.VENENO);
            seething.start();
            GantenbainneTests.ticks(seething, Loly.VENENO.tell() - Loly.FIXED + 1);
            if (leaves) {
                HarribelArtsTests.stand(foe, body.position(), 4.0, 0.0, 6.0);
            }
            float last = foe.getHealth();
            int burns = 0;
            for (int i = 1; i < Loly.FIXED + Loly.VENENO.lasts() - 1; i++) {
                foe.invulnerableTime = 0;
                GantenbainneTests.ticks(seething, 1);
                burns += foe.getHealth() < last ? 1 : 0;
                last = foe.getHealth();
            }
            helper.assertTrue(burns == (leaves ? 0 : 4) && foe.hasEffect(MobEffects.POISON) != leaves,
                    "it leaves " + leaves + ", is burnt " + burns + " times and poisoned " + foe.hasEffect(MobEffects.POISON));
            seething.stop();
        }
        helper.succeed();
    }

    /** Test FR26. Menoly holds fast whom she catches, in arm's reach and before her; one behind her goes free. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void sheHoldsItFast(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> holdsFast(helper));
    }

    private static void holdsFast(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.MENOLY.get(), Menoly.AGARRE);
        LivingEntity foe = MenosTests.husk(helper, 8, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        for (boolean behind : new boolean[] {true, false}) {
            HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 2.0);
            FormerEspada.ArtGoal catching = FormerEspadaTests.goal(body, Menoly.AGARRE);
            catching.start();
            GantenbainneTests.ticks(catching, Menoly.AGARRE.tell() - 1);
            HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, behind ? -2.0 : 2.0);
            GantenbainneTests.ticks(catching, 1);
            helper.assertTrue(foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) != behind, "behind her " + behind + ", it is held or not");
            catching.stop();
        }
        helper.succeed();
    }

    /** Test FR27. Orihime's cell: a stair from its court to its door, a way through that, and Loly's and Menoly's posts clear. */
    @GameTest(template = "empty")
    public static void aStairLeadsToHerCell(GameTestHelper helper) {
        HuecoMundoPlan.Palace cell = HuecoMundoPlan.Palace.CELL;
        int y = HuecoMundoPlan.LEVEL_Y, west = HuecoMundoPlan.ORIHIME_GROUND.minX(), north = HuecoMundoPlan.ORIHIME_GROUND.minZ();
        for (int step = 0; step < HuecoMundoPlan.ORIHIME_UP; step++) {
            helper.assertTrue(cell.at(west + 8 + step, y + step, north + 14) == HuecoMundoPlan.Hall.STAIR_EAST
                    && clear(cell, new BlockPos(west + 8 + step, y + step + 1, north + 14)), "no way up at step " + step);
        }
        BlockPos post = BlockPos.containing(HuecoMundoPlan.ORIHIME_POST);
        int up = post.getY();
        for (BlockPos at = new BlockPos(west + 17, up, north + 14); at.getZ() > post.getZ(); at = at.north()) {
            helper.assertTrue(clear(cell, at) && cell.at(at.getX(), up - 1, at.getZ()) != null, "no way in at " + at.toShortString());
        }
        helper.assertTrue(clear(cell, post), "something stands where she does");
        int bars = 0;
        for (BlockPos at : BlockPos.betweenClosed(west, up, north, west + 27, up + 5, north + 27)) {
            bars += cell.at(at.getX(), at.getY(), at.getZ()) == HuecoMundoPlan.Hall.BARS ? 1 : 0;
        }
        helper.assertTrue(bars == 8, bars + " bars in her window");
        for (EspadaKeeper keeper : List.of(EspadaKeeper.LOLY, EspadaKeeper.MENOLY)) {
            BlockPos at = BlockPos.containing(keeper.ground().post());
            helper.assertTrue(clear(cell, at) && cell.at(at.getX(), y - 1, at.getZ()) == HuecoMundoPlan.Hall.TILES, keeper.id() + "'s post is not clear");
        }
        helper.succeed();
    }

    /** Test FR28. Loly's and Menoly's kept bodies are beaten for {@code cell_wardens_return_days}, each by herself, with an advancement. */
    @GameTest(template = "field", batch = "former_espada", timeoutTicks = 400)
    public static void eachWardenIsAwayForItself(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger ledger = BossLedger.get(server);
        long now = BossLedger.now(server);
        List<Entity> made = new ArrayList<>();
        List<EspadaKeeper> wardens = List.of(EspadaKeeper.LOLY, EspadaKeeper.MENOLY);
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            wardens.forEach(keeper -> ledger.reset(keeper.id()));
            sweep(helper, made.toArray(new Entity[0]));
        });
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        wardens.forEach(keeper -> ledger.reset(keeper.id()));
        for (EspadaKeeper keeper : wardens) {
            NamedEspada body = keptBody(helper, made, keeper.type(), keeper.id(), 8, 8);
            helper.assertTrue(EspadaKeeper.keeping(body) == keeper && fell(body, striker.damageSources().playerAttack(striker))
                            && ledger.waitLeft(keeper.id(), now) == keeper.returnDays() * BossLedger.TICKS_PER_DAY
                            && DangaiTests.earned(striker, "cell_wardens"), keeper.id() + " is not beaten, or is away "
                            + ledger.waitLeft(keeper.id(), now) + " ticks");
            helper.assertTrue(keeper != EspadaKeeper.LOLY || ledger.waitLeft("menoly", now) == 0L, "Menoly is away with her");
            body.discard();
        }
        helper.succeed();
    }

    private static boolean clear(HuecoMundoPlan.Palace cell, BlockPos at) {
        return cell.at(at.getX(), at.getY(), at.getZ()) == null && cell.at(at.getX(), at.getY() + 1, at.getZ()) == null;
    }
}
