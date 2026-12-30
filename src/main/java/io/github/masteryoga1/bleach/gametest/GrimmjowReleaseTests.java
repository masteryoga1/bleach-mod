package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BossBar;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModParticles;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.GranReyCero;
import io.github.masteryoga1.bleach.soul.Hierro;
import io.github.masteryoga1.bleach.soul.Sonido;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Grimmjow's release, his Resurrección, at half his health: what brings it, what it holds him to, what it
 * keeps of the fight and what it changes in him. Each Grimmjow is still and without free will, his AI on for one call
 * where a test asks his Sonído, and every body, beam, light and item a test leaves goes as it ends, passed or failed;
 * joined souls leave as their tests end.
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

    /** How many times this joined soul has heard his release called in chat: this blade's command, then its name. */
    static long called(ServerPlayer soul, String blade) {
        return TestPlayers.chat(soul).stream().filter(line -> line.getContents() instanceof TranslatableContents chat
                && chat.getKey().equals("chat.type.text") && chat.getArgs().length == 2
                && chat.getArgs()[1] instanceof Component words && key(words).equals("speech.bleach.release")
                && words.getContents() instanceof TranslatableContents call && call.getArgs().length == 2
                && call.getArgs()[0] instanceof Component command && key(command).equals(blade + ".command")
                && call.getArgs()[1] instanceof Component name && key(name).equals(blade)).count();
    }

    /** The key of these words, or none. */
    private static String key(Component words) {
        return words.getContents() instanceof TranslatableContents translated ? translated.getKey() : "";
    }

    /**
     * Whether he steps by Sonído this way as far as his dodge would, his AI on for this one call: a body with no goals,
     * as {@link GrimmjowFallTests#grimmjow} makes, runs nothing for it.
     */
    static boolean steps(Grimmjow grimmjow, Vec3 way) {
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

    // ---- R3. What his release changes ----

    /**
     * Test R3. Released, his soul is an Arrancar's in Resurrección, so by the player arts' own rules his Hierro turns
     * more of a soul's blow and his Sonído reaches farther, and his pace and blow rise by his origin's released
     * numbers. His bar is the same one, white and named for his release. He calls his release once to the soul in the
     * fight and to none out of it, its burst is heard at his feet in the hostile sounds and seen at his chest, and it
     * throws back the aware soul 2 blocks from him, not one 8 away nor a creative one 2 away. His Cero gathering
     * fizzles and his running goal stops. A body loaded from his save has neither modifier, and a body of each keeper's
     * type, one for each row, has its call and released bar's lines, Pantera's command canon's. Kills: his soul left
     * sealed; either modifier missing, wrong in amount or operation, or saved; the bar's name or colour, or a second bar;
     * the call missing or to a bystander; the burst's sound or its players' category; the push missing, unmarked,
     * towards him, as far as 8 blocks or on a creative soul; the cancel kept to a Gran Rey Cero; the stop dropped; a
     * keeper's type that makes no body, a row with no keeper or a keeper whose look is no row's; and a lang line missing.
     */
    @GameTest(template = "field", batch = "grimmjow_credit")
    public static void hisReleaseChangesHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Grimmjow grimmjow = GrimmjowFallTests.grimmjowWithGoals(helper, 4, 2, 4);
        CeroBeam[] beam = new CeroBeam[1];
        Grimmjow[] twin = new Grimmjow[1];
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            TravelTests.discard(beam);
            TravelTests.discard(twin);
            GrimmjowFallTests.sweep(helper, grimmjow);
        });
        // Two blocks south of him and in the fight; eight east, out of the fight and the burst's reach; two north, in
        // creative, which sees spirits but is never pushed.
        ServerPlayer near = GrimmjowFallTests.joined(helper, GameType.SURVIVAL, 4.5, 6.5);
        ServerPlayer far = GrimmjowFallTests.joined(helper, GameType.SURVIVAL, 12.5, 4.5);
        ServerPlayer maker = GrimmjowFallTests.joined(helper, GameType.CREATIVE, 4.5, 2.5);
        helper.assertTrue(GrimmjowFallTests.strike(grimmjow, near, WOUND), "the near soul's blow never landed");
        // His Cero begun outside its goal, as C2 begins it, so only the release's own cancel ends it; his float goal
        // begun through its wrapper, so only the release's stop ends it.
        List<WrappedGoal> goals = List.copyOf(grimmjow.goalSelector.getAvailableGoals());
        WrappedGoal cero = goals.stream().filter(goal -> goal.getPriority() == 1).toList().get(1);
        WrappedGoal floating = goals.stream().filter(goal -> goal.getGoal() instanceof FloatGoal).findFirst().orElseThrow();
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_CERO_BREAKS_BLOCKS, false, () -> cero.getGoal().start());
        floating.start();
        beam[0] = grimmjow.chargingBeam();
        helper.assertTrue(beam[0] != null && beam[0].kind() == CeroBeam.Kind.CERO && !cero.isRunning()
                        && floating.isRunning(), "no Cero of his gathered outside its goal, or his float goal is idle");
        TestPlayers.watchEffects(near);
        for (ServerPlayer player : List.of(near, far, maker)) {
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = false;
        }
        SoulData soul = grimmjow.soul();
        DamageSource blow = near.damageSources().playerAttack(near);
        float hierro = Hierro.multiplier(grimmjow, blow, GrimmjowFallTests.STRIKER, soul.maxReiryoku());
        double reach = Sonido.distance(soul, -1);
        double pace = grimmjow.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double harm = grimmjow.getAttributeValue(Attributes.ATTACK_DAMAGE);
        ServerBossEvent bar = grimmjow.bossBar().event();
        grimmjow.release(0);
        List<Packet<?>> effects = TestPlayers.takeEffects(near);

        // Both under their caps at the defaults: sealed, his reach is 14.7 of 16, and released his Hierro's share 0.686.
        helper.assertTrue(ArrancarLogic.released(soul)
                        && Hierro.multiplier(grimmjow, blow, GrimmjowFallTests.STRIKER, soul.maxReiryoku()) < hierro
                        && Sonido.distance(soul, -1) > reach,
                "released, his soul is sealed, his Hierro turns no more or his Sonído reaches no farther than " + reach);
        AttributeModifier speed = grimmjow.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(ArrancarLogic.SPEED_ID);
        AttributeModifier damage = grimmjow.getAttribute(Attributes.ATTACK_DAMAGE).getModifier(ArrancarLogic.DAMAGE_ID);
        helper.assertTrue(speed != null && speed.amount() > 0.0 && speed.amount() == ArrancarLogic.speedBonus(soul)
                        && speed.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE
                        && grimmjow.getAttributeValue(Attributes.MOVEMENT_SPEED) > pace,
                "released, his pace rose by " + speed + " from " + pace);
        double times = ArrancarLogic.damageMultiplier(soul);
        helper.assertTrue(damage != null && times > 1.0
                        && damage.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                        && Math.abs(grimmjow.getAttributeValue(Attributes.ATTACK_DAMAGE) - harm * times) < SAME,
                "released, his blow rose by " + damage + " from " + harm + ", not " + times + " times");
        helper.assertTrue(grimmjow.bossBar().event() == bar && bar.getColor() == BossEvent.BossBarColor.WHITE
                        && key(bar.getName()).equals("bossbar.bleach.grimmjow.released"),
                "released, his bar is " + bar.getColor() + " and named " + bar.getName());

        String blade = "arrancar_blade.bleach.pantera";
        helper.assertTrue(called(near, blade) == 1 && called(far, blade) == 0, "his release was called "
                + called(near, blade) + " times to the soul in the fight and " + called(far, blade) + " to the one out");
        Vec3 feet = grimmjow.position();
        helper.assertTrue(GranReyCeroTests.near(GranReyCeroTests.heard(effects, ModSounds.RESURRECCION.get(),
                                SoundSource.HOSTILE), GranReyCeroTests.asSent(grimmjow.position()),
                        GranReyCeroTests.HEARD_NEAR) == 1
                        && GranReyCeroTests.near(GranReyCeroTests.seen(effects, ModParticles.RELEASE.get()), feet,
                                GranReyCeroTests.SEEN_NEAR) == 1,
                "the near soul did not hear his release once in the hostile sounds, or see it once at his feet");
        helper.assertTrue(near.getDeltaMovement().z > 0.5 && near.hurtMarked,
                "the near soul was thrown " + near.getDeltaMovement() + ", marked " + near.hurtMarked);
        helper.assertTrue(far.getDeltaMovement().lengthSqr() == 0.0 && !far.hurtMarked,
                "the soul 8 blocks off was thrown " + far.getDeltaMovement());
        helper.assertTrue(maker.getDeltaMovement().lengthSqr() == 0.0 && !maker.hurtMarked,
                "the creative soul 2 blocks off was thrown " + maker.getDeltaMovement());
        helper.assertTrue(beam[0].isRemoved() && !beam[0].isFired() && grimmjow.chargingBeam() == null
                        && goals.stream().noneMatch(WrappedGoal::isRunning),
                "his release did not fizzle his gathering Cero, or left a goal of his running");

        // Never added: a twin from his save.
        twin[0] = ModEntities.GRIMMJOW.get().create(level);
        helper.assertTrue(twin[0] != null, "no Grimmjow could be made");
        CompoundTag saved = new CompoundTag();
        grimmjow.addAdditionalSaveData(saved);
        twin[0].readAdditionalSaveData(saved);
        helper.assertTrue(twin[0].getAttribute(Attributes.MOVEMENT_SPEED).getModifier(ArrancarLogic.SPEED_ID) == null
                        && twin[0].getAttribute(Attributes.ATTACK_DAMAGE).getModifier(ArrancarLogic.DAMAGE_ID) == null,
                "a body loaded from his save keeps his release's pace or blow");

        // Every named Espada's lines, read by the keys his release asks: a body of each keeper's type, never added, and
        // so one for each row.
        JsonObject lang = JsonParser.parseString(new String(BankaiFormTests.asset(helper, "lang/en_us.json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        List<NamedEspada> bodies = EspadaKeeper.all().stream().<NamedEspada>map(keeper -> keeper.type().create(level))
                .toList();
        helper.assertTrue(bodies.stream().allMatch(body -> body != null) && bodies.size() == NamedEspada.rows().size()
                        && Set.copyOf(bodies.stream().map(NamedEspada::look).toList())
                        .equals(Set.copyOf(NamedEspada.rows().stream().map(NamedEspada.Row::look).toList())),
                "a named Espada's row has no keeper's body here, or a keeper's type no row: " + bodies);
        for (NamedEspada body : bodies) {
            String type = EntityType.getKey(body.getType()).getPath(), his = "arrancar_blade.bleach." + body.look().blade();
            for (String line : List.of("speech.bleach.release", his + ".command", "bossbar.bleach." + type + ".released")) {
                helper.assertTrue(lang.has(line), "the lang has no line " + line);
            }
        }
        helper.assertTrue(lang.get(blade + ".command").getAsString().equals("Kishire"),
                "Pantera's command is " + lang.get(blade + ".command"));
        helper.succeed();
    }
}
