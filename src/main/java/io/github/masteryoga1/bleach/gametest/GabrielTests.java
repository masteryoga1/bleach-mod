package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BlackRainGoal;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.SoulCopy;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Szayelaporro's Gabriel: that he comes back through a copy of his, once, and what that copy's end is to him. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GabrielTests extends NamedEspadaSupport {
    private static final String ID = "szayelaporro";

    private GabrielTests() {
    }

    /** A copy of this soul, his, so many blocks to his side. */
    private static SoulCopy copy(Szayelaporro his, ServerPlayer soul, double aside) {
        return SoulCopy.of(his, soul, his.position().add(aside, 0.0, 0.0));
    }

    /**
     * Test E1. With only another's copies about him he falls at the blow, and so does one with his own at the key off. Held
     * by a Bakudō, his rain begun, he does not: the rain ends, he says that line alone, and the nearer of his two copies
     * glows. Until his time no hand, push, foe, Cero, Bakudō or blow finds him, where each did, and that copy, with free will
     * and its own time nearly up, neither walks nor goes. Then he stands in its place at 0.3 of his health, it is gone, and
     * at the next blow of that kind he falls, his other copy standing. Kills: any copy, or the farther; the key not asked; a
     * way left to find him; a count in his AI's step; the copy's clock or legs left on; another share or place; twice.
     */
    @GameTest(template = "field", batch = "gabriel", timeoutTicks = 200)
    public static void heComesBackOnceThroughACopy(GameTestHelper helper) {
        Szayelaporro body = espadaWithGoals(helper, ModEntities.SZAYELAPORRO.get(), 8, 2, 8),
                bare = espada(helper, ModEntities.SZAYELAPORRO.get(), 3, 2, 12),
                off = espada(helper, ModEntities.SZAYELAPORRO.get(), 13, 2, 12);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, bare, off));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.5, 3.5);
        DamageSource blow = soul.damageSources().playerAttack(soul);
        SoulCopy far = QuincyTests.still(copy(body, soul, -4.0)), near = copy(body, soul, 2.0);
        copy(off, soul, 1.0);
        helper.assertTrue(fell(bare, blow) && bare.isBeaten(), "with no copy of his own he did not fall");
        KidoTests.withConfig(BleachConfig.SZAYELAPORRO_GABRIEL, false,
                () -> helper.assertTrue(fell(off, blow) && off.isBeaten(), "with szayelaporro_gabriel off he did not fall"));

        near.tickCount = BleachConfig.SZAYELAPORRO_COPY_SECONDS.getDefault() * 20 - 20;
        Vec3 at = near.position();
        body.release(0);
        Supplier<List<Boolean>> finds = () -> List.of(body.isPickable(), body.isPushable(), soul.canAttack(body),
                CeroBeam.mayStrike(soul, body), KidoLogic.mayBind(soul, body), !body.isInvulnerableTo(blow));
        helper.assertFalse(finds.get().contains(false), "before it he is found by " + finds.get());
        var rain = body.goalSelector.getAvailableGoals().stream().filter(goal -> goal.getGoal() instanceof BlackRainGoal)
                .findFirst().orElseThrow();
        rain.start();
        body.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 200));
        Runnable within = () -> helper.assertTrue(!body.isBeaten() && !finds.get().contains(true)
                && !strike(body, soul, FELLING) && Math.abs(body.getHealth() - body.floor()) < 1.0E-3 && near.isAlive()
                && near.glows() && !far.glows() && near.position().distanceTo(at) < 0.1, "he is beaten " + body.isBeaten()
                + " at " + body.getHealth() + ", found by " + finds.get() + ", or his copy is " + near + ", not at " + at);
        helper.assertTrue(rain.isRunning() && fell(body, blow) && !rain.isRunning(), "no blow landed, or his rain goes on");
        within.run();
        helper.assertTrue(said(TestPlayers.chat(soul), body.line("gabriel")) == 1
                && said(TestPlayers.chat(soul), body.line("taunt")) == 0, "his line was not said once, or his taunt was");
        helper.startSequence().thenIdle(BleachConfig.SZAYELAPORRO_GABRIEL_TICKS.getDefault() - 2).thenExecute(within)
                .thenIdle(4).thenExecute(() -> helper.assertTrue(near.isRemoved() && body.position().distanceTo(at) < 0.1
                && Math.abs(body.getHealth() - body.getMaxHealth() * 0.3F) < 1.0E-3 && !finds.get().contains(false)
                && far.isAlive() && fell(body, blow) && body.isBeaten(), "he is at " + body.position() + ", not " + at
                + ", with " + body.getHealth() + ", found by " + finds.get() + ", or did not fall the second time"))
                .thenSucceed();
    }

    /**
     * Test E2. His kept body, gone into a copy, has paid nobody. A third soul cuts that copy down, and as he next ticks he
     * falls, once: all three souls have beaten him, earned it and gained, he is away his days, and his seat is the first's,
     * whose harm is over the second's last blow but under twice it. In a copy that only goes he falls too; discarded or
     * killed by a command he does not, no soul gains, and that copy goes. All in one tick, on the server's ledger and roster,
     * both put back. Kills: that blow's harm noted twice, or never; the cutter left out; the pay as he goes in, twice or not
     * at all; a copy's end with no blow that frees him; a copy that outlives him.
     */
    @GameTest(template = "field", batch = "gabriel_fall")
    public static void aCopyCutDownEndsHim(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger ledger = BossLedger.get(server);
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        ledger.reset(ID);
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            ledger.reset(ID);
            souls.forEach(ArrancarRoster.get(server)::remove);
            sweep(helper, made.toArray(new Entity[0]));
        });
        seatAbove(server, Szayelaporro.ROW, souls);
        List<ServerPlayer> three = new ArrayList<>();
        for (double x = 3.5; x < 10.0; x += 3.0) {
            ServerPlayer soul = joined(helper, GameType.SURVIVAL, x, 3.5);
            soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR,
                    ArrancarRank.espadaMinMaxReiryoku() + 100.0F));
            souls.add(soul.getUUID());
            three.add(soul);
        }
        ServerPlayer most = three.get(0), last = three.get(1), cuts = three.get(2);
        Szayelaporro body = keptBody(helper, made, ModEntities.SZAYELAPORRO.get(), ID, 8, 8);
        // Not on a 20th tick of his, which would take the kept body from a world that is not Hueco Mundo.
        body.tickCount = 1;
        body.release(0);
        helper.assertTrue(strike(body, most, 60.0F), "no blow lands on him");
        float harm = body.getMaxHealth() - body.getHealth();
        body.setHealth(body.floor() + harm * 0.75F);
        SoulCopy cut = copy(body, cuts, 2.0);
        long now = BossLedger.now(server);
        helper.assertTrue(strike(body, last, FELLING) && body.bodiless() && ledger.mayCome(ID, now) && three.stream()
                .noneMatch(soul -> DangaiTests.earned(soul, Milestones.SZAYELAPORRO) || soul.totalExperience > 0),
                "he is beaten " + body.isBeaten() + ", or a soul was paid as he went into his copy");
        helper.assertTrue(cut.hurt(cuts.damageSources().playerAttack(cuts), 100.0F) && !cut.isAlive(), "it was not cut down");
        body.tick();
        body.tick();
        int gained = BleachConfig.get(Szayelaporro.ROW.numbers().xp());
        helper.assertTrue(body.isBeaten() && !body.bodiless() && gained > 0 && ledger.beatenBy(ID).equals(Set.of(
                most.getUUID(), last.getUUID(), cuts.getUUID())) && three.stream().allMatch(soul -> soul.totalExperience
                == gained && DangaiTests.earned(soul, Milestones.SZAYELAPORRO)) && ledger.waitLeft(ID, now)
                == BleachConfig.get(BleachConfig.SZAYELAPORRO_RETURN_DAYS) * BossLedger.TICKS_PER_DAY
                && said(TestPlayers.chat(most), body.line("fall")) == 1, "he is beaten " + body.isBeaten() + " by "
                + ledger.beatenBy(ID) + ", away " + ledger.waitLeft(ID, now) + " ticks, or a soul has not gained " + gained);
        helper.assertTrue(three.stream().map(soul -> ArrancarRank.of(SoulLogic.get(soul)).seat() == 8).toList()
                .equals(List.of(true, false, false)), "his seat is not the soul's who did him " + harm + " harm");

        for (int end = 0; end < 3; end++) {
            Szayelaporro next = espada(helper, ModEntities.SZAYELAPORRO.get(), 8, 2, 12);
            made.add(next);
            SoulCopy its = copy(next, most, 2.0);
            int before = most.totalExperience;
            helper.assertTrue(fell(next, most.damageSources().playerAttack(most)) && next.bodiless(), "he fell at the blow");
            List.<Runnable>of(its::discard, next::discard, next::kill).get(end).run();
            (end == 0 ? next : its).tick();
            if (end == 2) {
                // The killed body ticks on as it dies, its copy gone.
                next.tick();
            }
            helper.assertTrue(next.isBeaten() == (end == 0) && most.totalExperience > before == (end == 0) && its.isRemoved(),
                    "at end " + end + " he is beaten " + next.isBeaten() + ", or a soul gained wrongly, or his copy stands");
        }
        helper.succeed();
    }
}
