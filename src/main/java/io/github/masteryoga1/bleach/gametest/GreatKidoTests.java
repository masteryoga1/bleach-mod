package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.GreatKido;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.KisukeUrahara;
import io.github.masteryoga1.bleach.entity.Tessai;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.GreatHado;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.KidoLessons;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.world.BystanderKeeper;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.locale.Language;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The great Kidō, and Tessai who teaches them. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GreatKidoTests {
    /** Far above every spell's level. */
    private static final int MASTER = 60;

    private GreatKidoTests() {
    }

    // ---- Helpers ----

    private static Player master(GameTestHelper helper) {
        return KidoTests.caster(helper, GameType.SURVIVAL, KidoTests.shinigami(2_000.0F, MASTER));
    }

    private static KidoSpell spell(GameTestHelper helper, ResourceKey<KidoSpell> key) {
        return KidoTests.spell(helper, key).value();
    }

    /** Casts this spell by its words where the caster looks, whatever its hands were doing. */
    static void cast(GameTestHelper helper, Player caster, ResourceKey<KidoSpell> key, KidoLogic.Form form, LivingEntity at) {
        cast(helper, caster, key, form, at.getBoundingBox().getCenter());
    }

    private static void cast(GameTestHelper helper, Player caster, ResourceKey<KidoSpell> key, KidoLogic.Form form, Vec3 at) {
        SoulData data = SoulLogic.get(caster);
        data.setReiryoku(data.maxReiryoku());
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, at);
        // A minute on for every cast, so the hands are free.
        long now = HollowPlayerTests.now(helper) + 1_200L * ++casts;
        KidoLogic.Refusal refusal = KidoEvents.cast(caster, spell(helper, key), form, now, 1.0);
        helper.assertTrue(refusal == null, key.location() + " would not go off: " + refusal);
    }

    private static int casts;

    /** One Hollow in the lane with a breath of life left. */
    private static Hollow weak(GameTestHelper helper, int x) {
        Hollow hollow = HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), x, 8);
        hollow.setHealth(1.0F);
        return hollow;
    }

    private static boolean unhurt(LivingEntity creature) {
        return creature.isAlive() && creature.getHealth() == creature.getMaxHealth();
    }

    /** Has it live through any one blow. */
    private static void hardy(LivingEntity body) {
        body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        body.setHealth(400.0F);
    }

    /** A sequence that begins once the field ticks its creatures. */
    private static GameTestSequence shown(GameTestHelper helper) {
        Vec3 middle = helper.absoluteVec(new Vec3(8.0, 2.0, 8.0));
        return helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper,
                HollowBaitTests.allTicking(helper.getLevel(), middle, 7.0), "the field does not tick creatures"));
    }

    private static int done(Player player) {
        return SoulLogic.get(player).shinigami().kido().great().done();
    }

    /** Clears this test's own field, and no neighbour's. */
    static void sweep(GameTestHelper helper) {
        AABB field = helper.getBounds().inflate(1.0);
        helper.getLevel().getEntitiesOfClass(CeroBeam.class, field).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(GreatKido.class, field).forEach(Entity::discard);
    }

    /** Teaches every great spell before this one, and sets this one's task. */
    private static void onTask(GameTestHelper helper, Player player, ResourceKey<KidoSpell> key) {
        Registry<KidoSpell> spells = KidoTests.spells(helper);
        for (Holder.Reference<KidoSpell> spell : KidoLessons.all(spells)) {
            if (spell.key().equals(key)) {
                break;
            }
            KidoLessons.teach(player, spell);
        }
        helper.assertTrue(KidoLessons.begin(player), "no task was set for " + key.location());
    }

    // ---- Learning them ----

    /** Test GK1. No level knows a great spell: Tessai must have taught it, by name and by its words, and it still needs its level. */
    @GameTest(template = "field")
    public static void noLevelAloneUnlocksAGreatSpell(GameTestHelper helper) {
        Registry<KidoSpell> spells = KidoTests.spells(helper);
        List<Holder.Reference<KidoSpell>> great = KidoLessons.all(spells);
        helper.assertTrue(great.stream().map(Holder.Reference::key).toList().containsAll(List.of(KidoSpell.SOREN_SOKATSUI,
                KidoSpell.GOCHUTEKKAN, KidoSpell.RAIHO, KidoSpell.KUROHITSUGI, KidoSpell.SENJU_KOTEN_TAIHO,
                KidoSpell.ITTO_KASO, KidoSpell.BANKIN, KidoSpell.GORYU_TENMETSU)), "the great spells are " + great);
        int last = 0;
        for (Holder.Reference<KidoSpell> each : great) {
            KidoSpell spell = each.value();
            helper.assertTrue(spell.level() >= last, each.key().location() + " is taught before one of a lower level");
            last = spell.level();
            helper.assertTrue(spell.level() < 50 && spell.byNameLevel() < 50, each.key().location() + " needs more than the highest level");
            // The deed must be one a soul can do by then: its spell, if it names one, is known before it.
            spell.lesson().orElseThrow().with().ifPresent(with -> helper.assertTrue(spells.getOptional(with)
                    .filter(tool -> tool.level() <= spell.level() && tool.number() < spell.number()).isPresent(), "the task of "
                    + each.key().location() + " asks for " + with));
            for (String key : List.of("", ".gloss")) {
                String name = ((TranslatableContents) spell.name().getContents()).getKey() + key;
                helper.assertTrue(Language.getInstance().has(name), "nothing says " + name);
            }
        }
        Player player = master(helper);
        SoulData data = SoulLogic.get(player);
        Holder.Reference<KidoSpell> soren = KidoTests.spell(helper, KidoSpell.SOREN_SOKATSUI);
        helper.assertTrue(KidoLogic.known(data, spells).stream().noneMatch(great::contains), "a level alone knows one");
        helper.assertTrue(KidoLessons.next(data, spells).filter(soren::equals).isPresent() && KidoLogic.nextToLearn(data, spells).isEmpty(),
                "it is not his first lesson, or a level brings it");
        long now = HollowPlayerTests.now(helper);
        KidoEvents.Heard heard = KidoEvents.chant(player, soren.value().incantations().getFirst(), now);
        helper.assertTrue(heard.refusal() == KidoLogic.Refusal.UNTAUGHT, "its words, untaught, gave " + heard);

        KidoLessons.teach(player, soren);
        helper.assertTrue(KidoLogic.known(data, spells).contains(soren) && KidoLogic.knownSpell(data, spells,
                Optional.of(KidoSpell.SOREN_SOKATSUI.location())).isPresent(), "taught, it is not known");
        heard = KidoEvents.chant(player, soren.value().incantations().getFirst(), now + 100L);
        helper.assertTrue(heard.outcome() == KidoEvents.Heard.Outcome.STARTED, "its words, taught, gave " + heard);
        data.setLevel(Stat.KIDO, soren.value().level() - 1);
        helper.assertFalse(KidoLogic.knows(data, soren), "it is known below its level");

        // What he taught is saved with the soul, and a save from before him has none of it.
        Tag saved = ShinigamiProgress.CODEC.encodeStart(NbtOps.INSTANCE, data.shinigami()).getOrThrow();
        helper.assertTrue(ShinigamiProgress.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(data.shinigami()),
                "the lessons did not come back from the save");
        KidoLessons.forget(data);
        helper.assertTrue(data.shinigami().kido().great().equals(ShinigamiProgress.GreatLessons.NONE), "something stayed taught");
        helper.succeed();
    }

    /** The task that wants the words said counts none cast without them; and where the server lets nobody cast by words, every one. */
    @GameTest(template = "field")
    public static void wordsAreAskedForOnlyWhereTheyAreHeard(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        FormerEspadaTests.onShownField(helper, () -> {
            Player player = master(helper);
            onTask(helper, player, KidoSpell.SENJU_KOTEN_TAIHO);
            KidoTests.withConfig(BleachConfig.KIDO_CHAT_CASTING, true, () -> cast(helper, player, KidoSpell.SOKATSUI, KidoLogic.Form.NAME, weak(helper, 6)));
            helper.assertTrue(done(player) == 0, "one felled without a word counted");
            KidoTests.withConfig(BleachConfig.KIDO_CHAT_CASTING, false, () -> cast(helper, player, KidoSpell.SOKATSUI, KidoLogic.Form.NAME, weak(helper, 6)));
            helper.assertTrue(done(player) == 1, "nobody can ever finish the task on a server without words");
            helper.succeed();
        });
    }

    /** A great spell rests for its whole time, but the hands are free for every other a few seconds after it. */
    @GameTest(template = "field")
    public static void aGreatSpellRestsAlone(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        FormerEspadaTests.onShownField(helper, () -> {
            Player player = master(helper);
            SoulData data = SoulLogic.get(player);
            KidoLessons.teach(player, KidoTests.spell(helper, KidoSpell.SENJU_KOTEN_TAIHO));
            cast(helper, player, KidoSpell.SENJU_KOTEN_TAIHO, KidoLogic.Form.NAME, weak(helper, 6));
            long cast = HollowPlayerTests.now(helper) + 1_200L * casts;
            KidoSpell lances = spell(helper, KidoSpell.SENJU_KOTEN_TAIHO), small = spell(helper, KidoSpell.SHO);
            data.setReiryoku(data.maxReiryoku());
            refused(helper, player, small, cast + KidoLogic.GREAT_HANDS_TICKS - 1L, "another spell before the hands were free");
            KidoLogic.Refusal free = KidoEvents.cast(player, small, KidoLogic.Form.NAME, cast + KidoLogic.GREAT_HANDS_TICKS, 1.0);
            helper.assertTrue(free == null, "once the hands were free another spell gave " + free);
            long rested = cast + lances.cooldownTicks();
            refused(helper, player, lances, rested - 1L, "the same spell before it had rested");
            KidoTests.withConfig(BleachConfig.KIDO_CHAT_CASTING, true, () -> {
                KidoEvents.Heard heard = KidoEvents.chant(player, lances.incantations().getFirst(),
                        cast + KidoLogic.GREAT_HANDS_TICKS + 20L);
                helper.assertTrue(heard.refusal() == KidoLogic.Refusal.COOLDOWN, "its words long before it had rested gave " + heard);
            });
            data.setReiryoku(data.maxReiryoku());
            KidoLogic.Refusal again = KidoEvents.cast(player, lances, KidoLogic.Form.NAME, rested, 1.0);
            helper.assertTrue(again == null, "once rested it gave " + again);
            helper.succeed();
        });
    }

    private static void refused(GameTestHelper helper, Player player, KidoSpell spell, long now, String what) {
        KidoLogic.Refusal refusal = KidoEvents.cast(player, spell, KidoLogic.Form.NAME, now, 1.0);
        helper.assertTrue(refusal == KidoLogic.Refusal.COOLDOWN, what + " gave " + refusal);
    }

    /** Test GK2. The first task: Hollows felled with Sōkatsui count, and with nothing else; then he teaches the spell. */
    @GameTest(template = "field")
    public static void aTaskCountsItsOwnDeedAlone(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        FormerEspadaTests.onShownField(helper, () -> {
            Player player = master(helper);
            SoulData data = SoulLogic.get(player);
            Registry<KidoSpell> spells = KidoTests.spells(helper);
            data.setLevel(Stat.KIDO, 27);
            helper.assertTrue(KidoLessons.stage(data, spells) == KidoLessons.Stage.TOO_LOW && !KidoLessons.begin(player),
                    "below its level the task was set");
            data.setLevel(Stat.KIDO, 28);
            cast(helper, player, KidoSpell.SOKATSUI, KidoLogic.Form.CHANT, weak(helper, 6));
            helper.assertTrue(done(player) == 0 && KidoLessons.begin(player), "no task was set, or one was half done");
            helper.assertTrue(KidoLessons.stage(data, spells) == KidoLessons.Stage.UNDERWAY && !KidoLessons.learn(player),
                    "it was taught with nothing done");
            cast(helper, player, KidoSpell.BYAKURAI, KidoLogic.Form.NAME, weak(helper, 6));
            helper.assertTrue(done(player) == 0, "one felled with Byakurai counted");
            int count = spell(helper, KidoSpell.SOREN_SOKATSUI).lesson().orElseThrow().count();
            for (int i = 1; i <= count; i++) {
                Hollow hollow = weak(helper, 6);
                cast(helper, player, KidoSpell.SOKATSUI, i % 2 == 0 ? KidoLogic.Form.CHANT : KidoLogic.Form.NAME, hollow);
                helper.assertTrue(!hollow.isAlive() && done(player) == i, "after " + i + " it stood at " + done(player));
                hollow.discard();
            }
            helper.assertTrue(KidoLessons.stage(data, spells) == KidoLessons.Stage.DONE, "it is " + KidoLessons.stage(data, spells));
            int level = data.level(Stat.KIDO), xp = data.xp(Stat.KIDO);
            helper.assertTrue(KidoLessons.learn(player) && KidoLogic.knows(data, KidoTests.spell(helper, KidoSpell.SOREN_SOKATSUI)),
                    "it was not taught");
            helper.assertTrue(data.level(Stat.KIDO) > level || data.xp(Stat.KIDO) > xp, "the lesson gave no xp");
            helper.assertTrue(done(player) == 0 && data.shinigami().kido().great().task().isEmpty(), "the task goes on");
            helper.succeed();
        });
    }

    /** Test GK3. A bind's task counts a creature the bind landed on, and none it did not. */
    @GameTest(template = "field")
    public static void aBindCountsWhenItLands(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        FormerEspadaTests.onShownField(helper, () -> {
            Player player = master(helper);
            onTask(helper, player, KidoSpell.GOCHUTEKKAN);
            Hollow hollow = HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 6, 8);
            cast(helper, player, KidoSpell.HAINAWA, KidoLogic.Form.NAME, hollow);
            helper.assertTrue(done(player) == 0, "a Hainawa counted");
            cast(helper, player, KidoSpell.RIKUJOKORO, KidoLogic.Form.CHANT, hollow);
            helper.assertTrue(hollow.hasEffect(ModEffects.BAKUDO_HELD) && done(player) == 1, "it stands at " + done(player));
            hollow.discard();
            helper.succeed();
        });
    }

    // ---- What they do ----

    /** Test GK4. Sōren Sōkatsui is seen as two beams and goes through three; Hiryū Gekizoku Shinten Raihō through all there are. */
    @GameTest(template = "field")
    public static void theGreatBeamsGoThrough(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        FormerEspadaTests.onShownField(helper, () -> {
            Player player = master(helper);
            for (ResourceKey<KidoSpell> key : List.of(KidoSpell.SOREN_SOKATSUI, KidoSpell.RAIHO)) {
                List<Hollow> row = new ArrayList<>();
                for (int x = 5; x <= 13; x += 2) {
                    row.add(HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), x, 8));
                }
                cast(helper, player, key, KidoLogic.Form.CHANT, row.getLast());
                int beams = helper.getLevel().getEntitiesOfClass(CeroBeam.class, helper.getBounds().inflate(1.0)).size();
                helper.assertTrue(beams == (key == KidoSpell.RAIHO ? 1 : 2), key.location() + " was seen as " + beams);
                long hurt = row.stream().filter(hollow -> hollow.getHealth() < hollow.getMaxHealth()).count();
                helper.assertTrue(key == KidoSpell.RAIHO ? hurt == row.size() : hurt >= 3, key.location() + " hurt " + hurt);
                row.forEach(Entity::discard);
                sweep(helper);
            }
            helper.succeed();
        });
    }

    /** Test GK5. Gochūtekkan's pillars stand while the creature is held, and sink once it is freed. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void thePillarsStandWhileTheyHold(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        List<GreatKido> made = new ArrayList<>();
        List<Hollow> held = new ArrayList<>();
        shown(helper).thenExecute(() -> {
                    Hollow hollow = HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 8, 8);
                    held.add(hollow);
                    hollow.setPos(hollow.position().add(0.0, 1.5, 0.0));
                    cast(helper, master(helper), KidoSpell.GOCHUTEKKAN, KidoLogic.Form.CHANT, hollow);
                    helper.assertTrue(hollow.hasEffect(ModEffects.BAKUDO_HELD) && !hollow.hasEffect(ModEffects.BAKUDO_BOUND),
                            "it is not held, or its arms are bound");
                    made.addAll(helper.getLevel().getEntitiesOfClass(GreatKido.class, hollow.getBoundingBox().inflate(1.0)));
                    helper.assertTrue(made.size() == 1 && made.getFirst().kind() == GreatKido.Kind.PILLARS, "it raised " + made);
                }).thenIdle(30).thenExecute(() -> {
                    helper.assertTrue(!made.getFirst().isRemoved(), "they are gone while it is held");
                    // Caught above the ground, it takes them down with it; carried off, it leaves them.
                    helper.assertTrue(Math.abs(made.getFirst().getY() - held.getFirst().getY()) < 0.01, "they stand at "
                            + made.getFirst().getY() + ", and it at " + held.getFirst().getY());
                    held.getFirst().setPos(held.getFirst().position().add(3.0, 0.0, 0.0));
                }).thenIdle(GreatKido.SINK_TICKS + 3).thenExecute(() -> {
                    helper.assertTrue(made.getFirst().isRemoved(), "they stand about nobody");
                    held.getFirst().discard();
                }).thenSucceed();
    }

    /**
     * Test GK8. Kurohitsugi holds whom it is aimed at and strikes nothing till its box is shut; then all in it, who are as many
     * as twice the room holds when its words are said; and what falls there while a Bakudō holds it counts for a task of that.
     */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theCoffinShutsBeforeItStrikes(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        List<Hollow> row = new ArrayList<>();
        int[] xp = new int[1];
        Player player = master(helper);
        shown(helper).thenExecute(() -> {
            onTask(helper, player, KidoSpell.KUROHITSUGI);
            // Below the highest level, so that there is something left to train.
            SoulLogic.get(player).setLevel(Stat.KIDO, 45);
            row.add(weak(helper, 8));
            row.add(HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 10, 8));
            cast(helper, player, KidoSpell.KUROHITSUGI, KidoLogic.Form.CHANT, row.getFirst());
            helper.assertTrue(row.getFirst().hasEffect(ModEffects.BAKUDO_HELD), "it is free to walk out");
            xp[0] = SoulLogic.get(player).xp(Stat.KIDO);
        }).thenIdle(GreatKido.COFFIN_SHUT).thenExecute(() -> helper.assertTrue(row.getFirst().isAlive() && unhurt(row.getLast()),
                "it struck before it was shut")).thenIdle(GreatKido.COFFIN_STRIKE - GreatKido.COFFIN_SHUT + 2).thenExecute(() -> {
                    helper.assertTrue(!row.getFirst().isAlive() && !unhurt(row.getLast()), "shut, it did not strike all in it");
                    DamageSource blow = row.getLast().getLastDamageSource();
                    helper.assertTrue(blow != null && blow.is(KidoEvents.HADO) && blow.getEntity() == player, "it struck as " + blow);
                    helper.assertTrue(done(player) == 1, "the task stands at " + done(player));
                    helper.assertTrue(SoulLogic.get(player).xp(Stat.KIDO) > xp[0], "its strike trained nothing");
                    helper.assertTrue(SoulLogic.get(player).shinigami().kido().great().task().equals(Optional.of(KidoSpell.KUROHITSUGI.location())),
                            "the task is another");
                }).thenIdle(GreatKido.COFFIN_GONE - GreatKido.COFFIN_STRIKE + 2).thenExecute(() -> {
                    helper.assertTrue(helper.getLevel().getEntitiesOfClass(GreatKido.class, helper.getBounds()).isEmpty(), "it stands on");
                    row.forEach(Entity::discard);
                    // By its name alone it is half as wide: the second stands clear of it.
                    row.set(0, weak(helper, 8));
                    row.set(1, HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 11, 8));
                    cast(helper, player, KidoSpell.KUROHITSUGI, KidoLogic.Form.NAME, row.getFirst());
                }).thenIdle(GreatKido.COFFIN_STRIKE + 2).thenExecute(() -> {
                    helper.assertTrue(!row.getFirst().isAlive() && unhurt(row.getLast()), "by its name it took in the second");
                    row.forEach(Entity::discard);
                }).thenSucceed();
    }

    /** Test GK9. Who walks out of the rising box is spared, and a caster who is gone by then strikes nobody. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theCoffinSparesWhoIsOutOfIt(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        List<Hollow> one = new ArrayList<>();
        Player player = master(helper);
        shown(helper).thenExecute(() -> {
            one.add(HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 7, 8));
            one.getFirst().setPos(one.getFirst().position().add(0.0, 5.0, 0.0));
            cast(helper, player, KidoSpell.KUROHITSUGI, KidoLogic.Form.NAME, one.getFirst());
            // Held in the air, it falls; the box goes down with it.
            one.getFirst().setPos(one.getFirst().position().add(0.0, -5.0, 0.0));
        }).thenIdle(GreatKido.COFFIN_STRIKE + 2).thenExecute(() -> {
            helper.assertTrue(!unhurt(one.getFirst()), "it missed one that fell while it was held");
            one.getFirst().discard();
            one.set(0, HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 7, 8));
            cast(helper, player, KidoSpell.KUROHITSUGI, KidoLogic.Form.NAME, one.getFirst());
            one.getFirst().setPos(one.getFirst().position().add(5.0, 0.0, 0.0));
        }).thenIdle(GreatKido.COFFIN_STRIKE + 2).thenExecute(() -> {
            helper.assertTrue(unhurt(one.getFirst()), "it struck one that had left");
            cast(helper, player, KidoSpell.KUROHITSUGI, KidoLogic.Form.NAME, one.getFirst());
            player.discard();
        }).thenIdle(GreatKido.COFFIN_STRIKE + 2).thenExecute(() -> {
            helper.assertTrue(unhurt(one.getFirst()), "it struck for a caster who is gone");
            one.getFirst().discard();
        }).thenSucceed();
    }

    /** Test GK10. Senjū Kōten Taihō's lances go with whom they are aimed at till they fly, burst on all about it, and pass a Dankū. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theLancesFlyWhereItStands(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            sweep(helper);
            helper.getLevel().getEntitiesOfClass(DankuWall.class, helper.getBounds().inflate(1.0)).forEach(Entity::discard);
        });
        List<Hollow> two = new ArrayList<>();
        Player player = master(helper);
        shown(helper).thenExecute(() -> {
            two.add(HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 7, 8));
            two.add(HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 13, 8));
            cast(helper, player, KidoSpell.SENJU_KOTEN_TAIHO, KidoLogic.Form.CHANT, two.getFirst());
            two.getFirst().setPos(two.getFirst().position().add(4.0, 0.0, 0.0));
        }).thenIdle(GreatKido.LANCES_FLY + 2).thenExecute(() -> {
            GreatKido lances = helper.getLevel().getEntitiesOfClass(GreatKido.class, helper.getBounds()).getFirst();
            helper.assertTrue(lances.mark().distanceTo(two.getFirst().getBoundingBox().getCenter()) < 0.1, "they are aimed at " + lances.mark());
            helper.assertTrue(unhurt(two.getFirst()), "they struck before they flew");
            // Raised by somebody else, between the caster and those it strikes.
            Player other = master(helper);
            KidoTests.raiseWall(helper, other, spell(helper, KidoSpell.DANKU), helper.getLevel().getGameTime());
        }).thenIdle(GreatKido.LANCES_BURST - GreatKido.LANCES_FLY).thenExecute(() -> {
            helper.assertTrue(!unhurt(two.getFirst()) && !unhurt(two.getLast()), "they did not burst about it");
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "they struck their own caster");
            two.forEach(Entity::discard);
        }).thenSucceed();
    }

    /** Test GK11. Ittō Kasō takes two fifths of its caster's health, never the last heart, and burns all in its fire once it rises. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theBladeOfFireIsPaidFor(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        List<LivingEntity> two = new ArrayList<>();
        Player player = master(helper);
        shown(helper).thenExecute(() -> {
            // No Hollow, as a Spider Hollow does not burn.
            two.add(HollowPlayerTests.placed(helper, EntityType.PIG, 7, 8));
            two.add(HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 13, 8));
            two.forEach(GreatKidoTests::hardy);
            float whole = player.getMaxHealth();
            player.setHealth(whole);
            cast(helper, player, KidoSpell.ITTO_KASO, KidoLogic.Form.NAME, two.getFirst());
            helper.assertTrue(Math.abs(player.getHealth() - whole * (1.0F - GreatHado.PYRE_PRICE)) < 0.01F, "it left " + player.getHealth());
        }).thenIdle(GreatKido.PYRE_STRIKE - 3).thenExecute(() -> helper.assertTrue(unhurt(two.getFirst()), "it struck before it rose"))
                .thenIdle(6).thenExecute(() -> {
                    helper.assertTrue(!unhurt(two.getFirst()) && two.getFirst().isOnFire(), "it did not burn whom it was aimed at: " + two.getFirst().getHealth()
                            + ", alight for " + two.getFirst().getRemainingFireTicks());
                    helper.assertTrue(unhurt(two.getLast()), "it burnt one six blocks off");
                    for (float health : new float[] {3.0F, 1.0F}) {
                        player.setHealth(health);
                        cast(helper, player, KidoSpell.ITTO_KASO, KidoLogic.Form.NAME, two.getLast());
                        helper.assertTrue(player.getHealth() == Math.min(health, 2.0F), "of " + health + " it left " + player.getHealth());
                    }
                    two.forEach(Entity::discard);
                    sweep(helper);
                    // Aimed at a ceiling, out of the floor below it.
                    BlockPos over = player.blockPosition().offset(2, 5, 0);
                    helper.getLevel().setBlockAndUpdate(over, Blocks.STONE.defaultBlockState());
                    cast(helper, player, KidoSpell.ITTO_KASO, KidoLogic.Form.NAME, over.getBottomCenter());
                    helper.getLevel().setBlockAndUpdate(over, Blocks.AIR.defaultBlockState());
                    List<GreatKido> under = helper.getLevel().getEntitiesOfClass(GreatKido.class, helper.getBounds().inflate(1.0));
                    helper.assertTrue(under.size() == 1 && Math.abs(under.getFirst().getY() - player.getY()) < 0.1, "it rises at " + under
                            + ", with the caster's feet at " + player.getY());
                }).thenSucceed();
    }

    /** Test GK12. Bankin binds arms and body; its weight falls on one still held at the last song, also by a longer hold from before, and on no other. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theLastSongFallsOnWhomItHolds(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        List<Hollow> two = new ArrayList<>();
        shown(helper).thenExecute(() -> {
            two.add(HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 6, 6));
            two.add(HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 11, 11));
            two.addFirst(HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 6, 12));
            two.getFirst().addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 1_200));
            for (Hollow hollow : two) {
                cast(helper, master(helper), KidoSpell.BANKIN, KidoLogic.Form.CHANT, hollow);
                helper.assertTrue(hollow.hasEffect(ModEffects.BAKUDO_HELD) && hollow.hasEffect(ModEffects.BAKUDO_BOUND), "it is not bound");
            }
        }).thenIdle(GreatKido.SEAL_BOLTS).thenExecute(() -> two.getLast().removeEffect(ModEffects.BAKUDO_HELD))
                .thenIdle(GreatKido.SEAL_WEIGHT - GreatKido.SEAL_BOLTS - 3).thenExecute(() -> helper.assertTrue(unhurt(two.getFirst()),
                        "the weight fell before its song")).thenIdle(6).thenExecute(() -> {
                    helper.assertFalse(unhurt(two.getFirst()), "the weight did not fall on one held from before");
                    helper.assertFalse(unhurt(two.get(1)), "the weight did not fall");
                    helper.assertTrue(unhurt(two.getLast()), "it fell on one that was free");
                    two.forEach(Entity::discard);
                }).thenSucceed();
    }

    /** Test GK13. Goryūtenmetsu strikes all in its ring once, throws them up, and nobody beyond it. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theDragonsTakeTheWholeRing(GameTestHelper helper) {
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper));
        List<Hollow> ring = new ArrayList<>();
        Player player = master(helper);
        shown(helper).thenExecute(() -> {
            for (int[] at : new int[][] {{5, 8}, {5, 3}, {10, 12}, {15, 8}}) {
                ring.add(HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), at[0], at[1]));
            }
            // Room to live through it, to see how they are thrown.
            ring.forEach(GreatKidoTests::hardy);
            cast(helper, player, KidoSpell.GORYU_TENMETSU, KidoLogic.Form.NAME, ring.getFirst());
        }).thenIdle(GreatKido.DRAGONS_STRIKE - 3).thenExecute(() -> helper.assertTrue(ring.stream().allMatch(GreatKidoTests::unhurt),
                "they struck while the ground cracked")).thenIdle(5).thenExecute(() -> {
                    for (Hollow hollow : ring.subList(0, 3)) {
                        helper.assertTrue(!unhurt(hollow) && hollow.getHealth() > 400.0F - 135.0F, "one in the ring has " + hollow.getHealth());
                        helper.assertTrue(hollow.getDeltaMovement().y > 0.2, "it is thrown " + hollow.getDeltaMovement());
                    }
                    helper.assertTrue(unhurt(ring.getLast()), "they struck one ten blocks off");
                    helper.assertTrue(player.getHealth() == player.getMaxHealth(), "they struck their own caster");
                    ring.forEach(Entity::discard);
                }).thenSucceed();
    }

    // ---- Tessai ----

    /** Test GK6. He stands five blocks to the right of a Kisuke Urahara who keeps a shop, on a floor, and by no other. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void heStandsBesideTheManager(GameTestHelper helper) {
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> made.forEach(Entity::discard));
        FormerEspadaTests.onShownField(helper, () -> {
            KisukeUrahara host = helper.spawnWithNoFreeWill(ModEntities.KISUKE_URAHARA.get(), 8, 2, 8);
            made.add(host);
            // Facing north, so his right is east.
            host.moveTo(host.getX(), host.getY(), host.getZ(), 180.0F, 0.0F);
            helper.assertTrue(BystanderKeeper.tessai(host, helper.getLevel()) == null, "he stands by one who keeps no shop");
            host.setUUID(KisukeUrahara.spotId(helper.getLevel(), host.blockPosition()));
            Tessai him = BystanderKeeper.tessai(host, helper.getLevel());
            helper.assertTrue(him != null, "he does not come");
            made.add(him);
            helper.assertTrue(him.position().distanceTo(host.position().add(5.0, 0.0, 0.0)) < 0.01 && Math.abs(Math.abs(him.getYRot()) - 180.0F) < 0.01F,
                    "he stands at " + him.position() + ", turned " + him.getYRot());
            helper.assertTrue(him.yBodyRot == him.getYRot() && him.getYHeadRot() == him.getYRot(), "his body is turned " + him.yBodyRot
                    + " and his head " + him.getYHeadRot());
            helper.assertTrue(BystanderKeeper.tessai(host, helper.getLevel()) == him, "a second one came");
            him.tick();
            helper.assertFalse(him.isRemoved(), "he goes with his employer beside him");
            host.setPos(host.position().add(-6.0, 0.0, 0.0));
            him.tick();
            helper.assertTrue(him.isRemoved(), "he teaches on where nobody keeps a shop");
            host.setPos(host.position().add(6.0, 0.0, 0.0));
            him = BystanderKeeper.tessai(host, helper.getLevel());
            helper.assertTrue(him != null, "he does not come back");
            made.add(him);
            BlockPos floor = him.blockPosition().below();
            helper.getLevel().setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
            helper.assertTrue(BystanderKeeper.tessai(host, helper.getLevel()) == null && him.isRemoved(), "he stands on nothing");
            helper.succeed();
        });
    }

    /** Test GK7. What he says to each kind of soul, that he drills it once a day, and that a student must finish the Academy. */
    @GameTest(template = "field")
    public static void heTeachesShinigamiAlone(GameTestHelper helper) {
        for (SoulState state : List.of(SoulState.HUMAN, SoulState.PLUS, SoulState.HOLLOW, SoulState.RUKONGAI)) {
            SoulData soul = ShinigamiTests.soul(state, 400.0F);
            helper.assertTrue(Tessai.viewFor(soul, helper.getLevel()) == DialogueView.TESSAI, "he teaches a " + state);
        }
        Player player = master(helper);
        SoulData data = SoulLogic.get(player);
        data.setLevel(Stat.KIDO, 10);
        helper.assertTrue(Tessai.viewFor(data, helper.getLevel()) == DialogueView.TESSAI_WAITS, "at Kidō 10 he has a task");
        data.setLevel(Stat.KIDO, 28);
        helper.assertTrue(Tessai.viewFor(data, helper.getLevel()) == DialogueView.TESSAI_TASK, "at Kidō 28 he has none");
        KidoLessons.begin(player);
        helper.assertTrue(Tessai.viewFor(data, helper.getLevel()) == DialogueView.TESSAI_UNDERWAY, "the task is not under way");
        helper.assertTrue(KidoLessons.finish(data, helper.getLevel()) && Tessai.viewFor(data, helper.getLevel()) == DialogueView.TESSAI_LEARN,
                "it is not done");
        for (Holder.Reference<KidoSpell> spell : KidoLessons.all(KidoTests.spells(helper))) {
            KidoLessons.teach(player, spell);
        }
        helper.assertTrue(Tessai.viewFor(data, helper.getLevel()) == DialogueView.TESSAI_MASTERED, "there is more to learn");
        for (DialogueView view : DialogueView.values()) {
            if (view.name().startsWith("TESSAI")) {
                for (String end : view == DialogueView.TESSAI ? List.of(".hollow", ".student", ".other") : List.of("")) {
                    String key = "screen.bleach.dialogue.tessai." + view.key() + end;
                    helper.assertTrue(Language.getInstance().has(key), "nothing says " + key);
                }
            }
        }
        long now = 1_000_000L;
        helper.assertTrue(KidoLessons.drill(player, now, now) && !KidoLessons.drill(player, now, now)
                && KidoLessons.drill(player, now + 24_000L, now + 24_000L), "he does not drill once a day");
        helper.succeed();
    }
}
