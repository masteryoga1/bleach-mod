package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.LasNoches;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Grimmjow's keeper: where and when his body is kept, and which body's going the ledger marks; and every
 * keeper's readiness, walked without a wait (K3). The keeper's own tick never runs on the game-test server, so the tests
 * keep him by hand. K1 and K2 each change the server's ledger, K1 its difficulty too, in a batch of its own, and set them
 * back as it ends, passed or failed, its bodies gone. The helpers every named Espada's tests share are
 * {@link NamedEspadaSupport}'s.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowKeeperTests extends NamedEspadaSupport {
    private static final EspadaKeeper KEEPER = EspadaKeeper.GRIMMJOW;
    private static final String ID = KEEPER.id();
    private static final long DAYS = 3L * BossLedger.TICKS_PER_DAY;
    private static final String UNLOADED = "commands.bleach.boss.summon.unloaded";
    private static final double SAME = 1.0E-4;

    private GrimmjowKeeperTests() {
    }

    // ---- Helpers ----

    /** Whether a command said one line, the one with this key. */
    private static boolean saidOnly(List<Component> said, String key) {
        return said.size() == 1 && says(said.get(0), key);
    }

    private static boolean says(@Nullable Component line, String key) {
        return line != null && GateTests.says(line, key, -1);
    }

    // ---- K1. Kept at his post ----

    /**
     * Test K1. In the real palace, held, he is kept at his post only once its four chunks are loaded, laid and ticking,
     * each of the four asked (his palace's reference taken from any one alone, he is not kept), never on Peaceful and
     * never twice: whole, facing north, in the sixth seat, with his kept id. Going with his chunk or on Peaceful marks
     * nothing; his fall keeps him away 3 days, which a summons skips and a reset ends. Felled released, his blades
     * loosed, he comes back after a reset whole and sealed at his post, facing north in the sixth seat, his blades on
     * and nothing of his release left in him: kills his form, blades, pace or blow carried over, and a ready that asks
     * his palace in fewer than his four chunks.
     */
    @GameTest(template = "empty", batch = "grimmjow_keeper", timeoutTicks = 1800)
    public static void heIsKeptAtHisPost(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper);
        MinecraftServer server = hueco.getServer();
        BossLedger ledger = BossLedger.get(server);
        Difficulty difficulty = server.getWorldData().getDifficulty();
        Vec3 post = KEEPER.ground().post();
        ledger.reset(ID);
        UUID kept = ledger.keptId(ID);
        // Before the Hold, so that this sweeps while the palace's chunks are still held.
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            server.setDifficulty(difficulty, true);
            BossLedger.get(server).reset(ID);
            hueco.getEntitiesOfClass(Entity.class, new AABB(post, post).inflate(8.0, 40.0, 8.0),
                    each -> !(each instanceof Player)).forEach(Entity::discard);
        });
        List<ChunkPos> palace = KEEPER.chunks();
        helper.assertFalse(hueco.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING),
                "mob spawning is on, so his post's readiness cannot show it never asks it");
        helper.assertTrue(palace.equals(ChunkPos.rangeClosed(new ChunkPos(-3, 1), new ChunkPos(-2, 2)).toList()),
                "his ground covers " + palace + ", not the palace's four chunks");
        helper.assertFalse(KEEPER.ready(hueco), "his post was ready before the test held his palace");
        helper.assertTrue(says(KEEPER.summon(server, null), UNLOADED) && KEEPER.keep(hueco) == null,
                "a summons or the keeper made him with his palace not loaded");
        LasNochesHallsTests.Hold hold = LasNochesHallsTests.Hold.hold(helper, hueco, palace, 2,
                ChunkPos.rangeClosed(new ChunkPos(-4, 0), new ChunkPos(-1, 3)).toList());
        // No player stands in Hueco Mundo, so it would stop ticking its creatures 300 ticks after its last.
        helper.onEachTick(hueco::resetEmptyTime);
        // A spirit creature's blows, as no mundane creature's touches a spirit; never added, so it fights no one.
        ArrancarNpc numero = ModEntities.ARRANCAR.get().create(hueco);
        helper.assertTrue(numero != null, "no Número could be made");
        numero.setUp(new ArrancarRank(ArrancarRank.FIRST_NUMERO, 0), hueco.getRandom(), ArrancarNpc.NEVER);
        NamedEspada[] body = new NamedEspada[1];
        helper.startSequence()
                .thenWaitUntil(() -> GateTests.patiently(helper, KEEPER.ready(hueco),
                        "his palace's chunks were never loaded, laid and ticking"))
                // A second's beat passes: the game-test server keeps none by itself.
                .thenIdle(21)
                .thenExecute(() -> {
                    helper.assertTrue(KEEPER.ready(hueco) && KEEPER.present(server) == 0,
                            "the game-test server kept him by itself, or his post was no longer ready");
                    // His palace's reference taken from each chunk of his ground alone in turn, then set back.
                    for (ChunkPos each : palace) {
                        LevelChunk chunk = hueco.getChunk(each.x, each.z);
                        Map<Structure, LongSet> laid = new HashMap<>(chunk.getAllReferences());
                        Map<Structure, LongSet> without = new HashMap<>(laid);
                        without.remove(hueco.registryAccess().registryOrThrow(Registries.STRUCTURE)
                                .get(LasNoches.SEXTA_PALACE));
                        chunk.setAllReferences(without);
                        try {
                            helper.assertFalse(KEEPER.ready(hueco) || KEEPER.keep(hueco) != null,
                                    "his post was ready with no palace laid in " + chunk.getPos());
                        } finally {
                            chunk.setAllReferences(laid);
                        }
                    }
                    EspadaKeeper.keepAll(server);
                    helper.assertTrue(hueco.getEntity(kept) instanceof NamedEspada, "no body was kept at his ready post");
                    body[0] = (NamedEspada) hueco.getEntity(kept);
                    hold.placed().add(body[0]);
                    helper.assertTrue(body[0].position().distanceTo(post) < SAME && body[0].getYRot() == 180.0F
                                    && body[0].getYHeadRot() == 180.0F && body[0].getHealth() == body[0].getMaxHealth()
                                    && body[0].rank().seat() == 6 && KEEPER.isBody(body[0]),
                            "his body stands at " + body[0].position() + " facing " + body[0].getYRot() + " with "
                                    + body[0].getHealth() + " health in seat " + body[0].rank().seat());
                    helper.assertTrue(KEEPER.keep(hueco) == null && KEEPER.present(server) == 1, "a second was kept");
                    Grimmjow twin = ModEntities.GRIMMJOW.get().create(hueco);
                    helper.assertTrue(twin != null, "no Grimmjow could be made");
                    twin.moveTo(post.x, post.y, post.z, 0.0F, 0.0F);
                    twin.setUUID(kept);
                    helper.assertFalse(hueco.addFreshEntity(twin), "the level took a second body with his kept id");
                    helper.assertTrue(saidOnly(GateTests.run(hueco, "bleach boss grimmjow summon"),
                            "commands.bleach.boss.summon.about"), "a summons was not refused while he stands");
                    // Wounded, then gone with his chunk: nothing is written, and the next is whole.
                    helper.assertTrue(GrimmjowFallTests.strike(body[0], hueco.damageSources().mobAttack(numero), 50.0F)
                            && body[0].getHealth() < body[0].getMaxHealth(), "a creature's blow never wounded him");
                    body[0].setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                    helper.assertTrue(ledger.mayCome(ID, BossLedger.now(server)) && KEEPER.present(server) == 0,
                            "his going with his chunk kept him away, or left him about");
                    body[0] = KEEPER.keep(hueco);
                    helper.assertTrue(body[0] != null && body[0].getHealth() == body[0].getMaxHealth(),
                            "after his chunk's unload he was not kept again, whole");
                    hold.placed().add(body[0]);
                    // Wounded again, then Peaceful: he goes, and comes back whole.
                    helper.assertTrue(GrimmjowFallTests.strike(body[0], hueco.damageSources().mobAttack(numero), 50.0F),
                            "a creature's blow never landed on him");
                    server.setDifficulty(Difficulty.PEACEFUL, true);
                    helper.assertFalse(KEEPER.ready(hueco) || KEEPER.keep(hueco) != null, "his post held him on Peaceful");
                })
                // Peaceful takes him in the level's tick, run before the tests' each tick: a Monster's despawn check.
                .thenExecuteAfter(1, () -> {
                    helper.assertTrue(body[0].isRemoved(), "Peaceful left him at his post");
                    server.setDifficulty(difficulty, true);
                    helper.assertTrue(ledger.mayCome(ID, BossLedger.now(server)) && KEEPER.present(server) == 0,
                            "Peaceful's taking him kept him away");
                    body[0] = KEEPER.keep(hueco);
                    helper.assertTrue(body[0] != null && body[0].getHealth() == body[0].getMaxHealth(),
                            "off Peaceful he was not kept again, whole");
                    hold.placed().add(body[0]);
                    long now = BossLedger.now(server);
                    helper.assertTrue(GrimmjowFallTests.fell(body[0], hueco.damageSources().mobAttack(numero))
                            && body[0].isBeaten(), "a creature's felling blow did not fell him");
                    helper.assertTrue(ledger.waitLeft(ID, now) == DAYS && ledger.beatenBy(ID).isEmpty(),
                            "his fall keeps him away " + ledger.waitLeft(ID, now) + " ticks, beaten by "
                                    + ledger.beatenBy(ID));
                })
                .thenWaitUntil(() -> helper.assertTrue(body[0].isRemoved(), "his lift never carried him off"))
                .thenExecute(() -> {
                    helper.assertTrue(KEEPER.ready(hueco) && KEEPER.present(server) == 0 && KEEPER.keep(hueco) == null,
                            "a body was kept while he waits out his days");
                    helper.assertTrue(saidOnly(GateTests.run(hueco, "bleach boss grimmjow summon"),
                            "commands.bleach.boss.summon.at_post"), "a summons did not set him at his post");
                    Entity summoned = hueco.getEntity(kept);
                    helper.assertTrue(summoned instanceof Grimmjow && summoned.position().distanceTo(post) < SAME,
                            "the summons made no body with his kept id at his post");
                    hold.placed().add(summoned);
                    summoned.discard();
                    GateTests.run(hueco, "bleach boss grimmjow reset");
                    body[0] = KEEPER.keep(hueco);
                    helper.assertTrue(body[0] != null, "after a reset he was not kept again");
                    hold.placed().add(body[0]);
                    // Released, his darts loosed at the floor below him, where they stop at once, then felled.
                    Grimmjow pantera = (Grimmjow) body[0];
                    pantera.release(0);
                    helper.assertTrue(pantera.garra(pantera.position().subtract(0.0, 1.0, 0.0)) == 4 && pantera.bladesGone()
                                    && GrimmjowFallTests.fell(pantera, hueco.damageSources().mobAttack(numero)),
                            "released, he loosed no Garra de la Pantera, or a creature's felling blow did not fell him");
                })
                .thenWaitUntil(() -> helper.assertTrue(body[0].isRemoved(), "his second lift never carried him off"))
                .thenExecute(() -> {
                    GateTests.run(hueco, "bleach boss grimmjow reset");
                    body[0] = KEEPER.keep(hueco);
                    helper.assertTrue(body[0] instanceof Grimmjow, "after his fall released and a reset he was not kept");
                    hold.placed().add(body[0]);
                    Grimmjow back = (Grimmjow) body[0];
                    AttributeModifier pace = back.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(ArrancarLogic.SPEED_ID);
                    AttributeModifier blow = back.getAttribute(Attributes.ATTACK_DAMAGE).getModifier(ArrancarLogic.DAMAGE_ID);
                    helper.assertTrue(back.getHealth() == back.getMaxHealth() && !back.isReleased() && !back.isBeaten()
                                    && !back.bladesGone() && pace == null && blow == null
                                    && back.position().distanceTo(post) < SAME && back.getYRot() == 180.0F
                                    && back.getYHeadRot() == 180.0F && back.rank().seat() == 6 && KEEPER.isBody(back),
                            "after his fall released and a reset he stands at " + back.position() + " facing "
                                    + back.getYRot() + " with " + back.getHealth() + " health in seat " + back.rank().seat()
                                    + ", released " + back.isReleased() + ", his pace " + pace + " and blow " + blow);
                })
                .thenSucceed();
    }

    // ---- K2. The ledger ----

    /**
     * Test K2. Of two Grimmjow felled by one soul, only the body with his kept id marks him away 3 days, beaten by that
     * soul. Out of Hueco Mundo a kept body is gone within a second, marking nothing. A command's kill of one marks him
     * away, beaten by no one.
     */
    @GameTest(template = "field", batch = "grimmjow_ledger", timeoutTicks = 200)
    public static void onlyTheKeptBodyMarksHimAway(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BossLedger ledger = BossLedger.get(server);
        ledger.reset(ID);
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            BossLedger.get(server).reset(ID);
            GrimmjowFallTests.sweep(helper, made.toArray(new Entity[0]));
        });
        ServerPlayer soul = GrimmjowFallTests.joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        Grimmjow keptOne = keptBody(helper, made, ModEntities.GRIMMJOW.get(), ID, 4, 4);
        Grimmjow summoned = GrimmjowFallTests.grimmjow(helper, 11, 2, 4);
        made.add(summoned);
        helper.assertTrue(KEEPER.isBody(keptOne) && !KEEPER.isBody(summoned) && KEEPER.present(server) == 1,
                "the kept body is not his, or a summoned one is");
        long now = BossLedger.now(server);
        helper.assertTrue(GrimmjowFallTests.fell(summoned, soul.damageSources().playerAttack(soul)) && summoned.isBeaten()
                && ledger.mayCome(ID, now), "a summoned body's fall kept him away");
        helper.assertTrue(GrimmjowFallTests.fell(keptOne, soul.damageSources().playerAttack(soul)) && keptOne.isBeaten(),
                "the kept body did not fall");
        helper.assertTrue(ledger.waitLeft(ID, now) == DAYS && ledger.beatenBy(ID).equals(Set.of(soul.getUUID())),
                "the kept body's fall keeps him away " + ledger.waitLeft(ID, now) + " ticks, beaten by "
                        + ledger.beatenBy(ID));
        Grimmjow[] whole = new Grimmjow[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(keptOne.isRemoved(), "the kept body stayed out of Hueco Mundo"))
                .thenExecute(() -> {
                    helper.assertTrue(ledger.waitLeft(ID, now) == DAYS && ledger.beatenBy(ID).size() == 1,
                            "his going out of Hueco Mundo changed his mark");
                    ledger.reset(ID);
                    whole[0] = keptBody(helper, made, ModEntities.GRIMMJOW.get(), ID, 4, 10);
                })
                .thenWaitUntil(() -> helper.assertTrue(whole[0].isRemoved(), "a whole kept body stayed out of Hueco Mundo"))
                .thenExecute(() -> {
                    helper.assertTrue(whole[0].getRemovalReason() == Entity.RemovalReason.DISCARDED
                                    && whole[0].tickCount <= 20 && !whole[0].isDeadOrDying(),
                            "a whole kept body went " + whole[0].getRemovalReason() + " after " + whole[0].tickCount
                                    + " ticks");
                    helper.assertTrue(ledger.mayCome(ID, BossLedger.now(server)) && ledger.beatenBy(ID).isEmpty(),
                            "a kept body's going out of Hueco Mundo marked him");
                    Grimmjow killed = keptBody(helper, made, ModEntities.GRIMMJOW.get(), ID, 10, 10);
                    long at = BossLedger.now(server);
                    killed.kill();
                    helper.assertTrue(killed.isDeadOrDying() && ledger.waitLeft(ID, at) == DAYS
                                    && ledger.beatenBy(ID).isEmpty(),
                            "a command's kill keeps him away " + ledger.waitLeft(ID, at) + " ticks, beaten by "
                                    + ledger.beatenBy(ID));
                })
                .thenSucceed();
    }

    // ---- K3. Every keeper's readiness ----

    /**
     * Test K3. For every Espada the keepers list, without a wait: his post is not ready in the test's world; the chunks
     * his readiness walks are those his ground's columns lie in, each once; and his palace has a structure, and in the
     * test's own chunk stands by its own reference alone, or for a bare one the halls', not by the halls' or any other
     * palace's. Kills: a stands true with no reference, a laid palace's keeper asking the halls', a walk of chunks other
     * than his ground's (one chunk off, or his post's alone) or of one twice. The dimension is K1's and K2's to pin, and
     * ready's chunk loop K1's. With a second laid palace, Aaroniero's, it kills a keeper asking another palace than his
     * own; from 9e1a, with the first bare keeper, Nnoitra's, a keeper asking the Sexta's palace instead of his own and a
     * bare keeper asking a reference. K1 stays the one real wait, the Sexta's.
     */
    @GameTest(template = "empty")
    public static void everyKeeperWalksHisOwnGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LevelChunk chunk = level.getChunkAt(helper.absolutePos(BlockPos.ZERO));
        Registry<Structure> structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure halls = structures.get(LasNoches.HALLS);
        List<Structure> palaces = HuecoMundoPlan.Palace.LAID.stream()
                .map(palace -> structures.get(LasNoches.key(palace))).toList();
        helper.assertTrue(halls != null && !palaces.contains(null) && !LasNoches.hallsStand(level, chunk),
                "the halls or a laid palace have no structure, or the halls stand in the test's own chunk");
        for (EspadaKeeper keeper : EspadaKeeper.all()) {
            BoundingBox box = keeper.ground().box();
            Set<ChunkPos> under = BlockPos.betweenClosedStream(box.minX(), 0, box.minZ(), box.maxX(), 0, box.maxZ())
                    .map(ChunkPos::new).collect(Collectors.toSet());
            List<ChunkPos> walked = keeper.chunks();
            HuecoMundoPlan.Palace palace = keeper.ground().palace();
            Structure own = palace.bare() ? halls : structures.get(LasNoches.key(palace));
            // His own key and structure, before any reference is touched: a palace the table lacks has neither.
            helper.assertTrue((palace.bare() || LasNoches.key(palace) != null) && own != null,
                    keeper.id() + "'s palace, " + palace.id() + ", has no key or no structure");
            List<Structure> others = new ArrayList<>(palaces);
            others.add(halls);
            others.remove(own);
            // Every other's reference in the test's own chunk, then his own too, for this tick alone; then its
            // references as they were, copied whole.
            boolean[] stands = new boolean[3];
            Map<Structure, LongSet> before = new HashMap<>();
            chunk.getAllReferences().forEach((structure, starts) -> before.put(structure, new LongOpenHashSet(starts)));
            try {
                stands[0] = keeper.stands(level, chunk);
                others.forEach(other -> chunk.addReferenceForStructure(other, LasNoches.HOME.toLong()));
                stands[1] = keeper.stands(level, chunk);
                chunk.addReferenceForStructure(own, LasNoches.HOME.toLong());
                stands[2] = keeper.stands(level, chunk);
            } finally {
                chunk.setAllReferences(before);
            }
            helper.assertTrue(!keeper.ready(level) && walked.size() == under.size() && Set.copyOf(walked).equals(under),
                    keeper.id() + "'s post is ready in the test's world, or his readiness walks " + walked + ", not "
                            + under);
            helper.assertTrue(!stands[0] && !stands[1] && stands[2], keeper.id() + "'s palace stands with no reference: "
                    + stands[0] + "; with every other's: " + stands[1] + "; with its own: " + stands[2]);
        }
        helper.succeed();
    }
}
