package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.AspectRecord;
import io.github.masteryoga1.bleach.soul.EspadaRecord;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.MenosEvolution;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SegundaEtapa;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for an Arrancar's second release ({@link SegundaEtapa}): what it asks, the blow that wakes it, what it gives and
 * drains, calling it again, how it ends, and its saved record. The players are mocks, as in {@link ArrancarTests}.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SegundaTests {
    private static final Vec3 ROOM = new Vec3(1.5, 1.0, 1.5);

    private SegundaTests() {
    }

    /** A released Vasto Lorde-born mock with 1000 reiryoku, that has held these seats and fought so many minutes released. */
    private static Player released(GameTestHelper helper, int minutes, int... seats) {
        Player player = ArrancarTests.arrancar(helper, HollowTier.VASTO_LORDE, 1000.0F, ROOM);
        SoulData data = SoulLogic.get(player);
        for (int seat : seats) {
            SegundaEtapa.hold(player, data, seat);
        }
        SegundaEtapa.fight(player, data, minutes);
        ResurreccionEvents.Result result = ResurreccionEvents.release(player, data, HollowPlayerTests.now(helper));
        helper.assertTrue(result == ResurreccionEvents.Result.RELEASED, "the Resurrección gave " + result);
        return player;
    }

    private static DamageSource blow(GameTestHelper helper) {
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 1, 1);
        return helper.getLevel().damageSources().mobAttack(zombie);
    }

    @GameTest(template = "empty")
    public static void theLastBlowWakesTheSecondRelease(GameTestHelper helper) {
        int asked = BleachConfig.get(BleachConfig.SEGUNDA_FOUGHT_MINUTES);
        Player player = released(helper, asked, 6);
        SoulData data = SoulLogic.get(player);
        helper.assertTrue(SegundaEtapa.ripe(data), "a seat held and " + asked + " minutes fought are not enough");
        // A blow that leaves it most of its health does its harm and wakes nothing.
        DamageSource blow = blow(helper);
        player.hurt(blow, 10.0F);
        helper.assertTrue(player.getHealth() < 80.0F && !SegundaEtapa.in(data), "a light blow left " + player.getHealth());
        data.setReiryoku(200.0F);
        player.invulnerableTime = 0;
        player.hurt(blow, 10_000.0F);
        helper.assertTrue(player.isAlive() && SegundaEtapa.in(data) && SegundaEtapa.awake(data),
                "the last blow woke nothing, and left " + player.getHealth());
        // 20 of its own, and half as much again as the 60 of its Resurrección.
        HollowPlayerTests.assertClose(helper, player.getMaxHealth(), 110.0, "the maximum health in the second release");
        HollowPlayerTests.assertClose(helper, player.getHealth(), 110.0, "the health it woke with");
        HollowPlayerTests.assertClose(helper, data.maxReiryoku(), 1100.0, "the maximum reiryoku it woke with");
        HollowPlayerTests.assertClose(helper, data.reiryoku(), 1100.0, "the reiryoku it woke with");
        HollowPlayerTests.assertClose(helper, ArrancarLogic.speedBonus(data), 0.45, "its pace");
        HollowPlayerTests.assertClose(helper, ArrancarLogic.damageMultiplier(data), 1.85, "its blows");
        HollowPlayerTests.assertClose(helper, ArrancarLogic.ceroMultiplier(data), 1.5, "its Cero");
        helper.assertTrue(player.mayFly(), "it cannot fly");
        int look = HollowPlayerLogic.hollowLook(data, HollowPlayerTests.now(helper));
        helper.assertTrue((look & HollowPlayerLogic.LOOK_SEGUNDA) != 0 && (look & HollowPlayerLogic.LOOK_RESURRECCION) != 0,
                "its look is " + look);
        // Only once: the next last blow is the last.
        player.invulnerableTime = 0;
        player.hurt(blow, 10_000.0F);
        helper.assertFalse(player.isAlive(), "it was spared twice");
        helper.assertFalse(SegundaEtapa.in(data) || ArrancarLogic.released(data) || player.mayFly(),
                "death left it released");
        helper.succeed();
    }

    /**
     * Whoever has more health than a Human wakes from its death with all of it, not with a Human's 20. Only told of its
     * respawn: a real one would build Las Noches in the middle of other tests.
     */
    @GameTest(template = "empty")
    public static void oneWakesFromDeathWhole(GameTestHelper helper) {
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, ROOM);
        SoulData data = SoulLogic.get(soul);
        SoulLogic.initialize(data);
        ArrancarEvents.become(soul, data, HollowTier.ADJUCHAS, false);
        soul.setHealth(20.0F);
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(soul, false));
        helper.assertTrue(soul.getMaxHealth() > 20.0F && soul.getHealth() == soul.getMaxHealth(),
                "it woke with " + soul.getHealth() + " of " + soul.getMaxHealth());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingWakesBeforeItsTime(GameTestHelper helper) {
        int asked = BleachConfig.get(BleachConfig.SEGUNDA_FOUGHT_MINUTES);
        DamageSource blow = blow(helper);
        for (Player player : List.of(released(helper, asked), released(helper, asked - 1, 6))) {
            SoulData data = SoulLogic.get(player);
            helper.assertFalse(SegundaEtapa.ripe(data), "it is ripe with " + SegundaEtapa.record(data));
            player.hurt(blow, 10_000.0F);
            helper.assertTrue(!player.isAlive() && !SegundaEtapa.awake(data), "it woke with " + SegundaEtapa.record(data));
        }
        // Sealed, it is no Resurrección's; and what comes from no one, or ends all, wakes nothing.
        Player sealed = released(helper, asked, 6);
        ResurreccionEvents.seal(sealed, SoulLogic.get(sealed), HollowPlayerTests.now(helper));
        sealed.hurt(blow, 10_000.0F);
        helper.assertTrue(!sealed.isAlive() && !SegundaEtapa.awake(SoulLogic.get(sealed)), "it woke sealed");
        for (DamageSource source : List.of(helper.getLevel().damageSources().lava(),
                helper.getLevel().damageSources().fellOutOfWorld())) {
            Player player = released(helper, asked, 6);
            player.hurt(source, 10_000.0F);
            helper.assertTrue(!player.isAlive() && !SegundaEtapa.awake(SoulLogic.get(player)),
                    "it woke of " + source.getMsgId());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void itIsCalledAgainAndEndsWithTheFirst(GameTestHelper helper) {
        Player player = released(helper, 0, 6);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        helper.assertTrue(SegundaEtapa.press(player, data, now) == SegundaEtapa.Result.ASLEEP && !SegundaEtapa.in(data),
                "it came before it had woken");
        SegundaEtapa.enter(player, data);
        helper.assertTrue(SegundaEtapa.press(player, data, now) == SegundaEtapa.Result.ALREADY, "there was a third release");
        float drain = ArrancarLogic.releaseDrainPerTick(data);
        // 0.5% of 1100 a second, eased by three tenths, and twice that.
        HollowPlayerTests.assertClose(helper, drain, 1100.0 * 0.005 * 0.7 * 2.0 / 20.0, "its drain a tick");
        player.getAbilities().flying = true;
        ResurreccionEvents.seal(player, data, now);
        long ready = SegundaEtapa.record(data).segundaReadyAt();
        helper.assertTrue(!SegundaEtapa.in(data) && !player.mayFly() && !player.getAbilities().flying
                && ready == now + BleachConfig.get(BleachConfig.SEGUNDA_COOLDOWN_SECONDS) * 20L,
                "the seal left " + SegundaEtapa.record(data));
        HollowPlayerTests.assertClose(helper, player.getMaxHealth(), 40.0, "the sealed maximum health");

        // Sealed in the air, it is owed one soft landing.
        helper.assertTrue(SegundaEtapa.record(data).landing(), "it is owed no landing");
        LivingFallEvent fall = NeoForge.EVENT_BUS.post(new LivingFallEvent(player, 40.0F, 1.0F));
        helper.assertTrue(fall.getDamageMultiplier() == 0.0F && !SegundaEtapa.record(data).landing(),
                "the landing did harm, or is owed still");
        fall = NeoForge.EVENT_BUS.post(new LivingFallEvent(player, 40.0F, 1.0F));
        helper.assertTrue(fall.getDamageMultiplier() == 1.0F, "a second fall was soft too");

        data.setHollow(data.hollow().withArrancar(data.hollow().arrancar().withReleaseReadyAt(HollowProgress.NEVER)));
        data.setReiryoku(data.maxReiryoku());
        ResurreccionEvents.release(player, data, now);
        helper.assertTrue(SegundaEtapa.press(player, data, ready - 1L) == SegundaEtapa.Result.COOLDOWN, "it did not wait");
        data.setReiryoku(329.0F);
        helper.assertTrue(SegundaEtapa.press(player, data, ready) == SegundaEtapa.Result.TOO_WEAK, "329 of 1100 were enough");
        data.setReiryoku(1100.0F);
        player.setHealth(30.0F);
        helper.assertTrue(SegundaEtapa.press(player, data, ready) == SegundaEtapa.Result.CALLED && SegundaEtapa.in(data),
                "it did not come again");
        HollowPlayerTests.assertClose(helper, data.reiryoku(), 935.0, "the reiryoku after it was called");
        HollowPlayerTests.assertClose(helper, player.getHealth(), 60.0, "the health, with what it adds");
        HollowPlayerTests.assertClose(helper, data.maxReiryoku(), 1100.0, "the maximum reiryoku, which grows but once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyFightingReleasedCounts(GameTestHelper helper) {
        Player player = released(helper, 0, 6);
        SoulData data = SoulLogic.get(player);
        ArrancarTests.tickBody(helper, player, 40);
        helper.assertTrue(SegundaEtapa.record(data).foughtTicks() == 0L, "standing about counted");
        float idle = ArrancarLogic.releaseDrainPerTick(data);
        player.hurt(blow(helper), 5.0F);
        ArrancarTests.tickBody(helper, player, 45);
        helper.assertTrue(SegundaEtapa.record(data).foughtTicks() == 40L,
                "45 ticks of a fight count as " + SegundaEtapa.record(data).foughtTicks());
        SegundaEtapa.fight(player, data, BleachConfig.get(BleachConfig.SEGUNDA_FOUGHT_MINUTES));
        HollowPlayerTests.assertClose(helper, ArrancarLogic.releaseDrainPerTick(data), idle * 0.7, "the drain once all is fought");
        ResurreccionEvents.seal(player, data, HollowPlayerTests.now(helper));
        SegundaEtapa.fight(player, data, 0);
        ArrancarTests.tickBody(helper, player, 45);
        helper.assertTrue(SegundaEtapa.record(data).foughtTicks() == 0L, "fighting sealed counted");
        // Its ticks counted it among the world's Vasto Lorde, whose places another test asks for.
        MenosEvolution.VastoLordes.get(helper.getLevel().getServer()).remove(player.getUUID());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theSeatsHeldAreKept(GameTestHelper helper) {
        // A save from before the record: a Privaron, 103, that held the Tres's seat.
        Player player = ArrancarTests.arrancar(helper, HollowTier.VASTO_LORDE, 2000.0F, ROOM);
        SoulData data = SoulLogic.get(player);
        EspadaRecord record = EspadaRecord.NONE.holding(new ArrancarRank(12, 103)).holding(new ArrancarRank(12, 100))
                .holding(new ArrancarRank(12, 6)).holding(new ArrancarRank(12, 6)).holding(new ArrancarRank(12, 0));
        helper.assertTrue(record.seats().equals(List.of(3, 6, 10)), "the seats held are " + record.seats());

        // A seat on a roster is noted at once, and stays when it is lost.
        ArrancarRoster roster = ArrancarRankTests.roster();
        long now = HollowPlayerTests.now(helper);
        int seat = ArrancarRoster.keep(player, data, roster, now).seat();
        helper.assertTrue(seat > 0 && SegundaEtapa.record(data).seats().equals(List.of(seat)),
                "seated " + seat + ", it has held " + SegundaEtapa.record(data).seats());

        HollowProgress.Arrancar arrancar = data.hollow().arrancar().withEspada(record.withFoughtTicks(77L).withSegunda(true)
                .withSegundaReadyAt(900L).withLanding(true));
        CompoundTag saved = (CompoundTag) HollowProgress.Arrancar.CODEC.encodeStart(NbtOps.INSTANCE, arrancar).getOrThrow();
        HollowProgress.Arrancar loaded = HollowProgress.Arrancar.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(loaded.equals(arrancar), "the record came back as " + loaded);
        saved.remove("espada");
        helper.assertTrue(HollowProgress.Arrancar.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().espada()
                .equals(EspadaRecord.NONE), "an old save has come somewhere");
        helper.assertTrue(new EspadaRecord(List.of(11, 4, 0, 4, 1), -5L, false, 0L, false, AspectRecord.NONE)
                .equals(new EspadaRecord(List.of(1, 4), 0L, false, 0L, false, AspectRecord.NONE)), "what is no seat was kept");
        helper.succeed();
    }
}
