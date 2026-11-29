package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.GranReyCero;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Grimmjow's own kit sealed: the blade he catches bare-handed, his Cero and Bala from his free hand, and the
 * Gran Rey Cero he spills his blood into. Each Grimmjow is still, and without free will but where a test asks his
 * goals, which then run only as it calls them. Every body and beam a test leaves goes as it ends, passed or failed;
 * the souls are mocks, never added to a level, but for two joined souls, which leave the server as their tests end.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowKitTests {
    /** A blow that takes at least 1 health at the defaults, as in his fall's tests. */
    private static final float BLOW = 20.0F;
    /** A soul of more reiryoku than his 2,000, whose blade he never catches. */
    private static final float STRONGER = 3_000.0F;
    /** Past his hand's wait of 60 ticks, with room to spare. */
    private static final int READY_AGAIN = 65;
    private static final double NEAR = 1.0E-3;

    private GrimmjowKitTests() {
    }

    // ---- Helpers ----

    /**
     * Turns this body, its head and its gaze to this yaw, level, this tick and the last, as if it had stood so. For his
     * arts' tests too.
     */
    static void face(LivingEntity body, float yaw) {
        body.setYRot(yaw);
        body.yRotO = yaw;
        body.setYBodyRot(yaw);
        body.yBodyRotO = yaw;
        body.setYHeadRot(yaw);
        body.yHeadRotO = yaw;
        body.setXRot(0.0F);
        body.xRotO = 0.0F;
    }

    /** A Shinigami of this reiryoku in survival at this spot in the field, holding this; never joined. Its lines, kept. */
    private static Player striker(GameTestHelper helper, float maxReiryoku, double x, double z, ItemStack held,
                                  List<Component> told) {
        Player player = GrimmjowGroundTests.soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, maxReiryoku,
                helper.absoluteVec(new Vec3(x, 2.0, z)), told);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    /** A blow of {@link #BLOW} of this source on him made whole, past his last blow's immunity: whether it took health. */
    private static boolean lands(Grimmjow grimmjow, DamageSource source) {
        grimmjow.setHealth(grimmjow.getMaxHealth());
        return GrimmjowFallTests.strike(grimmjow, source, BLOW) && grimmjow.getHealth() < grimmjow.getMaxHealth();
    }

    /** This soul's own blow, with what it holds. */
    private static DamageSource blade(Player soul) {
        return soul.damageSources().playerAttack(soul);
    }

    /** Whether this soul is where it was, never thrown. */
    private static boolean unthrown(Player soul) {
        return soul.getDeltaMovement().lengthSqr() == 0.0 && !soul.hurtMarked;
    }

    private static long caught(List<Component> told) {
        return told.stream().filter(line -> line.getContents() instanceof TranslatableContents words
                && words.getKey().equals(Grimmjow.CAUGHT)).count();
    }

    private static void assertNear(GameTestHelper helper, Vec3 actual, Vec3 expected, String what) {
        helper.assertTrue(actual.distanceTo(expected) < NEAR, what + " is at " + actual + ", not " + expected);
    }

    // ---- K1. The catch ----

    /**
     * Test K1. At a chance of 1 he catches a soul's full swing of a sword from in front: it takes nothing, its soul is thrown
     * back away from him and told so once, and the next blade, inside his hand's 3 seconds, lands. Even at 1 these land: a
     * blade from behind or 90 degrees aside, a fist, a stronger soul's blade, an arrow, thorns or a soul's blow through
     * another body, a blade on his bound arms, a joined soul's blade swung uncharged, a half swing, and a blade inside his
     * immunity after a blow; at 0, every blade. His hand ready again, he catches even the blow that would release him;
     * released (another of him, whose hand is ready), he catches nothing, and beaten no blade lands. Kills: the front
     * clause (behind or aside caught), the blade, source, direct body, reiryoku, bound, charge, full swing or immunity
     * clause dropped (that blow caught), the chance ignored, no wait, the throw missing, unmarked or towards him, no line
     * or one to the wrong soul, the catch after the blow lands (health lost), a wait that never ends, and the released
     * clause.
     */
    @GameTest(template = "field", batch = "grimmjow_catch", timeoutTicks = 200)
    public static void heCatchesABladeFromInFrontNowAndThen(GameTestHelper helper) {
        Grimmjow grimmjow = GrimmjowFallTests.grimmjow(helper, 4, 2, 4);
        // Three blocks south of the front soul, facing it: the one beaten at the end, his hand never used.
        Grimmjow fallen = GrimmjowFallTests.grimmjow(helper, 4, 2, 10);
        GrimmjowFallTests.Ends.atEnd(helper, () -> GrimmjowFallTests.sweep(helper, grimmjow, fallen));
        face(grimmjow, 0.0F);
        face(fallen, 180.0F);
        ServerLevel level = helper.getLevel();
        List<Component> told = new ArrayList<>(), others = new ArrayList<>();
        // He faces south: these stand three blocks before him, one three behind and one three to his left.
        Player front = striker(helper, GrimmjowFallTests.STRIKER, 4.5, 7.5, new ItemStack(Items.IRON_SWORD), told);
        Player behind = striker(helper, GrimmjowFallTests.STRIKER, 4.5, 1.5, new ItemStack(Items.IRON_SWORD), others);
        Player side = striker(helper, GrimmjowFallTests.STRIKER, 7.5, 4.5, new ItemStack(Items.IRON_SWORD), others);
        Player fist = striker(helper, GrimmjowFallTests.STRIKER, 5.5, 7.5, ItemStack.EMPTY, others);
        Player stronger = striker(helper, STRONGER, 3.5, 7.5, new ItemStack(Items.IRON_SWORD), others);
        // A joined soul two blocks before him, whose charge the server keeps; a mock's is never read.
        ServerPlayer spent = GrimmjowFallTests.joined(helper, GameType.SURVIVAL, 4.5, 6.5);
        spent.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        // Never added: what the arrow and the blow through another body are struck with.
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        KidoTests.withConfig(BleachConfig.GRIMMJOW_CATCH_CHANCE, 1.0, () -> {
            for (Player soul : List.of(behind, side, fist, stronger)) {
                helper.assertTrue(lands(grimmjow, blade(soul)),
                        "at a chance of 1 he caught a blow from behind, aside, a fist or a stronger soul's blade");
            }
            for (DamageSource source : List.of(level.damageSources().arrow(arrow, front), level.damageSources().thorns(front),
                    new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                            .getHolderOrThrow(DamageTypes.PLAYER_ATTACK), arrow, front))) {
                helper.assertTrue(lands(grimmjow, source), "at a chance of 1 he caught " + source.getMsgId());
            }
            spent.resetAttackStrengthTicker();
            helper.assertTrue(lands(grimmjow, blade(spent)), "at a chance of 1 he caught a blade swung uncharged");
            grimmjow.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
            helper.assertTrue(lands(grimmjow, blade(front)), "with his arms bound he caught a blade");
            grimmjow.removeEffect(ModEffects.BAKUDO_BOUND);
        });
        KidoTests.withConfig(BleachConfig.GRIMMJOW_CATCH_CHANCE, 0.0,
                () -> helper.assertTrue(lands(grimmjow, blade(front)), "at a chance of 0 he caught a blade"));
        KidoTests.withConfig(BleachConfig.GRIMMJOW_CATCH_CHANCE, 1.0, () -> {
            float half = 0.8F * (float) front.getAttributeValue(Attributes.ATTACK_DAMAGE);
            GrimmjowFallTests.strike(grimmjow, blade(front), half);
            helper.assertTrue(unthrown(front) && caught(told) == 0, "he caught a blade swung at " + half);
            helper.assertTrue(lands(grimmjow, blade(behind)), "a blade from behind did not land");
            grimmjow.hurt(blade(front), BLOW);
            helper.assertTrue(unthrown(front) && caught(told) == 0, "inside his immunity after a blow he caught a blade");
            helper.assertFalse(lands(grimmjow, blade(front)), "at a chance of 1 a blade from in front landed on him");
            helper.assertTrue(front.getDeltaMovement().z > 0.5 && front.hurtMarked && caught(told) == 1
                            && caught(others) == 0,
                    "the caught blade's soul was thrown " + front.getDeltaMovement() + ", marked " + front.hurtMarked
                            + ", and told " + caught(told) + " times, or another soul was told");
            helper.assertTrue(lands(grimmjow, blade(front)), "inside his hand's 3 seconds he caught a second blade");
        });
        helper.startSequence()
                .thenIdle(READY_AGAIN)
                .thenExecute(() -> KidoTests.withConfig(BleachConfig.GRIMMJOW_CATCH_CHANCE, 1.0, () -> {
                    grimmjow.setHealth(grimmjow.floor() + 1.0F);
                    helper.assertFalse(GrimmjowFallTests.strike(grimmjow, blade(front), GrimmjowFallTests.FELLING)
                                    || grimmjow.isReleased() || caught(told) != 2,
                            "his hand ready again, he did not catch the blade that would release him");
                    fallen.release(0);
                    helper.assertTrue(lands(fallen, blade(front)) && caught(told) == 2, "released, he caught a blade");
                    helper.assertTrue(GrimmjowFallTests.fell(fallen, blade(fist)) && fallen.isBeaten(),
                            "the fist did not fell him");
                    front.setDeltaMovement(Vec3.ZERO);
                    front.hurtMarked = false;
                    helper.assertFalse(GrimmjowFallTests.strike(fallen, blade(front), BLOW) || !unthrown(front)
                                    || caught(told) != 2,
                            "beaten, a blade landed on him, or he caught it and threw its soul " + front.getDeltaMovement());
                }))
                .thenSucceed();
    }

    // ---- H1. His free hand ----

    /**
     * Test H1. His Cero gathers in his free hand, his left, ahead and to that side of the way his head turns, south and
     * west; a left-handed one's in his right. Short of a wall it stays out of the block, and a Cero charged there starts
     * at it. A Número's gathers ahead of its eyes, and short of a wall as before. Kills: {@code ceroMuzzle} not
     * overridden (the old point), the side's sign, the main arm not opposed, {@code shortOfWall} not applied to his hand
     * or moving a Número's muzzle, with a wall or without, and the beam not from the muzzle.
     */
    @GameTest(template = "field")
    public static void hisCeroGathersInHisFreeHand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Grimmjow grimmjow = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.GRIMMJOW.get(), 4, 2, 4));
        ArrancarNpc numero = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.ARRANCAR.get(), 10, 2, 4));
        CeroBeam[] beam = new CeroBeam[1];
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            TravelTests.discard(beam[0]);
            GrimmjowFallTests.sweep(helper, grimmjow, numero);
        });
        grimmjow.setUp(ArrancarRank.NONE, level.getRandom(), ArrancarNpc.NEVER);
        numero.setUp(new ArrancarRank(34, 0), level.getRandom(), ArrancarNpc.NEVER);
        double size = grimmjow.getScale();
        face(grimmjow, 0.0F);
        Vec3 eye = grimmjow.getEyePosition(1.0F);
        assertNear(helper, grimmjow.ceroMuzzle(1.0F), eye.add(new Vec3(0.35, -0.45, 0.5).scale(size)),
                "facing south, his Cero");
        assertNear(helper, grimmjow.hand(HumanoidArm.RIGHT, 1.0F), eye.add(new Vec3(-0.35, -0.45, 0.5).scale(size)),
                "facing south, his blade's hand");
        face(grimmjow, 90.0F);
        assertNear(helper, grimmjow.ceroMuzzle(1.0F), eye.add(new Vec3(-0.5, -0.45, 0.35).scale(size)),
                "facing west, his Cero");
        grimmjow.setLeftHanded(true);
        assertNear(helper, grimmjow.ceroMuzzle(1.0F), eye.add(new Vec3(-0.5, -0.45, -0.35).scale(size)),
                "facing west and left-handed, his Cero");
        grimmjow.setLeftHanded(false);
        face(numero, 0.0F);
        Vec3 numeroEye = numero.getEyePosition(1.0F);
        assertNear(helper, numero.ceroMuzzle(1.0F), numeroEye.add(0.0, 0.0, 0.6 * numero.getScale()), "a Número's Cero");
        // Stone half a block before its eyes: it gathers 0.1 short of the stone's face, as the old rule put it.
        helper.setBlock(new BlockPos(10, 3, 5), Blocks.STONE);
        assertNear(helper, numero.ceroMuzzle(1.0F), numeroEye.add(0.0, 0.0, 0.4), "a Número's Cero before a wall");

        // A block where his left hand would be: his Cero stays out of it, nearer his eyes.
        helper.setBlock(new BlockPos(4, 3, 5), Blocks.STONE);
        Vec3 at = helper.absoluteVec(new Vec3(4.5, 2.0, 4.7));
        grimmjow.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        face(grimmjow, 0.0F);
        Vec3 near = grimmjow.getEyePosition(1.0F), hand = grimmjow.hand(HumanoidArm.LEFT, 1.0F);
        Vec3 muzzle = grimmjow.ceroMuzzle(1.0F);
        helper.assertTrue(!level.getBlockState(BlockPos.containing(hand)).isAir()
                        && level.getBlockState(BlockPos.containing(muzzle)).isAir()
                        && muzzle.distanceTo(near) < hand.distanceTo(near) - 0.05,
                "with a wall at his hand his Cero gathers at " + muzzle + ", his hand being at " + hand);
        beam[0] = CeroBeam.charge(level, grimmjow, grimmjow.ceroSpec());
        helper.assertTrue(beam[0] != null, "no Cero gathered");
        assertNear(helper, beam[0].position(), muzzle, "the Cero charged");
        beam[0].discard();
        helper.succeed();
    }

    // ---- C1 and C2. His Gran Rey Cero ----

    /** His goals at his Cero's priority, in the order they are asked. For his arts' tests too. */
    static List<Goal> firstGoals(Grimmjow grimmjow) {
        return grimmjow.goalSelector.getAvailableGoals().stream().filter(goal -> goal.getPriority() == 1)
                .map(WrappedGoal::getGoal).toList();
    }

    /**
     * Test C1. His Gran Rey Cero's goal is asked first of those at his Cero's priority, his Garra de la Pantera's and
     * then his Desgarrón's after his Cero's.
     * Whole it begins none; at three quarters of his health it begins one at his prey, in Pantera's blue at
     * his free hand, as wide and gathering as long as the config and an Adjuchas-born soul make it, its spec the one he
     * would gather now, dealing 54 at the defaults. The blood is paid from his health, as no blow, and the next waits a
     * minute from the start. A watcher is sent, in his own sounds, the cut and its blood at his hand, a tick in the
     * ring about the orb, and at the shot the roar at the muzzle. While it gathers he catches no blade; fired, it
     * strikes his prey, he catches again and still waits. In K1's batch, as the watcher is joined. Kills: the goal
     * missing or after his Cero's, his Garra de la Pantera's missing or before his Cero's, his Cero's wait, beam or
     * gather in the goal's, the share's clause, another kind, colour, width, gather, muzzle, spec or damage, the blood
     * unpaid or a blow, no wait or one from the shot, the cut, ring or roar dropped from his path, at another point or
     * in another category, the catch while it gathers, or after it, and his Desgarrón's missing or before his Garra's.
     */
    @GameTest(template = "field", batch = "grimmjow_catch", timeoutTicks = 100)
    public static void heSpillsHisBloodIntoAGranReyCero(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Grimmjow grimmjow = GrimmjowFallTests.grimmjowWithGoals(helper, 6, 2, 2);
        Husk prey = MenosTests.husk(helper, 6, 9);
        CeroBeam[] beam = new CeroBeam[1];
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            TravelTests.discard(beam[0]);
            GrimmjowFallTests.sweep(helper, grimmjow, prey);
        });
        // Stone behind his prey on the beam's line, so the shot ends in the field and its 4-block blast with it.
        BlockPos.betweenClosed(5, 2, 10, 7, 3, 10).forEach(at -> helper.setBlock(at, Blocks.STONE));
        List<Component> told = new ArrayList<>();
        // Three blocks before him, but never in the world, so the beam passes it by.
        Player front = striker(helper, GrimmjowFallTests.STRIKER, 6.5, 5.5, new ItemStack(Items.IRON_SWORD), told);
        // In creative, so no beam of his may strike it, wherever the shot goes; it sees spirits all the same.
        ServerPlayer watcher = GrimmjowFallTests.joined(helper, GameType.CREATIVE, 14.5, 1.5);
        TestPlayers.watchEffects(watcher);
        face(grimmjow, 0.0F);
        // Still, he never settles onto the floor, and a charge begins only on the ground.
        grimmjow.setOnGround(true);
        grimmjow.setTarget(prey);
        grimmjow.setLastHurtByMob(prey);
        List<Goal> first = firstGoals(grimmjow);
        helper.assertTrue(first.size() == 4 && first.get(0) instanceof NamedEspada.GranReyCeroGoal
                        && first.get(1).getClass().equals(NamedEspada.GranReyCeroGoal.class.getSuperclass())
                        && first.get(2) instanceof Grimmjow.GarraGoal && first.get(3) instanceof Grimmjow.DesgarronGoal,
                "his first goals are " + first.stream().map(goal -> goal.getClass().getSimpleName()).toList());
        Goal goal = first.get(0);
        helper.assertFalse(goal.canUse(), "whole, his goal would begin a Gran Rey Cero");

        float share = (float) (grimmjow.getMaxHealth() * BleachConfig.get(BleachConfig.ESPADA_GRAN_REY_CERO_SHARE));
        long started = level.getGameTime();
        grimmjow.setHealth(share);
        KidoTests.withConfig(BleachConfig.GRAN_REY_CERO_BREAKS_BLOCKS, false, () -> {
            helper.assertTrue(goal.canUse(), "at three quarters of his health his goal would begin no Gran Rey Cero");
            goal.start();
            beam[0] = grimmjow.chargingBeam();
            helper.assertTrue(beam[0] != null && beam[0].spec().equals(grimmjow.granReyCeroSpec())
                            && !beam[0].spec().breaksBlocks(),
                    "his goal gathered " + (beam[0] == null ? "nothing" : beam[0].spec()) + ", not his Gran Rey Cero");
        });
        CeroBeam gathering = beam[0];
        Vec3 hand = grimmjow.hand(HumanoidArm.LEFT, 1.0F);
        helper.assertTrue(gathering.kind() == GranReyCero.KIND && gathering.colour() == Grimmjow.ROW.look().bladeColour()
                        && gathering.radius() == (float) BleachConfig.get(BleachConfig.GRAN_REY_CERO_RADIUS)
                        && gathering.chargeTicks() == GranReyCero.chargeTicks(grimmjow.soul()),
                "his goal gathered " + gathering.kind() + " in " + Integer.toHexString(gathering.colour()) + ", "
                        + gathering.radius() + " wide, for " + gathering.chargeTicks());
        assertNear(helper, gathering.position(), hand, "his Gran Rey Cero");
        // At the defaults: 3 times a Privaron Espada's Cero of 18, times the NPCs' damage multiplier of 1.
        helper.assertTrue(Math.abs(gathering.spec().damage() - 54.0F) < NEAR,
                "his Gran Rey Cero deals " + gathering.spec().damage() + ", not 54");
        helper.assertTrue(grimmjow.getHealth() == share - GranReyCero.blood() && grimmjow.invulnerableTime == 0,
                "his health is " + grimmjow.getHealth() + ", not " + (share - GranReyCero.blood())
                        + ", or the blood was a blow");
        long minute = BleachConfig.get(BleachConfig.ESPADA_GRAN_REY_CERO_SECONDS) * 20L;
        helper.assertTrue(grimmjow.granReyCeroReadyAt() == started + minute,
                "his next waits till " + grimmjow.granReyCeroReadyAt() + ", not " + (started + minute));
        List<Packet<?>> cut = TestPlayers.takeEffects(watcher);
        helper.assertTrue(GranReyCeroTests.near(GranReyCeroTests.heard(cut, ModSounds.GRAN_REY_CERO_CUT.get(),
                        SoundSource.HOSTILE), GranReyCeroTests.asSent(hand), GranReyCeroTests.HEARD_NEAR) == 1
                        && GranReyCeroTests.near(GranReyCeroTests.dust(cut), hand, GranReyCeroTests.SEEN_NEAR) == 1,
                "the watcher was not sent one cut in the hostile sounds and its blood at his hand " + hand);
        // A tick in: the ring, three fifths of the beam's half-width out from the orb, across the way he looks.
        goal.tick();
        Vec3 orb = gathering.position(), look = grimmjow.getViewVector(1.0F);
        double out = 0.6 * gathering.radius();
        long ring = GranReyCeroTests.dust(TestPlayers.takeEffects(watcher)).stream().map(at -> at.subtract(orb))
                .filter(off -> Math.abs(off.dot(look)) < GranReyCeroTests.SEEN_NEAR
                        && Math.abs(off.length() - out) < GranReyCeroTests.SEEN_NEAR).count();
        helper.assertTrue(ring == 6, "a tick in, the watcher was sent " + ring + " of the ring's six motes about " + orb);
        KidoTests.withConfig(BleachConfig.GRIMMJOW_CATCH_CHANCE, 1.0, () -> helper.assertTrue(
                lands(grimmjow, blade(front)) && caught(told) == 0, "he caught a blade while his Gran Rey Cero gathered"));
        helper.startSequence()
                .thenWaitUntil(() -> GateTests.patiently(helper, !gathering.isCharging(), "his Gran Rey Cero still gathers"))
                .thenExecute(() -> {
                    CeroBeam.Shot shot = gathering.lastShot();
                    helper.assertTrue(gathering.isFired() && shot != null && shot.struck().contains(prey)
                                    && grimmjow.chargingBeam() == null,
                            "his Gran Rey Cero struck " + (shot != null ? shot.struck() : "nothing") + ", or never fired");
                    helper.assertTrue(GranReyCeroTests.near(GranReyCeroTests.heard(TestPlayers.takeEffects(watcher),
                                    ModSounds.GRAN_REY_CERO_FIRE.get(), SoundSource.HOSTILE),
                                    GranReyCeroTests.asSent(shot.from()), GranReyCeroTests.HEARD_NEAR) == 1,
                            "the watcher did not hear one roar in the hostile sounds at his muzzle " + shot.from());
                    KidoTests.withConfig(BleachConfig.GRIMMJOW_CATCH_CHANCE, 1.0, () -> helper.assertTrue(
                            !lands(grimmjow, blade(front)) && caught(told) == 1,
                            "fired, his Gran Rey Cero still kept him from catching a blade"));
                    grimmjow.setHealth(share);
                    helper.assertFalse(grimmjow.mayGranReyCero(), "inside his minute he may begin another");
                })
                .thenSucceed();
    }

    /**
     * Test C2. He may begin no Gran Rey Cero whole, above three quarters of his health, with only the blood's health
     * above his floor (one more and he may), or with his arms bound. Beaten (another of him, felled by a fist) or with
     * no target, a start begins none and spills nothing. Bound as his gathers (a third), it fizzles at its next step,
     * unfired, the blood spilt and his minute kept, and unbound he still may not begin one. While his Cero gathers (a
     * fourth, with his goals) he may begin none, and bound, that Cero gathers on. Kills: the share's, the floor's
     * (dropped or off by one) and the bound clause, the beaten clause, the start's {@code keepsCharging} clause, a bound
     * gather kept, the blood given back or the wait undone as it fizzles, the {@code charging} clause, and the bound
     * clause for any kind of beam.
     */
    @GameTest(template = "field")
    public static void heBeginsAGranReyCeroOnlyWhenHeMay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Grimmjow edges = GrimmjowFallTests.grimmjow(helper, 2, 2, 2);
        Grimmjow beaten = GrimmjowFallTests.grimmjow(helper, 6, 2, 2);
        Grimmjow bound = GrimmjowFallTests.grimmjow(helper, 10, 2, 2);
        Grimmjow plain = GrimmjowFallTests.grimmjowWithGoals(helper, 14, 2, 2);
        Husk prey = MenosTests.husk(helper, 8, 13);
        CeroBeam[] beams = new CeroBeam[2];
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            TravelTests.discard(beams);
            GrimmjowFallTests.sweep(helper, edges, beaten, bound, plain, prey);
        });
        Player fist = striker(helper, GrimmjowFallTests.STRIKER, 6.5, 5.5, ItemStack.EMPTY, new ArrayList<>());
        float share = (float) (edges.getMaxHealth() * BleachConfig.get(BleachConfig.ESPADA_GRAN_REY_CERO_SHARE));
        float least = edges.floor() + GranReyCero.blood();

        // The edges, on one of him with no target.
        helper.assertFalse(edges.mayGranReyCero(), "whole, he may begin a Gran Rey Cero");
        edges.setHealth(share + 1.0F);
        helper.assertFalse(edges.mayGranReyCero(), "above three quarters of his health he may begin one");
        edges.setHealth(least);
        helper.assertFalse(edges.mayGranReyCero(), "with only the blood's health above his floor he may begin one");
        edges.setHealth(least + 1.0F);
        helper.assertTrue(edges.mayGranReyCero(), "with more than the blood's health above his floor he may begin none");
        edges.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        helper.assertFalse(edges.mayGranReyCero(), "with his arms bound he may begin one");
        edges.removeEffect(ModEffects.BAKUDO_BOUND);
        KidoTests.withConfig(BleachConfig.GRAN_REY_CERO_BREAKS_BLOCKS, false, () -> helper.assertTrue(
                edges.startGranReyCero(edges.granReyCeroSpec()) == null && edges.getHealth() == least + 1.0F,
                "with no target he began a Gran Rey Cero, or paid for one"));

        // Beaten, given a target after his fall cleared his.
        helper.assertTrue(GrimmjowFallTests.fell(beaten, blade(fist)) && beaten.isBeaten(), "the fist did not fell him");
        beaten.setHealth(share);
        beaten.setTarget(prey);
        KidoTests.withConfig(BleachConfig.GRAN_REY_CERO_BREAKS_BLOCKS, false, () -> helper.assertTrue(
                beaten.startGranReyCero(beaten.granReyCeroSpec()) == null && beaten.getHealth() == share,
                "beaten, he began a Gran Rey Cero or paid for one"));

        // Bound as his gathers.
        bound.setTarget(prey);
        bound.setHealth(share);
        long started = level.getGameTime();
        KidoTests.withConfig(BleachConfig.GRAN_REY_CERO_BREAKS_BLOCKS, false,
                () -> beams[0] = bound.startGranReyCero(bound.granReyCeroSpec()));
        helper.assertTrue(beams[0] != null && bound.chargingBeam() == beams[0] && !beams[0].spec().breaksBlocks(),
                "the third of him began no Gran Rey Cero, or one that breaks blocks");
        bound.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));

        // His Cero gathering: his second goal at that priority, begun directly, as its wait is not over.
        plain.setTarget(prey);
        plain.setHealth(share);
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_CERO_BREAKS_BLOCKS, false, () -> firstGoals(plain).get(1).start());
        beams[1] = plain.chargingBeam();
        helper.assertTrue(beams[1] != null && beams[1].kind() == CeroBeam.Kind.CERO && !beams[1].spec().breaksBlocks(),
                "his Cero's goal gathered " + (beams[1] == null ? "nothing" : beams[1].kind())
                        + ", or one that breaks blocks");
        helper.assertFalse(plain.mayGranReyCero(), "while his Cero gathers he may begin a Gran Rey Cero");
        plain.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        helper.assertTrue(plain.keepsCharging(), "with his arms bound his Cero would not keep gathering");
        long minute = BleachConfig.get(BleachConfig.ESPADA_GRAN_REY_CERO_SECONDS) * 20L;
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(beams[0].isRemoved() && !beams[0].isFired() && bound.chargingBeam() == null
                                    && bound.getHealth() == share - GranReyCero.blood(),
                            "bound as it gathered, his Gran Rey Cero did not fizzle, or the blood came back");
                    bound.removeEffect(ModEffects.BAKUDO_BOUND);
                    helper.assertTrue(bound.granReyCeroReadyAt() == started + minute && !bound.mayGranReyCero(),
                            "after his Gran Rey Cero fizzled he need not wait out his minute");
                    helper.assertTrue(beams[1].isCharging() && plain.chargingBeam() == beams[1],
                            "with his arms bound his Cero did not gather on");
                    beams[1].discard();
                })
                .thenSucceed();
    }
}
