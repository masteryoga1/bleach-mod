package io.github.masteryoga1.bleach.gametest;

import com.mojang.authlib.GameProfile;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Grimmjow's ground, the Sexta's palace: whom he fights and challenges at home, where he walks, lands and
 * may be struck from, who sees his bar, what his Cero breaks, and that no resident goes onto it; elsewhere he is as
 * any Arrancar NPC.
 * The bodies are made in the real Hueco Mundo and the souls there as mocks, none added to a level, so no chunk of Las
 * Noches is loaded or laid and nothing is left behind. A soul of the test's own world at the same spot stands for one
 * in another world.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowGroundTests {
    /** On his ground, before his post, north of it. */
    private static final Vec3 ON = new Vec3(-29.5, 97.0, 18.5);
    /** Off it, on the halls' floor west of the palace, under the dome. */
    private static final Vec3 OFF = new Vec3(-47.5, 96.0, 20.5);
    /** The court's corner nearest his ground, two columns off it each way. */
    private static final Vec3 COURT = new Vec3(-15.5, 96.0, 15.5);
    /** A Human below the awareness threshold of 30, who sees no spirits. */
    private static final float UNAWARE = 10.0F;
    private static final float BLOW = 20.0F;

    private GrimmjowGroundTests() {
    }

    // ---- Helpers ----

    /**
     * A player of this world in this mode, standing here, with a fresh soul; never joined. What it is told, on its
     * action bar or in chat, kept. For his kit's tests too.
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

    /** An aware Shinigami in survival of the strikers' reiryoku, standing here. */
    private static Player shinigami(ServerLevel level, Vec3 at, List<Component> told) {
        return soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, GrimmjowFallTests.STRIKER, at, told);
    }

    /** An Arrancar NPC of this type made in this world, without AI and set up, standing here; never added. */
    private static <T extends ArrancarNpc> T made(GameTestHelper helper, ServerLevel level, EntityType<T> type, Vec3 at) {
        T npc = type.create(level);
        helper.assertTrue(npc != null, "no " + type.getDescriptionId() + " could be made");
        npc.setNoAi(true);
        npc.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        npc.setUp(ArrancarRank.NONE, level.getRandom(), ArrancarNpc.NEVER);
        return npc;
    }

    /** Grimmjow at his post in the test server's Hueco Mundo, at home. */
    private static Grimmjow atHome(GameTestHelper helper, ServerLevel hueco) {
        return made(helper, hueco, ModEntities.GRIMMJOW.get(), Grimmjow.ROW.ground().post());
    }

    private static long saidFar(List<Component> told) {
        return told.stream().filter(line -> line.getContents() instanceof TranslatableContents words
                && words.getKey().equals(NamedEspada.FAR)).count();
    }

    /** How many of these lines are his line of this key, said in chat as a player's words are. For his fall's too. */
    static long said(List<Component> lines, String key) {
        return lines.stream().filter(line -> line.getContents() instanceof TranslatableContents chat
                && chat.getKey().equals("chat.type.text") && chat.getArgs().length == 2
                && chat.getArgs()[1] instanceof Component words && words.getContents() instanceof TranslatableContents inner
                && inner.getKey().equals(key)).count();
    }

    // ---- G1. Whom he fights ----

    /**
     * Test G1. At home he hunts any aware soul in survival on his ground, an Arrancar too whatever the server lets
     * Números hunt, and none off it or in another world; he answers a blow only from a soul on his ground. Set down in
     * the test's world, he hunts as any Arrancar NPC.
     */
    @GameTest(template = "empty")
    public static void heFightsOnlyAwareSoulsOnHisGround(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper), here = helper.getLevel();
        List<Component> told = new ArrayList<>();
        Grimmjow grimmjow = atHome(helper, hueco);
        Grimmjow away = made(helper, here, ModEntities.GRIMMJOW.get(), ON);
        Player shinigami = shinigami(hueco, ON, told);
        Player arrancar = soul(hueco, GameType.SURVIVAL, SoulState.ARRANCAR, GrimmjowFallTests.STRIKER, ON, told);
        Player unaware = soul(hueco, GameType.SURVIVAL, SoulState.HUMAN, UNAWARE, ON, told);
        Player creative = soul(hueco, GameType.CREATIVE, SoulState.SHINIGAMI, GrimmjowFallTests.STRIKER, ON, told);
        Player off = shinigami(hueco, OFF, told);
        Player elsewhere = shinigami(here, ON, told);
        Player arrancarHere = soul(here, GameType.SURVIVAL, SoulState.ARRANCAR, GrimmjowFallTests.STRIKER, ON, told);
        // Pinned, so no server's own setting answers for him.
        KidoTests.withConfig(BleachConfig.HUNT_HOLLOW_PLAYERS, false, () -> {
            helper.assertTrue(grimmjow.hunts(shinigami) && grimmjow.canAttack(shinigami),
                    "at home he does not fight a Shinigami on his ground");
            helper.assertTrue(grimmjow.hunts(arrancar) && !ArrancarNpcLogic.isPrey(arrancar),
                    "at home he does not hunt an Arrancar on his ground, or a Número would too");
            helper.assertTrue(away.hunts(elsewhere) && !away.hunts(arrancarHere),
                    "set down in the test's world he does not hunt as any Arrancar NPC");
        });
        helper.assertFalse(grimmjow.hunts(unaware) || grimmjow.hunts(creative) || grimmjow.canAttack(creative),
                "at home he hunts an unaware Human or fights a soul in creative");
        helper.assertFalse(grimmjow.hunts(off) || grimmjow.hunts(elsewhere),
                "at home he hunts a soul off his ground, or in another world at its columns");
        grimmjow.setLastHurtByMob(off);
        helper.assertFalse(grimmjow.canAttack(off), "he follows a foe who struck him from off his ground");
        grimmjow.setLastHurtByMob(unaware);
        helper.assertTrue(grimmjow.canAttack(unaware), "he may not answer a blow from a soul on his ground");
        helper.succeed();
    }

    // ---- G2. Where he walks, lands and is struck from ----

    /**
     * Test G2. His ground is the palace's columns under the dome in Hueco Mundo alone; his bound and his Sonído keep to
     * it, and his once-a-second step at home sets his bound's circle about his post within his ground's bound, 24
     * (kills the circle dropped, about him or of another radius). A soul's blow from beyond it lands nothing and tells
     * it why; one on it lands. Only souls on it see his bar, and there neither his Cero nor his Gran Rey Cero breaks a
     * block. Set down in another world, none of it holds: each breaks blocks as the config allows, his Gran Rey Cero
     * none with either of its two settings off (kills the home clause, or either setting, dropped).
     */
    @GameTest(template = "empty")
    public static void heKeepsToHisGround(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper), here = helper.getLevel();
        EspadaGround ground = Grimmjow.ROW.ground();
        BoundingBox box = ground.box();
        BlockPos on = BlockPos.containing(ON), off = BlockPos.containing(OFF), court = BlockPos.containing(COURT);
        BlockPos corner = new BlockPos(box.minX(), box.maxY(), box.maxZ());
        helper.assertTrue(ground.holds(hueco, on) && ground.holds(hueco, BlockPos.containing(ground.post()))
                        && !ground.holds(hueco, off) && HuecoMundoPlan.enclosed(off.getX(), off.getY(), off.getZ()),
                "the test's spots are not on his ground and off it under the dome, as it means");
        helper.assertFalse(ground.holds(hueco, corner) || ground.holds(here, on),
                "his ground reaches a corner of its box past the dome, or the same columns in another world");
        List<Component> told = new ArrayList<>();
        Grimmjow grimmjow = atHome(helper, hueco);
        Grimmjow away = made(helper, here, ModEntities.GRIMMJOW.get(), ON);
        helper.assertTrue(grimmjow.isWithinRestriction(on) && !grimmjow.isWithinRestriction(off)
                && !grimmjow.isWithinRestriction(corner), "his bound is not his ground");
        // His once-a-second step by aiStep, his AI on for that call alone: over the world's top, his goals gone and no soul
        // near to hunt, so that it reads no block, and off his post, so that only his post can centre the circle it sets.
        Grimmjow stepping = atHome(helper, hueco);
        stepping.removeFreeWill();
        stepping.moveTo(ground.post().x, HuecoMundoPlan.HEIGHT + 16.0, ground.post().z, 0.0F, 0.0F);
        stepping.tickCount = 40;
        boolean loose = !stepping.hasRestriction();
        stepping.setNoAi(false);
        try {
            stepping.aiStep();
        } finally {
            stepping.setNoAi(true);
        }
        helper.assertTrue(loose && stepping.getRestrictCenter().equals(BlockPos.containing(ground.post()))
                        && stepping.getRestrictRadius() == ground.bound() && stepping.getRestrictRadius() == 24.0F,
                "his step bounds him about " + stepping.getRestrictCenter().toShortString() + " within "
                        + stepping.getRestrictRadius() + ", not about his post within his ground's bound, 24");
        helper.assertTrue(grimmjow.mayLand(hueco, ON) && !grimmjow.mayLand(hueco, OFF),
                "his Sonído may not land on his ground, or may off it");
        float whole = grimmjow.getHealth();
        helper.assertFalse(GrimmjowFallTests.strike(grimmjow, shinigami(hueco, OFF, told), BLOW)
                        || GrimmjowFallTests.strike(grimmjow, shinigami(here, ON, told), BLOW)
                        || grimmjow.getHealth() < whole,
                "a blow from beyond his ground, or from another world, harmed him");
        helper.assertTrue(saidFar(told) == 2, "the souls whose blows landed nothing were told so " + saidFar(told)
                + " times, not twice");
        helper.assertTrue(GrimmjowFallTests.strike(grimmjow, shinigami(hueco, ON, told), BLOW)
                && grimmjow.getHealth() < whole && saidFar(told) == 2,
                "a blow on his ground did not harm him, or its soul was told it was far");
        helper.assertTrue(grimmjow.barReaches(hueco, on) && !grimmjow.barReaches(hueco, off)
                        && !grimmjow.barReaches(hueco, court) && !grimmjow.barReaches(here, on),
                "his bar reaches past his ground, or not onto it");
        boolean breaks = BleachConfig.get(BleachConfig.ARRANCAR_NPC_CERO_BREAKS_BLOCKS)
                && BleachConfig.get(BleachConfig.CERO_BREAKS_BLOCKS);
        helper.assertTrue(!grimmjow.ceroSpec().breaksBlocks() && away.ceroSpec().breaksBlocks() == breaks,
                "his Cero breaks blocks at home, or away no longer follows the config");
        boolean grand = BleachConfig.get(BleachConfig.GRAN_REY_CERO_BREAKS_BLOCKS)
                && BleachConfig.get(BleachConfig.ARRANCAR_NPC_CERO_BREAKS_BLOCKS);
        helper.assertTrue(!grimmjow.granReyCeroSpec().breaksBlocks() && away.granReyCeroSpec().breaksBlocks() == grand,
                "his Gran Rey Cero breaks blocks at home, or away does not follow the config");
        KidoTests.withConfig(BleachConfig.GRAN_REY_CERO_BREAKS_BLOCKS, false, () -> helper.assertFalse(
                away.granReyCeroSpec().breaksBlocks(), "away, his Gran Rey Cero breaks blocks with its own setting off"));
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_CERO_BREAKS_BLOCKS, false, () -> helper.assertFalse(
                away.granReyCeroSpec().breaksBlocks(), "away, his Gran Rey Cero breaks blocks with the NPCs' Cero's off"));
        helper.assertTrue(away.barReaches(here, off) && away.mayLand(hueco, OFF) && away.isWithinRestriction(off),
                "set down in the test's world, his bar, his Sonído or his bound keeps to his ground");
        helper.succeed();
    }

    // ---- G3. No resident on his ground ----

    /**
     * Test G3. A resident's bound and Sonído leave out his ground, and it fights nothing on it, not even a soul that
     * struck it, while on the halls' floor beside it, it walks, lands and fights as before.
     */
    @GameTest(template = "empty")
    public static void noResidentGoesOntoHisGround(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper);
        List<Component> told = new ArrayList<>();
        ArrancarNpc resident = made(helper, hueco, ModEntities.ARRANCAR.get(), OFF);
        resident.makeResident();
        BlockPos on = BlockPos.containing(ON), off = BlockPos.containing(OFF);
        Player onGround = shinigami(hueco, ON, told);
        Player offGround = shinigami(hueco, OFF, told);
        helper.assertTrue(resident.isResident() && !resident.isWithinRestriction(on) && resident.isWithinRestriction(off),
                "a resident's bound takes in his ground, or leaves out the halls' floor beside it");
        helper.assertFalse(resident.mayLand(hueco, ON), "a resident's Sonído may land on his ground");
        helper.assertTrue(resident.mayLand(hueco, OFF), "a resident's Sonído may not land on the halls' floor");
        resident.setLastHurtByMob(onGround);
        helper.assertFalse(resident.canAttack(onGround), "a resident fights a soul on his ground that struck it");
        helper.assertTrue(resident.canAttack(offGround), "a resident does not fight a soul it hunts off his ground");
        helper.succeed();
    }

    // ---- G4. His challenge ----

    /**
     * Test G4. At home, on a 20th tick of his ({@code everySecond}), each soul he hunts on his ground is challenged in chat
     * under his name, alone, once as it steps onto it and again only once it has stepped off and back; no unaware,
     * creative or off-ground soul ever is, and neither a body away from home nor a beaten one challenges a soul it hunts.
     * Kills: the seam not challenging, or off a 20th tick, away from home or beaten; a soul he does not hunt told, or
     * every soul; {@code met} dropped (told twice at once); {@code retainAll} dropped (once in all); the line not said
     * as a player's words, or its key.
     */
    @GameTest(template = "empty")
    public static void heChallengesEachSoulAsItStepsOntoHisGround(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper), here = helper.getLevel();
        List<Component> told = new ArrayList<>(), others = new ArrayList<>();
        Grimmjow grimmjow = atHome(helper, hueco);
        Grimmjow away = made(helper, here, ModEntities.GRIMMJOW.get(), ON);
        Grimmjow beaten = atHome(helper, hueco);
        Player shinigami = shinigami(hueco, ON, told);
        Player there = shinigami(here, ON, others);
        List<Player> souls = List.of(shinigami, soul(hueco, GameType.SURVIVAL, SoulState.HUMAN, UNAWARE, ON, others),
                soul(hueco, GameType.CREATIVE, SoulState.SHINIGAMI, GrimmjowFallTests.STRIKER, ON, others),
                shinigami(hueco, OFF, others));
        String challenge = grimmjow.line("challenge");
        helper.assertTrue(challenge.equals("message.bleach.grimmjow.challenge"), "his challenge's key is " + challenge);
        grimmjow.tickCount = 19;
        grimmjow.everySecond(souls);
        helper.assertTrue(told.isEmpty(), "on his 19th tick a soul on his ground was told " + told);
        grimmjow.tickCount = 20;
        grimmjow.everySecond(souls);
        helper.assertTrue(said(told, challenge) == 1 && told.size() == 1,
                "on his 20th tick a soul on his ground was told " + told + ", not his challenge once");
        grimmjow.challenge(souls);
        helper.assertTrue(told.size() == 1, "a soul still on his ground was challenged again: " + told);
        shinigami.moveTo(OFF.x, OFF.y, OFF.z, 0.0F, 0.0F);
        grimmjow.challenge(souls);
        shinigami.moveTo(ON.x, ON.y, ON.z, 0.0F, 0.0F);
        grimmjow.challenge(souls);
        helper.assertTrue(said(told, challenge) == 2,
                "a soul that stepped off his ground and back was challenged " + said(told, challenge) + " times in all");
        // Each a soul it hunts, unmet: only being away from home or beaten keeps it untold.
        away.tickCount = 20;
        away.everySecond(List.of(there));
        helper.assertTrue(GrimmjowFallTests.fell(beaten, shinigami.damageSources().playerAttack(shinigami))
                && beaten.isBeaten(), "the second body never fell");
        beaten.tickCount = 20;
        beaten.everySecond(souls);
        helper.assertTrue(away.hunts(there) && beaten.hunts(shinigami) && said(told, challenge) == 2 && others.isEmpty(),
                "a body away from home or beaten challenged a soul, or an unaware, creative or off-ground soul was told "
                        + others);
        helper.succeed();
    }
}
