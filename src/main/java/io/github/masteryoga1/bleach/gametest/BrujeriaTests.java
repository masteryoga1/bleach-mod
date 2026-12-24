package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.GemelosGoal;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.SonidoImage;
import io.github.masteryoga1.bleach.entity.Zommari;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Zommari's release, Brujería: the great, slow body he has of it, and what he then leaves off. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BrujeriaTests extends NamedEspadaSupport {
    private BrujeriaTests() {
    }

    /**
     * Test Z8. Sealed, a blow finds an image. The blow that then brings him to half is his release: he is whole at his
     * row's share of his sealed health, in his released box, at two fifths of his pace, his call and his line heard once.
     * Another, his ring laid about a foe, releases: he winds up no more. His hold over, no image is left of either; a blow
     * that would have met one lands, he stands where he stood and a step asked of him is refused; the other would begin no
     * ring, though his foe is one an art may meet; and a third, released against a wall, stands clear of it and may be
     * lifted. A second soul fells him at a tenth of his whole, and both have beaten him. Kills: a release not in his row or
     * at another share; his type's box or eyes; the frame's quicker pace kept; a step, an image or a ring still his
     * released; a ring that outlives his release, or its images; and the blows before it forgotten.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 200)
    public static void brujeriaIsGreatAndStill(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zommari his = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 3, 2, 4);
        Zommari ringed = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 11, 2, 3);
        Zommari walled = espada(helper, ModEntities.ZOMMARI.get(), 1, 2, 13);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, ringed, walled));
        ServerPlayer most = joined(helper, GameType.SURVIVAL, 3.5, 6.5);
        ServerPlayer felling = joined(helper, GameType.SURVIVAL, 3.5, 10.5);
        helper.assertTrue(!ZommariImageTests.lands(his, ZommariImageTests.blow(most))
                && ZommariImageTests.images(his).size() == 1, "sealed, he left no image for a blow");

        double pace = his.getAttributeValue(Attributes.MOVEMENT_SPEED);
        float whole = his.getMaxHealth(), share = Zommari.ROW.healthShare(NamedEspada.RELEASED);
        his.setHealth(whole * 0.5F + 1.0F);
        helper.assertTrue(strike(his, most, 60.0F) && his.form() == NamedEspada.RELEASED
                        && Math.abs(his.getMaxHealth() - whole * share) < 1.0E-3 && his.getHealth() == his.getMaxHealth()
                        && GrimmjowReleaseTests.called(most, "arrancar_blade.bleach.brujeria") == 1
                        && said(TestPlayers.chat(most), his.line("still")) == 1,
                "brought to half he is in form " + his.form() + " at " + his.getHealth() + " of " + his.getMaxHealth()
                        + ", or his call or his line was not heard once");
        AaronieroTests.stands(helper, his, Zommari.RELEASED_WIDTH, Zommari.RELEASED_HEIGHT, Zommari.RELEASED_EYES,
                "released");
        HollowPlayerTests.assertClose(helper, his.getAttributeValue(Attributes.MOVEMENT_SPEED) / pace, 0.4,
                "his pace, as a share of his sealed");

        // He hunts it, but it is not in the level, so no blow of his meets it.
        Player foe = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER,
                helper.absoluteVec(new Vec3(11.5, 2.0, 8.5)), new ArrayList<>());
        WrappedGoal ring = ringed.goalSelector.getAvailableGoals().stream()
                .filter(goal -> goal.getGoal() instanceof GemelosGoal).findFirst().orElseThrow();
        ringed.setTarget(foe);
        helper.assertTrue(ring.canUse(), "sealed, he would not begin a ring");
        // His AI on for this alone, as his step needs it; his wait a second, so that it is over with his hold.
        ringed.setNoAi(false);
        KidoTests.withConfig(BleachConfig.ZOMMARI_GEMELOS_SECONDS, 1, ring::start);
        ringed.setNoAi(true);
        helper.assertTrue(ringed.windingUp() && ZommariImageTests.images(ringed).size() == 4, "he laid no ring");
        ringed.release(0);
        helper.assertTrue(ringed.isReleased() && !ringed.windingUp() && !ring.isRunning(), "released, he winds up on");
        // Sealed he is 0.6 wide: 0.3 from a block's face, he touches it.
        for (int z = 11; z < 15; z++) {
            ZommariImageTests.stone(helper, 0, z, Blocks.STONE);
        }
        walled.setPos(helper.absoluteVec(new Vec3(1.3, 2.0, 13.0)));

        Vec3 stood = his.position();
        helper.startSequence().thenIdle(NamedEspada.RELEASE_TICKS + 1).thenExecute(() -> {
            boolean landed = ZommariImageTests.lands(his, ZommariImageTests.blow(felling));
            his.setNoAi(false);
            boolean stepped = his.sonido(felling.position().subtract(stood), 4.0, 3.0);
            his.setNoAi(true);
            // Counted whoever's they are: an image knows no released owner.
            helper.assertTrue(landed && !stepped && his.position().equals(stood)
                            && level.getEntitiesOfClass(SonidoImage.class, helper.getBounds()).isEmpty(),
                    "released, a blow missed him, he stepped to " + his.position() + " from " + stood + ", or images stand");
            helper.assertTrue(ringed.mayArt(foe) && !ring.canUse(), "released, he would begin a ring");
            walled.release(0);
            AaronieroTests.stands(helper, walled, 1.8, 3.5, 3.1, "released by a wall");
            helper.assertTrue(level.noCollision(walled, walled.getBoundingBox().deflate(1.0E-5))
                    && Negacion.mayHold(walled), "released by a wall he stands in it at " + walled.position()
                    + ", or no light may lift him");
            helper.assertTrue(fell(his, ZommariImageTests.blow(felling)) && his.isBeaten()
                    && Math.abs(his.getHealth() - whole * share * 0.1F) < 1.0E-3
                    && DangaiTests.earned(most, Milestones.ZOMMARI) && DangaiTests.earned(felling, Milestones.ZOMMARI),
                    "felled at " + his.getHealth() + " he is beaten " + his.isBeaten()
                            + ", or a soul has not his advancement");
        }).thenSucceed();
    }
}
