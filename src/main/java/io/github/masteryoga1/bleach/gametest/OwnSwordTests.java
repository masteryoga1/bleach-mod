package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.NegacionLight;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.JinzenLogic;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.ZanpakutoBond;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.JinzenPage;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import io.github.masteryoga1.bleach.zanpakuto.SwordOffer;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** Tests for the swords that players make up: their names, how a soul comes by one, and what each of their parts does. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class OwnSwordTests {
    private static final SwordDesign ONE = new SwordDesign("Nami Kiba", "Roar", "Dai Nami Kiba", 0x112233, 0x445566, 0x778899, 0xAABBCC,
            SwordDesign.Shape.SCYTHE, SwordDesign.Guard.STAR, SwordDesign.Element.WIND, SwordDesign.First.RING,
            SwordDesign.Second.TRAP, SwordDesign.Feel.HEAVY, SwordDesign.Might.GIANT);

    private OwnSwordTests() {
    }

    private static SwordDesign of(SwordDesign.Element element, SwordDesign.First first, SwordDesign.Second second) {
        return new SwordDesign("Test", "Go", "Big Test", 1, 2, 3, 4, SwordDesign.Shape.FANG, SwordDesign.Guard.NONE, element, first,
                second, SwordDesign.Feel.EVEN, SwordDesign.Might.STORM);
    }

    /** One with a full bond that knows no name yet, with a nameless Asauchi in hand. */
    static Player ready(GameTestHelper helper) {
        SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F);
        data.setZanpakuto(data.zanpakuto().withBond(ZanpakutoBond.FULL).withSpirit(Optional.of(ZanpakutoSpirits.TOBIUME.location())));
        Player soul = ZanpakutoTests.mock(helper, data);
        soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        return soul;
    }

    private static String make(Player soul, SwordDesign design) {
        return OwnSwords.make(soul, SoulLogic.get(soul), design, soul.level().getGameTime());
    }

    private static String sleep(Player soul) {
        return OwnSwords.sleep(soul, SoulLogic.get(soul), soul.level().getGameTime());
    }

    /** One with such a sword released in hand, who stands here and looks east. */
    private static Player wielder(GameTestHelper helper, SwordDesign design, double x) {
        Player soul = ready(helper);
        helper.assertTrue(make(soul, design) == null, "it was not made");
        BankaiSpiritTests.stand(helper, soul, new Vec3(x, 2.0, 8.0));
        GrimmjowKitTests.face(soul, -90.0F);
        BankaiReleaseTests.released(helper, soul, ShikaiEvents.Result.RELEASED, "its Shikai");
        return soul;
    }

    private static GatherResult press(Player soul, boolean sneaking) {
        SoulLogic.get(soul).setReiryoku(SoulLogic.get(soul).maxReiryoku());
        soul.setShiftKeyDown(sneaking);
        GatherResult result = ShikaiEvents.gather(soul);
        ShikaiEvents.fire(soul);
        return result;
    }

    /** These ticks after now, run for the soul as its own would run them. */
    private static void run(GameTestHelper helper, Player soul, int first, int last) {
        SoulData data = SoulLogic.get(soul);
        long now = helper.getLevel().getGameTime();
        for (int tick = first; tick <= last; tick++) {
            ShikaiEvents.mindArts(helper.getLevel(), soul, data, now + tick);
            ShikaiEvents.tickArt(helper.getLevel(), soul, data, now + tick);
        }
    }

    // ---- Names ----

    /**
     * Only letters, digits and a few signs are left of a name, 22 at most, with single spaces, and two marks over a letter; a
     * name with no letter that is seen is no name. Kills: a colour code, a word turned round or hidden, a tower of marks, an
     * empty or endless name.
     */
    @GameTest(template = "empty")
    public static void aNameIsCleaned(GameTestHelper helper) {
        List<String> typed = List.of("Kaze no Ha", "  Big   Moon  ", "\u00A7cRed\u00A7r", "ab\u202Ecd\u200Bef\n\tg", "Z\u0335\u0321\u0322\u0327\u0328algo",
                "\uD83D\uDD25Fire\uD83D\uDD25", "\u6597\u5C4D", "\u00C9clair d'or!", "abcdefghijklmnopqrstuvwxyz", "x".repeat(100_000),
                "\u3164\u3164", "!!! ...", "", "<b>${jndi}%s{}", "Sun & Moon: 2");
        List<String> shown = typed.stream().map(each -> SwordNames.clean(each, "NONE")).toList();
        List<String> wanted = List.of("Kaze no Ha", "Big Moon", "cRedr", "abcdefg", "Z\u0335\u0321algo", "Fire", "\u6597\u5C4D",
                "\u00C9clair d'or!", "abcdefghijklmnopqrstuv", "x".repeat(22), "NONE", "NONE", "NONE", "bjndis", "Sun & Moon: 2");
        helper.assertTrue(shown.equals(wanted), "they came to " + shown + ", not " + wanted);
        helper.assertTrue(SwordNames.clean(null, "NONE").equals("NONE") && shown.stream().allMatch(each ->
                each.equals("NONE") || SwordNames.clean(each, "").equals(each)), "what is clean was cleaned again");
        helper.succeed();
    }

    /** A design is saved and sent whole; one with parts missing or unknown keeps the rest, and ones by chance are all in order. */
    @GameTest(template = "empty")
    public static void aDesignIsKept(GameTestHelper helper) {
        CompoundTag saved = (CompoundTag) SwordDesign.CODEC.encodeStart(NbtOps.INSTANCE, ONE).getOrThrow();
        ByteBuf wire = Unpooled.buffer();
        SwordDesign.STREAM_CODEC.encode(wire, ONE);
        helper.assertTrue(SwordDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(ONE)
                && SwordDesign.STREAM_CODEC.decode(wire).equals(ONE) && wire.readableBytes() == 0, "it changed on its way");
        saved.putString("shape", "spoon");
        saved.putString("name", "\u00A7kHidden");
        saved.remove("guard");
        SwordDesign read = SwordDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(read.shape() == SwordDesign.Shape.KATANA && read.name().equals("kHidden") && read.guard() == SwordDesign.Guard.ROUND
                && read.fightsAs(ONE) && read.call().equals("Roar"), "a broken one came to " + read);
        helper.assertTrue(ONE.called("Ha!", "Rise, now!! ", "").call().equals("Rise, now") && ONE.called("Ha!", "!", "").name().equals("Ha!"), "it is called with two signs");
        for (int i = 0; i < 300; i++) {
            SwordDesign any = SwordDesign.random(helper.getLevel().random);
            helper.assertTrue(SwordNames.clean(any.name(), "").equals(any.name()) && any.bankai().endsWith(any.name()),
                    "one by chance is " + any);
            SwordDesign does = ONE.doing(any);
            helper.assertTrue(does.fightsAs(any) && does.doing(ONE).equals(ONE) && any.doing(any).equals(any), "one that does as " + any + " is " + does);
        }
        helper.succeed();
    }

    // ---- Coming by one ----

    /**
     * A soul ready for a name takes its own sword instead: the blade in hand is it at once, in its name, colours and shape, and
     * the soul grows as by any name. Asleep again, the spirit that waited for it is still there, its name still to be learnt,
     * for which the soul does not grow a second time; and its own wakes as it was. Kills: growth twice, a lost spirit, or a
     * blade that keeps its colours under another name.
     */
    @GameTest(template = "field")
    public static void aSoulMakesItsOwnAndGoesBack(GameTestHelper helper) {
        Player soul = ready(helper);
        SoulData data = SoulLogic.get(soul);
        float before = data.maxReiryoku();
        helper.assertTrue(make(soul, ONE) == null, "it was not made");
        float grown = data.maxReiryoku();
        ItemStack blade = soul.getMainHandItem();
        ZanpakutoSpirit spirit = ZanpakutoSpirits.get(helper.getLevel(), data.zanpakuto().spirit()).orElseThrow();
        helper.assertTrue(grown > before && data.zanpakuto().named() && data.zanpakuto().name().getString().equals("Nami Kiba")
                && OwnSwords.awake(data) && ZanpakutoItem.isOwnedBy(blade, soul.getUUID())
                && blade.get(DataComponents.ITEM_NAME).getString().equals("Nami Kiba")
                && ONE.colours().equals(blade.get(ModComponents.SWORD_COLOURS.get()))
                && ZanpakutoTests.model(blade) == OwnSwords.model(SwordDesign.Shape.KATANA, SwordDesign.Guard.STAR),
                "it is " + data.zanpakuto() + " in " + blade.getComponents());
        helper.assertTrue(spirit.command().orElseThrow().getString().equals("Roar") && spirit.shikai().equals(
                new ZanpakutoSpirit.Form(OwnSwords.model(SwordDesign.Shape.SCYTHE, SwordDesign.Guard.STAR), 8.0F, 1.2F, 0.0F))
                && spirit.colour() == 0x445566, "its spirit is " + spirit);
        OwnSwords.rested(soul);
        helper.assertTrue(sleep(soul) == null && !data.zanpakuto().named() && !ZanpakutoItem.isBound(blade)
                && !blade.has(ModComponents.SWORD_COLOURS.get()) && data.zanpakuto().isFull()
                && data.zanpakuto().spirit().equals(Optional.of(ZanpakutoSpirits.TOBIUME.location())), "asleep, it is " + data.zanpakuto());
        ZanpakutoEvents.learnName(soul, data, ZanpakutoSpirits.TOBIUME.location(),
                ZanpakutoTests.spirit(helper, ZanpakutoSpirits.TOBIUME), blade);
        helper.assertTrue(data.maxReiryoku() == grown && data.zanpakuto().named() && !OwnSwords.awake(data), "it grew twice");
        ZanpakutoBond tobiume = data.zanpakuto().withFirstReleaseDone(true).withJinzens(7);
        data.setZanpakuto(tobiume);
        OwnSwords.rested(soul);
        helper.assertTrue(make(soul, ONE) == null && OwnSwords.awake(data) && data.maxReiryoku() == grown
                && OwnSwords.asleep(soul).equals(Optional.of(tobiume)), "awake again, it is " + data.zanpakuto());
        OwnSwords.rested(soul);
        helper.assertTrue(sleep(soul) == null && data.zanpakuto().equals(tobiume), "the other came back as " + data.zanpakuto());
        helper.succeed();
    }

    /**
     * Who may not: a soul whose bond is not full, and a Human. Another power, or the other sword, only after a rest; another
     * look and name at any time, which a blade that lay in a chest takes on as it is carried. Kills: power for the asking, a
     * name that is stuck, or a blade that stays as it was.
     */
    @GameTest(template = "field")
    public static void whatMayChangeWhen(GameTestHelper helper) {
        Player young = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F));
        Player human = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.HUMAN, 500.0F));
        Player soul = ready(helper);
        List<Object> log = new ArrayList<>(List.of(make(young, ONE), make(human, ONE), sleep(soul)));
        helper.assertTrue(make(soul, ONE) == null, "it was not made");
        ItemStack kept = soul.getMainHandItem().copy();
        SwordDesign painted = new SwordDesign("Aka", "Bite", "Dai Aka", 9, 8, 7, 6, SwordDesign.Shape.SPEAR, SwordDesign.Guard.NONE, ONE.element(),
                ONE.first(), ONE.second(), ONE.feel(), ONE.might());
        log.add(String.valueOf(make(soul, painted)));
        log.add(make(soul, of(SwordDesign.Element.FIRE, SwordDesign.First.RING, SwordDesign.Second.TRAP)));
        log.add(sleep(soul));
        helper.assertTrue(log.equals(List.of("not_yet", "no_power", "not_awake", "null", "rests", "rests")), "they were told " + log);
        soul.getInventory().setItem(20, kept);
        ZanpakutoEvents.reconcile(soul, SoulLogic.get(soul));
        ItemStack now = soul.getInventory().getItem(20);
        helper.assertTrue(now.get(DataComponents.ITEM_NAME).getString().equals("Aka") && painted.colours().equals(now.get(
                ModComponents.SWORD_COLOURS.get())) && ZanpakutoItem.blade(now).colour() == 8
                && SoulLogic.get(soul).zanpakuto().name().getString().equals("Aka"), "the kept one is " + now.getComponents());
        helper.succeed();
    }

    /** All of them are saved with the world, the sleeping bond too, and one that cannot be read is lost alone. */
    @GameTest(template = "field")
    public static void theyAreSaved(GameTestHelper helper) {
        Player soul = ready(helper);
        helper.assertTrue(make(soul, ONE) == null, "it was not made");
        CompoundTag saved = OwnSwords.get(helper.getLevel().getServer()).save(new CompoundTag(), helper.getLevel().registryAccess());
        saved.getList("swords", CompoundTag.TAG_COMPOUND).addFirst(new CompoundTag());
        OwnSwords read = OwnSwords.load(saved, helper.getLevel().registryAccess());
        CompoundTag again = read.save(new CompoundTag(), helper.getLevel().registryAccess());
        saved.getList("swords", CompoundTag.TAG_COMPOUND).removeFirst();
        helper.assertTrue(Set.copyOf(again.getList("swords", CompoundTag.TAG_COMPOUND)).equals(Set.copyOf(
                saved.getList("swords", CompoundTag.TAG_COMPOUND))) && again.toString().contains("Nami Kiba") && again.toString().contains("tobiume"),
                "they were read as " + again);
        helper.assertTrue(OwnSwords.soulOf(OwnSwords.idOf(soul.getUUID())).equals(soul.getUUID())
                && OwnSwords.soulOf(BleachMod.id("own/nobody")) == null && OwnSwords.soulOf(ZanpakutoSpirits.TOBIUME.location()) == null,
                "an id was read as another's");
        helper.succeed();
    }

    // ---- What it does ----

    /**
     * Each first move on one ahead, one beside the way and one behind, in tenths of health, at a base of 26.06, and the ticks
     * until the next. Kills: a move that does nothing, more than it says, or hits where it should not.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void eachFirstMoveStrikes(GameTestHelper helper) {
        List<Object> log = new ArrayList<>();
        for (SwordDesign.First first : SwordDesign.First.values()) {
            List<Husk> foes = List.of(WhirlTests.husk(helper, 7.0, 8.0), WhirlTests.husk(helper, 7.0, 12.5), WhirlTests.husk(helper, 2.0, 8.0));
            Player soul = wielder(helper, of(SwordDesign.Element.STONE, first, SwordDesign.Second.WALL), 4.0);
            GatherResult went = press(soul, false);
            run(helper, soul, 1, 20);
            if (first == SwordDesign.First.DASH) { // A mock stands still: what it would pass is brought to it.
                went = went == GatherResult.GATHERING && soul.getDeltaMovement().x > 1.0 ? went : null;
            }
            log.add(first + " " + went + " " + foes.stream().map(WhirlTests::lost).toList() + " " + press(soul, false));
            foes.forEach(LivingEntity::discard);
            soul.discard();
        }
        helper.assertTrue(log.equals(List.of("WAVE GATHERING [156, 0, 0] COOLDOWN", "BOLT GATHERING [130, 0, 0] COOLDOWN",
                "LANCE GATHERING [182, 0, 0] COOLDOWN", "RING GATHERING [182, 0, 182] COOLDOWN", "PILLAR GATHERING [235, 0, 0] COOLDOWN",
                "DASH GATHERING [0, 0, 0] COOLDOWN")), "they did " + log);
        helper.succeed();
    }

    /** A dash strikes whom it passes, once. Kills: one that strikes nobody, or at every tick. */
    @GameTest(template = "field")
    public static void aDashStrikesWhomItPasses(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 5.0, 8.0);
        Player soul = wielder(helper, of(SwordDesign.Element.STONE, SwordDesign.First.DASH, SwordDesign.Second.WALL), 4.0);
        press(soul, false);
        run(helper, soul, 1, 20);
        int lost = WhirlTests.lost(foe);
        helper.assertTrue(lost == 182, "it did " + lost);
        helper.succeed();
    }

    /**
     * The shield halves a blow from before, not one from behind, for four seconds; the jump throws up, and lands on who is near;
     * hiding hides until a move; the hook pulls; the trap waits until it is whole, and goes off once. Kills: any that does
     * nothing, or all the time.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void eachSecondMoveHelps(GameTestHelper helper) {
        List<Object> log = new ArrayList<>();
        Husk foe = WhirlTests.husk(helper, 7.0, 8.0);
        Player shielded = wielder(helper, of(SwordDesign.Element.STONE, SwordDesign.First.LANCE, SwordDesign.Second.WALL), 4.0);
        press(shielded, true);
        for (double x : new double[]{7.0, 1.5}) {
            foe.setPos(helper.absoluteVec(new Vec3(x, 2.0, 8.0)));
            shielded.setHealth(20.0F);
            shielded.invulnerableTime = 0;
            shielded.hurt(helper.getLevel().damageSources().mobAttack(foe), 4.0F);
            log.add(Math.round(10.0F * (20.0F - shielded.getHealth())));
        }
        foe.setPos(helper.absoluteVec(new Vec3(7.0, 2.0, 8.0)));
        Player leaping = wielder(helper, of(SwordDesign.Element.STONE, SwordDesign.First.LANCE, SwordDesign.Second.LEAP), 5.0);
        press(leaping, true);
        log.add(leaping.getDeltaMovement().y > 0.9);
        leaping.setOnGround(true);
        run(helper, leaping, 1, 10);
        log.add(WhirlTests.lost(foe));
        Player hidden = wielder(helper, of(SwordDesign.Element.STONE, SwordDesign.First.LANCE, SwordDesign.Second.MIST), 4.0);
        press(hidden, true);
        log.add(hidden.hasEffect(MobEffects.INVISIBILITY));
        press(hidden, false);
        log.add(hidden.hasEffect(MobEffects.INVISIBILITY));
        WhirlTests.lost(foe);
        Player hooking = wielder(helper, of(SwordDesign.Element.STONE, SwordDesign.First.LANCE, SwordDesign.Second.CHAIN), 3.0);
        foe.setDeltaMovement(Vec3.ZERO);
        press(hooking, true);
        log.add(WhirlTests.lost(foe));
        log.add(foe.getDeltaMovement().x < -0.5);
        Player trapping = wielder(helper, of(SwordDesign.Element.STONE, SwordDesign.First.LANCE, SwordDesign.Second.TRAP), 3.0);
        press(trapping, true);
        run(helper, trapping, 1, 15);
        log.add(WhirlTests.lost(foe));
        run(helper, trapping, 16, 40);
        log.add(WhirlTests.lost(foe));
        run(helper, trapping, 41, 60);
        log.add(WhirlTests.lost(foe));
        helper.assertTrue(log.equals(List.of(12, 24, true, 130, true, false, 65, true, 0, 261, 0)), "they did " + log);
        helper.succeed();
    }

    /** A healing of a fifth, after a second left in peace, and none for the unhurt or who is struck in it. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aHealingNeedsPeace(GameTestHelper helper) {
        Player soul = wielder(helper, of(SwordDesign.Element.STONE, SwordDesign.First.LANCE, SwordDesign.Second.MEND), 4.0);
        List<Object> log = new ArrayList<>(List.of(press(soul, true)));
        soul.setHealth(10.0F);
        log.add(press(soul, true));
        run(helper, soul, 1, 19);
        log.add(soul.getHealth());
        run(helper, soul, 20, 20);
        log.add(soul.getHealth());
        log.add(press(soul, true));
        Player struck = wielder(helper, of(SwordDesign.Element.STONE, SwordDesign.First.LANCE, SwordDesign.Second.MEND), 8.0);
        struck.setHealth(10.0F);
        press(struck, true);
        helper.runAfterDelay(2, () -> {
            struck.hurt(helper.getLevel().damageSources().cactus(), 1.0F);
            run(helper, struck, 1, 40);
            log.add(struck.getHealth() < 10.0F);
            float most = soul.getMaxHealth();
            helper.assertTrue(log.equals(List.of(GatherResult.UNHURT, GatherResult.GATHERING, 10.0F, 10.0F + most / 5.0F, GatherResult.COOLDOWN,
                    true)), "it did " + log);
            helper.succeed();
        });
    }

    /**
     * What a beam of each power leaves on whom it strikes, past the 18.2 that each does. Kills: a power that leaves nothing, or
     * one that does a great deal more than the others.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void eachPowerLeavesItsOwn(GameTestHelper helper) {
        List<Object> log = new ArrayList<>();
        for (SwordDesign.Element element : SwordDesign.Element.values()) {
            Husk foe = WhirlTests.husk(helper, 7.0, 8.0), by = WhirlTests.husk(helper, 7.0, 10.5);
            Player soul = wielder(helper, of(element, SwordDesign.First.LANCE, SwordDesign.Second.WALL), 4.0);
            soul.setHealth(10.0F);
            press(soul, false);
            int first = WhirlTests.lost(foe);
            run(helper, soul, 1, 120);
            log.add(element + " " + first + " " + WhirlTests.lost(foe) + " " + WhirlTests.lost(by) + " " + switch (element) {
                case ICE -> foe.hasEffect(ModEffects.RIME);
                case STONE -> foe.hasEffect(ModEffects.WEIGHT);
                case SHADOW -> foe.hasEffect(ModEffects.SHADE);
                case WIND -> foe.getDeltaMovement().x > 0.3;
                case LIGHT -> soul.getHealth() > 10.0F;
                default -> !foe.hasEffect(ModEffects.RIME);
            });
            foe.discard();
            by.discard();
            soul.discard();
        }
        helper.assertTrue(log.equals(List.of("FIRE 182 20 0 true", "ICE 182 0 0 true", "THUNDER 182 0 18 true", "WIND 182 0 0 true",
                "STONE 182 0 0 true", "POISON 182 23 0 true", "LIGHT 182 0 0 true", "SHADOW 182 0 0 true")), "they did " + log);
        helper.succeed();
    }

    /** Who stands beside several that were struck gets one spark, not one of each. Kills: sparks that pile up. */
    @GameTest(template = "field")
    public static void oneSparkMeetsOne(GameTestHelper helper) {
        for (double z : new double[]{6.5, 8.0, 9.5}) {
            WhirlTests.husk(helper, 7.0, z);
        }
        Husk by = WhirlTests.husk(helper, 10.5, 8.0);
        press(wielder(helper, of(SwordDesign.Element.THUNDER, SwordDesign.First.RING, SwordDesign.Second.WALL), 4.0), false);
        int lost = WhirlTests.lost(by);
        helper.assertTrue(lost == 18, "it lost " + lost + " to the sparks of three");
        helper.succeed();
    }

    /**
     * One who rides leaps off its animal, and is sent off once more as its own game has heard of that; no leap is a way out of
     * Negación. Kills: one who pays for a leap and stays in the saddle, or stands still beside it.
     */
    @GameTest(template = "field")
    public static void aLeapLeavesTheSaddle(GameTestHelper helper) {
        SwordDesign design = of(SwordDesign.Element.STONE, SwordDesign.First.DASH, SwordDesign.Second.LEAP);
        for (boolean second : new boolean[]{false, true}) {
            Player rider = wielder(helper, design, 5.0);
            Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(5.0, 2.0, 8.0));
            helper.assertTrue(rider.startRiding(pig, true), "it cannot ride");
            press(rider, second);
            Vec3 way = rider.getDeltaMovement();
            helper.assertTrue(!rider.isPassenger() && way.length() > 0.5, "it sits there still, and goes " + way);
            rider.setDeltaMovement(Vec3.ZERO);
            ShikaiEvents.mindArts(helper.getLevel(), rider, SoulLogic.get(rider), helper.getLevel().getGameTime() + 1L);
            helper.assertTrue(rider.getDeltaMovement().equals(way), "it stands beside it");
            rider.discard();
            pig.discard();
        }
        Player held = wielder(helper, design, 5.0);
        NegacionLight light = NegacionLight.place(helper.getLevel(), held, null);
        helper.assertTrue(light != null && held.startRiding(light, true), "no light holds it");
        press(held, true);
        helper.assertTrue(held.getVehicle() == light, "it leapt out of Negación");
        held.stopRiding();
        light.discard();
        helper.succeed();
    }

    /** A leap does its wielder no harm though the blade is put away in it, and a trap is set on ground or not at all. */
    @GameTest(template = "field")
    public static void aLeapAndATrapEndWell(GameTestHelper helper) {
        Player leaping = wielder(helper, of(SwordDesign.Element.STONE, SwordDesign.First.LANCE, SwordDesign.Second.LEAP), 5.0);
        press(leaping, true);
        leaping.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        leaping.setOnGround(false);
        leaping.fallDistance = 6.0F;
        run(helper, leaping, 1, 20);
        float fell = leaping.fallDistance;
        leaping.setOnGround(true);
        run(helper, leaping, 21, 21);
        leaping.setOnGround(false);
        leaping.fallDistance = 6.0F;
        run(helper, leaping, 22, 23);
        helper.assertTrue(fell == 0.0F && leaping.fallDistance == 6.0F, "it fell " + fell + " in its leap, and after it " + leaping.fallDistance);

        Player high = wielder(helper, of(SwordDesign.Element.STONE, SwordDesign.First.LANCE, SwordDesign.Second.TRAP), 3.0);
        high.setPos(high.position().add(0.0, 60.0, 0.0));
        GatherResult none = press(high, true);
        helper.assertTrue(none == GatherResult.NO_GROUND && SoulLogic.get(high).reiryoku() == SoulLogic.get(high).maxReiryoku(), "in the sky it was " + none);
        helper.succeed();
    }

    /**
     * One whose own sword sleeps may wake it, however little it knows of the spirit it goes by meanwhile. Kills: a soul that
     * has lost its way back to its sword.
     */
    @GameTest(template = "field")
    public static void aSleepingSwordIsNeverOutOfReach(GameTestHelper helper) {
        Player soul = ready(helper);
        SoulData data = SoulLogic.get(soul);
        helper.assertTrue(make(soul, ONE) == null, "it was not made");
        OwnSwords.rested(soul);
        helper.assertTrue(sleep(soul) == null, "it did not sleep");
        OwnSwords.rested(soul);
        data.setZanpakuto(data.zanpakuto().withBond(0));
        String no = make(soul, ONE);
        helper.assertTrue(no == null && OwnSwords.awake(data), "it was told " + no);
        helper.succeed();
    }

    /** Whoever wears a shadow does a fifth less. Kills: one that does nothing. */
    @GameTest(template = "field")
    public static void aShadowSoftensBlows(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 7.0, 8.0);
        Player soul = ZanpakutoTests.mock(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F));
        soul.hurt(helper.getLevel().damageSources().mobAttack(foe), 5.0F);
        float whole = soul.getMaxHealth() - soul.getHealth();
        soul.setHealth(soul.getMaxHealth());
        soul.invulnerableTime = 0;
        foe.addEffect(new MobEffectInstance(ModEffects.SHADE, 100));
        soul.hurt(helper.getLevel().damageSources().mobAttack(foe), 5.0F);
        float less = soul.getMaxHealth() - soul.getHealth();
        helper.assertTrue(whole > 0.0F && Math.abs(less - 0.8F * whole) < 0.01F, "it lost " + less + ", not a fifth less than " + whole);
        helper.succeed();
    }

    /** Every look has its own number, in a row from the first. Kills: two that look the same, or a gap the client would not draw. */
    @GameTest(template = "empty")
    public static void everyLookHasANumber(GameTestHelper helper) {
        List<Integer> numbers = new ArrayList<>();
        for (SwordDesign.Shape shape : SwordDesign.Shape.values()) {
            for (SwordDesign.Guard guard : SwordDesign.Guard.values()) {
                numbers.add(OwnSwords.model(shape, guard));
            }
        }
        for (int i = 0; i < OwnSwords.MODELS; i++) {
            helper.assertTrue(numbers.get(i) == OwnSwords.FIRST_MODEL + i, "look " + i + " is " + numbers.get(i));
        }
        helper.succeed();
    }

    // ---- Its page, in a sitting ----

    /**
     * A sitting offers a soul its own sword before its spirit's test and after it, never in the midst of it; it stays open
     * for as long as the soul draws, and its next page is the sword's word. Kills: a test got round, a page for another
     * sitting, a sitting that ends in the middle of the drawing, a swap while the sword rests, or an offer that changes on
     * its way.
     */
    @GameTest(template = "empty")
    public static void aSittingOffersIt(GameTestHelper helper) {
        ServerPlayer soul = GuideTests.joined(helper);
        SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F);
        data.setZanpakuto(data.zanpakuto().withBond(ZanpakutoBond.FULL - 1).withSpirit(Optional.of(ZanpakutoSpirits.ZANGETSU.location())));
        soul.setData(SoulAttachments.SOUL, data);
        ItemStack held = ZanpakutoTests.asauchi();
        soul.setItemInHand(InteractionHand.MAIN_HAND, held);
        long now = helper.getLevel().getGameTime();
        JinzenLogic.sword(soul, data, 0, SwordOffer.Act.MAKE, ONE, now);
        helper.assertTrue(OwnSwords.design(soul).isEmpty(), "one that does not sit made a sword");
        data.setZanpakuto(data.zanpakuto().withBond(ZanpakutoBond.FULL / 2));
        JinzenLogic.open(soul, data, now);
        helper.assertTrue(JinzenLogic.offer(soul, data, data.jinzen().id(), now).isEmpty(), "a bond half full is offered a sword");

        data.setZanpakuto(data.zanpakuto().withBond(ZanpakutoBond.FULL));
        JinzenPage first = JinzenLogic.open(soul, data, now);
        int session = data.jinzen().id();
        SwordOffer offer = JinzenLogic.offer(soul, data, session, now).orElse(null);
        helper.assertTrue(first.step().isPresent() && first.step().get().index() < 0 && offer != null && !offer.made() && !offer.awake()
                && offer.rests() == 0 && offer.other().isEmpty() && offer.told().isEmpty(), "before the test it was offered " + offer);
        JinzenPage test = JinzenLogic.answer(soul, data, session, first.step().get().index(), 0, now);
        helper.assertTrue(test != null && test.step().isPresent() && JinzenLogic.offer(soul, data, session, now).isPresent(), "its first step takes the offer away");
        JinzenPage second = JinzenLogic.answer(soul, data, session, test.step().get().index(), test.step().get().highlight(), now + 5L);
        helper.assertTrue(second != null && second.step().isPresent() && second.step().get().index() == 1, "the test did not go on");
        JinzenLogic.sword(soul, data, session, SwordOffer.Act.MAKE, ONE, now);
        helper.assertTrue(JinzenLogic.offer(soul, data, session, now).isEmpty() && OwnSwords.design(soul).isEmpty() && !data.zanpakuto().named(),
                "a sword was made in the midst of the test");

        JinzenLogic.open(soul, data, now);
        session = data.jinzen().id();
        JinzenLogic.sword(soul, data, session, SwordOffer.Act.DRAW, ONE, now);
        JinzenLogic.sword(soul, data, session, SwordOffer.Act.DRAW, ONE, now + 11_000L);
        JinzenLogic.tick(soul, data, held, 100, now + 11_999L);
        boolean draws = data.jinzen() != null && data.jinzen().id() == session;
        JinzenLogic.tick(soul, data, held, 100, now + 12_000L);
        helper.assertTrue(draws && (data.jinzen() == null || data.jinzen().id() != session), "who opens the page anew may sit on for ever");

        JinzenLogic.open(soul, data, now);
        session = data.jinzen().id();
        JinzenLogic.sword(soul, data, session, SwordOffer.Act.DRAW, ONE, now);
        long late = now + JinzenLogic.SESSION_TICKS * 3L;
        JinzenLogic.tick(soul, data, held, 100, late);
        helper.assertTrue(data.jinzen() != null && data.jinzen().id() == session, "the sitting ended while the soul drew");
        JinzenLogic.sword(soul, data, session + 1, SwordOffer.Act.MAKE, ONE, late);
        helper.assertTrue(OwnSwords.design(soul).isEmpty(), "it was made for another sitting");
        JinzenLogic.sword(soul, data, session, SwordOffer.Act.MAKE, ONE, late);
        JinzenLogic.tick(soul, data, held, 101, late + 1L);
        offer = JinzenLogic.offer(soul, data, session, late).orElse(null);
        helper.assertTrue(OwnSwords.awake(data) && Milestones.has(soul, Milestones.OWN_SWORD) && data.jinzen() != null && offer != null
                && offer.design().equals(ONE) && offer.made() && offer.awake() && offer.rests() == 12_000, "once made it is offered " + offer);

        JinzenLogic.sword(soul, data, session, SwordOffer.Act.SLEEP, ONE, late);
        helper.assertTrue(OwnSwords.awake(data), "it went to sleep while it rests");
        SwordOffer refused = OwnSwords.offer(soul, data, late, "rests");
        RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        SwordOffer.STREAM_CODEC.encode(wire, refused);
        helper.assertTrue(refused.told().isPresent() && SwordOffer.STREAM_CODEC.decode(wire).equals(refused) && wire.readableBytes() == 0,
                "it changed on its way");
        wire.release();

        long rested = late + 12_000L;
        JinzenLogic.sword(soul, data, session, SwordOffer.Act.SLEEP, ONE, rested);
        offer = JinzenLogic.offer(soul, data, session, rested).orElse(null);
        helper.assertTrue(!OwnSwords.awake(data) && offer != null && offer.made() && !offer.awake()
                && offer.other().map(Component::getString).equals(Optional.of(ONE.name())), "asleep, it is offered " + offer);
        JinzenLogic.tick(soul, data, held, 102, rested + JinzenLogic.SESSION_TICKS);
        helper.assertTrue(data.jinzen() == null, "the sitting never ends");
        OwnSwords.forget(soul);
        helper.succeed();
    }

    /** Every part has words, and every page word of the sword's is there. Kills: a raw key on the page. */
    @GameTest(template = "empty")
    public static void everyPartHasWords(GameTestHelper helper) {
        Stream.of(SwordDesign.Shape.values(), SwordDesign.Guard.values(), SwordDesign.Element.values(), SwordDesign.First.values(),
                SwordDesign.Second.values(), SwordDesign.Feel.values()).flatMap(Stream::of).map(SwordDesign.Part.class::cast)
                .forEach(part -> helper.assertTrue(Language.getInstance().has(part.key()) && Language.getInstance().has(part.key() + ".desc"),
                        part + " has no words"));
        helper.succeed();
    }
}
