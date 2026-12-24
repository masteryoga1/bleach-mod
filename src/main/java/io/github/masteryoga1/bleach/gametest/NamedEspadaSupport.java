package io.github.masteryoga1.bleach.gametest;

import com.mojang.authlib.GameProfile;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.NegacionLight;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Helpers for every named Espada's tests, typed on {@link NamedEspada}: his body in the field, still, with or without
 * his goals, and his kept body; a joined player and a mock soul to face him; a blow, his fall and his line said; and the
 * sweep of what a test leaves. Each named Espada's test classes extend it, so these are theirs by name, and a call
 * through any of their names stands. It is no test holder and holds no test, so it registers none.
 */
abstract class NamedEspadaSupport {
    /**
     * The strikers' reiryoku. It covers an Espada of up to three times it, 2,100, the Sexta's 2,000 among them: at the
     * default difference ratio of 3 the reiatsu difference cuts none of a blow. An Espada of more takes a striker of his
     * own.
     */
    static final float STRIKER = 700.0F;
    /** A blow past anything his Hierro and armour turn, to bring him from just over his floor down onto it. */
    static final float FELLING = 1000.0F;

    NamedEspadaSupport() {
    }

    /** A named Espada of this type, still and without free will in the field, set up as a summons sets him up. */
    static <T extends NamedEspada> T espada(GameTestHelper helper, EntityType<T> type, int x, int y, int z) {
        T espada = QuincyTests.still(helper.spawnWithNoFreeWill(type, x, y, z));
        espada.setUp(ArrancarRank.NONE, helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        return espada;
    }

    /**
     * One as {@link #espada} sets him up, but with his goals, which the bodies it makes have none of: still, so none
     * runs unless a test calls it.
     */
    static <T extends NamedEspada> T espadaWithGoals(GameTestHelper helper, EntityType<T> type, int x, int y, int z) {
        T espada = QuincyTests.still(helper.spawn(type, x, y, z));
        espada.setUp(ArrancarRank.NONE, helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        return espada;
    }

    /**
     * A body of this type with the id the ledger keeps for this boss, still and set up, added at this spot in the field
     * and listed in these: the kept one, out of Hueco Mundo.
     */
    static <T extends NamedEspada> T keptBody(GameTestHelper helper, List<Entity> made, EntityType<T> type, String id,
                                              int x, int z) {
        ServerLevel level = helper.getLevel();
        T body = type.create(level);
        helper.assertTrue(body != null, "no " + type.getDescriptionId() + " could be made");
        Vec3 at = helper.absoluteVec(new Vec3(x + 0.5, 2.0, z + 0.5));
        body.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        body.setUp(ArrancarRank.NONE, level.getRandom(), ArrancarNpc.NEVER);
        body.setUUID(BossLedger.get(level.getServer()).keptId(id));
        made.add(QuincyTests.still(body));
        helper.assertTrue(level.addFreshEntity(body), "the level refused a body with " + id + "'s kept id");
        return body;
    }

    /** A real player joined in this mode at this spot in the field, a Shinigami of {@link #STRIKER} reiryoku. */
    static ServerPlayer joined(GameTestHelper helper, GameType mode, double x, double z) {
        ServerPlayer player = TestPlayers.join(helper, mode, new Vec3(x, 2.0, z));
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, STRIKER));
        return player;
    }

    /**
     * A player of this world in this mode, standing here, with a fresh soul; never joined. What it is told, on its
     * action bar or in chat, kept.
     */
    static Player soul(ServerLevel level, GameType mode, SoulState state, float maxReiryoku, Vec3 at,
                       List<Component> told) {
        Player player = new Player(level, BlockPos.ZERO, 0.0F, new GameProfile(UUID.randomUUID(), "test-mock-player")) {
            @Override
            public boolean isSpectator() {
                return mode == GameType.SPECTATOR;
            }

            @Override
            public boolean isCreative() {
                return mode.isCreative();
            }

            @Override
            public void displayClientMessage(Component line, boolean actionBar) {
                told.add(line);
            }

            @Override
            public void sendSystemMessage(Component line) {
                told.add(line);
            }
        };
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(state, maxReiryoku));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    /** A blow of this source, past his last blow's immunity. Whether it landed. */
    static boolean strike(NamedEspada espada, DamageSource source, float amount) {
        espada.invulnerableTime = 0;
        return espada.hurt(source, amount);
    }

    /** A blow of this much from this player, past his last blow's immunity. Whether it landed. */
    static boolean strike(NamedEspada espada, Player striker, float amount) {
        return strike(espada, striker.damageSources().playerAttack(striker), amount);
    }

    /**
     * Releases him at once, with no hold, until his form stops rising, so a row of two releases is served too,
     * then brings him from just over his floor down onto it with a blow of this source: his fall. Whether it landed.
     */
    static boolean fell(NamedEspada espada, DamageSource source) {
        byte before;
        do {
            before = espada.form();
            espada.release(0);
        } while (espada.form() > before);
        espada.setHealth(espada.floor() + 1.0F);
        return strike(espada, source, FELLING);
    }

    /**
     * Seats a soul of no player, stronger than any test's, in each seat over this row's that no named Espada holds, so that
     * whoever wins his holds none higher. Lists them in these, for the test to take off the server's roster as it ends.
     */
    static void seatAbove(MinecraftServer server, NamedEspada.Row row, List<UUID> souls) {
        for (int seat = 1; seat < row.seat(); seat++) {
            if (!NamedEspada.holdsSeat(seat)) {
                UUID above = UUID.randomUUID();
                souls.add(above);
                ArrancarRoster.get(server).note(above, "above" + seat, 0, 1.0E6F, BossLedger.now(server));
            }
        }
    }

    /** Whether his bar is in this name, by its key, and this colour. */
    static boolean shows(NamedEspada espada, String name, BossEvent.BossBarColor colour) {
        return GateTests.says(espada.bossBar().event().getName(), name, -1) && espada.bossBar().event().getColor() == colour;
    }

    /** How many of these lines are his line of this key, said in chat as a player's words are. */
    static long said(List<Component> lines, String key) {
        return lines.stream().filter(line -> line.getContents() instanceof TranslatableContents chat
                && chat.getKey().equals("chat.type.text") && chat.getArgs().length == 2
                && chat.getArgs()[1] instanceof Component words && words.getContents() instanceof TranslatableContents inner
                && inner.getKey().equals(key)).count();
    }

    /** Takes away these bodies and every light, tear, item and orb about the test, high over it too. */
    static void sweep(GameTestHelper helper, Entity... bodies) {
        TravelTests.discard(bodies);
        AABB about = helper.getBounds().inflate(2.0, 24.0, 2.0);
        ServerLevel level = helper.getLevel();
        for (Class<? extends Entity> kind : List.of(NegacionLight.class, GargantaRift.class, ItemEntity.class,
                ExperienceOrb.class)) {
            level.getEntitiesOfClass(kind, about).forEach(Entity::discard);
        }
    }
}
