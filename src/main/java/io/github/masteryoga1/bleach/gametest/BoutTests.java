package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Captain;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BankaiLogic;
import io.github.masteryoga1.bleach.soul.BankaiTrial;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.CaptainGame;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.FieldTrial;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.soul.JinzenLogic;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.HillWorks;
import io.github.masteryoga1.bleach.world.OfficerKeeper;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for a bout with a division's officer, one that wins a seat or a post, the captain's test, and him set to fight. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BoutTests {
    private static final Vec3 MIDDLE = new Vec3(8.5, 2.0, 8.5), NEAR_IT = new Vec3(9.5, 2.0, 8.5);
    private static final String WORDS = "message.bleach.gotei.bout.";
    /** The day a member asks for its bout on. */
    private static final long DAY = 7L;

    private BoutTests() {
    }

    /** An officer on the field's floor, who does nothing of himself unless he may think. */
    private static DivisionOfficer officer(GameTestHelper helper, Vec3 at, boolean thinks) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), at);
        officer.setNoAi(!thinks);
        return officer;
    }

    /** A mock Shinigami of this strength, standing here. */
    private static Player soul(GameTestHelper helper, float reiryoku, Vec3 at) {
        Player soul = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, reiryoku));
        soul.setPos(helper.absoluteVec(at));
        return soul;
    }

    /** A soul in survival beside the middle, whose chat and action bar are kept here. */
    private static Player asker(GameTestHelper helper, List<Component> told) {
        return NamedEspadaSupport.soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 500.0F,
                helper.absoluteVec(NEAR_IT), told);
    }

    /** The world's time, but late enough in a world just made that a bout begun five seconds sooner began in it. */
    private static long now(GameTestHelper helper) {
        return Math.max(100L, HollowPlayerTests.now(helper));
    }

    private static void tick(Player asker, long now) {
        Bout.tick(asker, SoulLogic.get(asker), now);
    }

    /** Ticks this soul's bout here, where it ends, and a tick sooner, where it does not yet. */
    private static void endsAt(GameTestHelper helper, Player asker, long at) {
        tick(asker, at - 1L);
        helper.assertTrue(Bout.of(asker) != null, "the bout ended by the tick before " + at);
        tick(asker, at);
    }

    /** Begins this soul's bout with this officer five seconds ago, or fails saying why not, so that it runs from now on. */
    private static Bout running(GameTestHelper helper, Player asker, DivisionOfficer officer, long now) {
        return running(helper, asker, officer, now, Bout.begin(asker, officer, now - 100L));
    }

    private static Bout running(GameTestHelper helper, Player asker, DivisionOfficer officer, long now, Bout.Start start) {
        Bout bout = Bout.of(asker);
        helper.assertTrue(start == Bout.Start.STARTED && bout != null, "the bout did not begin: " + start);
        for (long at = now - 99L; at < now; at++) {
            tick(asker, at);
        }
        helper.assertFalse(bout.running() || officer.fights(asker), "the bout ran before its five seconds were out");
        tick(asker, now);
        helper.assertTrue(bout.running() && officer.fights(asker), "the bout did not run once they were");
        return bout;
    }

    /** How often these lines say this, or -1 for a key without words. */
    private static long told(List<Component> lines, String key) {
        return Language.getInstance().has(key) ? lines.stream().filter(line -> GateTests.says(line, key, -1)).count() : -1L;
    }

    private static boolean near(double value, double expected) {
        return Math.abs(value - expected) < 0.01;
    }

    /**
     * He is as strong a soul as his foe, with 45 health and three more for each root of its reiryoku, and a blow of 2 and a
     * tenth more, times its Zanjutsu and the config's shares. No blow takes him below a tenth of it, where he is beaten. Once
     * it is over he is whole again, himself, held and back where he stood and faced, with no bind, rime, weight or fire left.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void theOfficerYields(GameTestHelper helper) {
        DivisionOfficer officer = officer(helper, MIDDLE, false);
        DamageSources sources = helper.getLevel().damageSources();
        double[][] sums = {{100.0, 75.0, 3.0}, {400.0, 105.0, 4.0}, {1_000.0, 139.868, 5.162}, {2_500.0, 195.0, 7.0}};
        for (double[] row : sums) {
            Player soul = soul(helper, (float) row[0], NEAR_IT);
            double cut = SoulLogic.zanjutsuMultiplier(SoulLogic.get(soul));
            officer.takeUp(soul);
            helper.assertTrue(near(officer.getMaxHealth(), row[1]) && officer.getHealth() == officer.getMaxHealth()
                            && near(officer.getAttributeValue(Attributes.ATTACK_DAMAGE), row[2] * cut)
                            && SoulLogic.get(officer).maxReiryoku() == (float) row[0],
                    "against " + row[0] + " reiryoku he has " + officer.getMaxHealth() + " health and a blow of "
                            + officer.getAttributeValue(Attributes.ATTACK_DAMAGE));
        }
        Player soul = soul(helper, 400.0F, NEAR_IT);
        KidoTests.withConfig(BleachConfig.BOUT_HEALTH, 2.0, () -> KidoTests.withConfig(BleachConfig.BOUT_BLOW, 0.5,
                () -> officer.takeUp(soul)));
        helper.assertTrue(near(officer.getMaxHealth(), 210.0) && near(officer.getAttributeValue(Attributes.ATTACK_DAMAGE),
                2.0 * SoulLogic.zanjutsuMultiplier(SoulLogic.get(soul))), "the config's shares do not count");
        Vec3 home = officer.position();
        float yaw = officer.getYRot();
        officer.fight();
        officer.hurt(sources.playerAttack(soul), 10_000.0F);
        helper.assertTrue(officer.beaten() && officer.isAlive() && near(officer.getHealth(), 21.0),
                "a blow of 10,000 left him " + officer.getHealth() + ", beaten: " + officer.beaten());
        for (var effect : List.of(ModEffects.BAKUDO_HELD, ModEffects.BAKUDO_BOUND, ModEffects.RIME, ModEffects.WEIGHT)) {
            officer.addEffect(new MobEffectInstance(effect, 200), soul);
        }
        officer.igniteForSeconds(5.0F);
        officer.moveTo(home.x + 3.0, home.y, home.z, yaw + 90.0F, 0.0F);
        officer.standDown();
        helper.assertTrue(officer.position().equals(home) && officer.getYRot() == yaw && officer.getMaxHealth() == 40.0F
                        && officer.getHealth() == 40.0F && officer.getAttributeValue(Attributes.ATTACK_DAMAGE) == 2.0
                        && officer.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 1.0 && !officer.isOnFire()
                        && officer.getActiveEffects().isEmpty() && SoulLogic.get(officer).maxReiryoku() == 600.0F
                        && officer.foe() == null && !officer.isPushable() && officer.floor() == 0.0F
                        && !officer.hurt(sources.playerAttack(soul), 5.0F),
                "his fight left on him " + officer.getActiveEffects() + ", " + officer.getHealth() + " of "
                        + officer.getMaxHealth() + " health, or him at " + officer.position());
        officer.discard();
        helper.succeed();
    }

    /**
     * His foe's blow, arrow, Getsuga Tenshō and binds reach him while the fight runs, and neither before nor after. Nobody
     * else's ever do, nor do a creature's blow, fire, a fall, a potion or a blast his foe set off.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void onlyHisFoeReachesHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DamageSources sources = level.damageSources();
        DivisionOfficer officer = officer(helper, MIDDLE, false);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, 3, 2, 12);
        Player foe = soul(helper, 400.0F, NEAR_IT), other = soul(helper, 400.0F, NEAR_IT);
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        for (String when : List.of("before", "in", "after")) {
            if (when.equals("before")) {
                officer.takeUp(foe);
            } else if (when.equals("in")) {
                officer.fight();
            } else {
                officer.standDown();
            }
            for (Player soul : List.of(foe, other)) {
                boolean may = soul == foe && when.equals("in");
                String who = (soul == foe ? "his foe's " : "another's ");
                for (DamageSource source : List.of(sources.playerAttack(soul), sources.arrow(arrow, soul),
                        BankaiSpiritTests.getsuga(level, arrow, soul))) {
                    officer.invulnerableTime = 0;
                    helper.assertTrue(officer.hurt(source, 1.0F) == may, who + source.getMsgId() + " " + when + " the fight");
                }
                helper.assertTrue(SpiritProjectiles.mayStrike(soul, officer) == may
                        && KidoLogic.mayBind(soul, officer) == may, who + "arts " + when + " the fight");
            }
            officer.invulnerableTime = 0;
            for (DamageSource source : List.of(sources.mobAttack(husk), sources.onFire(), sources.fall(), sources.magic(),
                    sources.indirectMagic(arrow, other))) {
                helper.assertFalse(officer.hurt(source, 1.0F), source.getMsgId() + " reached him " + when + " the fight");
            }
            float health = officer.getHealth();
            level.explode(foe, officer.getX() + 1.5, officer.getY() + 0.5, officer.getZ(), 2.0F,
                    Level.ExplosionInteraction.NONE);
            helper.assertTrue(officer.getHealth() == health && !officer.isAffectedByPotions() && !officer.canBeSeenAsEnemy(),
                    "he may be blown up, hunted or drugged " + when + " the fight");
        }
        husk.discard();
        officer.discard();
        helper.succeed();
    }

    /**
     * He walks to a foe on his own ground. One he cannot reach, on a ledge or on air, he comes to by a flash step once three
     * seconds have gone by and not before, at its height, and strikes; held by a Bakudō he does not.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void heComesToAFoeOutOfReach(GameTestHelper helper) {
        BlockPos.betweenClosed(new BlockPos(9, 5, 4), new BlockPos(11, 5, 6))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        List<Vec3> stands = List.of(new Vec3(6.5, 2.0, 1.5), new Vec3(10.5, 6.0, 5.5), new Vec3(10.5, 6.0, 9.5),
                new Vec3(10.5, 6.0, 13.5));
        List<Player> foes = stands.stream().map(at -> soul(helper, 400.0F, at)).toList();
        List<DivisionOfficer> officers = stands.stream().map(at -> officer(helper, new Vec3(2.5, 2.0, at.z), true)).toList();
        officers.get(3).addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 200));
        helper.startSequence().thenExecute(() -> {
            for (int row = 0; row < stands.size(); row++) {
                officers.get(row).takeUp(foes.get(row));
                officers.get(row).fight();
            }
        }).thenExecuteAfter(55, () -> assertHurt(helper, foes, List.of(true, false, false, false)))
                .thenExecuteAfter(10, () -> {
                    assertHurt(helper, foes, List.of(true, true, true, false));
                    helper.assertTrue(near(officers.get(1).getY(), foes.get(1).getY()), "he is not on the ledge, but at "
                            + helper.relativeVec(officers.get(1).position()));
                    QuincyArtsTests.discardAll(officers);
                }).thenSucceed();
    }

    /** Asserts which of these souls have been struck. */
    private static void assertHurt(GameTestHelper helper, List<Player> foes, List<Boolean> struck) {
        List<Boolean> hurt = foes.stream().map(foe -> foe.getHealth() < foe.getMaxHealth()).toList();
        helper.assertTrue(hurt.equals(struck), "walked to, on a ledge, on air, held off: struck " + hurt);
    }

    /**
     * The officer's blow that would leave the asker at 2 health or less does nothing, and loses it the bout: its health, its
     * absorption and its totem stay as they were, and the Hollow in it, here sure to wake at a blow near death, sleeps on.
     * One that absorption takes, or that leaves it more, ends nothing, whatever the difficulty but Peaceful makes of it.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void theAskerIsSpared(GameTestHelper helper) {
        long now = now(helper);
        DivisionOfficer officer = officer(helper, MIDDLE, false);
        // Its health, its absorption, the blow, and whether that loses the bout.
        float[][] rows = {{20, 0, 100, 1}, {20, 4, 4, 0}, {3, 4, 2, 0}, {3, 0, 1, 1}};
        KidoTests.withConfig(BleachConfig.VISORED_TAKEOVER_CHANCE, 1.0, () -> {
            for (float[] row : rows) {
                Player asker = asker(helper, new ArrayList<>());
                BankaiSpiritTests.ready(SoulLogic.get(asker), now);
                HihioZabimaruTests.clearingOnFailure(() -> Bout.end(asker, Bout.End.CALLED_OFF), () -> {
                    Bout bout = running(helper, asker, officer, now);
                    asker.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(row[1]);
                    asker.setAbsorptionAmount(row[1]);
                    asker.setHealth(row[0]);
                    asker.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
                    asker.hurt(helper.getLevel().damageSources().mobAttack(officer), row[2]);
                    boolean lost = row[3] > 0.0F;
                    helper.assertTrue(bout.end() == (lost ? Bout.End.LOST : null)
                                    && lost == (asker.getHealth() + asker.getAbsorptionAmount() == row[0] + row[1])
                                    && asker.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
                                    && !VisoredLogic.takenOver(SoulLogic.get(asker)),
                            "a blow of " + row[2] + " on " + row[0] + " health and " + row[1] + " absorption left "
                                    + asker.getHealth() + " and " + asker.getAbsorptionAmount() + ", the end " + bout.end());
                });
                Bout.end(asker, Bout.End.CALLED_OFF);
            }
        });
        officer.discard();
        helper.succeed();
    }

    /** One way for a bout to end: how it is known, whether that uses up the day's try and breaks it off, and its cause. */
    private record Way(Bout.End end, boolean spent, boolean brokenOff, BiConsumer<Player, DivisionOfficer> cause) {
    }

    /** Runs this on Peaceful, within this one call, so that no tick sees it. */
    private static void onPeaceful(ServerLevel level, Runnable what) {
        MinecraftServer server = level.getServer();
        Difficulty difficulty = server.getWorldData().getDifficulty();
        server.setDifficulty(Difficulty.PEACEFUL, true);
        try {
            what.run();
        } finally {
            server.setDifficulty(difficulty, true);
        }
    }

    /**
     * Every way a bout ends, each once, on the tick after its cause at the latest, with its one line and nothing left: no
     * bout, and the officer whole, held and back where he stood. The asker may be 19 blocks off for as long as it likes, and
     * 21 for three seconds; it has five minutes from the end of the count, which it saw in five lines. An officer killed is
     * no loss of the asker's. The server's stop is its own call here, as posting one would stop everything.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void everyWayABoutEnds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DamageSources sources = level.damageSources();
        long now = now(helper);
        List<Way> ways = List.of(
                new Way(Bout.End.WON, true, false, (asker, officer) -> officer.hurt(sources.playerAttack(asker), 10_000.0F)),
                new Way(Bout.End.LOST, true, false, (asker, officer) -> asker.hurt(sources.mobAttack(officer), 100.0F)),
                new Way(Bout.End.OVER, true, false, (asker, officer) -> endsAt(helper, asker, now + 6_000L)),
                new Way(Bout.End.STRAYED, true, true, (asker, officer) -> {
                    Vec3 stood = asker.position();
                    asker.setPos(stood.add(0.0, 19.0, 0.0));
                    tick(asker, now + 100L);
                    asker.setPos(stood.add(0.0, 21.0, 0.0));
                    endsAt(helper, asker, now + 160L);
                }),
                new Way(Bout.End.LEFT, true, true,
                        (asker, officer) -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(asker))),
                new Way(Bout.End.LEFT, true, true, (asker, officer) -> {
                    Player respawned = asker(helper, new ArrayList<>());
                    respawned.setUUID(asker.getUUID());
                    tick(respawned, now + 1L);
                }),
                new Way(Bout.End.DIED, true, true, (asker, officer) -> {
                    asker.setHealth(0.0F);
                    NeoForge.EVENT_BUS.post(new LivingDeathEvent(asker, sources.generic()));
                }),
                new Way(Bout.End.UNFIT, true, true,
                        (asker, officer) -> SoulLogic.changeState(SoulLogic.get(asker), SoulState.HOLLOW)),
                new Way(Bout.End.TAKEN_OVER, true, true, (asker, officer) -> {
                    BankaiSpiritTests.ready(SoulLogic.get(asker), now);
                    helper.assertTrue(VisoredEvents.startTakeover(asker, SoulLogic.get(asker), false, now), "no Hollow woke");
                }),
                new Way(Bout.End.ELSEWHERE, true, true,
                        (asker, officer) -> asker.setData(SoulAttachments.FIELD_TRIAL, FieldTrial.NONE.begun(now))),
                new Way(Bout.End.GONE, false, true, (asker, officer) -> officer.hurt(sources.genericKill(), Float.MAX_VALUE)),
                new Way(Bout.End.CALLED_OFF, false, true, (asker, officer) -> KidoTests.withConfig(BleachConfig.GOTEI_ENABLED,
                        false, () -> tick(asker, now + 1L))),
                new Way(Bout.End.CALLED_OFF, false, true, (asker, officer) -> onPeaceful(level, () -> tick(asker, now + 1L))),
                new Way(Bout.End.CALLED_OFF, false, true, (asker, officer) -> Bout.callOffAll()));
        for (Way way : ways) {
            DivisionOfficer officer = officer(helper, MIDDLE, false);
            Vec3 home = officer.position();
            List<Component> told = new ArrayList<>();
            Player asker = asker(helper, told);
            HihioZabimaruTests.clearingOnFailure(() -> Bout.end(asker, Bout.End.CALLED_OFF), () -> {
                Bout bout = running(helper, asker, officer, now);
                way.cause().accept(asker, officer);
                tick(asker, now + 1L);
                String line = way.end().key();
                helper.assertTrue(bout.end() == way.end() && Bout.of(asker) == null && !Bout.end(asker, Bout.End.WON)
                                && way.end().spent() == way.spent() && way.end().brokenOff() == way.brokenOff()
                                && told(told, line) == 1,
                        way.end() + " came to " + bout.end() + ", and said " + told);
                helper.assertTrue(told(told, WORDS + "begun") == 1 && told(told, WORDS + "count") == 5
                        && told(told, WORDS + "start") == 1, "a bout begins with " + told);
                helper.assertTrue(officer.foe() == null && (!officer.isAlive() || officer.position().equals(home)
                        && officer.getHealth() == 40.0F && !officer.hurt(sources.playerAttack(asker), 1.0F)),
                        way.end() + " left the officer at " + officer.position() + ", " + officer.getHealth() + " health");
            });
            VisoredEvents.endAll(asker, SoulLogic.get(asker), now);
            officer.discard();
        }
        helper.assertTrue(ways.stream().map(Way::end).distinct().count() == Bout.End.values().length, "an end is missing");
        helper.assertTrue(told(List.of(), WORDS + "away") == 0 && told(List.of(), "bossbar.bleach.gotei_bout") == 0,
                "the clock, or the call back to the bout, has no words");
        helper.succeed();
    }

    /**
     * Neither of the two harms the other before the bout runs, nor once he is beaten. While it does, both do, and nobody
     * else's blow, arrow or potion harms the asker, nor a creature's, nor fire, though a fall does; nor does the asker harm
     * anyone else. No harmful effect of another's takes hold of it, thrown or not, but a kind one does, and one of the
     * officer's or of nobody's. Once it is over a stranger's blow lands again.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void nobodyElseJoinsIn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DamageSources sources = level.damageSources();
        long now = now(helper);
        DivisionOfficer officer = officer(helper, MIDDLE, false);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, 3, 2, 12);
        Player asker = asker(helper, new ArrayList<>()), other = asker(helper, new ArrayList<>());
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        ThrownPotion thrown = new ThrownPotion(level, other);
        AreaEffectCloud cloud = new AreaEffectCloud(level, asker.getX(), asker.getY(), asker.getZ());
        cloud.setOwner(other);
        Runnable clear = () -> {
            Bout.end(asker, Bout.End.CALLED_OFF);
            husk.discard();
            officer.discard();
        };
        HihioZabimaruTests.clearingOnFailure(clear, () -> {
            Bout.begin(asker, officer, now - 100L);
            helper.assertFalse(lands(asker, sources.mobAttack(officer)) || lands(officer, sources.playerAttack(asker)),
                    "one of the two harmed the other before the bout ran");
            tick(asker, now);
            helper.assertTrue(lands(asker, sources.mobAttack(officer)) && lands(officer, sources.playerAttack(asker)),
                    "one of the two did not harm the other in the bout");
            for (DamageSource source : List.of(sources.playerAttack(other), sources.arrow(arrow, other),
                    sources.mobAttack(husk), sources.indirectMagic(thrown, other), sources.onFire(), sources.lava())) {
                helper.assertFalse(lands(asker, source) || lands(officer, source), source.getMsgId() + " from "
                        + source.getEntity() + " harmed one of the two");
            }
            for (DamageSource source : List.of(sources.playerAttack(asker), sources.arrow(arrow, asker),
                    BankaiSpiritTests.getsuga(level, arrow, asker))) {
                helper.assertFalse(lands(husk, source) || lands(other, source), "the asker's " + source.getMsgId()
                        + " harmed another in its bout");
            }
            helper.assertTrue(lands(asker, sources.fall()), "a fall did not hurt the asker");
            for (Entity from : List.of(other, husk, thrown, cloud)) {
                helper.assertTrue(!asker.addEffect(new MobEffectInstance(MobEffects.POISON, 100), from)
                                && asker.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100), from),
                        "a poison of " + from + " took hold of the asker, or a cure did not");
                asker.removeAllEffects();
            }
            helper.assertTrue(asker.addEffect(new MobEffectInstance(MobEffects.POISON, 100), officer)
                            && asker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100)),
                    "an effect of the officer's, or one of nobody's, did not take hold of the asker");
            officer.invulnerableTime = 0;
            officer.hurt(sources.playerAttack(asker), 10_000.0F);
            helper.assertFalse(lands(asker, sources.mobAttack(officer)), "beaten, he struck on");
            tick(asker, now + 1L);
            helper.assertTrue(lands(asker, sources.playerAttack(other)) && lands(husk, sources.playerAttack(asker)),
                    "the bout over, it still kept others out");
        });
        clear.run();
        helper.succeed();
    }

    /** Whether a small blow of this source lands on this creature, past the last one's immunity. */
    private static boolean lands(LivingEntity body, DamageSource source) {
        body.invulnerableTime = 0;
        return body.hurt(source, 1.0F);
    }

    /**
     * Each thing that keeps a soul from a bout does, with a reason of its own that has words, and nothing is begun. Its batch
     * is its own, as the rings of other tests' fights with an inner Hollow might leave this one's no room.
     */
    @GameTest(template = "field", batch = "bout", timeoutTicks = 20)
    public static void aBoutIsRefused(GameTestHelper helper) {
        long now = now(helper);
        DivisionOfficer officer = officer(helper, MIDDLE, false);
        Map<Bout.Start, Consumer<Player>> causes = new EnumMap<>(Bout.Start.class);
        causes.put(Bout.Start.WATCHING, asker -> asker.setHealth(0.0F));
        causes.put(Bout.Start.ALREADY, asker -> Bout.begin(asker, officer, now));
        causes.put(Bout.Start.BANKAI_TRIAL, asker -> BankaiTrial.begin(asker, now));
        causes.put(Bout.Start.FIELD_TRIAL, asker -> asker.setData(SoulAttachments.FIELD_TRIAL, FieldTrial.NONE.begun(now)));
        causes.put(Bout.Start.INNER_HOLLOW, asker -> VisoredEvents.beginDuel(asker, SoulLogic.get(asker), now, true));
        causes.put(Bout.Start.JINZEN, asker -> {
            asker.startUsingItem(InteractionHand.MAIN_HAND);
            JinzenLogic.begin(asker, SoulLogic.get(asker), now);
            JinzenLogic.open(asker, SoulLogic.get(asker), now);
        });
        causes.put(Bout.Start.UNFIT, asker -> SoulLogic.changeState(SoulLogic.get(asker), SoulState.HOLLOW));
        causes.put(Bout.Start.NO_OFFICER, asker -> asker.setPos(asker.position().add(0.0, 40.0, 0.0)));
        causes.put(Bout.Start.TAKEN, asker -> officer.takeUp(asker(helper, new ArrayList<>())));
        causes.forEach((refusal, cause) -> {
            Player asker = BankaiSpiritTests.wielder(helper, NEAR_IT);
            Runnable clear = () -> {
                Bout.end(asker, Bout.End.CALLED_OFF);
                officer.standDown();
                BankaiTrialTests.clear(asker);
                BankaiSpiritTests.end(now, asker);
            };
            KidoTests.withConfig(BleachConfig.BANKAI_TRIAL_SPIRIT_TESTS, false,
                    () -> HihioZabimaruTests.clearingOnFailure(clear, () -> {
                cause.accept(asker);
                Bout.Start start = Bout.begin(asker, Bout.officerNear(asker), now);
                helper.assertTrue(start == refusal && told(List.of(), refusal.key()) == 0
                        && (refusal == Bout.Start.ALREADY || Bout.of(asker) == null), refusal + " came to " + start);
            }));
            clear.run();
        });
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> helper.assertTrue(
                Bout.begin(asker(helper, new ArrayList<>()), officer, now) == Bout.Start.OFF
                        && told(List.of(), Bout.Start.OFF.key()) == 0, "a bout began with the ranks off"));
        onPeaceful(helper.getLevel(), () -> helper.assertTrue(
                Bout.begin(asker(helper, new ArrayList<>()), officer, now) == Bout.Start.PEACEFUL
                        && told(List.of(), Bout.Start.PEACEFUL.key()) == 0, "a bout began on Peaceful"));
        helper.assertTrue(causes.size() == Bout.Start.STRANGER.ordinal() - 3, "a refusal is missing");
        officer.discard();
        helper.succeed();
    }

    /** The record of a member in this seat of this division, with this many orders served there and no bout yet. */
    private static ShinigamiProgress.Gotei record(Division division, int seat, int served) {
        return new ShinigamiProgress.Gotei(division.number(), seat, served, ShinigamiProgress.Gotei.Order.NONE,
                ShinigamiProgress.NEVER, 0, ShinigamiProgress.NEVER, ShinigamiProgress.NEVER, "", true);
    }

    /** An asker with this record, whose blade is in the last slot of its hotbar. */
    private static Player member(GameTestHelper helper, ShinigamiProgress.Gotei record, List<Component> told) {
        Player member = asker(helper, told);
        Gotei.setRecord(SoulLogic.get(member), record);
        member.getInventory().setItem(8, ZanpakutoTests.asauchi());
        return member;
    }

    private static DivisionOfficer officerOf(GameTestHelper helper, Division division) {
        DivisionOfficer officer = officer(helper, MIDDLE, false);
        officer.setDivision(division);
        return officer;
    }

    /** How often the officer says this line in chat, or -1 for one without words. */
    private static long spoken(List<Component> lines, String last) {
        String key = WORDS + "says." + last;
        return Language.getInstance().has(key) ? NamedEspadaSupport.said(lines, key) : -1L;
    }

    /** One who asks the Sixth's officer for a bout: its record, what is amiss with it, and his answer, null for a yes. */
    private record Ask(ShinigamiProgress.Gotei record, Consumer<Player> cause, @Nullable Bout.Start answer) {
    }

    /**
     * A Fourth Seat with two orders done there may ask its own division's officer for a bout, once a day, with a blade on
     * its hotbar or in its off hand. Whoever may not has the reason, what it lacks itself before what else is in the way, and
     * each reason has the officer's words. Being told so changes nothing. The soul screen says to ask, to one whose seat and
     * orders are what he wants.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void whoMayAskForABout(GameTestHelper helper) {
        long now = now(helper);
        DivisionOfficer officer = officerOf(helper, Division.SIXTH);
        ShinigamiProgress.Gotei ready = record(Division.SIXTH, 4, 2);
        Consumer<Player> nothing = asker -> { };
        Consumer<Player> onTrial = asker -> asker.setData(SoulAttachments.FIELD_TRIAL, FieldTrial.NONE.begun(now));
        Consumer<Player> packed = asker -> asker.getInventory().setItem(9, asker.getInventory().removeItemNoUpdate(8));
        List<Ask> asks = List.of(
                new Ask(ready, nothing, null),
                new Ask(record(Division.SIXTH, 4, 5), nothing, null),
                new Ask(record(Division.SIXTH, 4, 1), nothing, Bout.Start.ORDERS),
                new Ask(record(Division.SIXTH, 4, 1).boutOn(DAY), nothing, Bout.Start.ORDERS),
                new Ask(record(Division.SIXTH, 5, 2), nothing, Bout.Start.LOW_SEAT),
                new Ask(record(Division.SIXTH, 0, 2), nothing, Bout.Start.LOW_SEAT),
                new Ask(record(Division.SIXTH, 9, 2), onTrial, Bout.Start.LOW_SEAT),
                new Ask(record(Division.SIXTH, 2, 5), nothing, Bout.Start.HIGH_SEAT),
                new Ask(ready.boutOn(DAY), nothing, Bout.Start.DAY_SPENT),
                new Ask(ready.boutOn(DAY), packed, Bout.Start.DAY_SPENT),
                new Ask(ready.boutOn(DAY - 1L), nothing, null),
                new Ask(record(Division.SECOND, 4, 2), nothing, Bout.Start.STRANGER),
                new Ask(ready.resigned(), nothing, Bout.Start.STRANGER),
                new Ask(ready, packed, Bout.Start.NO_BLADE),
                new Ask(ready, packed.andThen(onTrial), Bout.Start.NO_BLADE),
                new Ask(ready, asker -> asker.setItemInHand(InteractionHand.OFF_HAND,
                        asker.getInventory().removeItemNoUpdate(8)), null),
                new Ask(ready, asker -> ShinigamiLogic.lend(SoulLogic.get(asker), now), Bout.Start.UNFIT),
                new Ask(ready, asker -> asker.setHealth(0.0F), Bout.Start.WATCHING),
                new Ask(ready, onTrial, Bout.Start.FIELD_TRIAL),
                new Ask(ready, asker -> officer.takeUp(asker(helper, new ArrayList<>())), Bout.Start.TAKEN));
        asks.forEach(ask -> assertAnswered(helper, officer, ask, now));
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false,
                () -> assertAnswered(helper, officer, new Ask(ready, nothing, Bout.Start.OFF), now));
        onPeaceful(helper.getLevel(),
                () -> assertAnswered(helper, officer, new Ask(ready, nothing, Bout.Start.PEACEFUL), now));
        for (Bout.Start start : Bout.Start.values()) {
            helper.assertTrue(start == Bout.Start.STARTED || start.compareTo(Bout.Start.CANON) > 0 || told(List.of(),
                    "screen.bleach.dialogue.officer." + start.said()) == 0, "the officer has no words for " + start);
        }
        officer.discard();
        helper.succeed();
    }

    private static void assertAnswered(GameTestHelper helper, DivisionOfficer officer, Ask ask, long now) {
        Player asker = member(helper, ask.record(), new ArrayList<>());
        SoulData data = SoulLogic.get(asker);
        ask.cause().accept(asker);
        Bout.Start answer = Bout.seatRefusal(asker, officer, DAY, now);
        String who = ask.record() + ", who should be answered " + ask.answer() + ", ";
        helper.assertTrue(answer == ask.answer() && (answer == null || Bout.beginForSeat(asker, officer, DAY, now) == answer)
                && Bout.of(asker) == null && Gotei.record(data).equals(ask.record()), who + "is answered " + answer);
        Component row = Gotei.boutLine(data);
        int seat = ask.record().seat();
        boolean ready = Gotei.enabled() && ask.record().served() >= (seat == 4 ? 2 : 5) && seat >= 2 && seat <= 4
                && answer != Bout.Start.CANON && (seat != 2 || answer != Bout.Start.FIRST);
        // The First's Third Seat has one post over it, and so has the Thirteenth's while canon's captain keeps his.
        String prize = seat == 4 ? "top" : seat == 2 ? "haori" : answer == Bout.Start.FIRST
                || BleachConfig.get(BleachConfig.CANON_POSTS) ? "badge" : "badge_or_haori";
        helper.assertTrue(ready ? row != null && told(List.of(row), "screen.bleach.soul.gotei.bout." + prize) == 1
                : row == null, who + "reads " + row);
        officer.standDown();
    }

    /** What a member's bout came to: its end, the record it left, and what the member was told. */
    private record Fought(Bout.End end, ShinigamiProgress.Gotei left, List<Component> told) {
    }

    /** A member with this record in a bout with its own hall's officer, for the seat or an operator's, until this ends it. */
    private static Fought fight(GameTestHelper helper, ShinigamiProgress.Gotei record, boolean forSeat,
                                BiConsumer<Player, DivisionOfficer> cause) {
        long now = now(helper);
        DivisionOfficer officer = officerOf(helper, Division.of(record.division()));
        List<Component> told = new ArrayList<>();
        Player member = member(helper, record, told);
        try {
            Bout bout = running(helper, member, officer, now, forSeat ? Bout.beginForSeat(member, officer, DAY, now - 100L)
                    : Bout.begin(member, officer, now - 100L));
            helper.assertTrue(Gotei.record(SoulLogic.get(member)).equals(record), "a bout took its try before its end");
            cause.accept(member, officer);
            tick(member, now + 1L);
            return new Fought(bout.end(), Gotei.record(SoulLogic.get(member)), told);
        } finally {
            Bout.end(member, Bout.End.CALLED_OFF);
            DivisionPosts.get(helper.getLevel().getServer()).release(member.getUUID());
            officer.discard();
        }
    }

    /**
     * A member that beats its own hall's officer is in the Third Seat, with its orders counted from none again, its day's
     * try used up and the order it has out still out. The officer has a line for it, and in the Eleventh one more as they
     * begin. A bout that an operator begins wins a Ninth Seat nothing, nor a Fourth with its orders done, and takes no try.
     * One that beats him with a blow that takes its own power, as Mugetsu does, has won all the same.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void theThirdSeatIsWonOnce(GameTestHelper helper) {
        BiConsumer<Player, DivisionOfficer> beats = (member, officer) ->
                officer.hurt(helper.getLevel().damageSources().playerAttack(member), 10_000.0F);
        ShinigamiProgress.Gotei.Order out = new ShinigamiProgress.Gotei.Order("hunt", 4, 3, 0);
        for (Division division : List.of(Division.SIXTH, Division.ELEVENTH)) {
            Fought won = fight(helper, record(division, 4, 2).withOrder(out), true, beats);
            helper.assertTrue(won.end() == Bout.End.WON
                            && won.left().equals(record(division, 3, 0).withOrder(out).boutOn(DAY))
                            && told(won.told(), "message.bleach.order.risen") == 1 && spoken(won.told(), "won") == 1
                            && spoken(won.told(), "eleventh") == (division == Division.ELEVENTH ? 1 : 0),
                    "a bout in the " + division + " came to " + won);
        }
        for (int seat : new int[] {9, 4}) {
            Fought idle = fight(helper, record(Division.SIXTH, seat, 2), false, beats);
            helper.assertTrue(idle.end() == Bout.End.WON && idle.left().equals(record(Division.SIXTH, seat, 2))
                    && told(idle.told(), "chat.type.text") == 0, "an operator's bout came to " + idle);
        }
        BiConsumer<Player, DivisionOfficer> spends = (member, officer) -> SoulLogic.get(member).setShinigami(SoulLogic
                .get(member).shinigami().withPowerLentUntil(HollowPlayerTests.now(helper) + 100L));
        Bout.End spent = fight(helper, record(Division.SIXTH, 4, 2), true, beats.andThen(spends)).end();
        Bout.End lent = fight(helper, record(Division.SIXTH, 4, 2), true, spends).end();
        helper.assertTrue(spent == Bout.End.WON && lent == Bout.End.UNFIT, "one that beat him with the last of its power came"
                + " to " + spent + ", one that only lost it to " + lent);
        helper.succeed();
    }

    /**
     * A bout for the seat takes the try of the day it was asked for on, and only as it ends: lost, out of time or left, there
     * is no other until the next day, and if it was fought to its end the officer has a kind word. Once he is gone, or it is
     * called off, the member may ask again at once. None of them costs it its seat or its orders. One that comes back as
     * another player object has used up its try too, and one that an operator reseats wins nothing, though it has beaten him.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void aLostBoutWaitsForTheNextDay(GameTestHelper helper) {
        DamageSources sources = helper.getLevel().damageSources();
        long now = now(helper);
        ShinigamiProgress.Gotei ready = record(Division.SIXTH, 4, 2), ninth = record(Division.SIXTH, 9, 0);
        DivisionOfficer next = officerOf(helper, Division.SIXTH);
        for (Way way : List.of(
                new Way(Bout.End.LOST, true, false, (member, officer) -> member.hurt(sources.mobAttack(officer), 100.0F)),
                new Way(Bout.End.OVER, true, false, (member, officer) -> endsAt(helper, member, now + 6_000L)),
                new Way(Bout.End.LEFT, true, true,
                        (member, officer) -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(member))),
                new Way(Bout.End.LEFT, true, true, (member, officer) -> {
                    Player back = member(helper, ready, new ArrayList<>());
                    back.setUUID(member.getUUID());
                    tick(back, now + 1L);
                    Gotei.setRecord(SoulLogic.get(member), Gotei.record(SoulLogic.get(back)));
                }),
                new Way(Bout.End.GONE, false, true,
                        (member, officer) -> officer.hurt(sources.genericKill(), Float.MAX_VALUE)),
                new Way(Bout.End.CALLED_OFF, false, true, (member, officer) -> Bout.end(member, Bout.End.CALLED_OFF)))) {
            Fought done = fight(helper, ready, true, way.cause());
            helper.assertTrue(done.end() == way.end() && done.left().equals(way.spent() ? ready.boutOn(DAY) : ready)
                            && told(done.told(), "chat.type.text") == (way.brokenOff() ? 0 : 1) && (way.brokenOff()
                            || spoken(done.told(), way.end().name().toLowerCase(Locale.ROOT)) == 1),
                    way.end() + " came to " + done);
            assertAnswered(helper, next, new Ask(done.left(), asker -> { }, way.spent() ? Bout.Start.DAY_SPENT : null), now);
        }
        Fought reseated = fight(helper, ready, true, (member, officer) -> {
            officer.hurt(sources.playerAttack(member), 10_000.0F);
            Gotei.setRecord(SoulLogic.get(member), ninth);
        });
        helper.assertTrue(reseated.end() == Bout.End.CALLED_OFF && reseated.left().equals(ninth), "reseated: " + reseated);
        next.discard();
        helper.succeed();
    }

    /** A blow at the officer: its name, what is in the hand, what it comes as, and what a lieutenant's bout has of it. */
    private record Blow(String name, ItemStack held, Function<Player, DamageSource> source, Set<Bout.Art> shows) {
    }

    /** Another soul's blade with this spirit's name, so that nothing of its art comes on top of the blow, at this stage. */
    private static ItemStack blade(GameTestHelper helper, ResourceKey<ZanpakutoSpirit> key, ZanpakutoStage stage) {
        ItemStack blade = ZanpakutoTests.someoneElsesBlade(helper, key);
        ZanpakutoItem.setStage(blade, ZanpakutoTests.spirit(helper, key), stage);
        return blade;
    }

    /** What may come at him in a bout, and which of the four arts each is. */
    private static List<Blow> blows(GameTestHelper helper) {
        Arrow orb = new Arrow(EntityType.ARROW, helper.getLevel());
        Function<Player, DamageSource> swing = asker -> asker.damageSources().playerAttack(asker);
        Set<Bout.Art> none = Set.of(), blade = Set.of(Bout.Art.BLADE), hand = Set.of(Bout.Art.HAND);
        return List.of(new Blow("an Asauchi", ZanpakutoTests.asauchi(), swing, blade),
                new Blow("Zangetsu, always released", blade(helper, ZanpakutoSpirits.ZANGETSU, ZanpakutoStage.SHIKAI), swing,
                        blade),
                new Blow("Senbonzakura's hilt", blade(helper, ZanpakutoSpirits.SENBONZAKURA, ZanpakutoStage.SHIKAI), swing,
                        blade),
                new Blow("the hand Senbonzakura Kageyoshi leaves empty", blade(helper, ZanpakutoSpirits.SENBONZAKURA,
                        ZanpakutoStage.BANKAI), swing, hand),
                new Blow("Suzumebachi sealed", blade(helper, ZanpakutoSpirits.SUZUMEBACHI, ZanpakutoStage.SEALED), swing,
                        blade),
                new Blow("Suzumebachi's sting", blade(helper, ZanpakutoSpirits.SUZUMEBACHI, ZanpakutoStage.SHIKAI), swing,
                        Set.of(Bout.Art.BLADE, Bout.Art.HAND)),
                new Blow("a bare hand", ItemStack.EMPTY, swing, hand),
                new Blow("an iron sword", new ItemStack(Items.IRON_SWORD), swing, none),
                new Blow("a Hadō", ZanpakutoTests.asauchi(), asker -> hado(helper, asker), Set.of(Bout.Art.KIDO)),
                new Blow("a Getsuga Tenshō", ZanpakutoTests.asauchi(),
                        asker -> BankaiSpiritTests.getsuga(helper.getLevel(), orb, asker), none),
                new Blow("a Visored's Cero", ItemStack.EMPTY,
                        asker -> CeroBeam.sourceOf(helper.getLevel(), asker, orb, CeroBeam.Kind.CERO), none),
                new Blow("an arrow", ItemStack.EMPTY, asker -> asker.damageSources().arrow(orb, asker), none),
                new Blow("thorns", ItemStack.EMPTY, asker -> asker.damageSources().thorns(asker), none));
    }

    private static DamageSource hado(GameTestHelper helper, Player asker) {
        return CeroBeam.sourceOf(helper.getLevel(), asker, new Arrow(EntityType.ARROW, helper.getLevel()),
                new CeroBeam.Kind(KidoEvents.HADO, true, 1));
    }

    /** Asserts that nothing but these is still owed, and that his bar names those and no other, or his name for none. */
    private static void assertOwed(GameTestHelper helper, Bout bout, DivisionOfficer officer, Set<Bout.Art> left,
                                   String after) {
        String bar = officer.bar().event().getName().getString();
        boolean named = left.isEmpty() == bar.startsWith(officer.getDisplayName().getString());
        for (Bout.Art art : Bout.Art.values()) {
            String key = WORDS + "art." + art.name().toLowerCase(Locale.ROOT);
            named &= told(List.of(), key) == 0 && bar.contains(Component.translatable(key).getString()) == left.contains(art);
        }
        helper.assertTrue(named && bout.owed().equals(left), after + " left " + bout.owed() + " owed, and his bar at " + bar
                + ", not " + left);
    }

    /**
     * In a bout for the lieutenant's post each blow strikes off what it is and no more. On his floor with something owed the
     * officer is unhurt and unbeaten, and says once what he has yet to see. The last of it, here a blow within a second of a
     * real flash step, beats him, and the post and the seat are the asker's.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void allFourArtsMustLand(GameTestHelper helper) {
        ShinigamiProgress.Gotei ready = record(Division.SIXTH, 3, 5);
        DivisionOfficer officer = officerOf(helper, Division.SIXTH);
        ServerPlayer asker = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        BankaiSpiritTests.stand(helper, asker, NEAR_IT);
        SoulData soul = SoulLogic.get(asker);
        soul.setLevel(Stat.HOHO, 10);
        Gotei.setRecord(soul, ready);
        DivisionPosts posts = DivisionPosts.get(asker.server);
        DivisionPosts.Post post = new DivisionPosts.Post(Division.SIXTH, 2);
        Runnable clear = () -> {
            Bout.end(asker, Bout.End.CALLED_OFF);
            Gotei.leave(asker, soul, posts);
            officer.discard();
        };
        helper.startSequence().thenIdle(2).thenExecute(() -> HihioZabimaruTests.clearingOnFailure(clear, () -> {
            long now = now(helper);
            for (Blow blow : blows(helper)) {
                Player mock = member(helper, ready, new ArrayList<>());
                mock.setItemInHand(InteractionHand.MAIN_HAND, blow.held());
                Bout bout = running(helper, mock, officer, now, Bout.beginForSeat(mock, officer, DAY, now - 100L));
                Set<Bout.Art> left = EnumSet.range(Bout.Art.BLADE, Bout.Art.STEP);
                left.removeAll(blow.shows());
                helper.assertTrue(lands(officer, blow.source().apply(mock)), blow.name() + " did not land");
                assertOwed(helper, bout, officer, left, blow.name());
                Bout.end(mock, Bout.End.CALLED_OFF);
            }
            for (long since : new long[] {0L, 20L, 21L, -1L, now - ShinigamiProgress.NEVER}) {
                helper.assertTrue(Bout.followsStep(now - since, now) == (since == 0L || since == 20L),
                        "a blow " + since + " ticks after a flash step is taken for what it is not");
            }

            asker.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
            Bout bout = running(helper, asker, officer, now, Bout.beginForSeat(asker, officer, DAY, now - 100L));
            helper.assertTrue(spoken(TestPlayers.chat(asker), "badge") == 1, "he said " + TestPlayers.chat(asker));
            DamageSource swing = asker.damageSources().playerAttack(asker);
            officer.hurt(swing, 10_000.0F);
            asker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            lands(officer, swing);
            lands(officer, hado(helper, asker));
            tick(asker, now + 1L);
            assertOwed(helper, bout, officer, Set.of(Bout.Art.STEP), "sword, hand and Hadō");
            helper.assertTrue(bout.end() == null && !officer.beaten() && near(officer.getHealth(), 13.45)
                    && spoken(TestPlayers.chat(asker), "owed") == 1, "with a step owed he has " + officer.getHealth()
                    + " health and his bout came to " + bout.end() + ", told " + TestPlayers.chat(asker));
            helper.assertTrue(AmorTests.steps(asker), "it took no flash step");
            lands(officer, swing);
            assertOwed(helper, bout, officer, Set.of(), "a blow after a flash step");
            tick(asker, now + 2L);
            helper.assertTrue(bout.end() == Bout.End.WON
                            && Gotei.record(soul).equals(record(Division.SIXTH, 2, 0).boutOn(DAY))
                            && asker.getUUID().equals(posts.holder(post).id())
                            && spoken(TestPlayers.chat(asker), "won.badge") == 1,
                    "won, it is " + Gotei.record(soul) + " and the post is with " + posts.holder(post));
        })).thenExecute(clear).thenSucceed();
    }

    /**
     * In the Eleventh nothing is owed in that bout, and the sword alone harms him: any other blow is told so and does
     * nothing, though {@code /kill} still ends him. The bout for the Third Seat there takes every blow.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void theBladeAloneInTheEleventh(GameTestHelper helper) {
        ShinigamiProgress.Gotei ready = record(Division.ELEVENTH, 3, 5);
        BiConsumer<Player, DivisionOfficer> tries = (member, officer) -> {
            boolean third = Gotei.record(SoulLogic.get(member)).seat() == 4;
            for (Blow blow : blows(helper)) {
                member.setItemInHand(InteractionHand.MAIN_HAND, blow.held());
                helper.assertTrue(lands(officer, blow.source().apply(member)) == (third || blow.shows()
                        .contains(Bout.Art.BLADE)), blow.name() + " in the Eleventh, for the Third Seat: " + third);
            }
            assertOwed(helper, Bout.of(member), officer, Set.of(), "a bout in the Eleventh");
            member.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
            officer.hurt(member.damageSources().playerAttack(member), 10_000.0F);
        };
        Fought won = fight(helper, ready, true, tries), third = fight(helper, record(Division.ELEVENTH, 4, 2), true, tries);
        long refused = blows(helper).stream().filter(blow -> !blow.shows().contains(Bout.Art.BLADE)).count();
        helper.assertTrue(won.end() == Bout.End.WON && won.left().equals(record(Division.ELEVENTH, 2, 0).boutOn(DAY))
                && spoken(won.told(), "badge.eleventh") == 1 && spoken(won.told(), "eleventh") == 0
                && told(won.told(), WORDS + "sword_alone") == refused && third.end() == Bout.End.WON
                && told(third.told(), WORDS + "sword_alone") == 0, "the sword alone came to " + won + ", and " + third);
        Fought killed = fight(helper, ready, true,
                (member, officer) -> officer.hurt(member.damageSources().genericKill(), Float.MAX_VALUE));
        helper.assertTrue(killed.end() == Bout.End.GONE && killed.left().equals(ready), "killed, he left " + killed);
        helper.succeed();
    }

    /**
     * The officer is 1.2 times as strong for a post as for the Third Seat. Two that beat one of a division each in the same
     * tick do not both have its post: the second is told that it went to another, stays what it was and may ask again that
     * day, but not while the first serves. Once the first has not for longer than {@code post_hours}, the second wins it, and
     * the first is a Third Seat when it is next looked at.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void aPostIsTakenOnce(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        DivisionPosts posts = DivisionPosts.get(server);
        DivisionPosts.Post post = new DivisionPosts.Post(Division.ELEVENTH, 2);
        ShinigamiProgress.Gotei ready = record(Division.ELEVENTH, 3, 5), risen = record(Division.ELEVENTH, 2, 0).boutOn(DAY);
        long now = now(helper), clock = BossLedger.now(server);
        List<Component> toldFirst = new ArrayList<>(), toldSecond = new ArrayList<>();
        Player first = member(helper, ready, toldFirst), second = member(helper, ready, toldSecond);
        List<Player> both = List.of(first, second);
        List<DivisionOfficer> officers = both.stream().map(each -> officerOf(helper, Division.ELEVENTH)).toList();
        try {
            for (int i = 0; i < 2; i++) {
                both.get(i).setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
                running(helper, both.get(i), officers.get(i), now,
                        Bout.beginForSeat(both.get(i), officers.get(i), DAY, now - 100L));
            }
            double health = officers.get(0).getMaxHealth();
            double blow = officers.get(0).getAttributeValue(Attributes.ATTACK_DAMAGE);
            helper.assertTrue(near(health, 134.498) && near(blow, 5.083), "he has " + health + " health, a blow of " + blow);
            for (int i = 0; i < 2; i++) {
                officers.get(i).hurt(both.get(i).damageSources().playerAttack(both.get(i)), 10_000.0F);
            }
            both.forEach(each -> tick(each, now + 1L));
            helper.assertTrue(posts.holder(post).id().equals(first.getUUID())
                            && Gotei.record(SoulLogic.get(first)).equals(risen)
                            && Gotei.record(SoulLogic.get(second)).equals(ready) && spoken(toldFirst, "won.badge") == 1
                            && told(toldSecond, Bout.End.WON.key()) == 1 && spoken(toldSecond, "gone") == 1,
                    "two won it: " + posts.holder(post) + ", told " + toldFirst + " and " + toldSecond);
            assertAnswered(helper, officers.get(1), new Ask(ready, asker -> { }, Bout.Start.HELD), now);

            posts.take(post, first.getUUID(), "Hana", clock - 168L * ArrancarRoster.TICKS_PER_HOUR - 1L);
            running(helper, second, officers.get(1), now, Bout.beginForSeat(second, officers.get(1), DAY, now - 100L));
            officers.get(1).invulnerableTime = 0;
            officers.get(1).hurt(second.damageSources().playerAttack(second), 10_000.0F);
            tick(second, now + 1L);
            Gotei.keep(first, SoulLogic.get(first), posts, clock);
            helper.assertTrue(posts.holder(post).id().equals(second.getUUID())
                            && Gotei.record(SoulLogic.get(second)).equals(risen)
                            && Gotei.record(SoulLogic.get(first)).seat() == 3
                            && told(toldFirst, "message.bleach.gotei.post.lost") == 1,
                    "the long absent holder's post is with " + posts.holder(post) + ", and he is told " + toldFirst);
        } finally {
            both.forEach(each -> {
                Bout.end(each, Bout.End.CALLED_OFF);
                posts.release(each.getUUID());
            });
            QuincyArtsTests.discardAll(officers);
        }
        helper.succeed();
    }

    /**
     * A Third Seat may ask for the lieutenant's post with five orders done there, while no player holds it who serves. With
     * {@code canon_posts} on, canon's lieutenants keep theirs, which it hears whatever it has done, and only the Thirteenth's
     * is free; a Fourth Seat still asks for the Third.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void whoMayAskForAPost(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        DivisionPosts posts = DivisionPosts.get(server);
        long now = now(helper), clock = BossLedger.now(server);
        DivisionOfficer officer = officerOf(helper, Division.SIXTH);
        Consumer<Player> nothing = asker -> { };
        ShinigamiProgress.Gotei ready = record(Division.SIXTH, 3, 5);
        UUID hana = UUID.randomUUID();
        try {
            for (Ask ask : List.of(new Ask(ready, nothing, null),
                    new Ask(record(Division.SIXTH, 3, 4), nothing, Bout.Start.ORDERS),
                    new Ask(record(Division.THIRTEENTH, 3, 5), nothing, Bout.Start.STRANGER),
                    new Ask(ready.boutOn(DAY), nothing, Bout.Start.DAY_SPENT),
                    new Ask(ready, asker -> posts.take(new DivisionPosts.Post(Division.SIXTH, 2), hana, "Hana", clock),
                            Bout.Start.HELD),
                    new Ask(ready, asker -> posts.take(new DivisionPosts.Post(Division.SIXTH, 2), hana, "Hana",
                            clock - 168L * ArrancarRoster.TICKS_PER_HOUR - 1L), null))) {
                assertAnswered(helper, officer, ask, now);
            }
        } finally {
            posts.release(hana);
        }
        KidoTests.withConfig(BleachConfig.CANON_POSTS, true, () -> {
            assertAnswered(helper, officer, new Ask(record(Division.SIXTH, 3, 0), nothing, Bout.Start.CANON), now);
            assertAnswered(helper, officer, new Ask(record(Division.SIXTH, 4, 2), nothing, null), now);
            officer.setDivision(Division.THIRTEENTH);
            assertAnswered(helper, officer, new Ask(record(Division.THIRTEENTH, 3, 5), nothing, null), now);
        });
        officer.discard();
        helper.succeed();
    }

    /** The Captain-Commander, summoned to the field, where he tests a soul on the spot. */
    private static DivisionOfficer commander(GameTestHelper helper) {
        DivisionOfficer commander = officer(helper, MIDDLE, false);
        commander.setPerson(DivisionOfficer.Person.YAMAMOTO);
        return commander;
    }

    /** Gives this soul the record, and a blade in its hand whose spirit's name it knows, its Bankai reached if it has one. */
    private static void arm(GameTestHelper helper, Player soul, ShinigamiProgress.Gotei record,
                            ResourceKey<ZanpakutoSpirit> key) {
        SoulData data = SoulLogic.get(soul);
        ZanpakutoSpirit spirit = ZanpakutoTests.spirit(helper, key);
        Gotei.setRecord(data, record);
        soul.tickCount = 1000;
        soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        ZanpakutoEvents.learnName(soul, data, key.location(), spirit, soul.getMainHandItem());
        BankaiLogic.nameOf(spirit).ifPresent(name -> BankaiLogic.reach(data, name, HollowPlayerTests.now(helper)));
    }

    /**
     * A Third Seat or a lieutenant with five orders done there, of any division but the First, may ask the Captain-Commander
     * for his test, once a day, with its Bankai reached or a spirit that gives none, while no player who serves is captain
     * there. With {@code canon_posts} on, only three divisions want a captain. He has words for every reason.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void whoMayAskTheCommander(GameTestHelper helper) {
        DivisionPosts posts = DivisionPosts.get(helper.getLevel().getServer());
        long now = now(helper), clock = BossLedger.now(helper.getLevel().getServer());
        DivisionOfficer commander = commander(helper);
        Consumer<Player> bankai = asker -> arm(helper, asker, Gotei.record(SoulLogic.get(asker)), ZanpakutoSpirits.ZABIMARU);
        ShinigamiProgress.Gotei ready = record(Division.NINTH, 2, 5);
        DivisionPosts.Post post = new DivisionPosts.Post(Division.NINTH, 1);
        UUID hana = UUID.randomUUID();
        Consumer<Player> five = asker -> Arrays.stream(Captain.Person.values()).skip(1).limit(CaptainGame.SIX - 1)
                .forEach(person -> CaptainGame.setBeaten(SoulLogic.get(asker), person, true));
        // Six who speak for it stand for a high seat and for orders served, and for nothing else.
        Consumer<Player> six = five.andThen(asker -> CaptainGame.setBeaten(SoulLogic.get(asker), Captain.Person.UKITAKE, true));
        for (Ask ask : List.of(new Ask(record(Division.NINTH, 12, 0), bankai.andThen(five), Bout.Start.LOW_SEAT),
                new Ask(record(Division.NINTH, 12, 0), bankai.andThen(six), null),
                new Ask(record(Division.NINTH, 2, 0), bankai.andThen(six), null),
                new Ask(record(Division.NINTH, 12, 0), six, Bout.Start.NO_BANKAI),
                new Ask(record(Division.NINTH, 0, 0), bankai.andThen(six), Bout.Start.LOW_SEAT),
                new Ask(record(Division.NINTH, 1, 0), bankai.andThen(six), Bout.Start.HIGH_SEAT),
                new Ask(ready.resigned(), bankai.andThen(six), Bout.Start.STRANGER))) {
            assertAnswered(helper, commander, ask, now);
        }
        try {
            for (Ask ask : List.of(new Ask(ready, bankai, null), new Ask(record(Division.NINTH, 3, 5), bankai, null),
                    new Ask(ready, asker -> arm(helper, asker, ready, ZanpakutoSpirits.WABISUKE), null),
                    new Ask(ready, asker -> { }, Bout.Start.NO_BANKAI),
                    new Ask(record(Division.NINTH, 2, 4), bankai, Bout.Start.ORDERS),
                    new Ask(record(Division.NINTH, 4, 5), bankai, Bout.Start.LOW_SEAT),
                    new Ask(record(Division.NINTH, 1, 5), bankai, Bout.Start.HIGH_SEAT),
                    new Ask(ready.resigned(), bankai, Bout.Start.STRANGER),
                    new Ask(record(Division.FIRST, 3, 5), bankai, Bout.Start.FIRST),
                    new Ask(record(Division.FIRST, 4, 5), bankai, Bout.Start.FIRST),
                    new Ask(ready.boutOn(DAY), bankai, Bout.Start.DAY_SPENT),
                    new Ask(ready, bankai.andThen(asker -> asker.getInventory().clearContent()), Bout.Start.NO_BLADE),
                    new Ask(ready, bankai.andThen(asker -> posts.take(post, hana, "Hana", clock)), Bout.Start.HELD),
                    new Ask(ready, bankai.andThen(asker -> posts.take(post, hana, "Hana",
                            clock - 168L * ArrancarRoster.TICKS_PER_HOUR - 1L)), null))) {
                assertAnswered(helper, commander, ask, now);
            }
        } finally {
            posts.release(hana);
        }
        KidoTests.withConfig(BleachConfig.CANON_POSTS, true, () -> {
            for (Division division : Division.values()) {
                assertAnswered(helper, commander, new Ask(record(division, 2, 5), bankai, division == Division.FIRST
                        ? Bout.Start.FIRST : List.of(Division.THIRD, Division.FIFTH, Division.NINTH).contains(division)
                        ? null : Bout.Start.CANON), now);
            }
        });
        for (Bout.Start start : Bout.Start.values()) {
            helper.assertTrue(start == Bout.Start.STARTED || told(List.of(), "screen.bleach.dialogue.commander."
                    + start.said()) == 0, "the Captain-Commander has no words for " + start);
        }
        commander.discard();
        helper.succeed();
    }

    /**
     * In his test the Captain-Commander has twice an officer's health and half again his blow, and wants a blow landed in
     * Bankai, or by the sword of a spirit that gives none in Shikai. Nothing before that, nor a Hadō, brings him below his
     * floor, where he says once what he waits for. Then he has seen enough, and a lieutenant is captain of its division, in
     * the haori, its own post free.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void bankaiMustBeShown(GameTestHelper helper) {
        DivisionPosts posts = DivisionPosts.get(helper.getLevel().getServer());
        DivisionPosts.Post captain = new DivisionPosts.Post(Division.NINTH, 1);
        DivisionPosts.Post badge = new DivisionPosts.Post(Division.NINTH, 2);
        long now = now(helper);
        for (var key : List.of(ZanpakutoSpirits.ZABIMARU, ZanpakutoSpirits.WABISUKE)) {
            boolean bankai = key == ZanpakutoSpirits.ZABIMARU;
            DivisionOfficer commander = commander(helper);
            List<Component> told = new ArrayList<>();
            Player asker = asker(helper, told);
            arm(helper, asker, record(Division.NINTH, 2, 5), key);
            posts.take(badge, asker.getUUID(), "Hana", BossLedger.now(helper.getLevel().getServer()));
            DamageSource swing = asker.damageSources().playerAttack(asker);
            try {
                Bout bout = running(helper, asker, commander, now, Bout.beginForSeat(asker, commander, DAY, now - 100L));
                helper.assertTrue(near(commander.getMaxHealth(), 225.499) && near(commander.getAttributeValue(
                        Attributes.ATTACK_DAMAGE), 6.387) && spoken(told, bankai ? "test.bankai" : "test.shikai") == 1,
                        "he has " + commander.getMaxHealth() + " health, and said " + told);
                commander.hurt(swing, 10_000.0F);
                BankaiReleaseTests.released(helper, asker, ShikaiEvents.Result.RELEASED, "Shikai");
                if (bankai) {
                    lands(commander, swing);
                    asker.tickCount += ShikaiEvents.SETTLE_TICKS;
                    BankaiReleaseTests.released(helper, asker, ShikaiEvents.Result.BANKAI, "Bankai");
                }
                lands(commander, hado(helper, asker));
                tick(asker, now + 1L);
                assertOwed(helper, bout, commander, Set.of(bankai ? Bout.Art.BANKAI : Bout.Art.SHIKAI), "all but that");
                helper.assertTrue(bout.end() == null && !commander.beaten() && near(commander.getHealth(), 22.55)
                        && spoken(told, "test.owed") == 1, "at " + commander.getHealth() + " health he said " + told);
                lands(commander, swing);
                assertOwed(helper, bout, commander, Set.of(), "a blow in " + (bankai ? "Bankai" : "Shikai"));
                tick(asker, now + 2L);
                SoulData soul = SoulLogic.get(asker);
                helper.assertTrue(bout.end() == Bout.End.WON
                                && Gotei.record(soul).equals(record(Division.NINTH, 1, 0).boutOn(DAY))
                                && posts.holder(captain).id().equals(asker.getUUID()) && posts.holder(badge) == null
                                && GoteiLook.of(soul, now) == 91 && told(told, WORDS + "won.test") == 1
                                && spoken(told, "test.won") == 1, "won, it is " + Gotei.record(soul) + ", told " + told);
            } finally {
                Bout.end(asker, Bout.End.CALLED_OFF);
                posts.release(asker.getUUID());
                commander.discard();
            }
        }
        helper.succeed();
    }

    /**
     * The one kept in the First's hall tests a soul on top of Sōkyoku Hill, on open ground, here beside a player's block, and
     * so far from the hill's works that neither may reach them. Until the hill ticks, which his coming brings about, nothing
     * is counted. No art of the soul's breaks a block there, and it may go farther off than in a yard. Two captains watch,
     * whom nothing touches: one speaks as it starts, the other once it is fought to its end. At every end all three are gone
     * from the hill, he is at the keeper's next look in his hall, and no sooner, and the soul is still there. In a batch
     * apart from the barracks' tests, which keep him.
     */
    @GameTest(template = "empty", batch = "bout", timeoutTicks = 400)
    public static void theHillIsLeftAsItWas(GameTestHelper helper) {
        AABB dais = new AABB(BlockPos.containing(OfficerKeeper.commanderPost())).inflate(4.0);
        ChunkPos hall = new ChunkPos(BlockPos.containing(dais.getCenter()));
        ShakonmakuTests.Cleanup held = ShakonmakuTests.hold(helper, hall.x, hall.z);
        ServerLevel soul = held.soul;
        List<Component> told = new ArrayList<>();
        Player[] asker = {onTheDais(helper, soul, dais, told)};
        DivisionOfficer[] his = new DivisionOfficer[1];
        long[] at = new long[1];
        held.atEnd(() -> Bout.end(asker[0], Bout.End.CALLED_OFF));
        held.atEnd(() -> TravelTests.discard(his));
        helper.startSequence().thenWaitUntil(() -> {
            his[0] = OfficerKeeper.keepCommander(soul);
            GateTests.patiently(helper, his[0] != null, "he did not come, with his post's chunk held");
        }).thenExecute(() -> {
            ChunkPos.rangeClosed(new ChunkPos(-1, 0), 3).forEach(pos -> soul.getChunk(pos.x, pos.z));
            BlockPos built = BlockPos.containing(OfficerKeeper.hillMarks(his[0]).get(0));
            soul.setBlockAndUpdate(built, Blocks.OAK_PLANKS.defaultBlockState());
            held.atEnd(() -> soul.setBlockAndUpdate(built, Blocks.AIR.defaultBlockState()));
            at[0] = HollowPlayerTests.now(helper);
            Bout.Start start = Bout.beginForSeat(asker[0], his[0], DAY, at[0]);
            Vec3 mark = his[0].position(), theirs = asker[0].position(), middle = mark.lerp(theirs, 0.5);
            AABB reach = new AABB(middle, middle).inflate(40.0, 1.0, 40.0);
            helper.assertTrue(start == Bout.Start.STARTED && mark.y == 136.0 && theirs.y == 136.0
                            && mark.distanceTo(theirs) == 8.0 && !BlockPos.containing(mark).equals(built)
                            && HillWorks.STAMPS.stream().noneMatch(stamp -> AABB.of(HillWorks.box(stamp)).intersects(reach)),
                    "asked, he said " + start + ", and the two stand at " + mark + " and " + theirs);
            for (int i = 0; i < 200; i++) {
                tick(asker[0], ++at[0]);
            }
            // The keeper finds him up there or does not, by how far the hill's chunk has come, but makes no second one.
            DivisionOfficer kept = OfficerKeeper.keepCommander(soul);
            helper.assertTrue(told(told, WORDS + "coming") == 11 && told(told, WORDS + "count") == 0
                            && (kept == null || kept == his[0]) && his[0].position().equals(mark)
                            && soul.getEntitiesOfClass(DivisionOfficer.class, dais).isEmpty(),
                    "before the hill ticks its bout is at " + told + ", or there are two of him");
        }).thenWaitUntil(() -> GateTests.patiently(helper, soul.isPositionEntityTicking(his[0].blockPosition()),
                "the hill does not tick")).thenExecute(() -> {
            for (int i = 0; i <= 100; i++) {
                tick(asker[0], ++at[0]);
            }
            BlockPos turf = asker[0].blockPosition().below();
            AABB hill = new AABB(turf).inflate(40.0);
            helper.assertTrue(told(told, WORDS + "count") == 5 && Bout.of(asker[0]).running() && !breaks(soul, turf, asker[0])
                            && spoken(told, "test.kyoraku") == 1 && spoken(told, "test.ukitake") == 0,
                    "once it ticks its bout is at " + told + ", or its arts break the hill");
            long now = now(helper);
            DamageSources sources = soul.damageSources();
            List<DivisionOfficer> witnesses = soul.getEntitiesOfClass(DivisionOfficer.class, hill, each -> each != his[0]);
            helper.assertTrue(witnesses.stream().map(DivisionOfficer::person).toList().containsAll(List.of(
                            DivisionOfficer.Person.KYORAKU, DivisionOfficer.Person.UKITAKE)) && witnesses.size() == 2
                            && witnesses.stream().noneMatch(each -> each.isPushable()
                            || each.hurt(sources.playerAttack(asker[0]), 50.0F)),
                    "those who watch are " + witnesses + ", or one of them can be hurt or pushed");
            Vec3 stand = asker[0].position();
            asker[0].setPos(stand.add(30.0, 0.0, 0.0));
            for (int i = 0; i < 100; i++) {
                tick(asker[0], ++at[0]);
            }
            helper.assertTrue(Bout.of(asker[0]) != null, "thirty blocks were too far off up there");
            asker[0].setPos(stand);
            for (Way way : List.of(
                    new Way(Bout.End.CALLED_OFF, false, true, (tested, officer) -> {
                        // What is loosed in the test spares the hill to its end, as when the last blow is a Getsuga's.
                        GetsugaTensho loosed = GetsugaTensho.launch(soul, tested, tested.getEyePosition(),
                                new Vec3(0.0, -1.0, 0.0), 0.0F, 1.0F, 25, ItemStack.EMPTY, 0);
                        Bout.end(tested, Bout.End.CALLED_OFF);
                        loosed.tick();
                        helper.assertTrue(loosed.isRemoved() && !soul.getBlockState(turf).isAir(), "a crescent cut the hill");
                    }),
                    new Way(Bout.End.WON, true, false, (tested, officer) -> {
                        BankaiReleaseTests.toBankai(helper, tested);
                        officer.hurt(sources.playerAttack(tested), 10_000.0F);
                    }),
                    new Way(Bout.End.LOST, true, false, (tested, officer) -> tested.hurt(sources.mobAttack(officer), 100.0F)),
                    new Way(Bout.End.LEFT, true, true,
                            (tested, officer) -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(tested))),
                    new Way(Bout.End.GONE, false, true,
                            (tested, officer) -> officer.hurt(sources.genericKill(), Float.MAX_VALUE)))) {
                if (way.end() != Bout.End.CALLED_OFF) {
                    his[0] = OfficerKeeper.keepCommander(soul);
                    helper.assertTrue(his[0] != null && dais.contains(his[0].position()), "he is not back in his hall");
                    told.clear();
                    asker[0] = onTheDais(helper, soul, dais, told);
                    running(helper, asker[0], his[0], now, Bout.beginForSeat(asker[0], his[0], DAY, now - 100L));
                }
                Bout bout = Bout.of(asker[0]);
                Vec3 mark = asker[0].position();
                way.cause().accept(asker[0], his[0]);
                tick(asker[0], now + 1L);
                DivisionPosts.get(soul.getServer()).release(asker[0].getUUID());
                List<DivisionOfficer> left = soul.getEntitiesOfClass(DivisionOfficer.class, hill);
                helper.assertTrue(bout.end() == way.end() && left.isEmpty() && asker[0].position().equals(mark)
                                && mark.y == 136.0 && breaks(soul, turf, asker[0])
                                && spoken(told, "test.ukitake") == (way.brokenOff() ? 0 : 1),
                        bout.end() + " for " + way.end() + " left " + left + ", " + asker[0].position() + ", told " + told);
            }
        }).thenSucceed();
    }

    /** A Third Seat of the Ninth that may ask for his test, where he stands in his hall. */
    private static Player onTheDais(GameTestHelper helper, ServerLevel soul, AABB dais, List<Component> told) {
        Player asker = NamedEspadaSupport.soul(soul, GameType.SURVIVAL, SoulState.SHINIGAMI, 500.0F, dais.getCenter(), told);
        arm(helper, asker, record(Division.NINTH, 3, 5), ZanpakutoSpirits.ZABIMARU);
        return asker;
    }

    /** Whether an art of this soul's may break this block. */
    private static boolean breaks(ServerLevel level, BlockPos pos, Player soul) {
        return GetsugaTensho.permitted(level, pos, level.getBlockState(pos), soul, soul, true);
    }

    /**
     * An operator's command begins a joined soul's bout with the officer near it. The world's own ticks count it down, and
     * the soul alone sees his bar. {@code stop} calls it off and takes the bar away, and says so where there is none. A soul
     * that goes to another world has left. In a batch of its own, as {@link #everyWayABoutEnds} calls every bout off.
     */
    @GameTest(template = "field", batch = "bout", timeoutTicks = 200)
    public static void anOperatorBeginsAndStopsABout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String command = "bleach gotei bout @a[tag=bleach_bout,limit=1]";
        ServerPlayer asker = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false, "bleach_bout");
        // Another who sees spirits, and might see the bar.
        BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        BankaiSpiritTests.stand(helper, asker, NEAR_IT);
        DivisionOfficer officer = officer(helper, MIDDLE, false);
        Runnable clear = () -> {
            Bout.end(asker, Bout.End.CALLED_OFF);
            officer.discard();
        };
        helper.startSequence().thenIdle(2).thenExecute(() -> HihioZabimaruTests.clearingOnFailure(clear, () -> {
            List<Component> said = GateTests.run(level, command);
            helper.assertTrue(said.size() == 1 && told(said, "commands.bleach.gotei.bout.success") == 1
                    && Bout.of(asker) != null && officer.foe() == asker, "the command said " + said);
        })).thenIdle(45).thenExecute(() -> HihioZabimaruTests.clearingOnFailure(clear, () -> {
            helper.assertTrue(told(TestPlayers.actionBar(asker), WORDS + "count") >= 3
                            && List.copyOf(officer.bar().players()).equals(List.of(asker)), "45 ticks in, the asker was"
                            + " shown " + TestPlayers.actionBar(asker) + ", and " + officer.bar().players() + " his bar");
            List<Component> stopped = GateTests.run(level, command + " stop");
            List<Component> again = GateTests.run(level, command + " stop");
            helper.assertTrue(told(stopped, "commands.bleach.gotei.bout.stopped") == 1 && again.size() == 1
                            && BankaiTests.refused(again.get(0), "commands.bleach.gotei.bout.none")
                            && told(List.of(), "commands.bleach.gotei.bout.none") == 0 && Bout.of(asker) == null
                            && told(TestPlayers.chat(asker), Bout.End.CALLED_OFF.key()) == 1
                            && officer.bar().players().isEmpty(),
                    "a stop said " + stopped + ", another " + again + ", and the bar is left to " + officer.bar().players());
            Bout.begin(asker, officer, level.getGameTime());
            Bout bout = Bout.of(asker);
            asker.setServerLevel(level.getServer().getLevel(BleachWorlds.SOUL_SOCIETY));
            tick(asker, level.getGameTime());
            asker.setServerLevel(level);
            helper.assertTrue(bout.end() == Bout.End.LEFT, "gone to another world, its bout came to " + bout.end());
        })).thenExecute(clear).thenSucceed();
    }
}
