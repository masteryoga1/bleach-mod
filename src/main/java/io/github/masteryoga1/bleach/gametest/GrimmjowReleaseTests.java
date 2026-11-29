package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BossBar;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.GranReyCero;
import io.github.masteryoga1.bleach.soul.SoulState;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Grimmjow's release, his Resurrección, at half his health: what brings it, what it holds him to, and what it
 * keeps of the fight. Each Grimmjow is still and without free will, his AI on for one call where a test asks his
 * Sonído, and every body, beam, light and item a test leaves goes as it ends, passed or failed; joined souls leave as
 * their tests end.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowReleaseTests {
    /** A blow that takes at least 1 health at the defaults, sealed or released, as {@link GrimmjowFallTests}'s does. */
    private static final float WOUND = 20.0F;
    /** The least step of an Arrancar NPC's Sonído, as its dodge asks it; ArrancarNpc keeps its own to its package. */
    private static final double DODGE_MIN_STEP = 2.0;
    private static final float SAME = 1.0E-3F;

    private GrimmjowReleaseTests() {
    }

    // ---- Helpers ----

    /** How many times this joined soul has heard his line of this key. */
    private static long heard(ServerPlayer soul, String key) {
        return GrimmjowGroundTests.said(TestPlayers.chat(soul), key);
    }

    /**
     * Whether he steps by Sonído this way as far as his dodge would, his AI on for this one call: a body with no goals,
     * as {@link GrimmjowFallTests#grimmjow} makes, runs nothing for it.
     */
    private static boolean steps(Grimmjow grimmjow, Vec3 way) {
        grimmjow.setNoAi(false);
        try {
            return grimmjow.sonido(way, BleachConfig.get(BleachConfig.ARRANCAR_NPC_SONIDO_DODGE_BLOCKS), DODGE_MIN_STEP);
        } finally {
            grimmjow.setNoAi(true);
        }
    }

    /** Asserts that his release holds him this many ticks after it came: he stands still, and no blow lands. */
    private static void held(GameTestHelper helper, Grimmjow grimmjow, Player striker, int ticks) {
        helper.assertTrue(grimmjow.isImmobile() && !GrimmjowFallTests.strike(grimmjow, striker, WOUND)
                        && grimmjow.getHealth() == grimmjow.getMaxHealth(),
                ticks + " ticks into his release he may move, or a blow landed: he is at " + grimmjow.getHealth());
    }

    // ---- R1. His release ----

    /**
     * Test R1. Sealed, his floor is half his 400, and the blow that would take him past it, his Gran Rey Cero
     * gathering, releases him as it ends: alive, unbeaten, whole, his floor a tenth, his bar full again from empty, the
     * gather fizzled unfired and his minute kept. Held, he stands still, steps nowhere by Sonído where a sealed one of
     * him steps, and no blow lands. Under his sealed floor no Gran Rey Cero may begin, and a blow releases him;
     * released, one may with more than the blood above his new floor. A command's kill and the void kill two more of
     * him, held. A client's copy of him reads him released, a body loaded from his save sealed. His hold ends after 40
     * ticks; then a blow lands, a second release changes nothing, and the blow onto his new floor is his fall. Kills:
     * either share; no release, or one inside the floor's hook; the heal; the gather kept, or its minute given back;
     * the hold's clause on blows, on stillness or on his Sonído, or its length two or more ticks off; the bypass
     * dropped; a bar on the fall's share alone; a Gran Rey Cero's gate on either fixed floor, or off by one; a release
     * only for a blow from above his floor; the form unsynced or saved; and a second release that heals or holds.
     */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void halfHisHealthReleasesHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Grimmjow grimmjow = GrimmjowFallTests.grimmjow(helper, 4, 2, 4);
        Grimmjow killed = GrimmjowFallTests.grimmjow(helper, 10, 2, 4);
        Grimmjow voided = GrimmjowFallTests.grimmjow(helper, 13, 2, 4);
        Husk prey = MenosTests.husk(helper, 8, 13);
        CeroBeam[] beam = new CeroBeam[1];
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            TravelTests.discard(beam);
            GrimmjowFallTests.sweep(helper, grimmjow, killed, voided, prey);
        });
        Player striker = HollowPlayerTests.soulPlayer(helper, GameType.SURVIVAL, SoulState.SHINIGAMI,
                GrimmjowFallTests.STRIKER, new Vec3(4.5, 2.0, 7.5));
        float share = (float) (grimmjow.getMaxHealth() * BleachConfig.get(BleachConfig.ESPADA_GRAN_REY_CERO_SHARE));
        grimmjow.setHealth(share);
        helper.assertTrue(NamedEspada.RELEASE_TICKS == 40 && !grimmjow.isReleased()
                        && Math.abs(grimmjow.floor() - 200.0F) < SAME && Math.abs(BossBar.progress(grimmjow) - 0.5F) < SAME,
                "sealed at " + share + " over a floor of " + grimmjow.floor() + ", his bar stands at "
                        + BossBar.progress(grimmjow) + ", or his release holds him " + NamedEspada.RELEASE_TICKS + " ticks");
        grimmjow.setTarget(prey);
        KidoTests.withConfig(BleachConfig.GRAN_REY_CERO_BREAKS_BLOCKS, false,
                () -> beam[0] = grimmjow.startGranReyCero(grimmjow.granReyCeroSpec()));
        long readyAt = grimmjow.granReyCeroReadyAt();
        grimmjow.setHealth(grimmjow.floor() + 1.0F);
        helper.assertTrue(beam[0] != null && grimmjow.chargingBeam() == beam[0] && BossBar.progress(grimmjow) < 0.01F,
                "no Gran Rey Cero of his gathered, or just over his floor his bar stands at " + BossBar.progress(grimmjow));
        helper.assertTrue(GrimmjowFallTests.strike(grimmjow, striker, GrimmjowFallTests.FELLING) && grimmjow.isReleased()
                        && grimmjow.isAlive() && !grimmjow.isBeaten() && grimmjow.getHealth() == grimmjow.getMaxHealth()
                        && Math.abs(grimmjow.floor() - 40.0F) < SAME && BossBar.progress(grimmjow) > 1.0F - SAME,
                "after the blow onto half his health he is released " + grimmjow.isReleased() + ", beaten "
                        + grimmjow.isBeaten() + ", at " + grimmjow.getHealth() + " over a floor of " + grimmjow.floor());
        helper.assertTrue(beam[0].isRemoved() && !beam[0].isFired() && grimmjow.chargingBeam() == null
                        && grimmjow.granReyCeroReadyAt() == readyAt,
                "his release did not fizzle his gathering Gran Rey Cero, or gave back his minute");
        held(helper, grimmjow, striker, 0);

        // His Sonído as far as his dodge goes, along the open field: a sealed one of him steps, the held one does not.
        Vec3 south = new Vec3(0.0, 0.0, 1.0);
        helper.assertTrue(steps(voided, south), "sealed and free, he stepped nowhere by Sonído");
        helper.assertFalse(steps(grimmjow, south), "held by his release, he stepped by Sonído");

        // Under his sealed floor no Gran Rey Cero may begin, and one blow there releases him.
        killed.setHealth(100.0F);
        helper.assertFalse(killed.mayGranReyCero(), "sealed at 100, he may begin a Gran Rey Cero");
        killed.setHealth(150.0F);
        GrimmjowFallTests.strike(killed, striker, WOUND);
        helper.assertTrue(killed.isReleased() && killed.getHealth() == killed.getMaxHealth()
                        && Math.abs(killed.floor() - 40.0F) < SAME,
                "a blow under his sealed floor left him released " + killed.isReleased() + " at " + killed.getHealth());
        float least = killed.floor() + GranReyCero.blood();
        killed.setHealth(100.0F);
        boolean may = killed.mayGranReyCero();
        killed.setHealth(least);
        boolean edge = killed.mayGranReyCero();
        killed.setHealth(least + 1.0F);
        helper.assertTrue(may && !edge && killed.mayGranReyCero(), "released, at 100, " + least + " and "
                + (least + 1.0F) + " he may begin a Gran Rey Cero: " + may + ", " + edge + ", " + killed.mayGranReyCero());

        // Two more of him held: what passes every floor kills him all the same.
        voided.release(NamedEspada.RELEASE_TICKS);
        helper.assertTrue(killed.isImmobile() && voided.isImmobile(), "the two more of him are not held");
        helper.assertTrue(killed.hurt(level.damageSources().genericKill(), Float.MAX_VALUE)
                        && voided.hurt(level.damageSources().fellOutOfWorld(), Float.MAX_VALUE)
                        && killed.isDeadOrDying() && voided.isDeadOrDying() && !killed.isBeaten() && !voided.isBeaten(),
                "held by his release, a command's kill or the void did not kill him, or was a fall");

        // Never added: a client's copy of him, sent what his body has that a new one lacks, and a twin from his save.
        Grimmjow copy = ModEntities.GRIMMJOW.get().create(level);
        Grimmjow twin = ModEntities.GRIMMJOW.get().create(level);
        helper.assertTrue(copy != null && twin != null, "no Grimmjow could be made");
        copy.getEntityData().assignValues(grimmjow.getEntityData().getNonDefaultValues());
        CompoundTag saved = new CompoundTag();
        grimmjow.addAdditionalSaveData(saved);
        twin.readAdditionalSaveData(saved);
        helper.assertTrue(copy.isReleased() && !twin.isReleased(),
                "a client's copy of him reads him sealed, or a body loaded from his save released");
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> held(helper, grimmjow, striker, 20))
                .thenIdle(18)
                .thenExecute(() -> held(helper, grimmjow, striker, 38))
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(!grimmjow.isImmobile() && GrimmjowFallTests.strike(grimmjow, striker, WOUND)
                                    && grimmjow.getHealth() < grimmjow.getMaxHealth(),
                            "41 ticks into his release he stands still, or no blow lands");
                    float struck = grimmjow.getHealth();
                    grimmjow.release(NamedEspada.RELEASE_TICKS);
                    helper.assertTrue(grimmjow.getHealth() == struck && !grimmjow.isImmobile(),
                            "released again, he was healed to " + grimmjow.getHealth() + " or held");
                    grimmjow.setHealth(grimmjow.floor());
                    helper.assertTrue(BossBar.progress(grimmjow) < SAME,
                            "at his released floor his bar stands at " + BossBar.progress(grimmjow));
                    helper.assertTrue(GrimmjowFallTests.fell(grimmjow, striker.damageSources().playerAttack(striker))
                                    && grimmjow.isBeaten() && Math.abs(grimmjow.getHealth() - 40.0F) < SAME,
                            "the blow onto a tenth of his health was not his fall: beaten " + grimmjow.isBeaten() + ", at "
                                    + grimmjow.getHealth());
                })
                .thenSucceed();
    }

    // ---- R2. What his release keeps ----

    /**
     * Test R2. His release keeps the fight. The soul who struck him sealed and heard his taunt is still one he speaks to
     * and credits: released and whole, he forgets no one on his 20th ticks; his taunt comes once more, with the first
     * blow to leave him at three quarters of his health or under, heard by the soul of each half; and his fall is heard
     * once by both and credits both. Kills: his strikers or his taunt forgotten at the release, and the whole-rule
     * holding once released.
     */
    @GameTest(template = "field", batch = "grimmjow_credit", timeoutTicks = 100)
    public static void hisReleaseKeepsTheFight(GameTestHelper helper) {
        Grimmjow grimmjow = GrimmjowFallTests.grimmjow(helper, 4, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> GrimmjowFallTests.sweep(helper, grimmjow));
        ServerPlayer sealed = GrimmjowFallTests.joined(helper, GameType.SURVIVAL, 1.5, 8.5);
        ServerPlayer released = GrimmjowFallTests.joined(helper, GameType.SURVIVAL, 7.5, 8.5);
        String taunt = grimmjow.line("taunt"), fall = grimmjow.line("fall");
        grimmjow.setHealth(grimmjow.getMaxHealth() * NamedEspada.TAUNT_SHARE + 1.0F);
        helper.assertTrue(GrimmjowFallTests.strike(grimmjow, sealed, WOUND) && heard(sealed, taunt) == 1,
                "sealed, the soul whose blow took him under three quarters heard his taunt " + heard(sealed, taunt)
                        + " times");
        grimmjow.setHealth(grimmjow.floor() + 1.0F);
        helper.assertTrue(GrimmjowFallTests.strike(grimmjow, sealed, GrimmjowFallTests.FELLING) && grimmjow.isReleased()
                && grimmjow.getHealth() == grimmjow.getMaxHealth(), "the blow onto half his health did not release him");
        helper.startSequence()
                // Whole and released through two of his 20th ticks, and his hold over.
                .thenIdle(NamedEspada.RELEASE_TICKS + 1)
                .thenExecute(() -> {
                    grimmjow.setHealth(grimmjow.getMaxHealth() * NamedEspada.TAUNT_SHARE + 1.0F);
                    helper.assertTrue(GrimmjowFallTests.strike(grimmjow, released, WOUND)
                                    && heard(sealed, taunt) == 2 && heard(released, taunt) == 1,
                            "released, his taunt was heard " + heard(sealed, taunt) + " times in all by the soul who"
                                    + " struck him sealed and " + heard(released, taunt) + " by the one who struck him"
                                    + " released");
                    helper.assertTrue(GrimmjowFallTests.fell(grimmjow, released.damageSources().playerAttack(released))
                                    && grimmjow.isBeaten() && heard(sealed, fall) == 1 && heard(released, fall) == 1,
                            "his fall was not heard once by the soul of each half");
                    helper.assertTrue(DangaiTests.earned(sealed, Milestones.GRIMMJOW)
                                    && DangaiTests.earned(released, Milestones.GRIMMJOW),
                            "his fall did not credit the soul of each half");
                })
                .thenSucceed();
    }
}
