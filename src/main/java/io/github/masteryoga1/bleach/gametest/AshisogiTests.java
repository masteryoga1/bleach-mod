package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Ashisogi;
import io.github.masteryoga1.bleach.soul.HollowCero;
import io.github.masteryoga1.bleach.soul.HollowEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what Ashisogi Jizō cuts and breathes on, by a mock whose ticks are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class AshisogiTests {
    private AshisogiTests() {
    }

    /** Ticks this body has these limbs numb for, 0 for limbs that are not. */
    private static int left(LivingEntity body, Holder<MobEffect> limbs) {
        MobEffectInstance on = body.getEffect(limbs);
        return on == null ? 0 : on.getDuration();
    }

    /** One blow from the west at 1.5 blocks, looking down this steeply: the ticks its legs, its arms and all of it are held for. */
    private static List<Integer> blow(Player his, Husk on, float down, boolean full) {
        his.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(full ? 1024.0 : 4.0);
        his.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6.0);
        his.setPos(on.position().add(-1.5, 0.0, 0.0));
        his.setXRot(down);
        on.invulnerableTime = 0;
        his.attack(on);
        return List.of(left(on, ModEffects.NUMB_LEGS), left(on, ModEffects.NUMB_ARMS), left(on, ModEffects.BAKUDO_HELD));
    }

    /**
     * A full swing takes the arms for 5 seconds from who is looked at level, and the legs from who is looked at low, and the
     * next after both holds the body for 2 and leaves them numb as long; still wary of that, it is numb for 5 again and
     * not held. Neither a hurried blow nor another's Shikai takes any. Numb arms leave a blow of 10 at 6, numb legs half the
     * pace. Kills: any limb from any blow; high and low the other way round; no hold, one at the second cut, one that gives
     * the limbs back at once, or one with no rest.
     */
    @GameTest(template = "field")
    public static void aCutTakesTheLimbItLandsOn(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 8.5, 4.5);
        Player mayuri = WhirlTests.wielder(helper, ZanpakutoSpirits.ASHISOGI_JIZO, 6.5);
        Player kira = WhirlTests.wielder(helper, ZanpakutoSpirits.WABISUKE, 6.5);
        foe.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(10.0);
        foe.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.2);
        List<Object> log = new ArrayList<>(List.of(blow(kira, foe, 0.0F, true), blow(mayuri, foe, 0.0F, false)));
        foe.removeAllEffects();
        log.addAll(List.of(blow(mayuri, foe, 0.0F, true), foe.getAttributeValue(Attributes.ATTACK_DAMAGE),
                blow(mayuri, foe, 50.0F, true), foe.getAttributeValue(Attributes.MOVEMENT_SPEED),
                blow(mayuri, foe, 0.0F, true)));
        foe.removeEffect(ModEffects.BAKUDO_HELD);
        log.addAll(List.of(blow(mayuri, foe, 50.0F, true), blow(mayuri, foe, 0.0F, true), blow(mayuri, foe, 0.0F, true)));
        helper.assertTrue(log.equals(List.of(List.of(0, 0, 0), List.of(0, 0, 0), List.of(0, 100, 0), 6.0, List.of(100, 100, 0), 0.1,
                List.of(40, 40, 40), List.of(100, 40, 0), List.of(100, 100, 0), List.of(100, 100, 0))), "his cuts gave " + log);
        AABB tall = new AABB(4.0, 0.0, -1.0, 6.0, 20.0, 1.0);
        Vec3 eyes = new Vec3(0.0, 1.6, 0.0);
        helper.assertTrue(!Ashisogi.high(eyes, new Vec3(1.0, 1.0, 0.0), tall) && Ashisogi.high(eyes, new Vec3(1.0, 2.0, 0.0), tall)
                && Ashisogi.high(eyes, new Vec3(0.0, 1.0, 0.0), tall) && !Ashisogi.high(eyes, new Vec3(0.0, -1.0, 0.0), tall),
                "what is high on a body of 20 blocks is not above its middle");
        helper.succeed();
    }

    /** What each of these has lost, in tenths, once these ticks after the press have run, as a player's own run them. */
    private static List<Integer> run(GameTestHelper helper, Player mayuri, int first, int last, List<Husk> foes) {
        SoulData data = SoulLogic.get(mayuri);
        long now = helper.getLevel().getGameTime();
        for (int tick = first; tick <= last; tick++) {
            foes.forEach(foe -> foe.invulnerableTime = 0);
            ShikaiEvents.tickArt(helper.getLevel(), mayuri, data, now + tick);
        }
        return foes.stream().map(WhirlTests::lost).toList();
    }

    private static GatherResult press(Player mayuri) {
        SoulLogic.get(mayuri).setReiryoku(SoulLogic.get(mayuri).maxReiryoku());
        GatherResult result = ShikaiEvents.gather(mayuri);
        ShikaiEvents.fire(mayuri);
        return result;
    }

    /**
     * A breath costs 8%, drifts 5 blocks from the mouth and comes to be 3 blocks wide to each side, and chokes all in it each
     * half second for 0.14 of a Getsuga Tenshō's base, 3.65 at a maximum of 510: twice whom it drifts past, nine times in its 5
     * seconds whom it comes to hang about, and nobody behind the wielder or behind a wall. Whoever is numb in it stays so, and
     * nobody goes numb of it. It is gone after its 100 ticks, and the next waits for 160. Kills: another price, harm, pace or
     * width; poison through stone; one that numbs; one that never ends, or is breathed out again at once.
     */
    @GameTest(template = "field")
    public static void poisonHangsWhereItWasBreathed(GameTestHelper helper) {
        Husk near = WhirlTests.husk(helper, 3.5, 8.0), far = WhirlTests.husk(helper, 8.0, 8.5);
        Husk behind = WhirlTests.husk(helper, 0.6, 5.0), walled = WhirlTests.husk(helper, 7.0, 10.4);
        for (int y = 2; y < 7; y++) {
            for (int x = 1; x < 12; x++) {
                helper.setBlock(x, y, 9, Blocks.STONE);
            }
        }
        List<Husk> foes = List.of(near, far, behind, walled);
        Player mayuri = WhirlTests.wielder(helper, ZanpakutoSpirits.ASHISOGI_JIZO, 1.5);
        near.addEffect(new MobEffectInstance(ModEffects.NUMB_LEGS, 30));
        List<Object> log = new ArrayList<>(List.of(press(mayuri),
                Math.round(10.0 * (SoulLogic.get(mayuri).maxReiryoku() - SoulLogic.get(mayuri).reiryoku())), press(mayuri),
                run(helper, mayuri, 1, 9, foes), run(helper, mayuri, 10, 10, foes), left(near, ModEffects.NUMB_LEGS),
                left(near, ModEffects.NUMB_ARMS), run(helper, mayuri, 11, 100, foes), left(far, ModEffects.NUMB_LEGS),
                run(helper, mayuri, 101, 130, foes)));
        GatherResult yes = GatherResult.GATHERING, wait = GatherResult.COOLDOWN;
        helper.assertTrue(log.equals(List.of(yes, 408L, wait, List.of(0, 0, 0, 0), List.of(36, 0, 0, 0), 100, 0,
                List.of(36, 328, 0, 0), 0, List.of(0, 0, 0, 0))), "the poison gave " + log);
        helper.succeed();
    }

    /** Whether a blow of this husk's does him any harm, as things are. */
    private static boolean strikes(Husk foe, Player at) {
        at.invulnerableTime = 0;
        at.setHealth(at.getMaxHealth());
        return at.hurt(foe.damageSources().mobAttack(foe), 4.0F);
    }

    /**
     * Sneaking, he turns to liquid for 3 seconds at 15%, with his poison out or not: 0.27 blocks tall, out of a bind that held
     * his legs. The husk that hunted him loses him and cannot take him up again; no blow or poison harms him, the void still
     * does; he strikes nothing, and the key does nothing. Himself again, he can be struck and can strike, and waits 40 seconds
     * for the next, but not for a breath. Kills: a puddle that can be hurt, bitten or bound, or that cuts; one with no price or
     * wait; a wait of one key for the other.
     */
    @GameTest(template = "field")
    public static void aPuddleIsOutOfReach(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 8.0, 4.5);
        Player mayuri = WhirlTests.wielder(helper, ZanpakutoSpirits.ASHISOGI_JIZO, 6.5);
        SoulData data = SoulLogic.get(mayuri);
        List<Object> log = new ArrayList<>(List.of(press(mayuri), strikes(foe, mayuri)));
        foe.setTarget(mayuri);
        mayuri.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 100));
        mayuri.setShiftKeyDown(true);
        log.addAll(List.of(foe.getTarget() == mayuri, press(mayuri), Math.round(100.0F * data.reiryoku() / data.maxReiryoku()),
                left(mayuri, ModEffects.LIQUID), left(mayuri, ModEffects.BAKUDO_HELD)));
        mayuri.refreshDimensions(); // As its own tick does.
        log.addAll(List.of(Math.round(100.0F * mayuri.getBbHeight()), foe.getTarget() == null));
        foe.setTarget(mayuri);
        mayuri.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        log.addAll(List.of(foe.getTarget() == mayuri, strikes(foe, mayuri), left(mayuri, MobEffects.POISON),
                mayuri.hurt(mayuri.damageSources().fellOutOfWorld(), 1.0F), blow(mayuri, foe, 0.0F, true), WhirlTests.lost(foe),
                press(mayuri), HollowCero.start(mayuri, data, helper.getLevel().getGameTime())));
        mayuri.removeEffect(ModEffects.LIQUID);
        mayuri.refreshDimensions();
        log.addAll(List.of(strikes(foe, mayuri), Math.round(100.0F * mayuri.getBbHeight()), press(mayuri)));
        mayuri.setShiftKeyDown(false);
        ShikaiEvents.forgetWaits(data);
        log.add(press(mayuri)); // The first breath is still out.
        Player nemu = WhirlTests.wielder(helper, ZanpakutoSpirits.ASHISOGI_JIZO, 6.5);
        nemu.setShiftKeyDown(true);
        log.add(press(nemu));
        nemu.removeEffect(ModEffects.LIQUID);
        nemu.setShiftKeyDown(false);
        log.add(press(nemu));
        GatherResult yes = GatherResult.GATHERING, wait = GatherResult.COOLDOWN;
        helper.assertTrue(log.equals(List.of(yes, true, true, yes, 85, 60, 0, 27, true, false, false, 0, true, List.of(0, 0, 0), 0,
                GatherResult.LIQUID, HollowCero.Refusal.LIQUID, true, 180, wait, wait, yes, yes)), "the puddle gave " + log);
        helper.succeed();
    }

    /**
     * A puddle fits under a slab, and he is himself again where he last had the room to lie down: back outside if under the
     * slab he has none, and where he is in a gap of a whole block. Kills: a body left in stone, or one sent back from where it
     * fits.
     */
    @GameTest(template = "field")
    public static void aPuddleIsHimselfAgainWhereHeFits(GameTestHelper helper) {
        Player mayuri = WhirlTests.wielder(helper, ZanpakutoSpirits.ASHISOGI_JIZO, 4.5);
        Vec3 out = mayuri.position();
        List<Object> log = new ArrayList<>();
        for (double gap : List.of(0.5, 1.0)) {
            BlockPos over = BlockPos.containing(out).east(3).above(gap < 1.0 ? 0 : 1);
            helper.getLevel().setBlockAndUpdate(over, Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,
                    gap < 1.0 ? SlabType.TOP : SlabType.BOTTOM));
            Vec3 under = new Vec3(over.getX() + 0.5, out.y, over.getZ() + 0.5);
            mayuri.setPos(out);
            mayuri.addEffect(new MobEffectInstance(ModEffects.LIQUID, 60));
            ModEffects.LIQUID.get().applyEffectTick(mayuri, 0);
            mayuri.refreshDimensions(); // As its own tick does.
            mayuri.setPos(under);
            ModEffects.LIQUID.get().applyEffectTick(mayuri, 0);
            log.add(helper.getLevel().noCollision(mayuri));
            mayuri.removeEffect(ModEffects.LIQUID);
            log.add(mayuri.position().distanceTo(under) < 0.01 ? "under" : mayuri.position().distanceTo(out) < 0.01 ? "out" : "lost");
            helper.getLevel().setBlockAndUpdate(over, Blocks.AIR.defaultBlockState());
        }
        helper.assertTrue(log.equals(List.of(true, "out", true, "under")), "the puddle was himself again " + log);
        helper.succeed();
    }

    /**
     * A Hollow purified while something harmful is at work in it, a potion or a bind, is 2 towards Ashisogi Jizō, and one with
     * something good for it, reeling from a blow to its mask or bowed by reiatsu, none. Kills: any effect, or none asked for.
     */
    @GameTest(template = "field")
    public static void anAilingHollowLeansToIt(GameTestHelper helper) {
        List<Integer> leant = new ArrayList<>();
        for (Consumer<Hollow> done : List.<Consumer<Hollow>>of(
                hollow -> hollow.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100)),
                hollow -> hollow.onMaskStruck(helper.getLevel().getGameTime()), hollow -> SoulLogic.applyPressure(hollow, 1.0E6F),
                hollow -> hollow.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100)),
                hollow -> hollow.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 100)))) {
            Hollow hollow = HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 8, 8);
            done.accept(hollow);
            SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 200.0F);
            Player soul = ZanpakutoTests.mock(helper, data);
            soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
            HollowEvents.onPurified(soul, hollow, soul.getMainHandItem());
            leant.add(data.zanpakuto().affinity(Nature.VENOM));
            hollow.discard();
        }
        helper.assertTrue(leant.equals(List.of(0, 0, 0, 2, 2)), "speed, a struck mask, pressure, weakness and a bind leant it " + leant);
        helper.succeed();
    }
}
