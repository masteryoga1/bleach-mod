package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.entity.YammyFistGoal;
import io.github.masteryoga1.bleach.entity.YammyStrideGoal;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Ira, Yammy's release: the body that comes, its fist, the number it bears, and the man again once felled. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class IraTests extends NamedEspadaSupport {
    /** The striker's reiryoku, over Ira's own, and a blow of his that a sealed Yammy's Hierro does not turn. */
    private static final float STRONG = 3_000.0F, WOUND = 40.0F;

    private IraTests() {
    }

    /** Asserts that he does this where he stood, in a box this wide and high at this size, here and by his attribute. */
    private static void is(GameTestHelper helper, Yammy his, byte act, Vec3 at, double wide, double high, float size,
                           String when) {
        double scale = his.getAttributeValue(Attributes.SCALE), step = his.getAttributeValue(Attributes.STEP_HEIGHT);
        boolean great = size == Yammy.IRA_SIZE, firm = his.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 1.0;
        helper.assertTrue(his.act() == act && !his.angry() && his.position().distanceTo(at) < 1.0E-3
                && Math.abs(his.getBoundingBox().getXsize() - wide) < 0.01
                && Math.abs(his.getBoundingBox().getYsize() - high) < 0.01 && Math.abs(scale - size) < 1.0E-5,
                when + " he does " + his.act() + ", angry " + his.angry() + ", in " + his.getBoundingBox() + " at a scale of "
                        + scale + ", having stood at " + at);
        helper.assertTrue(his.great() == great && firm == great && Math.abs(step - (great ? 2.0 : 0.6)) < 1.0E-5,
                when + " he is great " + his.great() + ", not to be shoved " + firm + ", and steps up " + step);
    }

    /**
     * Test Y7. On his back, over half his 360, he is sealed. The blow onto half releases him, once: called, 540 of 540 over
     * a floor of 54, his bar purple under Ira's name, 2,500 reiryoku; for 40 ticks a man yet, up, calm and not to be struck.
     * On the 40th he is Ira where he stood, 5 by 8 on both his box and his size, not to be shoved, stepping up 2; a second
     * release does nothing, his taunt is Ira's, and with his legs gone he is 5 by 5. Felled he is the man again, his fall
     * pays for 2,500, and a light holds him. Kills: no release, or a second; another share, colour or reiryoku; a body that
     * comes at once, late, or by his box or his size alone; one kept in his fall; the sealed fall's pay; anger on release.
     */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void iraIsMoreThanTheMan(GameTestHelper helper) {
        Yammy his = espada(helper, ModEntities.YAMMY.get(), 8, 2, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 8.5, 14.5);
        striker.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, STRONG));
        Vec3 stood = his.position();
        helper.startSequence().thenExecuteAfter(1, () -> {
            his.setAct(Yammy.DRIVEN, stood.add(0.0, 0.0, 2.0));
            for (int i = 0; i < 3; i++) {
                strike(his, striker, WOUND);
            }
            helper.assertTrue(his.act() == Yammy.DOWN && !his.isReleased() && his.getHealth() > 181.0F
                    && Math.abs(his.floor() - 180.0F) < 1.0E-3, "three blows on he does " + his.act() + " in form "
                    + his.form() + " at " + his.getHealth() + " over a floor of " + his.floor());
            helper.assertTrue(strike(his, striker, FELLING) && his.form() == NamedEspada.RELEASED && !his.isBeaten()
                    && his.getMaxHealth() == 540.0F && his.getHealth() == 540.0F && Math.abs(his.floor() - 54.0F) < 1.0E-3
                    && his.soul().maxReiryoku() == 2_500.0F, "at half he is in form " + his.form() + " at "
                    + his.getHealth() + " of " + his.getMaxHealth() + ", with " + his.soul().maxReiryoku());
            helper.assertTrue(his.bossBar().event().getColor() == BossEvent.BossBarColor.PURPLE
                    && GateTests.says(his.bossBar().event().getName(), "bossbar.bleach.yammy.released", -1)
                    && GrimmjowReleaseTests.called(striker, "arrancar_blade.bleach.ira") == 1, "his bar is "
                    + his.bossBar().event().getName().getString() + ", or he did not call Ira once");
        }).thenExecuteAfter(39, () -> {
            is(helper, his, Yammy.DRAWN, stood, 0.767, 2.3, Yammy.SIZE, "39 ticks into his release");
            helper.assertFalse(strike(his, striker, WOUND), "a blow landed on him 39 ticks into his release");
        }).thenExecuteAfter(1, () -> {
            is(helper, his, Yammy.NOTHING, stood, 5.0, 8.0, Yammy.IRA_SIZE, "40 ticks after his release");
            his.setHealth(400.0F);
            his.release(0);
            helper.assertTrue(his.form() == NamedEspada.RELEASED && his.getHealth() == 400.0F && strike(his, striker, WOUND)
                    && his.getHealth() < 400.0F && said(TestPlayers.chat(striker), his.line("taunt_released")) == 1,
                    "released again he is in form " + his.form() + " at " + his.getHealth() + ", or his taunt is not Ira's");
            his.setAct(Yammy.DOWN, null);
            is(helper, his, Yammy.DOWN, stood, 5.0, 5.0, Yammy.IRA_SIZE, "his legs gone");
            float before = SoulLogic.get(striker).maxReiryoku();
            helper.assertTrue(strike(his, striker, 4.0F * FELLING) && his.isBeaten()
                    && Math.abs(his.getHealth() - 54.0F) < 1.0E-3, "he is not felled at 54, but at " + his.getHealth());
            is(helper, his, Yammy.FELLED, stood, 0.767, 2.3, Yammy.SIZE, "felled");
            double paid = HollowLogic.killGrowth(2_500.0F, before, false);
            HollowPlayerTests.assertClose(helper, SoulLogic.get(striker).maxReiryoku() - before, paid, "what his fall pays");
            helper.assertTrue(paid > HollowLogic.killGrowth(1_500.0F, before, false), "it pays no more than sealed");
        }).thenExecuteAfter(2, () -> helper.assertTrue(Negacion.held(his), "no light holds him the tick after his fall"))
                .thenSucceed();
    }

    /**
     * Test Y8. A soul at the man's middle and he shove each other; at Ira's, for 100 ticks, neither is shoved, nor it harmed,
     * though from the 60th after its joining it may be.
     * The man fires his Bala at one 3 off, Ira does not. His fist begins at 6.8 off, not at 7.2. At a foe 0.8 from his middle
     * it falls 3.5 out on the 24th tick, on one 5.5 off, for 13 less its armour, and not on that foe. By his walk alone he
     * stops 7 to 7.5 from one 4 over his feet, and, it once on the floor, 1.5 to 2 from his edge. On his ground his middle
     * keeps 2.5 inside. Kills: a push left either way; the Bala; the man's reach, ring, harm or wind-up; a ring under him; no
     * walk, or one that seeks a path or ends elsewhere; another inset.
     */
    @GameTest(template = "field", timeoutTicks = 240)
    public static void standingUnderHimHarmsNobody(GameTestHelper helper) {
        Yammy his = espadaWithGoals(helper, ModEntities.YAMMY.get(), 8, 2, 5);
        LivingEntity foe = MenosTests.husk(helper, 8, 8), near = MenosTests.husk(helper, 8, 11);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe, near));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.8, 5.5);
        Vec3 stood = his.position();
        Goal fist = YammyFistTests.goal(his, YammyFistGoal.class);
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        float[] whole = new float[1];
        helper.startSequence().thenExecuteAfter(2, () -> {
            helper.assertTrue(shoved(soul) > 1.0E-3 && shoved(his) > 1.0E-3 && his.isPushable() && his.fireBala(foe),
                    "sealed he is shoved " + shoved(his) + " and the soul " + shoved(soul) + ", or he fires no Bala");
            his.release(0);
            helper.assertFalse(his.isPushable() || his.fireBala(foe), "as Ira he may be pushed, or fires a Bala");
            his.setDeltaMovement(Vec3.ZERO);
            soul.setDeltaMovement(Vec3.ZERO);
            whole[0] = soul.getHealth();
        }).thenExecuteAfter(100, () -> {
            helper.assertTrue(his.getBoundingBox().contains(soul.position()) && shoved(soul) + shoved(his) < 1.0E-6
                    && soul.getHealth() >= whole[0], "100 ticks at Ira's middle the soul was shoved " + shoved(soul)
                    + ", he " + shoved(his) + ", or it is at " + soul.getHealth() + " of " + whole[0]);
            his.setLastHurtByMob(foe);
            for (double off : new double[] {7.2, 6.8, 0.8}) {
                YammyFistTests.stand(foe, stood, 0.0, off);
                helper.assertTrue(fist.canUse() == (off < 7.0), "at a foe " + off + " off he may begin: " + fist.canUse());
            }
            YammyFistTests.stand(near, stood, 0.0, 5.5);
            his.setLastHurtByMob(near);
            fist.start();
            IntStream.range(0, 23).forEach(i -> fist.tick());
            Vec3 ring = his.ring();
            helper.assertTrue(his.act() == Yammy.FIST && ring != null && ring.distanceTo(stood.add(0.0, 0.0, 3.5)) < 0.05
                    && YammyFistTests.lost(near) == 0.0F, "23 ticks in he does " + his.act() + " with his ring at " + ring);
            fist.tick();
            float harm = YammyFistTests.lost(near);
            helper.assertTrue(his.act() == Yammy.DRIVEN && harm > 11.5F && harm <= 13.0F && YammyFistTests.lost(foe)
                    == 0.0F, "his fist did " + harm + " to one 5.5 off, " + YammyFistTests.lost(foe) + " to one under him");
            fist.stop();
            // His walk and nothing else, at a foe 9 off and 4 up: no other goal may choose, stop or take him.
            his.goalSelector.removeAllGoals(goal -> !(goal instanceof YammyStrideGoal));
            his.targetSelector.removeAllGoals(goal -> true);
            near.discard();
            foe.moveTo(stood.add(0.0, 4.0, 9.0));
            his.setLastHurtByMob(foe);
            his.setNoAi(false);
        }).thenExecuteAfter(40, () -> {
            stopped(helper, his, foe, stood, 7.0, 7.5);
            foe.moveTo(stood.add(0.0, 0.0, 9.0));
            his.setLastHurtByMob(foe);
        }).thenExecuteAfter(40, () -> {
            stopped(helper, his, foe, stood, 4.0, 4.5);
            BoundingBox ground = EspadaGround.YAMMY.box();
            Vec3 post = EspadaGround.YAMMY.post(), far = new Vec3(1_000.0, 96.0, 1_000.0);
            Vec3 low = YammyStrideGoal.inside(ground, far.scale(-1.0)), high = YammyStrideGoal.inside(ground, far);
            helper.assertTrue(YammyStrideGoal.inside(ground, post).equals(post) && low.x == ground.minX() + 2.5
                    && low.z == ground.minZ() + 2.5 && high.x == ground.maxX() - 1.5 && high.z == ground.maxZ() - 1.5,
                    "his middle is kept from " + low + " to " + high + " in " + ground);
        }).thenSucceed();
    }

    /** How fast this body is being moved across the ground. */
    private static double shoved(LivingEntity body) {
        return body.getDeltaMovement().horizontalDistance();
    }

    /** Asserts that he has walked straight at this foe, south of where he stood, and stands this far from it. */
    private static void stopped(GameTestHelper helper, Yammy his, LivingEntity foe, Vec3 stood, double least, double most) {
        double off = foe.getZ() - his.getZ();
        helper.assertTrue(off > least && off <= most && shoved(his) < 0.01 && Math.abs(his.getX() - stood.x) < 0.1
                && Math.abs(his.getY() - stood.y) < 0.01, "he stands " + off + " from his foe, at " + his.position()
                + " from " + stood + ", moving " + his.getDeltaMovement());
    }

    /** What of him, his box or his fist's, an entity lookup finds about the middle of a ring here. */
    private static List<Entity> there(Yammy his, Vec3 ring) {
        return his.level().getEntities((Entity) null, AABB.ofSize(ring.add(0.0, 0.9, 0.0), 1.0, 1.0, 1.0),
                each -> each == his || each == his.getParts()[0]);
    }

    /**
     * Test Y9. The man's fist in the floor is no box of its own. Ira's is, 1.8 wide in the middle of the ring, past his own,
     * and the world has it by its id. An arrow across the ring harms him, so does a blow on it, and a Cero through it and him
     * does so once, as much as one through him alone. They are three, so he goes down, and his fist is there no more but in
     * him, where no blast finds it. Kills: no such box, one elsewhere, one as the man, one left behind; one that turns harm,
     * or that does not count; one that a blast finds shut, or never.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void hisFistInTheFloorMayBeStruck(GameTestHelper helper) {
        Yammy his = espada(helper, ModEntities.YAMMY.get(), 8, 2, 5);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 13.5, 14.5);
        striker.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, STRONG));
        ServerLevel level = helper.getLevel();
        Vec3 stood = his.position(), ring = stood.add(0.0, 0.0, 6.0);
        CeroBeam.Spec cero = new CeroBeam.Spec(WOUND, 14.0, 0.3F, 0.0F, 0.0F, 0, 0.0F, CeroBeam.MENOS_RED, 1, 0, false);
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        Explosion blast = new Explosion(level, null, ring.x, ring.y, ring.z, 1.0F, false, Explosion.BlockInteraction.KEEP);
        float[] left = new float[2];
        his.setAct(Yammy.DRIVEN, ring);
        helper.startSequence().thenExecuteAfter(2, () -> {
            helper.assertTrue(there(his, ring).isEmpty(), "as the man his fist is a box of its own");
            his.release(0);
            CeroBeam.Shot alone = CeroBeam.fire(level, striker, null, stood.add(-6.0, 1.5, 0.0), new Vec3(1, 0, 0), cero);
            left[0] = his.getHealth();
            helper.assertTrue(alone.struck().equals(List.of(his)) && left[0] < his.getMaxHealth(), "no Cero harms him");
            his.setAct(Yammy.DRIVEN, ring);
        }).thenExecuteAfter(2, () -> {
            PartEntity<?> fist = his.getParts()[0];
            helper.assertTrue(there(his, ring).equals(List.of(fist)) && level.getEntityOrPart(his.getId() + 1) == fist
                    && fist.position().distanceTo(ring) < 1.0E-3 && Math.abs(fist.getBbWidth() - 1.8F) < 1.0E-3
                    && !fist.ignoreExplosion(blast),
                    "about the ring there is " + there(his, ring) + ", his fist in " + fist.getBoundingBox());
            his.invulnerableTime = 0;
            arrow.setOwner(striker);
            arrow.setBaseDamage(WOUND);
            arrow.moveTo(ring.add(3.0, 0.9, 0.0));
            arrow.setDeltaMovement(-1.5, 0.0, 0.0);
            level.addFreshEntity(arrow);
        }).thenExecuteAfter(4, () -> {
            left[1] = his.getHealth();
            his.invulnerableTime = 0;
            helper.assertTrue(left[1] < left[0] && his.getParts()[0].hurt(striker.damageSources().playerAttack(striker),
                    WOUND) && his.getHealth() < left[1] && his.act() == Yammy.DRIVEN, "an arrow left him at " + left[1]
                    + " of " + left[0] + ", a blow at " + his.getHealth() + ", and he does " + his.act());
            left[1] = his.getHealth();
            his.invulnerableTime = 0;
            CeroBeam.Shot both = CeroBeam.fire(level, striker, null, ring.add(0.0, 0.9, 2.5), new Vec3(0, 0, -1), cero);
            helper.assertTrue(both.struck().equals(List.of(his)) && his.act() == Yammy.DOWN && Math.abs(left[1]
                    - his.getHealth() - his.getMaxHealth() + left[0]) < 1.0E-3, "a Cero through both struck "
                    + both.struck() + " and left him at " + his.getHealth() + " of " + left[1] + ", doing " + his.act());
        }).thenExecuteAfter(2, () -> helper.assertTrue(there(his, ring).isEmpty()
                && his.getBoundingBox().contains(his.getParts()[0].position())
                && his.getParts()[0].ignoreExplosion(blast), "his fist drawn back, at the ring there is "
                + there(his, ring))).thenSucceed();
    }

    /** Asserts that this is drawn on his shoulder, and that a client culls him by his own box, or as Ira by a wider. */
    private static void bears(GameTestHelper helper, Yammy his, String number, String when) {
        AABB box = his.getBoundingBox(), drawn = his.getBoundingBoxForCulling();
        Vec3 at = his.position();
        boolean wide = IntStream.of(-11, 11).allMatch(off -> drawn.contains(at.add(off, 1.0, 0.0))
                && drawn.contains(at.add(0.0, 9.7, off)));
        helper.assertTrue(his.tattoo().equals(number) && his.rank().number() == 10
                && (his.great() ? wide : drawn.equals(box)), when + " he bears \"" + his.tattoo() + "\", ranks as "
                + his.rank() + ", and is drawn while " + drawn + " is seen, his box " + box);
    }

    /**
     * Test Y10. Sealed, held by his release and felled he bears the 10, and is culled by his own box. As Ira he bears the 0,
     * his seat the tenth yet, and is culled by one that holds his tail's end 11 behind him, whichever way that is, an arm put
     * up, and his fist in a ring 7 off. Nobody else's 0 is drawn: not a Número's, nor a player's without a number. Kills: the
     * 10 on Ira, the 0 on the man or in the hold, none, or one for all; another seat; a box never wider, or always.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void theNoughtIsHisAlone(GameTestHelper helper) {
        Yammy his = espada(helper, ModEntities.YAMMY.get(), 8, 2, 8);
        ArrancarNpc numero = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.ARRANCAR.get(), 3, 2, 3));
        numero.setUp(new ArrancarRank(12, 0), helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, numero));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 13.5, 14.5);
        striker.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, STRONG));
        int none = ArrancarRank.lookNumber(ArrancarRank.lookBits(ShinigamiTests.soul(SoulState.ARRANCAR, STRONG)));
        helper.assertTrue(ArrancarRank.tattoo(6).equals("6") && numero.tattoo().isEmpty()
                && ArrancarRank.tattoo(none).isEmpty(), "a Número is drawn with \"" + numero.tattoo()
                + "\", or a player without a number with \"" + ArrancarRank.tattoo(none) + "\"");
        bears(helper, his, "10", "sealed");
        his.release(2);
        helper.assertTrue(his.isReleased() && !his.great(), "his release does not hold him");
        bears(helper, his, "10", "in his release's hold");
        helper.startSequence().thenExecuteAfter(4, () -> {
            helper.assertTrue(his.great(), "4 ticks after a hold of 2 he is not Ira");
            bears(helper, his, "0", "as Ira");
            his.setAct(Yammy.DRIVEN, his.position().add(0.0, 0.0, 7.0));
        }).thenExecuteAfter(2, () -> {
            AABB fist = his.getParts()[0].getBoundingBox(), drawn = his.getBoundingBoxForCulling();
            helper.assertTrue(fist.getXsize() > 1.7 && fist.maxZ > his.getZ() + 7.8 && drawn.minmax(fist).equals(drawn),
                    "his fist in " + fist + " is past the " + drawn + " he is culled by");
            helper.assertTrue(fell(his, striker.damageSources().playerAttack(striker)) && his.isBeaten(), "he is not felled");
            bears(helper, his, "10", "felled");
        }).thenSucceed();
    }
}
