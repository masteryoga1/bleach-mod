package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcEvents;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulData;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the named Espada, Grimmjow first: an Arrancar NPC of a type of his own, and the Número rules that pass him
 * by: the arrival's room he never takes, the ties he never keeps, and the seat and body he holds.
 *
 * <p>Every NPC here is set up at once and checked in the tick it was made: each is spawned without free will and made
 * still, but for the one summoned by the real path, and those made only to read saved data never join the world. Each
 * stands beside a plain Número or Privaron Espada that the same rule does reach, so no test passes because a rule
 * reaches no one. Every creature a test spawns is taken away before it ends, a setting it changes is put back within
 * its tick, and none writes to the Espada ledger or the Arrancar roster.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class NamedEspadaTests {
    /** The Número each rule must still reach beside him; any number would do. */
    private static final int NUMERO = 34;

    private NamedEspadaTests() {
    }

    // ---- Helpers ----

    /** Grimmjow, still and without free will at this spot, set up as a summons sets him up. */
    private static Grimmjow grimmjow(GameTestHelper helper, int x, int y, int z) {
        Grimmjow grimmjow = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.GRIMMJOW.get(), x, y, z));
        grimmjow.setUp(ArrancarRank.NONE, helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        return grimmjow;
    }

    /** A still Arrancar NPC of this rank at this spot, set up to stay until killed. */
    private static ArrancarNpc npc(GameTestHelper helper, ArrancarRank rank, int x, int y, int z) {
        ArrancarNpc npc = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.ARRANCAR.get(), x, y, z));
        npc.setUp(rank, helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        return npc;
    }

    private static ArrancarNpc numero(GameTestHelper helper, int x, int y, int z) {
        return npc(helper, new ArrancarRank(NUMERO, 0), x, y, z);
    }

    private static void discard(ArrancarNpc... npcs) {
        for (ArrancarNpc npc : npcs) {
            if (npc != null && !npc.isRemoved()) {
                npc.discard();
            }
        }
    }

    // ---- What stays his own ----

    /**
     * He takes no arrival's room: an arrival may come where he stands, where it may not beside a Número, and the
     * server's count of Arrancar alive is the same without him, where a Número's going lowers it by one. In a batch of
     * its own, since it reads that count over the whole server.
     */
    @GameTest(template = "field", batch = "named_espada_room")
    public static void heTakesNoArrivalsRoom(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        Grimmjow grimmjow = grimmjow(helper, 3, 2, 3);
        ArrancarNpc numero = numero(helper, 12, 2, 12);
        try {
            // A spacing of 4, so only the creature at the spot counts, and the limit as high as it goes.
            KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_SPACING, 4.0, () -> KidoTests.withConfig(
                    BleachConfig.ARRANCAR_NPC_MAX_ALIVE, 64, () -> {
                        helper.assertTrue(ArrancarNpcEvents.mayArrive(level, grimmjow.position()),
                                "no Arrancar may arrive where Grimmjow stands");
                        helper.assertFalse(ArrancarNpcEvents.mayArrive(level, numero.position()),
                                "an Arrancar may arrive beside a Número, so the spacing was never weighed");
                    }));
            int counted = ArrancarNpcEvents.aliveCount(server);
            grimmjow.discard();
            int without = ArrancarNpcEvents.aliveCount(server);
            numero.discard();
            int after = ArrancarNpcEvents.aliveCount(server);
            helper.assertTrue(without == counted, "Grimmjow took an arrival's room: " + counted + " alive with him, "
                    + without + " without");
            helper.assertTrue(after == without - 1, "a Número took no room: " + without + " alive with it, " + after
                    + " without");
        } finally {
            discard(grimmjow, numero);
        }
        helper.succeed();
    }

    /**
     * He keeps none of a Número's ties: made a resident or given a time to leave, he stays free and stays until killed,
     * and loaded with a leader, a pledge, a time to leave or a residence, he takes none, where a Número takes each.
     */
    @GameTest(template = "field")
    public static void heKeepsNoTies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Grimmjow grimmjow = grimmjow(helper, 3, 2, 3);
        ArrancarNpc numero = numero(helper, 12, 2, 12);
        // Loaded ones are never in the world, so a pledge they load never reaches the Espada ledger.
        Grimmjow loaded = ModEntities.GRIMMJOW.get().create(level);
        ArrancarNpc loadedNumero = ModEntities.ARRANCAR.get().create(level);
        try {
            long soon = level.getGameTime() + 5L;
            for (ArrancarNpc npc : List.of(grimmjow, numero)) {
                npc.makeResident();
                npc.setLeaveAt(soon);
            }
            helper.assertTrue(numero.isResident() && numero.leaveAt() == soon,
                    "a Número was made no resident or given no time to leave, so neither was weighed");
            helper.assertTrue(!grimmjow.isResident() && grimmjow.isPermanent(),
                    "Grimmjow was made a resident, or given a time to leave: " + grimmjow.leaveAt());

            helper.assertTrue(loaded != null && loadedNumero != null, "no Grimmjow or Número could be made");
            UUID leader = UUID.randomUUID();
            CompoundTag ties = new CompoundTag();
            ties.putUUID("Leader", leader);
            ties.putBoolean("Pledged", true);
            ties.putLong("PledgedAt", 1L);
            ties.putLong("LeaveAt", soon);
            loaded.readAdditionalSaveData(ties);
            loadedNumero.readAdditionalSaveData(ties);
            helper.assertTrue(leader.equals(loadedNumero.leaderId()) && loadedNumero.isPledged()
                    && loadedNumero.pledgedAt() == 1L && loadedNumero.leaveAt() == soon,
                    "a Número loaded no leader, pledge, pledge time or time to leave");
            helper.assertTrue(loaded.leaderId() == null && !loaded.isPledged() && loaded.pledgedAt() == 0L
                    && loaded.isPermanent(), "Grimmjow loaded a leader, a pledge, a pledge time or a time to leave: "
                    + loaded.pledgedAt() + ", " + loaded.leaveAt());

            CompoundTag home = new CompoundTag();
            home.putBoolean("Resident", true);
            loaded.readAdditionalSaveData(home);
            loadedNumero.readAdditionalSaveData(home);
            helper.assertTrue(loadedNumero.isResident(), "a Número loaded as no resident");
            helper.assertFalse(loaded.isResident(), "Grimmjow loaded as a resident of Las Noches");
        } finally {
            discard(grimmjow, numero);
        }
        helper.succeed();
    }

    /**
     * He holds the sixth seat with its 6 however he is set up, summoned or loaded, where a plain NPC given it holds the
     * Privaron number; an Adjuchas's origin, 2,000 reiryoku and his own name; a Privaron Espada's armour, blow and pace,
     * and health of his own from the config, full when he is made. Every check is in the tick he was made, since his
     * jacket and blade reach those numbers only once he ticks.
     */
    @GameTest(template = "field")
    public static void heHoldsTheSextaSeatAndABodyOfHisOwn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Grimmjow[] made = new Grimmjow[1];
        // Every rolled origin is a Vasto Lorde here, so only his own row makes him an Adjuchas.
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_PRIVARON.vastoLordeShare(), 1.0,
                () -> made[0] = grimmjow(helper, 3, 2, 3));
        Grimmjow grimmjow = made[0];
        Grimmjow seated = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.GRIMMJOW.get(), 6, 2, 3));
        seated.setUp(new ArrancarRank(0, 4), level.getRandom(), level.getGameTime() + 5L);
        ArrancarNpc privaron = npc(helper, new ArrancarRank(0, 6), 12, 2, 3);
        Grimmjow loaded = ModEntities.GRIMMJOW.get().create(level);
        Grimmjow summoned = null;
        try {
            ArrancarRank sexta = new ArrancarRank(0, 6);
            helper.assertTrue(grimmjow.rank().equals(sexta) && grimmjow.kind() == ArrancarRank.Kind.ESPADA
                    && grimmjow.tattooNumber() == 6, "Grimmjow holds " + grimmjow.rank() + ", tattooed "
                    + grimmjow.tattooNumber());
            helper.assertTrue(privaron.rank().equals(new ArrancarRank(0, 106))
                    && privaron.kind() == ArrancarRank.Kind.PRIVARON,
                    "a plain NPC given the sixth seat holds " + privaron.rank() + ", not Privaron Espada 106");
            helper.assertTrue(seated.rank().equals(sexta) && seated.isPermanent(), "Grimmjow given the fourth seat and a time"
                    + " to leave holds " + seated.rank() + " and leaves at " + seated.leaveAt());
            helper.assertTrue(loaded != null, "no Grimmjow could be made");
            CompoundTag tag = new CompoundTag();
            tag.put("Rank", ArrancarRank.CODEC.encodeStart(NbtOps.INSTANCE, new ArrancarRank(NUMERO, 0)).getOrThrow());
            loaded.readAdditionalSaveData(tag);
            helper.assertTrue(loaded.rank().equals(sexta), "Grimmjow loaded as a Número holds " + loaded.rank());
            // As a summons makes him: EntityType.spawn sets him up through finalizeSpawn (in EntityType.create).
            summoned = ModEntities.GRIMMJOW.get().spawn(level, helper.absolutePos(new BlockPos(9, 2, 3)),
                    MobSpawnType.COMMAND);
            helper.assertTrue(summoned != null, "a summons made no Grimmjow");
            helper.assertTrue(summoned.rank().equals(sexta) && summoned.isPermanent(),
                    "a summoned Grimmjow holds " + summoned.rank() + " and leaves at " + summoned.leaveAt());
            HollowPlayerTests.assertClose(helper, summoned.getHealth(), 400.0, "a summoned Grimmjow's health");

            SoulData soul = grimmjow.soul();
            helper.assertTrue(soul.tier(PowerPath.HOLLOW) == HollowTier.ADJUCHAS.tier() && soul.maxReiryoku() == 2_000.0F,
                    "Grimmjow rose from Hollow tier " + soul.tier(PowerPath.HOLLOW) + " with " + soul.maxReiryoku());
            helper.assertTrue(grimmjow.getName().equals(ModEntities.GRIMMJOW.get().getDescription()),
                    "Grimmjow is called " + grimmjow.getName().getString());
            helper.assertTrue(ArrancarNpcLogic.numbers(ArrancarRank.Kind.ESPADA) == BleachConfig.ARRANCAR_NPC_PRIVARON,
                    "a named Espada's numbers are not a Privaron Espada's");
            for (Holder<Attribute> attribute : List.of(Attributes.ARMOR, Attributes.ATTACK_DAMAGE,
                    Attributes.MOVEMENT_SPEED)) {
                helper.assertTrue(grimmjow.getAttributeValue(attribute) == privaron.getAttributeValue(attribute),
                        "Grimmjow's " + attribute.value().getDescriptionId() + " is " + grimmjow.getAttributeValue(attribute)
                                + ", not a Privaron Espada's " + privaron.getAttributeValue(attribute));
            }
            HollowPlayerTests.assertClose(helper, grimmjow.getMaxHealth(), 400.0, "Grimmjow's maximum health");
            HollowPlayerTests.assertClose(helper, grimmjow.getHealth(), 400.0, "Grimmjow's health when made");
            KidoTests.withConfig(BleachConfig.GRIMMJOW_HEALTH, 300.0, () -> {
                Grimmjow weaker = grimmjow(helper, 9, 2, 9);
                try {
                    HollowPlayerTests.assertClose(helper, weaker.getMaxHealth(), 300.0,
                            "Grimmjow's maximum health with grimmjow_health at 300");
                } finally {
                    discard(weaker);
                }
            });
        } finally {
            // The loaded one was never in the world.
            discard(grimmjow, seated, privaron, summoned);
        }
        helper.succeed();
    }
}
