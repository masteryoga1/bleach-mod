package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Ulquiorra's sealed fight: the hand he turns a blow with, and the sword he has to be made to draw. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class UlquiorraHandTests extends NamedEspadaSupport {
    private static final Vec3 SOUTH = new Vec3(0.0, 0.0, 1.0), NORTH = SOUTH.reverse();
    private static final byte UP = Ulquiorra.HAND;
    /** A full swing of a bare hand many times over, and a light one, which would take health too. */
    private static final float FULL = 20.0F, LIGHT = 0.5F;

    private UlquiorraHandTests() {
    }

    /** A Shinigami of 900 in survival at this spot in the field, or a Human too weak to see spirits; never joined. */
    private static Player striker(GameTestHelper helper, SoulState state, double x, double z) {
        return soul(helper.getLevel(), GameType.SURVIVAL, state, state == SoulState.HUMAN ? 10.0F : 900.0F,
                helper.absoluteVec(new Vec3(x, 2.0, z)), new ArrayList<>());
    }

    /** Whether this full blow took health of him, made whole for it. */
    private static boolean lands(Ulquiorra his, DamageSource source) {
        his.setHealth(his.getMaxHealth());
        return strike(his, source, FULL) && his.getHealth() < his.getMaxHealth();
    }

    /**
     * Test U3. His hand up, a blow from behind or at his side, a Getsuga and an arrow land and leave it up, and an unaware
     * soul's, which passes through him, does not spend it. A light swing takes nothing and leaves it up; the first full one
     * takes nothing, shoves its soul flat away and brings it down, and he reaches nobody; then a second soul's lands at
     * once, and the first's. The shove is 1.5 blocks, begun on the ground or in the air, and none ends by the rail at home.
     * His hand comes up to a foe 5.9 blocks off, not 6.1, for 30 ticks, and again 80 after it falls; a Bala and a gathering
     * Cero put it down, that at his fingertip. Kills: every blow turned; arts turned; a light swing that opens him, or
     * lands; a side that does not matter; a shove that lifts, or over the rail; a hand that never falls, is up too soon, or
     * is left up by an art.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void hisHandTurnsOneBlowAndFalls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Ulquiorra his = espadaWithGoals(helper, ModEntities.ULQUIORRA.get(), 4, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        GrimmjowKitTests.face(his, 0.0F);
        // He faces south: two souls before him, where he reaches them, one behind and one at his left.
        Player front = striker(helper, SoulState.SHINIGAMI, 4.5, 5.7), other = striker(helper, SoulState.SHINIGAMI, 5.0, 5.7);
        Player behind = striker(helper, SoulState.SHINIGAMI, 4.5, 3.0);
        Player aside = striker(helper, SoulState.SHINIGAMI, 6.0, 4.5);
        his.setWinds(UP);
        DamageSource getsuga = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(GetsugaTensho.DAMAGE_TYPE), new GetsugaTensho(ModEntities.GETSUGA_TENSHO.get(), level),
                front);
        for (DamageSource source : List.of(ZommariImageTests.blow(behind), ZommariImageTests.blow(aside), getsuga,
                level.damageSources().arrow(new Arrow(EntityType.ARROW, level), front))) {
            helper.assertTrue(lands(his, source) && his.winds() == UP, "his hand turned, or fell to, " + source.getMsgId()
                    + " from " + source.getEntity().position().subtract(his.position()));
        }
        Player unaware = striker(helper, SoulState.HUMAN, 4.5, 5.7);
        helper.assertTrue(!strike(his, unaware, FULL) && his.winds() == UP, "a blow that passes through him spent his hand");

        float whole = his.getMaxHealth();
        his.setHealth(whole);
        helper.assertTrue(his.isWithinMeleeAttackRange(front) && !strike(his, front, LIGHT) && his.getHealth() == whole
                && his.winds() == UP && front.getDeltaMovement().equals(Vec3.ZERO), "a light swing landed, or opened him");
        Vec3 shove = Ulquiorra.shove(front.position(), front.position().subtract(his.position()), front.onGround(), false);
        helper.assertTrue(!strike(his, front, FULL) && his.getHealth() == whole && his.winds() != UP && front.hurtMarked
                        && front.getDeltaMovement().equals(shove) && shove.z > 0.0 && shove.y <= 0.0
                        && !his.isWithinMeleeAttackRange(front),
                "the first full blow left him at " + his.getHealth() + ", its soul shoved " + front.getDeltaMovement());
        helper.assertTrue(lands(his, ZommariImageTests.blow(other)) && lands(his, ZommariImageTests.blow(front)),
                "his hand spent, a second blow did not land at once");

        double kept = 0.6 * 0.91, floor = Ulquiorra.shove(Vec3.ZERO, SOUTH, true, true).z / (1.0 - kept);
        double air = Ulquiorra.shove(Vec3.ZERO, SOUTH, false, true).z;
        helper.assertTrue(Math.abs(floor - 1.5) < 0.01 && Math.abs(air + air * 0.91 / (1.0 - kept) - 1.5) < 0.01,
                "he shoves a soul " + floor + " blocks from the ground, or not as far from the air: " + air);
        Vec3 near = new Vec3(0.0, 144.0, -25.6);
        helper.assertTrue(Ulquiorra.shove(near, NORTH, true, true).equals(Vec3.ZERO)
                        && Ulquiorra.shove(near, NORTH, true, false).z < 0.0
                        && Ulquiorra.shove(near.add(0.0, 0.0, 0.2), NORTH, true, true).z < 0.0
                        // The rail's course: no cell of it but the door's cut is within 29 of the axis.
                        && BlockPos.betweenClosedStream(-30, 144, -30, 29, 144, 29)
                        .filter(at -> HuecoMundoPlan.radius(at.getX(), at.getZ()) < Ulquiorra.SHOVE_WITHIN + 2.0)
                        .map(at -> HuecoMundoPlan.ulquiorraCrownAt(at.getX(), 144, at.getZ()))
                        .allMatch(laid -> laid == null || laid == HuecoMundoPlan.Hall.CUT),
                "his shove goes to the rail at home, stops short elsewhere, or the rail stands further in");

        long now = level.getGameTime() + 1_000;
        his.setTarget(front);
        front.setPos(his.position().add(6.1, 0.0, 0.0));
        his.keepHand(now);
        boolean far = his.winds() == UP;
        front.setPos(his.position().add(5.9, 0.0, 0.0));
        List<Boolean> beat = new ArrayList<>();
        for (int at : new int[] {0, 29, 30, 109, 110}) {
            his.keepHand(now + at);
            beat.add(his.winds() == UP);
        }
        helper.assertTrue(!far && beat.equals(List.of(true, true, false, false, true)), "a foe 6.1 off raised it " + far
                + ", and one at 5.9 has it up at 0, 29, 30, 109 and 110 ticks: " + beat);
        // At his feet, so that the shot ends in the floor.
        front.setPos(his.position().add(2.0, -1.0, 0.0));
        helper.assertTrue(his.fireBala(front) && his.winds() != UP, "a Bala left his hand up");
        his.setWinds(UP);
        WrappedGoal cero = his.goalSelector.getAvailableGoals().stream().filter(goal -> goal.getPriority() == 1).toList()
                .get(1);
        cero.start();
        his.keepHand(now);
        byte fallen = his.winds();
        his.keepHand(now);
        Vec3 tip = his.ceroMuzzle(1.0F).subtract(his.getEyePosition(1.0F));
        helper.assertTrue(his.chargingBeam() != null && fallen == Ulquiorra.NOTHING && his.winds() == Ulquiorra.FINGER
                && tip.distanceTo(new Vec3(0.35, -0.25, 0.7)) < 1.0E-3, "his Cero gathers with his hand up, or at " + tip);
        cero.stop();
        his.keepHand(now);
        helper.assertTrue(his.winds() == Ulquiorra.NOTHING, "his Cero over, he points yet");
        helper.succeed();
    }

    /**
     * Test U4. Struck to 0.86 of his health he shows no sword, his blow has 0.6 of its strength, he walks and he steps
     * nowhere; struck to under 0.85 he has drawn it, says so once however often he is struck, and has his whole blow, his
     * pace and his Sonído. Kills: a sword from the start; a weak sword; a step or a run by hand; the line said twice.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void hurtHeDrawsHisSword(GameTestHelper helper) {
        Ulquiorra his = espadaWithGoals(helper, ModEntities.ULQUIORRA.get(), 4, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.5, 4.5);
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 900.0F));
        double blow = his.getAttribute(Attributes.ATTACK_DAMAGE).getValue();
        double pace = his.getAttribute(Attributes.MOVEMENT_SPEED).getValue();
        float whole = his.getMaxHealth(), draws = whole * 0.85F;
        for (boolean drawn : new boolean[] {false, true}) {
            his.setHealth(drawn ? draws + 1.0F : whole * 0.88F);
            helper.assertTrue(strike(his, soul, drawn ? FULL : 5.0F) && his.getHealth() < draws == drawn,
                    "the blow left him at " + his.getHealth() / whole);
            strike(his, soul, 5.0F);
            // His AI on for this alone, as his step needs it, so that he dodges no blow.
            his.setNoAi(false);
            boolean stepped = his.sonido(SOUTH, 3.0, 1.0);
            his.setNoAi(true);
            long told = said(TestPlayers.chat(soul), his.line("draw"));
            double hits = his.getAttributeValue(Attributes.ATTACK_DAMAGE) / blow;
            double walks = his.getAttributeValue(Attributes.MOVEMENT_SPEED) / pace;
            helper.assertTrue(his.hasDrawn() == drawn && stepped == drawn && told == (drawn ? 1 : 0)
                            && Math.abs(hits - (drawn ? 1.0 : 0.6)) + Math.abs(walks - (drawn ? 1.0 : 0.7)) < 1.0E-3,
                    "at " + his.getHealth() / whole + " of his health, drawn " + his.hasDrawn() + ", he stepped " + stepped
                            + ", said so " + told + " times, and has " + hits + " of his blow and " + walks + " of his pace");
        }
        helper.succeed();
    }
}
