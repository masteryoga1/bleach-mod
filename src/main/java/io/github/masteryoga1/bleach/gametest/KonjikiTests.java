package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Konjiki;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BankaiForms;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Konjiki Ashisogi Jizō, by a mock whose ticks, and its own, are given one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class KonjikiTests {
    private KonjikiTests() {
    }

    /** A mock here on the field, looking east, in Ashisogi Jizō's Bankai. */
    private static Player mayuri(GameTestHelper helper, double x, double z) {
        Player mayuri = BankaiArtsTests.wielder(helper, ZanpakutoSpirits.ASHISOGI_JIZO, 1);
        BankaiSpiritTests.stand(helper, mayuri, new Vec3(x, 2.0, z));
        GrimmjowKitTests.face(mayuri, -90.0F);
        return mayuri;
    }

    /** What is out near him once his own tick has run. */
    private static List<Konjiki> out(GameTestHelper helper, Player mayuri) {
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(mayuri));
        return helper.getLevel().getEntitiesOfClass(Konjiki.class, new AABB(mayuri.position(), mayuri.position()).inflate(8.0));
    }

    /** Where it is from him, in tenths of a block: ahead, up and to his right. */
    private static List<Long> from(Player mayuri, Konjiki konjiki) {
        Vec3 way = konjiki.position().subtract(mayuri.position());
        return List.of(Math.round(10.0 * way.x), Math.round(10.0 * way.y), Math.round(10.0 * way.z));
    }

    /**
     * It is up on the ground 4 blocks behind him from his first tick in Bankai, and there is one of it. Nothing harms it. With
     * his blade out of his hand it is gone by its next tick, and is up again once he takes it up; carried off, it is beside
     * him again, and lost much further off, where it would not even tick, another is; there is none in the air; and sealing
     * ends it. Kills: one that is there without a Bankai, or two; one in the air or in him; one that can be killed, is left
     * behind, or stays.
     */
    @GameTest(template = "field")
    public static void itIsOutForAsLongAsHisBankai(GameTestHelper helper) {
        Player mayuri = mayuri(helper, 7.5, 8.0);
        List<Konjiki> first = out(helper, mayuri), again = out(helper, mayuri);
        Konjiki konjiki = first.getFirst();
        List<Object> log = new ArrayList<>(List.of(first.size(), again.equals(first), from(mayuri, konjiki),
                konjiki.hurt(mayuri.damageSources().fellOutOfWorld(), 1000.0F), ModEntities.KONJIKI.get().canSerialize()));
        ItemStack blade = mayuri.getMainHandItem();
        mayuri.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        konjiki.tick();
        log.addAll(List.of(konjiki.isRemoved(), out(helper, mayuri).size()));
        mayuri.setItemInHand(InteractionHand.MAIN_HAND, blade);
        konjiki = out(helper, mayuri).getFirst();
        konjiki.setPos(konjiki.position().add(0.0, 0.0, 25.0));
        konjiki.tick();
        log.addAll(List.of(from(mayuri, konjiki), konjiki.isRemoved()));
        Konjiki lost = konjiki;
        lost.setPos(lost.position().add(0.0, 0.0, 60.0));
        BankaiSpiritTests.stand(helper, mayuri, new Vec3(7.5, 8.0, 8.0));
        mayuri.setOnGround(false);
        log.addAll(List.of(out(helper, mayuri).size(), lost.isRemoved()));
        BankaiSpiritTests.stand(helper, mayuri, new Vec3(7.5, 2.0, 8.0));
        konjiki = out(helper, mayuri).getFirst();
        log.addAll(List.of(from(mayuri, konjiki), lost.isRemoved()));
        mayuri.tickCount += ShikaiEvents.SETTLE_TICKS;
        ShikaiEvents.seal(mayuri);
        konjiki.tick();
        log.addAll(List.of(BankaiForms.inBankai(mayuri, SoulLogic.get(mayuri)), konjiki.isRemoved(), out(helper, mayuri).size()));
        List<Long> behind = List.of(-40L, 0L, 0L);
        helper.assertTrue(log.equals(List.of(1, true, behind, false, false, true, 0, behind, false, 0, false, behind, true, false, true, 0)),
                "Konjiki gave " + log);
        helper.succeed();
    }

    /** Its ticks until it has done one of these harm, or so many are over, and what each has lost then, in tenths. */
    private static List<Integer> stabs(Konjiki konjiki, List<Husk> foes, int most) {
        List<Integer> lost = List.of(0, 0);
        int ticks = 0;
        for (; ticks < most && lost.equals(List.of(0, 0)); ticks++) {
            foes.forEach(foe -> foe.invulnerableTime = 0);
            konjiki.tick();
            lost = foes.stream().map(WhirlTests::lost).toList();
        }
        return List.of(ticks, lost.get(0), lost.get(1));
    }

    /**
     * It goes for nobody till he strikes somebody, and then for that one alone, over a step of two blocks: its blades do 0.3 of
     * a Getsuga Tenshō's base and half again, 11.7 at a maximum of 510, each 30 ticks, and take the legs. Ten seconds after his
     * last blow it comes back to him. Behind stone it cannot climb it is beside him again a second and a half later. Kills: one
     * that hunts by itself, or whoever is nearest; another harm or pace; one that stays with its prey; one that is stuck.
     */
    @GameTest(template = "field")
    public static void itGoesForWhomHeStrikes(GameTestHelper helper) {
        Husk near = WhirlTests.husk(helper, 7.0, 4.0), struck = WhirlTests.husk(helper, 13.0, 8.0);
        for (int z = 0; z < 16; z++) {
            helper.setBlock(9, 2, z, Blocks.STONE);
            helper.setBlock(9, 3, z, Blocks.STONE);
        }
        List<Husk> foes = List.of(near, struck);
        Player mayuri = mayuri(helper, 6.0, 8.0);
        Konjiki konjiki = out(helper, mayuri).getFirst();
        List<Object> log = new ArrayList<>(List.of(stabs(konjiki, foes, 60)));
        mayuri.setLastHurtMob(struck);
        List<Integer> first = stabs(konjiki, foes, 100);
        log.addAll(List.of(first.get(0) > 15 && first.get(0) < 60, first.subList(1, 3), struck.hasEffect(ModEffects.NUMB_LEGS),
                struck.hasEffect(ModEffects.NUMB_ARMS), stabs(konjiki, foes, 100)));
        mayuri.tickCount += 200;
        log.addAll(List.of(stabs(konjiki, foes, 60), konjiki.distanceTo(mayuri) < 6.0F));
        for (int z = 0; z < 16; z++) {
            for (int y = 2; y < 8; y++) {
                helper.setBlock(5, y, z, Blocks.STONE);
            }
        }
        BankaiSpiritTests.stand(helper, mayuri, new Vec3(2.0, 2.0, 12.0));
        int back = 0;
        while (konjiki.getX() > helper.absoluteVec(new Vec3(5.0, 0.0, 0.0)).x && back < 200) {
            konjiki.tick();
            back++;
        }
        log.add(back > 30 && back < 70);
        konjiki.discard();
        List<Integer> none = List.of(60, 0, 0);
        helper.assertTrue(log.equals(List.of(none, true, List.of(0, 117), true, false, List.of(30, 0, 117), none, true, true)),
                "Konjiki gave " + log + " after " + first + " and " + back);
        helper.succeed();
    }

    /**
     * In Bankai the breath leaves Konjiki's mouth, over its wielder's head, goes twice as far and comes to be twice as wide, and
     * does half again the harm, 5.5 each half second: who stands 10 blocks before him and 5 aside, where his own never comes,
     * breathes it, and he does not. With its mouth in stone the breath leaves his blade. Kills: a breath from his hilt, or no
     * greater than his own; one lost in a low roof.
     */
    @GameTest(template = "field")
    public static void itBreathesForHim(GameTestHelper helper) {
        Husk aside = WhirlTests.husk(helper, 14.5, 13.0);
        Player mayuri = mayuri(helper, 5.5, 8.0);
        SoulData data = SoulLogic.get(mayuri);
        Konjiki konjiki = out(helper, mayuri).getFirst();
        List<Object> log = new ArrayList<>(List.of(from(mayuri, konjiki), ShikaiEvents.gather(mayuri)));
        ShikaiEvents.fire(mayuri);
        long now = helper.getLevel().getGameTime();
        int lost = 0, times = 0;
        for (int tick = 1; tick <= 101; tick++) {
            aside.invulnerableTime = 0;
            ShikaiEvents.tickArt(helper.getLevel(), mayuri, data, now + tick);
            int took = WhirlTests.lost(aside);
            lost = Math.max(lost, took);
            times += took > 0 ? 1 : 0;
        }
        BlockPos mouth = helper.relativePos(BlockPos.containing(konjiki.mouth()));
        helper.setBlock(mouth, Blocks.STONE);
        Husk near = WhirlTests.husk(helper, 9.5, 8.0);
        ShikaiEvents.forgetWaits(data);
        data.setReiryoku(data.maxReiryoku());
        log.add(ShikaiEvents.gather(mayuri));
        for (int tick = 1; tick <= 20; tick++) {
            ShikaiEvents.tickArt(helper.getLevel(), mayuri, data, now + tick);
        }
        konjiki.discard();
        log.addAll(List.of(WhirlTests.lost(near) > 0, lost, times > 5, mayuri.getHealth() == mayuri.getMaxHealth()));
        helper.assertTrue(log.equals(List.of(List.of(-40L, 0L, 0L), ShikaiEvents.GatherResult.GATHERING,
                        ShikaiEvents.GatherResult.GATHERING, true, 55, true, true)),
                "its breath gave " + log + " " + times + " times");
        helper.succeed();
    }
}
