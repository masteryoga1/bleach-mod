package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.SonidoImage;
import io.github.masteryoga1.bleach.entity.Zommari;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the images Zommari leaves ({@link SonidoImage}): the blow that finds one, and that it is nobody. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ZommariImageTests extends NamedEspadaSupport {
    private static final float BLOW = 20.0F;
    /** Too little reiryoku for a Human to see spirits. */
    private static final float UNAWARE = 10.0F;
    /** Longer than any of these tests: an image of this life goes for another reason. */
    private static final int LONG = 1000;

    private ZommariImageTests() {
    }

    /**
     * Test Z4. A blow by hand finds an image where he stood, turned as he was, and him whole, two blocks behind whoever
     * struck and turned to them; the next lands, as does one 25 ticks on, the image gone by then; at 32 one finds an image
     * again. Felled then by another, he credits nothing to the soul whose blows all missed. A second of him, ready all the
     * while, with stone behind the striker and at his right: a blow lands with his arms bound, held or gathering a Cero, and
     * an arrow's lands; an unaware soul's draws no image; one more lands with his left shut too, and with that open he steps
     * there. Kills: the wait never asked, never over or a Privaron Espada's 40; an image with no step, or at his new place;
     * a miss noted as harm; an arrow or the unaware given one; each of those clauses; a step past a striker alone, or aside
     * to his right alone.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 100)
    public static void aBlowFindsHisImage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zommari his = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 3, 2, 4);
        Zommari shut = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 11, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, shut));
        GrimmjowKitTests.face(his, 0.0F);
        GrimmjowKitTests.face(shut, 0.0F);
        // Each two blocks before him, as he faces south.
        ServerPlayer missing = joined(helper, GameType.SURVIVAL, 3.5, 6.5);
        Vec3 before = helper.absoluteVec(new Vec3(11.5, 2.0, 6.5));
        Player near = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, before, new ArrayList<>());
        Player unaware = soul(level, GameType.SURVIVAL, SoulState.HUMAN, UNAWARE, before, new ArrayList<>());

        Vec3 stood = his.position();
        helper.assertTrue(!lands(his, blow(missing)) && his.getHealth() == his.getMaxHealth(), "the first blow landed");
        List<SonidoImage> left = images(his);
        helper.assertTrue(left.size() == 1 && left.get(0).position().equals(stood) && left.get(0).getYRot() == 0.0F,
                "he stood at " + stood + " and left " + left);
        Vec3 past = his.position().subtract(missing.position());
        helper.assertTrue(Math.abs(past.z - 2.0) < 0.1 && Math.abs(past.x) < 0.1
                && Math.abs(Mth.wrapDegrees(his.yBodyRot - 180.0F)) < 1.0F && his.getYRot() == his.yBodyRot,
                "he stands " + past + " from whoever struck, facing " + his.yBodyRot);
        helper.assertTrue(lands(his, blow(near)) && images(his).size() == 1, "he stepped twice in one breath");

        Vec3 kept = shut.position();
        stone(helper, 11, 7, Blocks.STONE);
        stone(helper, 9, 4, Blocks.STONE);
        for (Holder<MobEffect> bind : List.<Holder<MobEffect>>of(ModEffects.BAKUDO_BOUND, ModEffects.BAKUDO_HELD)) {
            shut.addEffect(new MobEffectInstance(bind, 100));
            helper.assertTrue(lands(shut, blow(near)), "bound by " + bind.getRegisteredName() + " he was not struck");
            shut.removeEffect(bind);
        }
        WrappedGoal cero = shut.goalSelector.getAvailableGoals().stream().filter(goal -> goal.getPriority() == 1)
                .toList().get(1);
        cero.start();
        helper.assertTrue(shut.chargingBeam() != null && lands(shut, blow(near)), "gathering a Cero he was not struck");
        cero.stop();
        helper.assertTrue(shut.chargingBeam() == null && lands(shut, level.damageSources()
                .arrow(new Arrow(EntityType.ARROW, level), near)), "his Cero gathers on, or an arrow found no one");
        helper.assertFalse(lands(shut, blow(unaware)), "the unaware struck him");
        stone(helper, 13, 4, Blocks.STONE);
        helper.assertTrue(lands(shut, blow(near)) && shut.position().equals(kept) && images(shut).isEmpty(),
                "with nowhere to step he was not struck, or he had stepped before: " + shut.position().subtract(kept));
        stone(helper, 13, 4, Blocks.AIR);
        helper.assertTrue(!lands(shut, blow(near)) && shut.getX() - kept.x > 2.0 && images(shut).size() == 1,
                "with only his left open he stepped " + shut.position().subtract(kept));

        helper.startSequence().thenIdle(25).thenExecute(() -> helper.assertTrue(images(his).isEmpty()
                && lands(his, blow(near)), "25 ticks on his image stands, or he stepped again")).thenIdle(7)
                .thenExecute(() -> {
                    helper.assertTrue(!lands(his, blow(missing)) && images(his).size() == 1, "at 32 ticks a blow found him");
                    helper.assertTrue(fell(his, blow(near)) && his.isBeaten()
                            && !DangaiTests.earned(missing, Milestones.ZOMMARI), "a blow that missed him was credited");
                }).thenSucceed();
    }

    /**
     * Test Z5. An image is a spirit's thing with no body, never saved or summoned: a Cero, its cone and a Kidō's aim pass
     * it and find him, and an unaware hand passes it. A soul's hand bursts it, for no training, growth or drop, and so does
     * an arrow in flight. One goes with its 20 ticks, and long ones with their owner's fall, release and discard, while
     * another stands on. Kills: one made a creature, or left out of the spirits; an unaware hand's; a hand or an arrow that
     * finds nothing; and each of its ends left out, but for his fall, which his release now comes before.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 100)
    public static void anImageIsNobody(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zommari his = espada(helper, ModEntities.ZOMMARI.get(), 8, 2, 8);
        Zommari fallen = espada(helper, ModEntities.ZOMMARI.get(), 2, 2, 13);
        Zommari gone = espada(helper, ModEntities.ZOMMARI.get(), 5, 2, 13);
        Grimmjow released = espada(helper, ModEntities.GRIMMJOW.get(), 13, 2, 13);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, fallen, gone, released));
        Vec3 from = helper.absoluteVec(new Vec3(8.5, 2.0, 3.5)), between = his.position().add(0.0, 0.0, -2.0);
        Player soul = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, from, new ArrayList<>());
        GrimmjowKitTests.face(soul, 0.0F);

        SonidoImage struck = SonidoImage.leave(his, between, 0.0F, LONG);
        EntityType<?> type = struck.getType();
        helper.assertTrue(type.is(SoulLogic.SPIRITS) && !type.canSerialize() && !type.canSummon(),
                "an image is no spirit, or is saved or summoned");
        Vec3 eye = soul.getEyePosition(), south = new Vec3(0.0, 0.0, 1.0);
        CeroBeam.Shot shot = CeroBeam.fire(level, soul, null, eye, south,
                new CeroBeam.Spec(10.0F, 8.0, 0.5F, 0.0F, 0.0F, 0, 0.0F, 0xFFFFFF, 0, 0, false));
        KidoSpell sai = KidoTests.spells(helper).getOrThrow(KidoSpell.SAI);
        helper.assertTrue(shot.struck().equals(List.of(his)) && his.getHealth() < his.getMaxHealth()
                && CeroBeam.inCone(level, soul, eye, south, 8.0, 60.0F).equals(List.of(his))
                && KidoEvents.aim(soul, sai, body -> true).target() == his, "his image kept an art from him: " + shot);
        soul(level, GameType.SURVIVAL, SoulState.HUMAN, UNAWARE, from, new ArrayList<>()).attack(struck);
        helper.assertFalse(struck.isRemoved(), "a Cero or an unaware hand burst his image");
        int trained = SoulLogic.get(soul).xp(Stat.HAKUDA);
        float grown = SoulLogic.get(soul).maxReiryoku(), health = his.getHealth();
        soul.attack(struck);
        helper.assertTrue(struck.isRemoved() && SoulLogic.get(soul).xp(Stat.HAKUDA) == trained && SoulLogic.get(soul)
                .maxReiryoku() == grown && his.getHealth() == health && level.getEntities(struck, struck.getBoundingBox()
                .inflate(1.0)).isEmpty(), "a hand did not burst his image, or it was a gain");

        SonidoImage shotAt = SonidoImage.leave(his, between, 0.0F, LONG);
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        arrow.setOwner(soul);
        arrow.moveTo(between.add(0.0, 1.0, -1.5));
        arrow.setDeltaMovement(south);
        level.addFreshEntity(arrow);
        Vec3 aside = his.position().add(3.0, 0.0, 0.0);
        SonidoImage brief = SonidoImage.leave(his, aside, 0.0F, 20), lasting = SonidoImage.leave(his, aside, 0.0F, LONG);
        List<SonidoImage> others = Stream.of(fallen, released, gone)
                .map(each -> SonidoImage.leave(each, each.position(), 0.0F, LONG)).toList();
        helper.assertTrue(others.stream().allMatch(image -> image.owner() != null) && fell(fallen, blow(soul)),
                "an image does not know him, or the blow did not fell him");
        released.release(0);
        gone.discard();
        helper.startSequence().thenIdle(4).thenExecute(() -> helper.assertTrue(shotAt.isRemoved() && arrow.isRemoved()
                        && others.stream().allMatch(image -> image.isRemoved()), "an arrow passed his image, or one outlived"
                        + " his fall, his release or him: " + others)).thenIdle(14)
                .thenExecute(() -> helper.assertFalse(brief.isRemoved(), "an image went before its 20 ticks")).thenIdle(4)
                .thenExecute(() -> helper.assertTrue(brief.isRemoved() && !lasting.isRemoved(),
                        "an image outstayed its 20 ticks, or a longer one went with it")).thenSucceed();
    }

    /** Whether a blow of this source lands on him, his AI on for it alone, and no dodge rolled after it. */
    static boolean lands(Zommari his, DamageSource source) {
        boolean[] landed = new boolean[1];
        float before = his.getHealth();
        his.setNoAi(false);
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_SONIDO_DODGE_CHANCE, 0.0,
                () -> landed[0] = strike(his, source, BLOW));
        his.setNoAi(true);
        return landed[0] && his.getHealth() < before;
    }

    /** This soul's own blow, with its bare hand. */
    static DamageSource blow(Player soul) {
        return soul.damageSources().playerAttack(soul);
    }

    /** His images about him. */
    static List<SonidoImage> images(Zommari his) {
        return his.level().getEntitiesOfClass(SonidoImage.class, his.getBoundingBox().inflate(8.0),
                image -> image.owner() == his);
    }

    /** Sets this block on a column of the field, a man's height of it. */
    static void stone(GameTestHelper helper, int x, int z, Block block) {
        helper.setBlock(new BlockPos(x, 2, z), block);
        helper.setBlock(new BlockPos(x, 3, z), block);
    }
}
