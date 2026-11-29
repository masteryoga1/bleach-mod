package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CajaNegacion;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NegacionLight;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcEvents;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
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
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the named Espada, Grimmjow first: an Arrancar NPC of a type of his own, and the Número rules that pass him
 * by: the arrival's room he never takes, the ties he never keeps, the seat and body he holds, the kneel, pledge and
 * recall he never gives, the death that counts for nothing and drops nothing, and the Caja Negación that never holds
 * him. Two rules still reach him: his blow wounds a Shinigami's Visored route as an Arrancar's does, and Peaceful
 * removes him; and nothing saves him, and no portal takes him.
 *
 * <p>Every NPC here is set up at once and checked in the tick it was made: each is spawned without free will and made
 * still, but for the one summoned by the real path, and those made only to read saved data never join the world.
 * Where a rule passes him by, a plain Número or Privaron Espada beside him shows that the same rule does reach it, so
 * no test passes because a rule reaches no one. Every creature a test spawns, and all it drops, is taken away before it
 * ends, a setting it changes is put back within its tick, and none writes to the Espada ledger or the Arrancar roster.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class NamedEspadaTests {
    /** The Número each rule must still reach beside him; any number would do. */
    private static final int NUMERO = 34;
    /** A seated Espada's maximum reiryoku, above the {@code espada_min_max_reiryoku} line of 1,500. */
    private static final float ESPADA_REIRYOKU = 1600.0F;
    /** A killer over a third of his 2,000, so the reiatsu difference cuts none of the blow; Hierro never stops it all. */
    private static final float KILLER_REIRYOKU = 700.0F;
    /** A beaten NPC's share of its health before a blow: under the {@code yield_health} of 0.3. */
    private static final float BEATEN_SHARE = 0.2F;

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

    /** A mock seated Espada, an Arrancar of the fourth seat, at this spot facing south. */
    private static Player espada(GameTestHelper helper, Vec3 at) {
        Player player = HollowPlayerTests.soulPlayer(helper, GameType.SURVIVAL, SoulState.ARRANCAR, ESPADA_REIRYOKU, at);
        SoulData data = SoulLogic.get(player);
        data.setHollow(data.hollow().withArrancar(data.hollow().arrancar().withRank(new ArrancarRank(0, 4))));
        return player;
    }

    /** A blow from this player on an NPC beaten low, past its last blow's immunity. Whether it landed. */
    private static boolean beat(ArrancarNpc npc, Player attacker) {
        npc.setHealth(npc.getMaxHealth() * BEATEN_SHARE);
        npc.invulnerableTime = 0;
        return npc.hurt(npc.damageSources().playerAttack(attacker), 1.0F);
    }

    /** The items lying within a block of this creature. */
    private static int dropsBy(GameTestHelper helper, Entity entity) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, entity.getBoundingBox().inflate(1.0)).size();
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

    // ---- What a fight with him is not ----

    /**
     * Beaten low by a seated Espada he does not kneel, where a Número does; he cannot pledge and is never recalled. A
     * player's kill, a blow first so it counts as the player's, credits nothing and drops nothing, with the uniform's
     * chance at 1, where the Número's credits one slain and drops its piece. The milestone is not asked: it needs a
     * server player, and a mock is none.
     */
    @GameTest(template = "field")
    public static void heNeverKneelsAndHisDeathCountsForNothing(GameTestHelper helper) {
        Player espada = espada(helper, new Vec3(8.5, 2.0, 2.5));
        Player killer = HollowPlayerTests.soulPlayer(helper, GameType.SURVIVAL, SoulState.SHINIGAMI, KILLER_REIRYOKU,
                new Vec3(8.5, 2.0, 12.5));
        SoulData data = SoulLogic.get(killer);
        Grimmjow grimmjow = grimmjow(helper, 4, 2, 6);
        ArrancarNpc numero = numero(helper, 12, 2, 6);
        try {
            helper.assertTrue(beat(numero, espada) && numero.isYielding(),
                    "a beaten Número did not kneel, so the kneel was never tried");
            // Released first: sealed, the blow that leaves him at a fifth would release him, and no blow lands in its hold.
            grimmjow.release(0);
            helper.assertTrue(beat(grimmjow, espada), "the Espada's blow never reached Grimmjow");
            helper.assertFalse(grimmjow.isYielding(), "Grimmjow knelt to a seated Espada");
            ArrancarNpcEvents.Pledge pledge = ArrancarNpcEvents.pledge(grimmjow, espada, HollowPlayerTests.now(helper));
            helper.assertTrue(pledge == ArrancarNpcEvents.Pledge.NOT_KNEELING && !grimmjow.isPledged(),
                    "Grimmjow's pledge gave " + pledge);
            helper.assertFalse(ArrancarNpcEvents.recall(grimmjow), "Grimmjow was recalled");

            float before = data.maxReiryoku();
            KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_UNIFORM_DROP_CHANCE, 1.0, () -> {
                for (ArrancarNpc slain : List.of(grimmjow, numero)) {
                    slain.invulnerableTime = 0;
                    helper.assertTrue(slain.hurt(killer.damageSources().playerAttack(killer), 1.0F),
                            "the player's blow never landed, so the kill would not be the player's");
                    slain.setHealth(0.0F);
                    slain.die(killer.damageSources().playerAttack(killer));
                    if (slain == grimmjow) {
                        helper.assertTrue(data.hunt().slain() == 0 && killer.totalExperience == 0
                                        && data.maxReiryoku() == before,
                                "Grimmjow's death counted as a Número's: " + data.hunt().slain() + " slain, "
                                        + killer.totalExperience + " experience, " + data.maxReiryoku() + " reiryoku");
                    }
                }
            });
            helper.assertTrue(data.hunt().slain() == 1, "the Número's death counted " + data.hunt().slain() + " slain");
            helper.assertTrue(dropsBy(helper, numero) > 0, "the Número dropped nothing at a chance of 1");
            helper.assertTrue(dropsBy(helper, grimmjow) == 0, "Grimmjow dropped " + dropsBy(helper, grimmjow) + " items");
        } finally {
            discard(grimmjow, numero);
            helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2.0)).forEach(Entity::discard);
            helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, helper.getBounds().inflate(2.0))
                    .forEach(Entity::discard);
            // A light, should a broken rule have lifted him.
            helper.getLevel().getEntitiesOfClass(NegacionLight.class, helper.getBounds().inflate(1.0, 16.0, 1.0))
                    .forEach(Entity::discard);
        }
        helper.succeed();
    }

    /**
     * A seated Espada's Caja Negación, used from behind, refuses him as busy, where it would shut away a Número
     * standing beside him. Only the refusal is asked, so nothing is shut away.
     */
    @GameTest(template = "field")
    public static void noCajaHoldsHim(GameTestHelper helper) {
        Player espada = espada(helper, new Vec3(3.5, 2.0, 2.5));
        Grimmjow grimmjow = grimmjow(helper, 2, 2, 5);
        ArrancarNpc numero = numero(helper, 5, 2, 5);
        try {
            // Both face south, away from the Espada, so neither sees it coming.
            grimmjow.setYHeadRot(0.0F);
            numero.setYHeadRot(0.0F);
            long now = HollowPlayerTests.now(helper);
            CajaNegacion.Refusal free = CajaNegacion.refusal(espada, numero, now);
            helper.assertTrue(free == null, "the Caja Negación refused the Número: " + free);
            CajaNegacion.Refusal refused = CajaNegacion.refusal(espada, grimmjow, now);
            helper.assertTrue(refused == CajaNegacion.Refusal.BUSY, "the Caja Negación on Grimmjow gave " + refused);
        } finally {
            discard(grimmjow, numero);
        }
        helper.succeed();
    }

    /**
     * His blow wounds a Shinigami's Visored route as any Arrancar's does: one that leaves a named Shinigami of 500 at
     * half the wound's share of its health is its first wound. On Normal, as the test server plays.
     */
    @GameTest(template = "field")
    public static void hisBlowWoundsAShinigamisRoute(GameTestHelper helper) {
        Difficulty difficulty = helper.getLevel().getDifficulty();
        helper.assertTrue(difficulty == Difficulty.NORMAL, "the blow is weighed on Normal, not " + difficulty);
        Grimmjow grimmjow = grimmjow(helper, 8, 2, 10);
        try {
            Player shinigami = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU);
            Vec3 at = helper.absoluteVec(new Vec3(8.5, 2.0, 8.5));
            shinigami.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
            SoulData soul = SoulLogic.get(shinigami);
            helper.assertTrue(VisoredLogic.isWoundingSource(grimmjow, soul), "Grimmjow's blow cannot wound");
            float share = (float) (double) BleachConfig.get(BleachConfig.VISORED_WOUND_HEALTH_SHARE);
            shinigami.hurt(helper.getLevel().damageSources().mobAttack(grimmjow),
                    shinigami.getMaxHealth() * (1.0F - share / 2.0F));
            helper.assertTrue(VisoredLogic.isWound(shinigami.getHealth(), shinigami.getMaxHealth()),
                    "the blow left the Shinigami at " + shinigami.getHealth() + " of " + shinigami.getMaxHealth());
            int wounds = VisoredLogic.record(soul).wounds();
            helper.assertTrue(wounds == 1, "Grimmjow's blow left " + wounds + " wounds, not 1");
        } finally {
            discard(grimmjow);
        }
        helper.succeed();
    }

    /** Nothing saves him with his chunk and no portal takes him; on Normal he stays, but Peaceful removes him at once. */
    @GameTest(template = "field")
    public static void peacefulRemovesHimAndNothingSavesHim(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Grimmjow grimmjow = grimmjow(helper, 3, 2, 3);
        try {
            helper.assertFalse(grimmjow.saveAsPassenger(new CompoundTag()), "Grimmjow would be saved with his chunk");
            helper.assertFalse(grimmjow.canUsePortal(false), "a portal would take Grimmjow");
            // An Arrancar NPC requires custom persistence, so no distance from a player is weighed: only Peaceful takes him.
            grimmjow.checkDespawn();
            helper.assertFalse(grimmjow.isRemoved(), "Grimmjow despawned on " + helper.getLevel().getDifficulty());
            // Peaceful within this one call, so no tick sees it.
            Difficulty difficulty = server.getWorldData().getDifficulty();
            server.setDifficulty(Difficulty.PEACEFUL, true);
            try {
                grimmjow.checkDespawn();
            } finally {
                server.setDifficulty(difficulty, true);
            }
            helper.assertTrue(grimmjow.isRemoved(), "Peaceful left Grimmjow standing");
        } finally {
            discard(grimmjow);
        }
        helper.succeed();
    }
}
