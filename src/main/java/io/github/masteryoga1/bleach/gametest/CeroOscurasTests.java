package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Cero Oscuras, which Ulquiorra fires released in his Cero's place: what it is, and what stops it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class CeroOscurasTests extends NamedEspadaSupport {
    private CeroOscurasTests() {
    }

    /** Him with his goals, still, looking this way, at this foe; all of it and every beam taken away as the test ends. */
    private static Ulquiorra his(GameTestHelper helper, int x, int z, float yaw, Husk... foes) {
        Ulquiorra his = espadaWithGoals(helper, ModEntities.ULQUIORRA.get(), x, 2, z);
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            sweep(helper, his);
            sweep(helper, foes);
            for (Class<? extends Entity> kind : List.of(CeroBeam.class, DankuWall.class)) {
                helper.getLevel().getEntitiesOfClass(kind, helper.getBounds()).forEach(Entity::discard);
            }
        });
        GrimmjowKitTests.face(his, yaw);
        his.setTarget(foes[0]);
        return his;
    }

    /** The goal of his Cero, the second of those at its priority. */
    private static WrappedGoal cero(Ulquiorra his) {
        return his.goalSelector.getAvailableGoals().stream().filter(goal -> goal.getPriority() == 1).toList().get(1);
    }

    /** The beam his Cero's goal gathers now, let go at once at the foe he fights, made whole for it. */
    private static CeroBeam fires(Ulquiorra his) {
        his.getTarget().setHealth(his.getTarget().getMaxHealth());
        his.getTarget().invulnerableTime = 0;
        WrappedGoal cero = cero(his);
        cero.start();
        CeroBeam beam = his.chargingBeam();
        beam.fireNow();
        cero.stop();
        return beam;
    }

    /** Whether his next Cero waits this many seconds from now, and no more than its own two over them. */
    private static boolean waits(Ulquiorra his, int seconds) {
        long wait = his.ceroReadyAt() - his.level().getGameTime() - seconds * 20L;
        return wait >= 0L && wait <= ArrancarNpc.CERO_JITTER_TICKS;
    }

    /**
     * Test O1. Sealed his Cero is a Cero, green, hot at heart, gathered in 24 ticks, 9 seconds from the next. Released it is
     * a harm of its own, 19 by default, in another green about a black heart, half as wide again and 48 long, gathered in 40
     * ticks with its aim locked for 12, 14 seconds from the next; every row's own colour and a Menos's red keep a hot heart.
     * Struck as it gathers he goes on. Let go, it does all its harm to a foe on its line and none to one whose box begins 1.6
     * off it, and leaves the soft dirt behind them whole; fired again it reaches one a little nearer, where the sealed one
     * would not, and not the first foe behind the dirt. A soul who sees spirits is sent one fall of black dust as he releases
     * and one sound of its own as it gathers. Kills: a black Cero sealed; his released one a plain Cero, or green;
     * everybody's gone black; the wait left at 9; another width; a gather lost to a blow; a block broken; no shower, or
     * more than one packet of it; no sound of its own.
     */
    @GameTest(template = "field", batch = "ulquiorra")
    public static void releasedHisCeroIsBlack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Husk foe = MenosTests.husk(helper, 3, 9), beside = MenosTests.husk(helper, 5, 8);
        Ulquiorra his = his(helper, 3, 2, 0.0F, foe, beside);
        BlockPos.betweenClosed(1, 2, 12, 6, 5, 12).forEach(at -> helper.setBlock(at, Blocks.DIRT));
        ServerPlayer seer = joined(helper, GameType.CREATIVE, 14.5, 1.5);

        WrappedGoal cero = cero(his);
        cero.start();
        CeroBeam green = his.chargingBeam();
        cero.stop();
        CeroBeam.Spec sealed = green.spec();
        his.onCeroFired(null);
        helper.assertTrue(green.kind() == CeroBeam.Kind.CERO && sealed.colour() == 0x5CF08C && sealed.chargeTicks() == 24
                        && sealed.breaksBlocks() && waits(his, 9) && CeroBeam.core(sealed.colour()) == CeroBeam.HOT_CORE,
                "sealed he gathers " + sealed + " as " + green.kind() + ", and waits till " + his.ceroReadyAt());

        TestPlayers.watchEffects(seer);
        his.release(0);
        List<Packet<?>> sent = TestPlayers.takeEffects(seer);
        helper.assertTrue(sent.stream().filter(packet -> packet instanceof ClientboundLevelParticlesPacket motes
                        && motes.getParticle().getType() == ParticleTypes.FALLING_DUST).count() == 1,
                "his release sent a soul who sees it " + sent.size() + " looks and sounds, and not one fall of dust");
        cero.start();
        CeroBeam black = his.chargingBeam();
        CeroBeam.Spec spec = black.spec();
        his.keepHand(level.getGameTime());
        List<Vec3> heard = GranReyCeroTests.heard(TestPlayers.takeEffects(seer), ModSounds.ULQUIORRA_OSCURAS.get(),
                SoundSource.HOSTILE);
        helper.assertTrue(heard.size() == 1 && his.winds() == Ulquiorra.FINGER, "it gathers unheard, or not at his finger");
        helper.assertTrue(black.kind().damage() == Ulquiorra.OSCURAS_DAMAGE && Math.abs(spec.damage() - 19.0F) < 1.0E-3
                        && spec.radius() == 1.2F && sealed.radius() == 0.8F && spec.range() == 48.0
                        && spec.chargeTicks() == 40 && spec.aimLockTicks() == 12 && !spec.breaksBlocks(),
                "released he gathers " + spec + " as " + black.kind());
        List<Integer> hot = new ArrayList<>(List.of(CeroBeam.MENOS_RED));
        NamedEspada.rows().forEach(row -> hot.add(row.look().bladeColour()));
        helper.assertTrue(spec.colour() != sealed.colour() && (CeroBeam.core(spec.colour()) & 0xE0E0E0) == 0
                        && hot.stream().allMatch(colour -> CeroBeam.core(colour) == CeroBeam.HOT_CORE),
                "his edge is " + Integer.toHexString(spec.colour()) + ", or a heart is not hot in one of " + hot);

        Player striker = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, 900.0F, his.position().add(0.0, 0.0, -1.5),
                new ArrayList<>());
        helper.assertTrue(strike(his, striker, 20.0F), "no blow lands on him as it gathers");
        black.tick();
        // After the blow, which made its striker the last to hurt him: so that his Cero may strike this one too.
        his.setLastHurtByMob(beside);
        helper.assertTrue(black.isCharging() && CeroBeam.mayStrike(his, beside), "a blow lost him his Cero");
        black.fireNow();
        CeroBeam.Shot shot = black.lastShot();
        helper.assertTrue(shot.struck().equals(List.of(foe)) && foe.getHealth() < foe.getMaxHealth() - 18.0F
                        && foe.getLastDamageSource().is(Ulquiorra.OSCURAS_DAMAGE)
                        && beside.getHealth() == beside.getMaxHealth(),
                "it struck " + shot.struck() + ", and left his foe at " + foe.getHealth());
        helper.assertTrue(shot.hitBlock() && shot.blocksBroken() == 0 && waits(his, 14),
                "it broke " + shot.blocksBroken() + " blocks, and the next waits till " + his.ceroReadyAt());
        foe.setHealth(foe.getMaxHealth());
        foe.invulnerableTime = 0;
        foe.moveTo(helper.absoluteVec(new Vec3(3.4, 2.0, 14.0)));
        beside.moveTo(helper.absoluteVec(new Vec3(4.9, 2.0, 8.5)));
        List<LivingEntity> again = CeroBeam.fire(level, his, null, shot.from(), shot.to().subtract(shot.from()), spec,
                black.kind()).struck();
        helper.assertTrue(again.equals(List.of(beside)) && foe.getHealth() == foe.getMaxHealth(),
                "fired again it struck " + again + ", and left the foe behind the dirt at " + foe.getHealth());
        helper.succeed();
    }

    /**
     * Test O2. A Dankū weighs it, by its shooter's 2,400, as a Gran Rey Cero, twice a Cero. The wall of a soul of 2,000 holds
     * his sealed Cero and stands; released he shatters it and strikes the foe behind. That of one of 4,000 holds the black
     * one. Kills: the weight of a plain Cero, or of a Hadō, for it; and a black Cero that no wall holds.
     */
    @GameTest(template = "field", batch = "ulquiorra")
    public static void aDankuWeighsItAsTheGreatOne(GameTestHelper helper) {
        Husk foe = MenosTests.husk(helper, 9, 8);
        Ulquiorra his = his(helper, 1, 8, -90.0F, foe);
        // Stone behind his foe, so that what passes it ends in the field.
        BlockPos.betweenClosed(12, 2, 5, 12, 6, 11).forEach(at -> helper.setBlock(at, Blocks.STONE));
        DankuWall wall = wall(helper, 2_000.0F);
        CeroBeam.Shot green = fires(his).lastShot();
        helper.assertTrue(green.blocked() && green.struck().isEmpty() && wall.standing(), "sealed, at the wall of 2,000: "
                + green);
        his.release(0);
        CeroBeam.Shot black = fires(his).lastShot();
        helper.assertTrue(wall.isRemoved() && !black.blocked() && black.struck().equals(List.of(foe)),
                "released, at the wall of 2,000: " + black);
        wall = wall(helper, 4_000.0F);
        CeroBeam.Shot held = fires(his).lastShot();
        helper.assertTrue(held.blocked() && held.struck().isEmpty() && wall.standing(), "released, at the wall of 4,000: "
                + held);
        helper.succeed();
    }

    /** The Dankū of a Shinigami of this reiryoku, raised at once, 2 blocks before the spot he fires from and across it. */
    private static DankuWall wall(GameTestHelper helper, float maxReiryoku) {
        Player caster = KidoTests.caster(helper, GameType.SURVIVAL, KidoTests.shinigami(maxReiryoku, 36));
        KidoSpell danku = KidoTests.spells(helper).getHolderOrThrow(KidoSpell.DANKU).value();
        DankuWall wall = DankuWall.raise(helper.getLevel(), caster, danku, 1.0F, helper.getLevel().getGameTime());
        helper.assertTrue(wall != null && wall.standing(), "no wall was raised");
        return wall;
    }
}
