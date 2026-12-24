package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.LanzaGoal;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Ulquiorra's Lanza del Relámpago: where it falls, on whom, and what has him let it go. Its goal is run by hand,
 * all in one of the world's ticks. The soul he marks is not in the level, so it is a husk that shows its harm.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class LanzaTests extends NamedEspadaSupport {
    /** The ticks from the first of it to the one it falls on. */
    private static final int TICKS = 50;

    private LanzaTests() {
    }

    /** Him in his Segunda Etapa, still, at the west of the field, at this soul, this husk the last to have struck him. */
    private static Ulquiorra his(GameTestHelper helper, int z, Player foe, Husk near) {
        Ulquiorra his = DiveTests.his(helper, 1, z, foe, near);
        his.setNoAi(true);
        his.release(0);
        his.release(0);
        return his;
    }

    /**
     * Whether it strikes this husk, which stands with the soul he marks as he begins and is this far from there half way,
     * the soul walking off all the while: not before its last tick, and then for 18 less its armour, thrown nowhere.
     */
    private static boolean meets(GameTestHelper helper, Ulquiorra his, Player foe, Husk near, Vec3 there, Vec3 off) {
        Goal lanza = YammyFistTests.goal(his, LanzaGoal.class);
        near.setHealth(near.getMaxHealth());
        near.invulnerableTime = 0;
        near.setDeltaMovement(Vec3.ZERO);
        for (int tick = 0; tick < TICKS; tick++) {
            foe.setPos(there.add(0.1 * tick, 0.0, 0.0));
            near.setPos(tick < TICKS / 2 ? there : there.add(off));
            if (tick == 0) {
                lanza.start();
            }
            helper.assertTrue(his.winds() == Ulquiorra.LANCE && his.raisesArms() && near.getHealth() == near.getMaxHealth(),
                    "on tick " + tick + " he shows " + his.winds() + ", or it struck before it fell");
            lanza.tick();
        }
        float lost = near.getMaxHealth() - near.getHealth();
        DamageSource source = near.getLastDamageSource();
        helper.assertTrue(!his.windingUp() && near.getDeltaMovement().equals(Vec3.ZERO) && (lost == 0.0F
                || lost > 17.0F && lost <= 18.0F && source != null && source.is(LanzaGoal.DAMAGE)),
                "one " + off + " off lost " + lost + " and flies " + near.getDeltaMovement() + ", or he holds it yet");
        return lost > 0.0F;
    }

    /**
     * Test L1. The whole ring, 5 about where the soul he marks stands, is on the floor on the first tick and through all 50,
     * with three notes, though that soul walks off. A husk who stood in its middle and is 4.8 off as it falls is struck, not
     * one 5.3 off, nor one 3 off behind dirt; nor one in the middle with dirt, or the Dankū of a soul of 4,000, across its
     * way, and that Dankū stands. That of a soul of 2,000 shatters, and it is struck. So is one 4.8 off with a shield up that
     * would hold a blow of his. No block breaks. Kills: a ring that follows, is another size or comes late; a shield that
     * holds it; stone or a Dankū that does not, or one weighed as a Cero; harm early or everywhere; a block broken.
     */
    @GameTest(template = "field", batch = "ulquiorra", timeoutTicks = 40)
    public static void theLanzaFallsWhereItWasTold(GameTestHelper helper) {
        SekkisekiTests.Restore built = SekkisekiTests.Restore.on(helper);
        Husk near = MenosTests.husk(helper, 9, 8);
        Vec3 there = near.position(), south = new Vec3(0.0, 0.0, 4.8);
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 900.0F, there, new ArrayList<>());
        ServerPlayer seer = joined(helper, GameType.CREATIVE, 1.5, 14.5);
        Ulquiorra his = his(helper, 8, foe, near);
        TestPlayers.watchEffects(seer);
        helper.assertTrue(meets(helper, his, foe, near, there, south), "it spares one 4.8 off, in the ring");
        List<Packet<?>> sent = TestPlayers.takeEffects(seer);
        List<Vec3> ring = GranReyCeroTests.dust(sent);
        helper.assertTrue(ring.size() == 40 + 10 * (TICKS - 1) && new HashSet<>(ring.subList(0, 40)).size() == 40
                        && ring.stream().allMatch(at -> Math.abs(at.subtract(there).horizontalDistance() - 5.0) < 0.05
                        && Math.abs(at.y - there.y - 0.1) < 0.05), "its ring about " + there + " is " + ring);
        helper.assertTrue(GranReyCeroTests.heard(sent, ModSounds.ULQUIORRA_LANZA.get(), SoundSource.HOSTILE).size() == 3,
                "it is not told by three notes");
        helper.assertFalse(meets(helper, his, foe, near, there, new Vec3(0.0, 0.0, -5.3)), "it strikes out of the ring");
        built.fill(11, 2, 7, 11, 5, 9, Blocks.DIRT);
        helper.assertFalse(meets(helper, his, foe, near, there, new Vec3(3.0, 0.0, 0.0)), "it strikes through dirt");
        built.fill(5, 2, 7, 5, 5, 9, Blocks.DIRT);
        helper.assertFalse(meets(helper, his, foe, near, there, Vec3.ZERO), "dirt across its way does not stop it");
        helper.assertTrue(BlockPos.betweenClosedStream(0, 1, 0, 15, 5, 15).filter(at -> !helper.getBlockState(at).isAir())
                .count() == 16 * 16 + 2 * 3 * 4, "it broke a block of the floor or the dirt");
        built.fill(5, 2, 7, 5, 5, 9, Blocks.AIR);
        for (float reiryoku : new float[] {4_000.0F, 2_000.0F}) {
            DankuWall wall = CeroOscurasTests.wall(helper, reiryoku);
            boolean struck = meets(helper, his, foe, near, there, Vec3.ZERO);
            helper.assertTrue(struck == (reiryoku < 3_000.0F) && struck == wall.isRemoved(), "the Dankū of a soul of "
                    + reiryoku + " is gone: " + wall.isRemoved() + ", and one behind it struck: " + struck);
            wall.discard();
        }
        near.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        GrimmjowKitTests.face(near, 180.0F);
        near.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            near.setPos(there.add(south));
            helper.assertTrue(near.isDamageSourceBlocked(his.damageSources().mobAttack(his)), "no shield is up to him");
            helper.assertTrue(meets(helper, his, foe, near, there, south) && near.isBlocking(), "a shield holds it");
            helper.succeed();
        });
    }

    /**
     * Test L2. He may begin in his Segunda Etapa, not in Murciélago, at a foe 8.1 off, not 7 or 7.9, nor at one in sight
     * whose feet a low block hides from his hands. The soul he marked 7.1 off, he goes on; 6 off, half way or on the last
     * tick, he lets it go, with one sound, and nothing falls on who stands where it was told. A husk 3 from another like
     * him ends nothing, and that one's falls. 45 ticks later, when he may begin his other arts, and a third may this one, he
     * may not. Every blow of his is under 20 as the config comes. Kills: no least distance; one in Murciélago; one thrown at
     * stone or at a foe come close; one let go for anybody; a wait that only a throw begins; a harm that fells a whole soul.
     */
    @GameTest(template = "field", batch = "ulquiorra", timeoutTicks = 80)
    public static void heWillNotThrowItCloseBy(GameTestHelper helper) {
        SekkisekiTests.Restore built = SekkisekiTests.Restore.on(helper);
        Husk near = MenosTests.husk(helper, 11, 8);
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 900.0F, near.position(),
                new ArrayList<>());
        ServerPlayer seer = joined(helper, GameType.CREATIVE, 1.5, 14.5);
        Ulquiorra his = DiveTests.his(helper, 1, 8, foe, near);
        his.setNoAi(true);
        Goal lanza = YammyFistTests.goal(his, LanzaGoal.class);
        Vec3 east = new Vec3(1.0, 0.0, 0.0), there = his.position().add(east.scale(10.0));
        double cero = his.ceroSpec().damage();
        his.release(0);
        helper.assertFalse(lanza.canUse(), "in Murciélago he has it");
        his.release(0);
        for (double off : new double[] {7.0, 7.9, 8.1, 10.0}) {
            foe.setPos(his.position().add(east.scale(off)));
            helper.assertTrue(lanza.canUse() == (off > 8.0), "he is wrong at a foe " + off + " off");
        }
        for (Block low : new Block[] {Blocks.DIRT, Blocks.AIR}) {
            built.fill(10, 2, 8, 10, 2, 8, low);
            helper.assertTrue(his.hasLineOfSight(foe) && lanza.canUse() == (low == Blocks.AIR),
                    "he is wrong at a foe behind a low block of " + low);
        }
        TestPlayers.watchEffects(seer);
        for (int close : new int[] {TICKS / 2, TICKS - 1, TICKS}) {
            Ulquiorra who = close == TICKS ? his(helper, 8, foe, near) : his; // He whose wait is asked for throws none.
            Goal goal = YammyFistTests.goal(who, LanzaGoal.class);
            near.setPos(close == TICKS ? his.position().add(east.scale(3.0)) : there);
            for (int tick = 0; tick < TICKS; tick++) {
                foe.setPos(tick == close ? his.position().add(east.scale(6.0)) : tick == close - 1
                        ? his.position().add(east.scale(7.1)) : there);
                if (tick == 0) {
                    goal.start();
                }
                helper.assertTrue(goal.canContinueToUse() == (tick <= close), "on tick " + tick + " he goes on or not, "
                        + "his foe close on " + close);
                goal.tick();
            }
            List<Packet<?>> sent = TestPlayers.takeEffects(seer);
            int gone = GranReyCeroTests.heard(sent, ModSounds.ULQUIORRA_LANZA_LET_GO.get(), SoundSource.HOSTILE).size();
            int fell = GranReyCeroTests.heard(sent, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE).size();
            helper.assertTrue(!who.windingUp() && gone == (close == TICKS ? 0 : 1) && fell == 1 - gone
                    && near.getHealth() == near.getMaxHealth(), "his foe close on tick " + close + ", he let it go " + gone
                    + " times, it fell " + fell + ", and one is left at " + near.getHealth());
        }
        helper.runAfterDelay(45, () -> {
            Ulquiorra fresh = his(helper, 8, foe, near);
            his.setOnGround(true);
            foe.setPos(there);
            helper.assertTrue(his.mayArt(foe) && YammyFistTests.goal(fresh, LanzaGoal.class).canUse() && !lanza.canUse(),
                    "his wait was not spent");
            // Asked now, for the blade in his hand counts only once he has ticked.
            for (double harm : new double[] {cero, his.ceroSpec().damage(), his.getAttributeValue(Attributes.ATTACK_DAMAGE),
                    BleachConfig.ULQUIORRA_DIVE_DAMAGE.getDefault(), BleachConfig.ULQUIORRA_TAIL_DAMAGE.getDefault(),
                    BleachConfig.ULQUIORRA_LANZA_DAMAGE.getDefault()}) {
                helper.assertTrue(harm > 0.0 && harm < 20.0, "a blow of his does " + harm);
            }
            helper.succeed();
        });
    }
}
