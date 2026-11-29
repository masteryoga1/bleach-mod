package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.PanteraDart;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the arts of Grimmjow's release. Each Grimmjow is still, and without free will but where a test asks his
 * goals, which then run only as it calls them; each husk is still, and his to strike only as his foe. Every body, dart
 * and beam a test leaves goes as it ends, passed or failed.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowArtsTests {
    private GrimmjowArtsTests() {
    }

    // ---- Helpers ----

    /** About the test, high over it too. */
    private static AABB about(GameTestHelper helper) {
        return helper.getBounds().inflate(2.0, 24.0, 2.0);
    }

    /** The darts flying about the test. */
    private static List<PanteraDart> darts(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(PanteraDart.class, about(helper));
    }

    /** As the test ends, takes away these bodies as his fall's tests do, and every dart and beam about it. */
    private static void sweepAtEnd(GameTestHelper helper, Entity... bodies) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            GrimmjowFallTests.sweep(helper, bodies);
            for (Class<? extends Entity> kind : List.of(PanteraDart.class, CeroBeam.class)) {
                helper.getLevel().getEntitiesOfClass(kind, about(helper)).forEach(Entity::discard);
            }
        });
    }

    // ---- A1. His Garra de la Pantera's darts ----

    /**
     * Test A1. Four of his darts loosed at a husk 9 blocks south, his foe, fly past a husk on their line that is not,
     * and all strike his foe, once each, through the hurt cooldown each leaves: the dart the blow's direct cause, he
     * its cause and the foe's last hurter. A fifth, loosed over his foe's head, stops at the stone behind it, which
     * stands. A sixth, loosed at his foe by a second Grimmjow who is gone at once, goes with him. 10 ticks on none
     * flies, where a dart lives 15. Kills: the strike filter dropped (the bystander struck), the dart as the cause or
     * he as the direct one, the cooldown kept (one dart's worth), a dart striking twice, one passing or breaking the
     * stone, one flying on once its owner is gone (it flies at tick 2, and its strike passes the band).
     */
    @GameTest(template = "field", timeoutTicks = 30)
    public static void hisDartsPassAllButHisFoeAndStrikeIt(GameTestHelper helper) {
        Grimmjow grimmjow = GrimmjowFallTests.grimmjow(helper, 8, 2, 2);
        // Clear of the other darts' lines: his own passes nearly 3 blocks west of the bystander.
        Grimmjow second = GrimmjowFallTests.grimmjow(helper, 3, 2, 4);
        Husk bystander = MenosTests.husk(helper, 8, 7);
        Husk foe = MenosTests.husk(helper, 8, 11);
        sweepAtEnd(helper, grimmjow, second, bystander, foe);
        SekkisekiTests.Restore.on(helper).fill(6, 1, 13, 10, 5, 13, Blocks.STONE);
        grimmjow.setTarget(foe);
        second.setTarget(foe);
        Vec3 from = grimmjow.position().add(0.0, 1.0, 0.0), at = foe.getBoundingBox().getCenter();
        for (int i = 0; i < 5; i++) {
            Vec3 aim = (i < 4 ? at : at.add(0.0, 2.0, 2.0)).subtract(from);
            helper.assertTrue(PanteraDart.launch(helper.getLevel(), grimmjow, from, aim, 3.0F) != null,
                    "the level refused a dart");
        }
        Vec3 secondFrom = second.position().add(0.0, 1.0, 0.0);
        PanteraDart orphan = PanteraDart.launch(helper.getLevel(), second, secondFrom, at.subtract(secondFrom), 3.0F);
        helper.assertTrue(orphan != null, "the level refused the second Grimmjow's dart");
        second.discard();
        float whole = foe.getHealth();
        helper.startSequence().thenExecuteAfter(2, () -> helper.assertTrue(orphan.isRemoved(),
                "a dart flies on with its owner gone")).thenExecuteAfter(8, () -> {
            // Four darts of 3, each less the 2 percent a husk's armour takes: 11.76, not one, five or more.
            float lost = whole - foe.getHealth();
            helper.assertTrue(lost > 10.0F && lost < 13.0F, "his foe lost " + lost + ", not four darts' worth");
            DamageSource last = foe.getLastDamageSource();
            helper.assertTrue(last != null && last.is(PanteraDart.DAMAGE_TYPE)
                            && last.getDirectEntity() instanceof PanteraDart && last.getEntity() == grimmjow
                            && foe.getLastHurtByMob() == grimmjow,
                    "his foe was last struck by " + last + ", not his dart");
            helper.assertTrue(bystander.getHealth() == bystander.getMaxHealth(),
                    "the husk that is not his foe was struck");
            // The fifth dart meets this block's face, a little under 5 up, by tick 7.
            helper.assertTrue(helper.getBlockState(new BlockPos(8, 4, 13)).is(Blocks.STONE),
                    "the stone the fifth dart met was broken");
            helper.assertTrue(darts(helper).isEmpty(), "a dart still flies, past its foe or the stone");
        }).thenSucceed();
    }
}
