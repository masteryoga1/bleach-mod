package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Adjuchas;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Bawabawa;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.NelFriend;
import io.github.masteryoga1.bleach.entity.Nelliel;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.NelBond;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EndlessTag;
import io.github.masteryoga1.bleach.world.NelCompany;
import java.util.Objects;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of little Nel out with her friend: how she comes along and goes home, follows, waits, and drools on its wounds. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class NelCompanyTests {
    private static final Vec3 HERE = new Vec3(4.0, 2.0, 4.0), THERE = new Vec3(13.0, 2.0, 13.0);

    private NelCompanyTests() {
    }

    private static ServerPlayer soul(GameTestHelper helper, NelBond bond) {
        ServerPlayer soul = ShakonmakuTests.soulAt(helper, helper.getLevel(), GameType.SURVIVAL, helper.absoluteVec(HERE));
        NelBond.set(soul, bond);
        GrimmjowFallTests.Ends.atEnd(helper, () -> NelCompany.part(soul));
        return soul;
    }

    private static NelFriend nel(ServerPlayer soul) {
        NelCompany company = NelCompany.of(soul);
        return company == null ? null : company.nel();
    }

    private static void use(ServerPlayer soul, NelFriend one, boolean sneaking) {
        soul.setShiftKeyDown(sneaking);
        soul.interactOn(one, InteractionHand.MAIN_HAND);
        soul.setShiftKeyDown(false);
    }

    /**
     * Test P1. Sneaking, her friend takes Nel along out of the game: the other two are gone, and she is the same Nel. One who
     * is no friend only begins the game. No others come to a soul she is out with; and, sneaking, it sends her home.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aFriendTakesHerAlong(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            ServerPlayer soul = soul(helper, NelBond.NONE);
            Vec3 middle = helper.absoluteVec(new Vec3(5.0, 2.0, 4.0));
            EndlessTag band = EndlessTag.gather(helper.getLevel(), middle, middle, 3.0);
            GrimmjowFallTests.Ends.atEnd(helper, band::leave);
            NelFriend nel = band.three().getFirst();
            use(soul, nel, true);
            helper.assertTrue(band.isPlayed() && nel(soul) == null, "a stranger took Nel along");
            band.leave();
            NelBond.set(soul, new NelBond(true, false));
            EndlessTag again = EndlessTag.gather(helper.getLevel(), middle, middle, 3.0);
            GrimmjowFallTests.Ends.atEnd(helper, again::leave);
            NelFriend his = again.three().getFirst();
            use(soul, his, true);
            helper.assertTrue(!again.isHere() && again.three().stream().allMatch(NelFriend::isRemoved) && !his.isRemoved(),
                    "the others stayed, or Nel is gone with them");
            helper.assertTrue(nel(soul) == his && NelBond.of(soul).along(), "Nel did not come along");
            use(soul, his, true);
            helper.assertTrue(his.isRemoved() && NelCompany.of(soul) == null && NelBond.of(soul).friend() && !NelBond.of(soul).along(),
                    "Nel did not go home, or is no friend any more");
            helper.succeed();
        });
    }

    /**
     * Test P2. She is beside her friend within a second or two of its coming into the world, comes after it as it walks off,
     * and once told to wait stays where she is; a blow makes her cry and does her no harm, and she stays.
     */
    @GameTest(template = "field", timeoutTicks = 700)
    public static void sheComesAfterHerFriendOrWaits(GameTestHelper helper) {
        ServerPlayer[] soul = new ServerPlayer[1];
        Vec3[] sat = new Vec3[1];
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, HollowBaitTests.allTicking(helper.getLevel(),
                helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)), 7.0), "the field does not tick creatures"))
                .thenExecute(() -> soul[0] = soul(helper, new NelBond(true, true)))
                .thenWaitUntil(() -> helper.assertTrue(nel(soul[0]) != null && nel(soul[0]).distanceTo(soul[0]) < 6.0, "Nel is not there"))
                .thenExecute(() -> soul[0].setPos(helper.absoluteVec(THERE)))
                .thenWaitUntil(() -> helper.assertTrue(nel(soul[0]).distanceTo(soul[0]) < 5.0, "Nel did not come after her friend"))
                .thenExecute(() -> {
                    NelFriend nel = nel(soul[0]);
                    nel.mood(NelFriend.Mood.WELL);
                    use(soul[0], nel, false);
                    helper.assertTrue(NelCompany.of(soul[0]).waits(), "Nel does not wait");
                    soul[0].setPos(helper.absoluteVec(HERE));
                    sat[0] = nel.position();
                })
                .thenIdle(60)
                .thenExecute(() -> {
                    NelFriend nel = nel(soul[0]);
                    helper.assertTrue(nel.position().distanceTo(sat[0]) < 1.5 && nel.mood() == NelFriend.Mood.CAUGHT, "Nel waits by walking off");
                    soul[0].attack(nel);
                    helper.assertTrue(nel.mood() == NelFriend.Mood.CRIES && nel.getHealth() == nel.getMaxHealth(), "Nel does not cry, or is hurt");
                })
                .thenWaitUntil(() -> helper.assertTrue(nel(soul[0]).mood() == NelFriend.Mood.CAUGHT, "Nel never stopped crying"))
                .thenSucceed();
    }

    /** Test P3. Once a fight is over she drools on her friend's wounds, each 40 ticks as much as is set; never during one. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void herDroolMendsHerFriend(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            ServerPlayer soul = soul(helper, new NelBond(true, false));
            NelFriend nel = new NelFriend(ModEntities.NEL.get(), helper.getLevel());
            nel.setPos(soul.position().add(1.5, 0.0, 0.0));
            helper.getLevel().addFreshEntity(nel);
            NelCompany.join(soul, nel);
            NelCompany company = NelCompany.of(soul);
            soul.setHealth(12.0F);
            helper.assertTrue(soul.hurt(soul.damageSources().fellOutOfWorld(), 2.0F), "nothing hurt the soul");
            float left = soul.getHealth();
            for (int i = 0; i < NelCompany.PEACE_TICKS - 1; i++) {
                company.tick(soul);
            }
            helper.assertTrue(soul.getHealth() == left && nel.mood() != NelFriend.Mood.DROOLS, "Nel mends in the middle of a fight");
            for (int i = 0; i < NelCompany.DROOL_TICKS * 3; i++) {
                company.tick(soul);
            }
            double mended = soul.getHealth() - left, due = 3.0 * BleachConfig.get(BleachConfig.NEL_DROOL);
            helper.assertTrue(Math.abs(mended - due) < 0.01 && nel.mood() == NelFriend.Mood.DROOLS, "Nel mended " + mended);
            soul.setHealth(soul.getMaxHealth());
            company.tick(soul);
            helper.assertTrue(nel.mood() == NelFriend.Mood.WELL, "Nel drools on a soul that is whole");
            helper.succeed();
        });
    }

    /** Test P4. She cannot be lost: gone or left far behind, she is made anew beside her friend; one who sees her no more has no Nel. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void sheCannotBeLost(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            ServerPlayer soul = soul(helper, new NelBond(true, true));
            NelCompany.join(soul, null);
            NelCompany company = NelCompany.of(soul);
            company.tick(soul);
            NelFriend first = company.nel();
            helper.assertTrue(first != null && first.distanceTo(soul) < 5.0, "Nel is not beside her friend");
            first.setPos(soul.position().add(40.0, 0.0, 0.0));
            for (int i = 0; i < 25; i++) {
                company.tick(soul);
            }
            NelFriend second = company.nel();
            helper.assertTrue(second != first && first.isRemoved() && second.distanceTo(soul) < 5.0, "Nel was left behind");
            soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 10.0F));
            company.tick(soul);
            helper.assertTrue(second.isRemoved() && NelBond.of(soul).along(), "Nel is out with one who does not see her, or is not to come back");
            helper.succeed();
        });
    }

    /**
     * Test P5. Her brothers are there only in Hueco Mundo, or here when called. They fight whom her friend fights, its weapon
     * out and to its harm, Pesche leaving it slick, and nobody else; then put their weapons by.
     */
    @GameTest(template = "field", timeoutTicks = 700)
    public static void herBrothersFightHerFriendsFoe(GameTestHelper helper) {
        ServerPlayer[] soul = new ServerPlayer[1];
        LivingEntity[] foe = new LivingEntity[2];
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, HollowBaitTests.allTicking(helper.getLevel(),
                helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)), 7.0), "the field does not tick creatures"))
                .thenExecute(() -> {
                    soul[0] = soul(helper, new NelBond(true, true));
                    for (int i = 0; i < 2; i++) {
                        foe[i] = stout(helper, 9 + 4 * i, 9);
                    }
                })
                .thenIdle(30)
                .thenExecute(() -> {
                    helper.assertTrue(NelCompany.of(soul[0]).brothers().stream().allMatch(Objects::isNull), "her brothers came out of Hueco Mundo");
                    NelCompany.of(soul[0]).call();
                })
                .thenWaitUntil(() -> helper.assertTrue(NelCompany.of(soul[0]).brothers().stream().noneMatch(Objects::isNull), "her brothers did not come"))
                .thenExecute(() -> {
                    helper.assertTrue(NelCompany.of(soul[0]).brothers().stream().noneMatch(NelFriend::isArmed), "they are armed for nobody");
                    strikes(soul[0], foe[0]);
                })
                .thenWaitUntil(() -> {
                    strikes(soul[0], foe[0]);
                    helper.assertTrue(foe[0].hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Pesche left no foe slick");
                })
                .thenExecute(() -> {
                    helper.assertTrue(foe[0].getHealth() < foe[0].getMaxHealth() - 8.0F && foe[1].getHealth() == foe[1].getMaxHealth(),
                            "their foe has " + foe[0].getHealth() + " and one who did nothing " + foe[1].getHealth());
                    helper.assertTrue(NelCompany.of(soul[0]).brothers().stream().allMatch(NelFriend::isArmed), "they fight with bare hands");
                    foe[0].discard();
                })
                .thenWaitUntil(() -> helper.assertTrue(NelCompany.of(soul[0]).brothers().stream().noneMatch(NelFriend::isArmed),
                        "they stay armed with no foe left"))
                .thenSucceed();
    }

    /** Test P6. Gathered for a second and a half, the Cero Sincrético is two beams that strike a foe as one, and nobody else. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void theirCeroIsOne(GameTestHelper helper) {
        ServerPlayer[] soul = new ServerPlayer[1];
        LivingEntity[] foe = new LivingEntity[1];
        float[] before = new float[1];
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, HollowBaitTests.allTicking(helper.getLevel(),
                helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)), 7.0), "the field does not tick creatures"))
                .thenExecute(() -> {
                    soul[0] = soul(helper, new NelBond(true, true));
                    foe[0] = stout(helper, 12, 12);
                    NelCompany.join(soul[0], null);
                    NelCompany.of(soul[0]).call();
                    strikes(soul[0], foe[0]);
                })
                .thenWaitUntil(() -> {
                    strikes(soul[0], foe[0]);
                    helper.assertTrue(beams(helper) == 2, "they gather " + beams(helper));
                    before[0] = foe[0].getHealth();
                })
                .thenWaitUntil(() -> helper.assertTrue(foe[0].getHealth() < before[0], "their Cero did nothing"))
                .thenExecute(() -> {
                    float harm = before[0] - foe[0].getHealth();
                    helper.assertTrue(harm > 14.0F && harm <= 22.0F, "their Cero did " + harm);
                    helper.assertTrue(soul[0].getHealth() == soul[0].getMaxHealth(), "their Cero hurt Nel's friend");
                })
                .thenSucceed();
    }

    /**
     * Test P7. When a monster's blow leaves her friend under three tenths of its health, Nel beside it grows up at once, and no
     * sooner; its time over or the fight, she is little again, and grows up again only once she has rested, or by command.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void sheGrowsUpForAFriendInNeed(GameTestHelper helper) {
        ServerPlayer[] joined = new ServerPlayer[1];
        FormerEspadaTests.onShownField(helper, () -> joined[0] = soul(helper, new NelBond(true, true)));
        // One who has just joined cannot be hurt yet.
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(joined[0] != null && joined[0].tickCount > 65, "no soul yet")).thenExecute(() -> {
            ServerPlayer soul = joined[0];
            LivingEntity foe = stout(helper, 7, 7);
            NelCompany.join(soul, null);
            NelCompany company = NelCompany.of(soul);
            company.tick(soul);
            harmed(soul, foe, 0.6F);
            company.tick(soul);
            helper.assertTrue(company.grown() == null && company.nel() != null, "Nel grew up for a scratch");
            harmed(soul, foe, 0.2F);
            company.tick(soul);
            Nelliel her = company.grown();
            helper.assertTrue(her != null && company.nel() == null && soul.hasEffect(MobEffects.DAMAGE_RESISTANCE)
                    && DangaiTests.earned(soul, "nelliel"), "Nel did not grow up for her friend in need");
            helper.assertTrue(NelBond.of(soul).rested() > helper.getLevel().getGameTime() && NelBond.of(soul).along(), "she needs no rest");
            foe.discard();
            for (int i = 0; i <= NelCompany.PEACE_TICKS; i++) {
                company.tick(soul);
            }
            helper.assertTrue(company.grown() == null && her.isRemoved() && company.nel() != null, "she is not little again after the fight");
            LivingEntity other = stout(helper, 7, 7);
            harmed(soul, other, 0.2F);
            company.tick(soul);
            helper.assertTrue(company.grown() == null, "she grew up again without a rest");
            helper.assertTrue(NelCompany.growUp(soul) && company.grown() != null && !NelCompany.growUp(soul), "a command does not make her grow, or twice");
        }).thenSucceed();
    }

    /** Test P8. Grown up she fights her friend's foe, sealed first; then releases Gamuza, larger, and throws the Lanzador Verde. */
    @GameTest(template = "field", timeoutTicks = 700)
    public static void nellielFightsAndReleases(GameTestHelper helper) {
        ServerPlayer[] soul = new ServerPlayer[1];
        LivingEntity[] foe = new LivingEntity[1];
        float[] least = new float[1];
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, HollowBaitTests.allTicking(helper.getLevel(),
                helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)), 7.0), "the field does not tick creatures"))
                .thenExecute(() -> {
                    soul[0] = soul(helper, new NelBond(true, true));
                    foe[0] = stout(helper, 10, 10);
                    NelCompany.join(soul[0], null);
                    NelCompany.of(soul[0]).tick(soul[0]);
                    strikes(soul[0], foe[0]);
                    helper.assertTrue(NelCompany.growUp(soul[0]) && !her(soul[0]).isReleased(), "she did not grow up, or has released already");
                })
                .thenWaitUntil(() -> helper.assertTrue(foe[0].getHealth() < 394.0F, "she did not strike the foe"))
                .thenExecute(() -> helper.assertFalse(her(soul[0]).isReleased(), "she released before she drew her blade"))
                .thenWaitUntil(() -> {
                    strikes(soul[0], foe[0]);
                    helper.assertTrue(her(soul[0]).isReleased() && her(soul[0]).getBbHeight() > 2.0F, "she did not release");
                })
                .thenWaitUntil(() -> {
                    strikes(soul[0], foe[0]);
                    helper.assertTrue(her(soul[0]).act() == Nelliel.Act.THROWS, "she threw no lance");
                    least[0] = foe[0].getHealth();
                })
                .thenWaitUntil(() -> helper.assertTrue(foe[0].getHealth() < least[0] - 20.0F, "her lance did "
                        + (least[0] - foe[0].getHealth())))
                .thenExecute(() -> helper.assertTrue(soul[0].getHealth() == soul[0].getMaxHealth(), "she hurt her friend"))
                .thenSucceed();
    }

    /** Test P9. A Cero fired at her friend she swallows, so that it harms nobody, and gives back, more than it was. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void theCeroDobleGoesBack(GameTestHelper helper) {
        ServerPlayer[] soul = new ServerPlayer[1];
        Adjuchas[] foe = new Adjuchas[1];
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, HollowBaitTests.allTicking(helper.getLevel(),
                helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)), 7.0), "the field does not tick creatures"))
                .thenExecute(() -> {
                    soul[0] = soul(helper, new NelBond(true, true));
                    foe[0] = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.ADJUCHAS.get(), 12, 2, 12));
                    GrimmjowFallTests.Ends.atEnd(helper, foe[0]::discard);
                    foe[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
                    foe[0].setHealth(400.0F);
                    foe[0].setTarget(soul[0]);
                    NelCompany.join(soul[0], null);
                    NelCompany.of(soul[0]).tick(soul[0]);
                    helper.assertTrue(NelCompany.growUp(soul[0]), "she did not grow up");
                    helper.assertTrue(NelCompany.swallows(helper.getLevel(), foe[0], 30.0F) && her(soul[0]).act() == Nelliel.Act.SWALLOWS,
                            "she let the Cero by");
                    helper.assertFalse(NelCompany.swallows(helper.getLevel(), foe[0], 30.0F), "she swallowed two at once");
                    helper.assertFalse(NelCompany.swallows(helper.getLevel(), soul[0], 30.0F), "she swallowed her friend's own Cero");
                })
                .thenWaitUntil(() -> helper.assertTrue(foe[0].getHealth() < 370.0F, "no more than " + (400.0F - foe[0].getHealth()) + " came back"))
                .thenExecute(() -> helper.assertTrue(soul[0].getHealth() == soul[0].getMaxHealth(), "the friend was hurt"))
                .thenSucceed();
    }

    /**
     * Test P10. The Cero she swallows never strikes, and its caster waits for the next as after any it fired; and once what she
     * gave back has felled it, she goes for the next foe.
     */
    @GameTest(template = "field", timeoutTicks = 500)
    public static void sheGoesForTheNextFoe(GameTestHelper helper) {
        ServerPlayer[] soul = new ServerPlayer[1];
        LivingEntity[] next = new LivingEntity[1];
        ArrancarNpc[] foe = new ArrancarNpc[1];
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, HollowBaitTests.allTicking(helper.getLevel(),
                helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)), 7.0), "the field does not tick creatures"))
                .thenExecute(() -> {
                    soul[0] = soul(helper, new NelBond(true, true));
                    foe[0] = helper.spawnWithNoFreeWill(ModEntities.ARRANCAR.get(), 12, 2, 12);
                    GrimmjowFallTests.Ends.atEnd(helper, foe[0]::discard);
                    foe[0].setTarget(soul[0]);
                    NelCompany.join(soul[0], null);
                    NelCompany.of(soul[0]).tick(soul[0]);
                    helper.assertTrue(NelCompany.growUp(soul[0]), "she did not grow up");
                    CeroBeam beam = CeroBeam.charge(helper.getLevel(), foe[0], new CeroBeam.Spec(10.0F, 24.0, 0.5F, 0.0F, 0.0F, 0,
                            0.0F, 0xFF0000, 20, 5, false));
                    beam.fireNow();
                    long waits = foe[0].ceroReadyAt() - helper.getLevel().getGameTime();
                    helper.assertTrue(beam.isRemoved() && beam.lastShot() == null && her(soul[0]).act() == Nelliel.Act.SWALLOWS,
                            "she let the Cero by");
                    helper.assertTrue(waits > 60L, "the next Cero is " + waits + " ticks off");
                })
                .thenExecuteAfter(5, () -> foe[0].setHealth(5.0F)) // Its first tick has given it a rank, and the health of one.
                .thenWaitUntil(() -> helper.assertFalse(foe[0].isAlive(), "the Cero Doble did not fell it"))
                .thenExecute(() -> next[0] = stout(helper, 4, 12))
                .thenWaitUntil(() -> {
                    strikes(soul[0], next[0]);
                    helper.assertTrue(next[0].getHealth() < 390.0F, "she left the next foe be");
                })
                .thenSucceed();
    }

    /**
     * Test P11. Asked by Nel's friend, Dondochakka lets Bawabawa out, and has him back; her friend rides on his head, and the
     * other three behind it, along the way he came, until it gets off. Too long without a rider, he is gone.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void bawabawaCarriesThemAll(GameTestHelper helper) {
        ServerPlayer[] soul = new ServerPlayer[1];
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, HollowBaitTests.allTicking(helper.getLevel(),
                helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)), 7.0), "the field does not tick creatures"))
                .thenExecute(() -> {
                    soul[0] = soul(helper, new NelBond(true, true));
                    NelCompany.join(soul[0], null);
                    NelCompany.of(soul[0]).call();
                })
                .thenWaitUntil(() -> {
                    NelCompany company = NelCompany.of(soul[0]);
                    helper.assertTrue(company.nel() != null && !company.brothers().contains(null), "they are not all there");
                })
                .thenExecute(() -> {
                    NelCompany company = NelCompany.of(soul[0]);
                    NelFriend dondochakka = company.brothers().get(1);
                    use(soul[0], dondochakka, false);
                    Bawabawa eel = company.eel();
                    helper.assertTrue(eel != null && eel.isAddedToLevel(), "Dondochakka let nobody out");
                    use(soul[0], dondochakka, false);
                    helper.assertTrue(company.eel() == null && eel.isRemoved(), "he did not have him back");
                    use(soul[0], dondochakka, false);
                    eel = company.eel();
                    soul[0].interactOn(eel, InteractionHand.MAIN_HAND);
                    company.tick(soul[0]);
                    helper.assertTrue(soul[0].getVehicle() == eel && eel.getControllingPassenger() == soul[0] && eel.getPassengers().size() == 4,
                            "he carries " + eel.getPassengers());
                })
                .thenExecuteAfter(3, () -> {
                    NelCompany company = NelCompany.of(soul[0]);
                    Bawabawa eel = company.eel();
                    double last = eel.getPassengers().getLast().position().distanceTo(eel.position());
                    helper.assertTrue(last > 4.0 && last < 6.5 && soul[0].getY() > eel.getY() + 0.8, "the last sits " + last + " behind his head");
                    helper.assertTrue(eel.behind(3.0, 1.0F).distanceTo(eel.position()) > 2.9, "he has no length");
                    use(soul[0], company.nel(), false);
                    company.tick(soul[0]);
                    helper.assertTrue(company.waits() && !company.nel().isPassenger() && eel.getPassengers().size() == 3, "told to wait, Nel stayed on");
                    use(soul[0], company.nel(), false);
                })
                // She gets up, and then on, which nobody does within 3 seconds of getting off.
                .thenWaitUntil(() -> helper.assertTrue(NelCompany.of(soul[0]).nel().isPassenger(), "she did not get on again"))
                .thenExecute(() -> {
                    NelCompany company = NelCompany.of(soul[0]);
                    Bawabawa eel = company.eel();
                    soul[0].stopRiding();
                    helper.assertTrue(helper.getLevel().noCollision(soul[0]) && Math.abs(soul[0].getY() - eel.getY()) < 0.6,
                            "it got off at " + soul[0].position() + ", he is at " + eel.position());
                    company.tick(soul[0]);
                    helper.assertTrue(eel.getPassengers().isEmpty(), "they stayed on without her friend");
                    for (int i = 0; i <= NelCompany.EEL_TICKS; i++) {
                        company.tick(soul[0]);
                    }
                    helper.assertTrue(company.eel() == null && eel.isRemoved(), "he waits for ever");
                }).thenSucceed();
    }

    /** Test P12. Fast enough, he knocks a monster aside; and a soul that leaves the game takes nobody with it. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void bawabawaKnocksAside(GameTestHelper helper) {
        ServerPlayer[] soul = new ServerPlayer[1];
        LivingEntity[] foe = new LivingEntity[1];
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, HollowBaitTests.allTicking(helper.getLevel(),
                helper.absoluteVec(new Vec3(8.0, 2.0, 8.0)), 7.0), "the field does not tick creatures"))
                .thenExecute(() -> {
                    soul[0] = soul(helper, new NelBond(true, true));
                    foe[0] = stout(helper, 13, 8);
                    NelCompany.join(soul[0], null);
                    NelCompany.of(soul[0]).call();
                })
                .thenWaitUntil(() -> helper.assertTrue(NelCompany.of(soul[0]).brothers().get(1) != null, "Dondochakka is not there"))
                .thenExecute(() -> {
                    use(soul[0], NelCompany.of(soul[0]).brothers().get(1), false);
                    Bawabawa eel = NelCompany.of(soul[0]).eel();
                    eel.setPos(helper.absoluteVec(new Vec3(4.0, 2.0, 8.5)));
                    soul[0].startRiding(eel, true);
                })
                .thenWaitUntil(() -> {
                    Bawabawa eel = NelCompany.of(soul[0]).eel();
                    if (eel.getX() < helper.absoluteVec(new Vec3(13.0, 2.0, 8.5)).x) {
                        eel.setPos(eel.position().add(0.6, 0.0, 0.0));
                    }
                    helper.assertTrue(foe[0].getHealth() < 394.0F, "he swam through the foe");
                })
                .thenExecute(() -> {
                    Bawabawa eel = NelCompany.of(soul[0]).eel();
                    NelCompany.onLoggedOut(new PlayerEvent.PlayerLoggedOutEvent(soul[0]));
                    helper.assertTrue(eel.isRemoved() && !soul[0].isPassenger() && NelCompany.of(soul[0]) == null, "he left with the soul");
                }).thenSucceed();
    }

    private static Nelliel her(ServerPlayer soul) {
        return NelCompany.of(soul).grown();
    }

    /** This one strikes the soul, and leaves it with this share of its health. */
    private static void harmed(ServerPlayer soul, LivingEntity by, float left) {
        soul.setHealth(soul.getMaxHealth() * left + 1.0F);
        soul.invulnerableTime = 0;
        soul.hurt(soul.damageSources().mobAttack(by), 1.0F);
    }

    /** The soul strikes this one, for next to nothing. */
    private static void strikes(ServerPlayer soul, LivingEntity foe) {
        foe.hurt(soul.damageSources().playerAttack(soul), 0.1F);
    }

    /** A still husk with more life than they can take from it in a test. */
    private static LivingEntity stout(GameTestHelper helper, int x, int z) {
        LivingEntity husk = MenosTests.husk(helper, x, z);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        husk.setHealth(400.0F);
        GrimmjowFallTests.Ends.atEnd(helper, husk::discard);
        return husk;
    }

    private static int beams(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(CeroBeam.class, helper.getBounds().inflate(4.0)).size();
    }
}
