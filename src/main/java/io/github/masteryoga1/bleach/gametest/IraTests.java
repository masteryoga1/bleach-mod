package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Ira, Yammy's release: half of him at last what canon shows, and the man again once he is felled. */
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
}
