package io.github.masteryoga1.bleach.gametest;

import com.mojang.authlib.GameProfile;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.BossBar;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.NegacionLight;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Grimmjow's fall: his floor and lift, whom it credits, and what harms and lifts him. Each Grimmjow is still
 * and without free will, and every body, light, tear, item and orb a test leaves goes as it ends, passed or failed.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowFallTests {
    /** The strikers' reiryoku: over a third of his 2,000, so the reiatsu difference cuts none of a blow. */
    static final float STRIKER = 700.0F;
    /** A blow past anything his Hierro and armour turn, to bring him from just over his floor down onto it. */
    static final float FELLING = 1000.0F;
    /**
     * A blow that takes at least 1 health at the defaults, as Hierro turns at most 0.75 of it and armour at most 0.8 of
     * the rest; nothing heals him, since an Arrancar NPC heals only as a pledged Fracción.
     */
    private static final float WOUND = 20.0F;
    /** The Número the Negación must still lift beside him; any number would do. */
    private static final int NUMERO = 34;
    private static final float SAME = 1.0E-3F;

    private GrimmjowFallTests() {
    }

    // ---- Helpers, for the ground's and the keeper's tests too ----

    /** Grimmjow, still and without free will in the field, set up as a summons sets him up. */
    static Grimmjow grimmjow(GameTestHelper helper, int x, int y, int z) {
        Grimmjow grimmjow = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.GRIMMJOW.get(), x, y, z));
        grimmjow.setUp(ArrancarRank.NONE, helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        return grimmjow;
    }

    /**
     * Grimmjow as {@link #grimmjow} sets him up, but with his goals, which the bodies it makes have none of: still, so
     * none runs unless a test calls it. For the tests that ask his goals, his Gran Rey Cero's now and later ones too.
     */
    static Grimmjow grimmjowWithGoals(GameTestHelper helper, int x, int y, int z) {
        Grimmjow grimmjow = QuincyTests.still(helper.spawn(ModEntities.GRIMMJOW.get(), x, y, z));
        grimmjow.setUp(ArrancarRank.NONE, helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        return grimmjow;
    }

    /** A real player joined in this mode at this spot in the field, a Shinigami of {@link #STRIKER} reiryoku. */
    static ServerPlayer joined(GameTestHelper helper, GameType mode, double x, double z) {
        ServerPlayer player = TestPlayers.join(helper, mode, new Vec3(x, 2.0, z));
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, STRIKER));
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
     * Releases him at once, with no hold, then brings him from just over his floor down onto it with a blow of this
     * source: his fall. Whether it landed.
     */
    static boolean fell(NamedEspada espada, DamageSource source) {
        espada.release(0);
        espada.setHealth(espada.floor() + 1.0F);
        return strike(espada, source, FELLING);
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

    /** Runs this as its test ends, passed or failed, its time-out included. */
    record Ends(Runnable end) implements GameTestListener {
        static void atEnd(GameTestHelper helper, Runnable end) {
            helper.testInfo.addListener(new Ends(end));
        }

        @Override
        public void testStructureLoaded(GameTestInfo info) {
        }

        @Override
        public void testPassed(GameTestInfo info, GameTestRunner runner) {
            end.run();
        }

        @Override
        public void testFailed(GameTestInfo info, GameTestRunner runner) {
            end.run();
        }

        @Override
        public void testAddedForRerun(GameTestInfo info, GameTestInfo rerun, GameTestRunner runner) {
        }
    }

    // ---- F1. The fall ----

    /**
     * Test F1. His floor is half his 400 while sealed, and a tenth once released, as the fall's helper releases him. The
     * blow that takes him there leaves him alive, beaten and his bar empty, taking no blow and no foe; a light holds him
     * from the next tick and carries him off, no death, nothing dropped.
     */
    @GameTest(template = "field", batch = "grimmjow_fall", timeoutTicks = 300)
    public static void heFallsAndIsLiftedAway(GameTestHelper helper) {
        Grimmjow grimmjow = grimmjow(helper, 4, 2, 4);
        Ends.atEnd(helper, () -> sweep(helper, grimmjow));
        Player striker = HollowPlayerTests.soulPlayer(helper, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER,
                new Vec3(4.5, 2.0, 6.5));
        helper.assertTrue(BleachConfig.GRIMMJOW_HEALTH.getDefault() == 400.0 && Math.abs(grimmjow.floor() - 200.0F) < SAME
                        && BossBar.progress(grimmjow) > 1.0F - SAME,
                "sealed, his floor is " + grimmjow.floor() + ", not 200, or his bar starts at " + BossBar.progress(grimmjow));
        helper.assertTrue(grimmjow.canAttack(striker), "he may not attack a soul before his fall");
        helper.assertTrue(fell(grimmjow, striker.damageSources().playerAttack(striker)), "the felling blow never landed");
        helper.assertTrue(grimmjow.isAlive() && grimmjow.isBeaten() && Math.abs(grimmjow.getHealth() - 40.0F) < SAME,
                "after the felling blow he is alive " + grimmjow.isAlive() + ", beaten " + grimmjow.isBeaten() + ", at "
                        + grimmjow.getHealth() + " health");
        helper.assertTrue(BossBar.progress(grimmjow) < SAME && grimmjow.bossBar().hidden(),
                "his bar stands at " + BossBar.progress(grimmjow) + ", hidden " + grimmjow.bossBar().hidden());
        helper.assertFalse(strike(grimmjow, striker, FELLING), "a blow landed on him beaten");
        helper.assertFalse(grimmjow.canAttack(striker), "beaten, he may still attack a soul");
        helper.assertFalse(Negacion.held(grimmjow), "a light held him inside the blow that felled him");
        helper.startSequence()
                .thenExecuteAfter(2, () -> helper.assertTrue(Negacion.held(grimmjow),
                        "no Negación held him the tick after his fall"))
                .thenWaitUntil(() -> helper.assertTrue(grimmjow.isRemoved(), "the Negación never carried him off"))
                .thenExecute(() -> {
                    helper.assertTrue(grimmjow.getRemovalReason() == Entity.RemovalReason.DISCARDED
                                    && !grimmjow.isDeadOrDying(),
                            "he went " + grimmjow.getRemovalReason() + ", dead " + grimmjow.isDeadOrDying());
                    AABB about = helper.getBounds().inflate(2.0, 24.0, 2.0);
                    int dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, about).size()
                            + helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, about).size();
                    helper.assertTrue(dropped == 0, "his going dropped " + dropped + " items and orbs");
                })
                .thenSucceed();
    }

    // ---- F2. Whom his fall credits ----

    /** Asserts that his fall credited this soul once, or left it as it was. */
    private static void credited(GameTestHelper helper, ServerPlayer soul, boolean credited, double growth, int xp,
                                 String who) {
        float reiryoku = SoulLogic.get(soul).maxReiryoku();
        boolean earned = DangaiTests.earned(soul, Milestones.GRIMMJOW);
        helper.assertTrue(Math.abs(reiryoku - (STRIKER + (credited ? growth : 0.0))) < SAME
                        && soul.totalExperience == (credited ? xp : 0) && earned == credited,
                who + " has " + reiryoku + " reiryoku, " + soul.totalExperience + " experience and the advancement "
                        + earned + ", where credited is " + credited);
    }

    /** How many times this joined soul has heard his line of this key. */
    private static long heard(ServerPlayer soul, String key) {
        return GrimmjowGroundTests.said(TestPlayers.chat(soul), key);
    }

    /**
     * Test F2. His fall credits each soul whose blow took health since he was last whole, once, the felling soul and a
     * respawned one among them, if it plays by survival's rules at the blow and at the fall. A blow struck before he was
     * whole again earns nothing, nor does a machine's for the soul it stands for. A kill past his floor credits no one.
     * His taunt comes with the first blow to leave him at three quarters of his health or under that a soul in the fight
     * hears, once, and again once he has been whole; his last word with his fall. Each is heard by the souls whose blows
     * landed since he was whole, and by no other. Kills: the taunt's share or its once; spent on the machine's unheard
     * blow; never cleared when whole (no second); heard by a soul he forgot or one who never struck him, as he dies by
     * a kill, or after his last word, as by a body felled at one blow; the last word missing, said after the strikers
     * are cleared, or to others.
     */
    @GameTest(template = "field", batch = "grimmjow_credit", timeoutTicks = 200)
    public static void hisFallCreditsEachSoulThatStruckHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        Grimmjow grimmjow = grimmjow(helper, 4, 2, 4);
        Grimmjow killed = grimmjow(helper, 11, 2, 4);
        // Never struck until the blow that fells him: no taunt is said before it.
        Grimmjow sudden = grimmjow(helper, 7, 2, 4);
        Ends.atEnd(helper, () -> sweep(helper, grimmjow, killed, sudden));
        ServerPlayer twice = joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        ServerPlayer respawned = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        ServerPlayer creative = joined(helper, GameType.CREATIVE, 5.5, 8.5);
        ServerPlayer before = joined(helper, GameType.SURVIVAL, 7.5, 8.5);
        ServerPlayer turned = joined(helper, GameType.SURVIVAL, 9.5, 8.5);
        ServerPlayer finisher = joined(helper, GameType.SURVIVAL, 11.5, 8.5);
        ServerPlayer owner = joined(helper, GameType.SURVIVAL, 13.5, 8.5);
        // A machine under the owner's id, with a soul as the joined ones have; it is in no level, so none is left behind.
        FakePlayer machine = FakePlayerFactory.get(level, new GameProfile(owner.getUUID(), "machine"));
        machine.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, STRIKER));
        int xp = BleachConfig.get(ArrancarNpcLogic.numbers(grimmjow.kind()).xp());
        double growth = HollowLogic.killGrowth(grimmjow.soul().maxReiryoku(), STRIKER, false);
        helper.assertTrue(xp > 0 && growth > 1.0, "his fall would give " + xp + " experience and " + growth + " reiryoku");
        String taunt = grimmjow.line("taunt"), fall = grimmjow.line("fall");
        // Under three quarters of his health from the machine's blow on, which no soul in the fight is there to hear.
        grimmjow.setHealth(grimmjow.getMaxHealth() * NamedEspada.TAUNT_SHARE + 1.0F);
        strike(grimmjow, machine, WOUND);
        helper.assertTrue(strike(grimmjow, before, WOUND) && grimmjow.getHealth() < grimmjow.getMaxHealth(),
                "the first blow took no health");
        helper.assertTrue(strike(grimmjow, before, WOUND) && heard(before, taunt) == 1,
                "the soul whose blows took him under three quarters heard his taunt " + heard(before, taunt) + " times");
        grimmjow.setHealth(grimmjow.getMaxHealth());
        ServerPlayer[] fresh = new ServerPlayer[1];
        helper.startSequence()
                // Whole, he forgets those blows and his taunt on his 20th tick; 21 leave one to spare.
                .thenIdle(21)
                .thenExecute(() -> {
                    helper.assertTrue(strike(grimmjow, twice, WOUND) && strike(grimmjow, twice, WOUND)
                            && grimmjow.getHealth() < grimmjow.getMaxHealth() - 1.0F, "two blows took under 1 health");
                    helper.assertTrue(strike(grimmjow, creative, WOUND) && strike(grimmjow, turned, WOUND)
                            && strike(grimmjow, respawned, WOUND) && strike(grimmjow, machine, WOUND), "a blow never landed");
                    creative.setGameMode(GameType.SURVIVAL);
                    turned.setGameMode(GameType.CREATIVE);
                    // As leaving the End does: a new player for the same soul and connection.
                    fresh[0] = server.getPlayerList().respawn(respawned, true, Entity.RemovalReason.CHANGED_DIMENSION);
                    respawned.connection.player = fresh[0];
                    fresh[0].setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, STRIKER));
                    Vec3 at = helper.absoluteVec(new Vec3(3.5, 2.0, 8.5));
                    fresh[0].teleportTo(level, at.x, at.y, at.z, 0.0F, 0.0F);
                })
                // Short of whole, he forgets no one, though a once-a-second check falls within these ticks.
                .thenIdle(25)
                .thenExecute(() -> {
                    grimmjow.setHealth(grimmjow.getMaxHealth() * NamedEspada.TAUNT_SHARE + 1.0F);
                    helper.assertTrue(strike(grimmjow, twice, WOUND) && strike(grimmjow, twice, WOUND)
                                    && heard(twice, taunt) == 1 && heard(fresh[0], taunt) == 1 && heard(before, taunt) == 1,
                            "whole again, his taunt was heard " + heard(twice, taunt) + " and " + heard(fresh[0], taunt)
                                    + " times by souls who struck him, or again by the soul he forgot");
                    helper.assertTrue(fell(grimmjow, finisher.damageSources().playerAttack(finisher)) && grimmjow.isBeaten(),
                            "the finisher's blow did not fell him");
                    helper.assertTrue(heard(finisher, fall) == 1 && heard(twice, fall) == 1 && heard(fresh[0], fall) == 1
                                    && heard(before, fall) == 0,
                            "his last word was not heard once by each soul who struck him, or was by the soul he forgot");
                    credited(helper, twice, true, growth, xp, "the soul who struck twice");
                    credited(helper, fresh[0], true, growth, xp, "the respawned soul");
                    credited(helper, finisher, true, growth, xp, "the soul whose one blow felled him");
                    credited(helper, before, false, growth, xp, "the soul who struck before he was whole again");
                    credited(helper, creative, false, growth, xp, "the soul who struck in creative");
                    credited(helper, turned, false, growth, xp, "the soul in creative at his fall");
                    credited(helper, owner, false, growth, xp, "the soul whose machine struck him");
                    helper.assertTrue(strike(killed, twice, 1.0F)
                                    && killed.hurt(level.damageSources().genericKill(), Float.MAX_VALUE),
                            "the kill past his floor never landed");
                    helper.assertTrue(killed.isDeadOrDying() && !killed.isBeaten(), "the kill past his floor was a fall");
                    credited(helper, twice, true, growth, xp, "after a kill, the soul who struck both");
                    helper.assertTrue(heard(twice, taunt) == 1, "the kill past his floor drew his taunt as he died");
                    helper.assertTrue(fell(sudden, finisher.damageSources().playerAttack(finisher)) && sudden.isBeaten()
                                    && heard(finisher, fall) == 2 && heard(finisher, taunt) == 0 && heard(twice, fall) == 1,
                            "felled at one blow, he said his last word " + heard(finisher, fall) + " times in all to its"
                                    + " soul, taunted it " + heard(finisher, taunt) + " times after, or spoke to another");
                })
                .thenSucceed();
    }

    // ---- F3. What harms him, what lifts him ----

    /**
     * Test F3. Only a creature's blow harms him: a cactus's lands nothing, the Número's does. A Gillian player's Negación
     * refuses him as busy where it lifts a Número beside him. His bar is his own, named for him and blue.
     */
    @GameTest(template = "field")
    public static void onlyACreatureHarmsHimAndNoPlayerLiftsHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Grimmjow grimmjow = grimmjow(helper, 4, 2, 4);
        ArrancarNpc numero = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.ARRANCAR.get(), 10, 2, 4));
        numero.setUp(new ArrancarRank(NUMERO, 0), level.getRandom(), ArrancarNpc.NEVER);
        Ends.atEnd(helper, () -> sweep(helper, grimmjow, numero));
        Player caster = HollowPlayerTests.soulPlayer(helper, GameType.SURVIVAL, SoulState.HOLLOW, 400.0F,
                new Vec3(7.5, 2.0, 2.5));
        SoulLogic.get(caster).setTier(PowerPath.HOLLOW, HollowTier.GILLIAN.tier());
        helper.assertTrue(Negacion.targetRefusal(caster, numero) == null,
                "a Gillian's Negación refused the Número beside him: " + Negacion.targetRefusal(caster, numero));
        helper.assertTrue(Negacion.targetRefusal(caster, grimmjow) == Negacion.Refusal.BUSY,
                "a Gillian's Negación on Grimmjow gave " + Negacion.targetRefusal(caster, grimmjow));
        float whole = grimmjow.getHealth();
        helper.assertFalse(strike(grimmjow, level.damageSources().cactus(), 5.0F) || grimmjow.getHealth() < whole,
                "a cactus harmed him");
        // A spirit creature's, as no mundane creature's blow touches a spirit (SpiritEvents.blindToSpirit).
        helper.assertTrue(strike(grimmjow, level.damageSources().mobAttack(numero), 5.0F)
                && grimmjow.getHealth() < whole, "the Número's blow never harmed him");
        ServerBossEvent bar = grimmjow.bossBar().event();
        helper.assertTrue(bar.getColor() == BossEvent.BossBarColor.BLUE
                        && bar.getName().getContents() instanceof TranslatableContents name
                        && name.getKey().equals("bossbar.bleach.grimmjow"),
                "his bar is " + bar.getColor() + ", named " + bar.getName().getString());
        helper.succeed();
    }
}
