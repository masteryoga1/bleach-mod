package io.github.masteryoga1.bleach.gametest;

import java.util.ArrayList;
import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Orihime;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.OrihimeKeeper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of Orihime in her cell: her shield, when she gives it, and her keeper. Of the cell itself, {@link FraccionTests}. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class OrihimeTests extends NamedEspadaSupport {
    private OrihimeTests() {
    }

    /** A soul hurt, poisoned, spent and with a worn blade in hand, two blocks from her. */
    private static ServerPlayer hurt(GameTestHelper helper) {
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.5, 6.5);
        SoulLogic.get(soul).setMaxReiryoku(200.0F);
        SoulLogic.get(soul).setReiryoku(10.0F);
        soul.setHealth(5.0F);
        soul.addEffect(new MobEffectInstance(MobEffects.POISON, 2000));
        soul.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 2000));
        ItemStack worn = new ItemStack(Items.IRON_SWORD);
        worn.setDamageValue(100);
        soul.setItemInHand(InteractionHand.MAIN_HAND, worn);
        return soul;
    }

    private static Orihime orihime(GameTestHelper helper, List<Entity> made) {
        Orihime her = helper.spawn(ModEntities.ORIHIME.get(), new Vec3(8.5, 2.0, 8.5));
        made.add(her);
        return her;
    }

    /** Test OR1. Her shield, once over, leaves a soul whole, only what ailed it gone; and not a second time that day. */
    @GameTest(template = "field", batch = "former_espada", timeoutTicks = 400)
    public static void sheRejectsWhatBefellIt(GameTestHelper helper) {
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        Orihime her = orihime(helper, made);
        ServerPlayer soul = hurt(helper);
        SoulData data = SoulLogic.get(soul);
        helper.assertTrue(her.interact(soul, InteractionHand.MAIN_HAND).consumesAction() && her.rejects(), "asked, she does nothing");
        for (int i = 1; i < Orihime.REJECTS; i++) {
            her.tick();
        }
        helper.assertTrue(her.rejects() && soul.getHealth() < soul.getMaxHealth(), "she is done too soon");
        her.tick();
        helper.assertTrue(!her.rejects() && soul.getHealth() == soul.getMaxHealth() && data.reiryoku() == data.maxReiryoku()
                && !soul.hasEffect(MobEffects.POISON) && soul.hasEffect(MobEffects.MOVEMENT_SPEED) && !soul.getMainHandItem().isDamaged(),
                "it has " + soul.getHealth() + " health, " + data.reiryoku() + " reiryoku, " + soul.getActiveEffects() + " and "
                        + soul.getMainHandItem().getDamageValue() + " wear");
        helper.assertTrue(DangaiTests.earned(soul, "orihime"), "there is no advancement for it");
        soul.setHealth(5.0F);
        her.asked(soul);
        helper.assertTrue(!her.rejects(), "she does it twice in a day");
        soul.setData(SoulAttachments.ORIHIME, 0L);
        her.asked(soul);
        helper.assertTrue(her.rejects(), "she does not do it again another day");
        helper.succeed();
    }

    /** Test OR2. A soul that walks off breaks her shield and has lost nothing by it; one with nothing to heal gets none. */
    @GameTest(template = "field", batch = "former_espada", timeoutTicks = 400)
    public static void itBreaksWhenTheSoulLeaves(GameTestHelper helper) {
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        Orihime her = orihime(helper, made);
        ServerPlayer soul = hurt(helper);
        her.asked(soul);
        her.tick();
        Vec3 near = soul.position();
        soul.setPos(her.position().add(Orihime.NEAR + 0.5, 0.0, 0.0));
        her.tick();
        helper.assertTrue(!her.rejects() && soul.getHealth() == 5.0F && soul.getData(SoulAttachments.ORIHIME) == 0L,
                "it left, and she still holds it, or has healed it, or will not again");
        soul.setPos(near);
        soul.removeAllEffects();
        soul.setHealth(soul.getMaxHealth());
        SoulLogic.get(soul).setReiryoku(200.0F);
        soul.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        her.asked(soul);
        helper.assertTrue(!her.rejects(), "she heals one who is whole");
        helper.succeed();
    }

    /** Test OR3. While Loly or Menoly stands at her post, and only then, she sends a soul away. */
    @GameTest(template = "field", batch = "former_espada", timeoutTicks = 400)
    public static void notWhileTheyWatch(GameTestHelper helper) {
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        Orihime her = orihime(helper, made);
        ServerPlayer soul = hurt(helper);
        made.add(espada(helper, ModEntities.LOLY.get(), 3, 2, 3));
        helper.assertTrue(!OrihimeKeeper.watched(helper.getLevel()), "one that was summoned counts");
        for (EspadaKeeper keeper : List.of(EspadaKeeper.LOLY, EspadaKeeper.MENOLY)) {
            NamedEspada warden = keptBody(helper, made, keeper.type(), keeper.id(), 12, 12);
            her.asked(soul);
            helper.assertTrue(OrihimeKeeper.watched(helper.getLevel()) && !her.rejects(), "she heals under " + keeper.id() + "'s eyes");
            warden.discard();
        }
        her.asked(soul);
        helper.assertTrue(her.rejects(), "with nobody about she does not");
        helper.succeed();
    }

    /** Test OR4. Her keeper sets her down on a floor and nowhere else, puts her back, and has only one of her. */
    @GameTest(template = "field", batch = "former_espada", timeoutTicks = 400)
    public static void sheIsKeptInHerCell(GameTestHelper helper) {
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        Vec3 post = helper.absoluteVec(new Vec3(8.5, 4.0, 8.5));
        FormerEspadaTests.onShownField(helper, () -> {
            helper.assertTrue(OrihimeKeeper.keep(helper.getLevel(), post) == null, "she stands on nothing");
            helper.setBlock(new BlockPos(8, 3, 8), Blocks.STONE);
            Orihime her = OrihimeKeeper.keep(helper.getLevel(), post);
            helper.assertTrue(her != null && her.position().equals(post), "she is not there");
            made.add(her);
            her.setPos(post.add(3.0, 0.0, 0.0));
            helper.assertTrue(OrihimeKeeper.keep(helper.getLevel(), post) == her && her.position().equals(post), "she is not put back");
            helper.setBlock(new BlockPos(8, 3, 8), Blocks.AIR);
            helper.assertTrue(OrihimeKeeper.keep(helper.getLevel(), post) == null && her.isRemoved(), "she hangs in the air");
            helper.succeed();
        });
    }
}
