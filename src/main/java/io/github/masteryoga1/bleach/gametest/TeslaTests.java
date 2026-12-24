package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CajaNegacion;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.Tesla;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcEvents;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.QuincyEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Tesla, the man at Nnoitra's shoulder: his coming and his going, what he is left out of, and whom he fights. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TeslaTests extends NamedEspadaSupport {
    private TeslaTests() {
    }

    /**
     * Test T1. Nnoitra brings one Tesla, none at a health of 0, who has none of a Número's marks and follows him. A
     * Número there takes an arrival's room, steps, fires, may be lifted or shut away, kneels, and pays its killer in
     * training, by arrow and by blow, reiryoku, slain, kills, experience and cloth; he does none of it. Felled, he is not
     * brought again. Another's goes at his fall, and a third's with his kept body, though the next stands there with its
     * UUID. Kills: each of those exclusions left out; a second; one again; an owner by his UUID.
     */
    @GameTest(template = "field", batch = "tesla", timeoutTicks = 400)
    public static void teslaComesOnceAndGoesWithHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(Entity[]::new)));
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 3, 2, 3);
        Nnoitra beaten = espada(helper, ModEntities.NNOITRA.get(), 3, 2, 8);
        int room = ArrancarNpcEvents.aliveCount(level.getServer());
        ArrancarNpc numero = NamedEspadaTests.numero(helper, 8, 2, 3);
        made.addAll(List.of(his, beaten, numero));
        Vec3 at = his.position().add(1.0, 0.0, 0.0);
        KidoTests.withConfig(BleachConfig.NNOITRA_TESLA_HEALTH, 0.0,
                () -> helper.assertTrue(his.bring(level, at) == null, "he came at a health of 0"));
        Tesla tesla = his.bring(level, at);
        helper.assertTrue(tesla != null && his.bring(level, at) == null
                && ArrancarNpcEvents.aliveCount(level.getServer()) == room + 1, "he never came, came twice or took room");
        helper.assertTrue(tesla.getHealth() == 80.0F && tesla.getAttributeValue(Attributes.ATTACK_DAMAGE) == 4.0
                && tesla.getArmorValue() == 0 && tesla.tattooNumber() == 0 && tesla.holePlace() + tesla.remnantShape() == -2
                && tesla.getName().equals(tesla.getType().getDescription()), "he was made wrong: " + tesla);
        Player seated = NamedEspadaTests.espada(helper, new Vec3(8.5, 2.0, 1.0));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 14.5, 8.5);
        his.moveTo(helper.absoluteVec(new Vec3(13.5, 2.0, 12.5)));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(tesla.distanceTo(his) < 6.0F, "he did not follow him"))
                .thenExecute(() -> KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_UNIFORM_DROP_CHANCE, 1.0, () -> {
                    SoulData data = SoulLogic.get(soul);
                    tesla.setLeader(null); // Nobody kneels while his leader lives.
                    for (ArrancarNpc npc : List.of(tesla, numero)) {
                        boolean plain = npc == numero;
                        npc.setNoAi(false);
                        npc.setYHeadRot(0.0F);
                        helper.assertTrue(npc.sonido(new Vec3(-1, 0, 0), 3.0, 1.0) == plain && npc.fireBala(his) == plain
                                && Negacion.targetRefusal(seated, npc) == (plain ? null : Negacion.Refusal.BUSY)
                                && CajaNegacion.refusal(seated, npc, 0L) == (plain ? null : CajaNegacion.Refusal.BUSY)
                                && NamedEspadaTests.beat(npc, seated) && npc.isYielding() == plain, "wrong for " + npc);
                        QuincyEvents.onArrowLanded(soul, npc, false);
                        for (int i = 0; i < 60 && npc.isAlive(); i++) {
                            npc.invulnerableTime = 0;
                            npc.hurt(soul.damageSources().playerAttack(soul), 5.0F);
                        }
                        helper.assertTrue(!npc.isAlive() && data.xp(Stat.HAKUDA) > 0 == plain
                                && data.xp(Stat.REIATSU_CONTROL) > 0 == plain
                                && data.maxReiryoku() > STRIKER == plain && data.hunt().slain() > 0 == plain
                                && soul.getStats().getValue(Stats.CUSTOM, Stats.MOB_KILLS) > 0 == plain
                                && soul.totalExperience > 0 == plain && level.getEntitiesOfClass(ItemEntity.class,
                                npc.getBoundingBox().inflate(1.0)).isEmpty() != plain, "lived, or paid wrong: " + npc);
                    }
                    Nnoitra kept = keptBody(helper, made, ModEntities.NNOITRA.get(), "nnoitra", 3, 13);
                    Tesla second = beaten.bring(level, at), third = kept.bring(level, at);
                    helper.assertTrue(fell(beaten, soul.damageSources().playerAttack(soul)), "Nnoitra never fell");
                    kept.discard();
                    keptBody(helper, made, ModEntities.NNOITRA.get(), "nnoitra", 8, 13);
                    List.of(second, third).forEach(Tesla::tick); // Now, as a kept body stays a second at most here.
                    helper.assertTrue(second.isRemoved() && third.isRemoved(), "one stayed on");
                })).thenWaitUntil(() -> helper.assertTrue(tesla.isRemoved(), "felled, he still lies there"))
                .thenExecute(() -> helper.assertTrue(his.bring(level, at) == null, "felled, he came again")).thenSucceed();
    }

    /**
     * Test T2. While Nnoitra fights one soul, Tesla has no foe. Another strikes him and is struck back; the first soul, by
     * its side, and a husk never are, until, no longer struck, he lets it go. A seated Espada strikes him in vain until
     * his master may fight it. Kills: {@code canAttack} left to his kind; a blow that takes in more than one; his master's
     * leave left out, or his memory never spent.
     */
    @GameTest(template = "field", batch = "tesla", timeoutTicks = 400)
    public static void teslaFightsOnlyWhoStruckHim(GameTestHelper helper) {
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 3, 2, 3);
        Husk husk = MenosTests.husk(helper, 7, 9);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, husk));
        ServerPlayer foe = joined(helper, GameType.SURVIVAL, 6.5, 8.5);
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 7.5, 8.5);
        Tesla tesla = his.bring(helper.getLevel(), his.position().add(1.0, 0.0, 0.0));
        his.setTarget(foe);
        // Past the souls' first 60 ticks, in which nothing harms them.
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(foe.tickCount > 60 && striker.tickCount > 60, "soon"))
                .thenExecute(() -> helper.assertTrue(tesla.getTarget() == null && his.canAttack(foe)
                        && NamedEspadaTests.beat(tesla, striker), "he took up his master's fight, or no blow reached him"))
                .thenWaitUntil(() -> helper.assertTrue(striker.getLastHurtByMob() == tesla, "he never struck back"))
                .thenWaitUntil(() -> {
                    striker.setHealth(striker.getMaxHealth());
                    // A blow's time stays after its memory is spent.
                    helper.assertTrue(foe.getLastHurtByMobTimestamp() + husk.getLastHurtByMobTimestamp() == 0, "another too");
                    helper.assertTrue(tesla.getTarget() == null, "he holds to his foe");
                }).thenExecute(() -> {
                    Player seated = NamedEspadaTests.espada(helper, new Vec3(5.5, 2.0, 5.5));
                    helper.assertTrue(NamedEspadaTests.beat(tesla, seated) && !tesla.canAttack(seated), "his master may not");
                    his.setLastHurtByMob(seated);
                    helper.assertTrue(tesla.canAttack(seated), "he may not fight whom his master may");
                }).thenSucceed();
    }
}
