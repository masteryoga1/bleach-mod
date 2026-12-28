package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.KisukeUrahara;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.GargantaEvents;
import io.github.masteryoga1.bleach.soul.JinzenLogic;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ReiatsuEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Substitute's badge: who gives it to whom, what using it does, and when it cries out. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SubstituteBadgeTests {
    private static final String NOTE = "screen.bleach.dialogue.substitute_badge";
    private static final String WAIT = NOTE + ".wait";

    private SubstituteBadgeTests() {
    }

    private static ServerPlayer hunter(GameTestHelper helper, SoulData soul, int purified) {
        soul.setHunt(soul.hunt().withPurified(purified));
        return SoulFormTests.joined(helper, soul);
    }

    private static int badges(ServerPlayer player) {
        return player.getInventory().countItem(ModItems.SUBSTITUTE_BADGE.get());
    }

    /**
     * Asserts that, spoken to, this one says this of the badge, or nothing for null, with this number unless it is -1, and
     * leaves the visitor so many badges.
     */
    private static void assertGives(GameTestHelper helper, LivingEntity giver, ServerPlayer visitor, String says, int number,
                                    int badges) {
        int before = TestPlayers.dialogues(visitor).size();
        visitor.moveTo(giver.position().add(1.0, 0.0, 0.0));
        giver.interact(visitor, InteractionHand.MAIN_HAND);
        helper.assertTrue(TestPlayers.dialogues(visitor).size() == before + 1, giver.getName() + " did not speak");
        List<Component> notes = TestPlayers.dialogues(visitor).get(before).notes();
        long told = notes.stream().filter(note -> says != null && GateTests.says(note, says, -1) && (number < 0
                || note.getContents() instanceof TranslatableContents words && words.getArgs()[0].equals(number))).count();
        long any = notes.stream().filter(note -> GateTests.says(note, NOTE, -1) || GateTests.says(note, WAIT, -1)).count();
        helper.assertTrue(told == (says == null ? 0 : 1) && any == told && badges(visitor) == badges,
                giver.getName() + " says " + notes + " to one with " + SoulLogic.get(visitor).hunt().purified()
                        + " Hollows purified, who has " + badges(visitor) + " badges");
    }

    /**
     * The Thirteenth's officer hands a Substitute its badge once it has purified five Hollows, tells one with fewer how many
     * are left, and hands no second to one that carries it; a Shinigami gets none, and no other division's officer gives
     * any. Kisuke gives it only while the server keeps no ranks, and nobody while soul form is off. Where a Substitute's arts
     * are kept to soul form he gives it too, with no Hollow purified.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void theThirteenthGivesTheBadge(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SoulFormTests.HERE);
        KisukeUrahara kisuke = helper.spawn(ModEntities.KISUKE_URAHARA.get(), SoulFormTests.HERE.add(2.0, 0.0, 2.0));
        ServerPlayer substitute = hunter(helper, ShinigamiTests.substitute(80.0F), 5);
        ServerPlayer novice = hunter(helper, ShinigamiTests.substitute(80.0F), 3);
        ServerPlayer shinigami = hunter(helper, ShinigamiTests.soul(SoulState.SHINIGAMI, 80.0F), 50);
        officer.setDivision(Division.SIXTH);
        assertGives(helper, officer, substitute, null, -1, 0);
        assertGives(helper, kisuke, substitute, null, -1, 0);
        officer.setDivision(Division.THIRTEENTH);
        KidoTests.withConfig(BleachConfig.SOUL_FORM_ENABLED, false,
                () -> assertGives(helper, officer, substitute, null, -1, 0));
        assertGives(helper, officer, novice, WAIT, 2, 0);
        assertGives(helper, officer, shinigami, null, -1, 0);
        assertGives(helper, officer, substitute, NOTE, -1, 1);
        assertGives(helper, officer, substitute, NOTE, -1, 1);
        AdvancementHolder earned = helper.getLevel().getServer().getAdvancements().get(BleachMod.id("substitute_badge"));
        helper.assertTrue(earned != null && substitute.getAdvancements().getOrStartProgress(earned).isDone(),
                "the badge earned no advancement");
        substitute.getInventory().clearContent();
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> {
            assertGives(helper, kisuke, novice, WAIT, 2, 0);
            assertGives(helper, kisuke, substitute, NOTE, -1, 1);
        });
        KidoTests.withConfig(BleachConfig.SOUL_FORM_STRICT, true, () -> assertGives(helper, kisuke, novice, NOTE, -1, 1));
        helper.succeed();
    }

    /** Used, the badge leaves a Substitute's body lying; used again it says where that is; it does nothing for another. */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void theBadgePutsASubstituteOut(GameTestHelper helper) {
        ServerPlayer substitute = SoulFormTests.joined(helper, ShinigamiTests.substitute(80.0F));
        ServerPlayer human = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        for (ServerPlayer each : List.of(human, substitute)) {
            each.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SUBSTITUTE_BADGE.get()));
        }
        press(human);
        helper.assertTrue(shown(human, "message.bleach.substitute_badge.still") && !SoulLogic.isSpirit(human),
                "a Human with no power was shown " + TestPlayers.actionBar(human));
        substitute.setOnGround(false);
        press(substitute);
        helper.assertTrue(shown(substitute, "message.bleach.body.unsteady") && !SoulLogic.isSpirit(substitute),
                "in the air it was shown " + TestPlayers.actionBar(substitute));
        substitute.setOnGround(true);
        press(substitute);
        LeftBody body = LeftBody.standing(substitute.getUUID());
        helper.assertTrue(SoulLogic.isSpirit(substitute) && body != null && !body.isDriven()
                && !shown(substitute, "screen.bleach.soul.body"), "the badge left the body " + body);
        press(substitute);
        helper.assertTrue(shown(substitute, "screen.bleach.soul.body") && LeftBody.standing(substitute.getUUID()) == body,
                "used again it was shown " + TestPlayers.actionBar(substitute));
        helper.succeed();
    }

    private static void press(ServerPlayer holder) {
        holder.getMainHandItem().use(holder.level(), holder, InteractionHand.MAIN_HAND);
    }

    private static boolean shown(ServerPlayer player, String key) {
        return TestPlayers.actionBar(player).stream().anyMatch(line -> GateTests.says(line, key, -1));
    }

    /**
     * A tear in range makes a Substitute's badge cry out; not a Human's without the power, nor beside a Denreishinki, which
     * beeps, nor one out of range.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void theBadgeCriesAtATear(GameTestHelper helper) {
        String cry = "message.bleach.substitute_badge.cry";
        ServerPlayer substitute = SoulFormTests.joined(helper, ShinigamiTests.substitute(80.0F));
        ServerPlayer paged = SoulFormTests.joined(helper, ShinigamiTests.substitute(80.0F));
        ServerPlayer human = SoulFormTests.joined(helper, ShinigamiTests.soul(SoulState.HUMAN, 80.0F));
        for (ServerPlayer each : List.of(substitute, paged, human)) {
            each.getInventory().add(new ItemStack(ModItems.SUBSTITUTE_BADGE.get()));
        }
        paged.getInventory().add(new ItemStack(ModItems.DENREISHINKI.get()));
        Vec3 near = substitute.position().add(10.0, 0.0, 0.0);
        GargantaEvents.cryBadges(helper.getLevel(),
                near.add(BleachConfig.get(BleachConfig.DENREISHINKI_RANGE), 0.0, 0.0));
        helper.assertTrue(!shown(substitute, cry), "it cried at a tear out of range");
        GargantaEvents.cryBadges(helper.getLevel(), near);
        helper.assertTrue(shown(substitute, cry) && !shown(paged, cry) && !shown(human, cry),
                "a tear near made the badges cry " + shown(substitute, cry) + ", " + shown(paged, cry) + ", "
                        + shown(human, cry));
        helper.succeed();
    }

    /**
     * Where the server keeps a Substitute's arts to soul form, in its body no key, spell, step, Jinzen or Konsō does more
     * than say so, though its reiatsu still answers; out of it each works, and going back in ends its Shikai. With soul form
     * off, or for a Shinigami, the rule is nothing.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void strictlyOnlyOutOfTheBody(GameTestHelper helper) {
        ServerPlayer soul = BankaiReleaseTests.joined(helper, ZanpakutoSpirits.ZABIMARU, SoulFormTests.HERE);
        SoulData data = SoulLogic.get(soul);
        SoulFormTests.stood(helper, soul, data);
        data.setLevel(Stat.HOHO, 50);
        long now = helper.getLevel().getGameTime();
        PlusSpirit plus = helper.spawn(ModEntities.PLUS.get(), SoulFormTests.HERE);
        List<Runnable> arts = List.of(() -> ShikaiEvents.onKey(soul, ZanpakutoKey.RELEASE),
                () -> ShikaiEvents.onKey(soul, ZanpakutoKey.TECHNIQUE_PRESS), () -> ShikaiEvents.onKey(soul, ZanpakutoKey.MASK),
                () -> FlashStep.perform(soul, 1.0F, 0.0F), () -> ShinigamiEvents.konsoPlus(soul, plus));
        KidoTests.withConfig(BleachConfig.SOUL_FORM_STRICT, true, () -> {
            helper.assertTrue(!SoulForm.artsShut(data), "a Shinigami is kept to soul form");
            data.setState(SoulState.HUMAN);
            data.setTier(PowerPath.SHINIGAMI, 1);
            KidoTests.withConfig(BleachConfig.SOUL_FORM_ENABLED, false,
                    () -> helper.assertTrue(!SoulForm.artsShut(data), "with soul form off its arts are kept to it"));
            for (int art = 0; art < arts.size(); art++) {
                Vec3 at = soul.position();
                arts.get(art).run();
                helper.assertTrue(TestPlayers.actionBar(soul).stream()
                                .filter(line -> GateTests.says(line, "message.bleach.body.shut", -1)).count() == art + 1
                                && soul.position().equals(at) && !plus.isDeparting()
                                && BankaiReleaseTests.stage(soul.getMainHandItem()) == ZanpakutoStage.SEALED,
                        "in its body art " + art + " was not shut away: " + TestPlayers.actionBar(soul));
            }
            helper.assertTrue(KidoLogic.mayCast(soul, data, now, KidoLogic.Form.NAME) == KidoLogic.Refusal.IN_BODY
                            && "in_body".equals(JinzenLogic.refusal(soul, data, soul.getMainHandItem(), now))
                            && !ShinigamiLogic.canUseReishiFooting(data, now) && !ShinigamiLogic.canFlashStep(data, now),
                    "a spell, Jinzen, footing or a step is not shut away in its body");
            soul.tickCount += 200;
            ReiatsuEvents.toggleRelease(soul);
            helper.assertTrue(data.isReiatsuReleased(), "its reiatsu is shut away in its body");
            LeftBody body = SoulFormTests.left(helper, soul);
            soul.setOnGround(true);
            ShikaiEvents.onKey(soul, ZanpakutoKey.RELEASE);
            helper.assertTrue(BankaiReleaseTests.stage(soul.getMainHandItem()) == ZanpakutoStage.SHIKAI
                            && KidoLogic.mayCast(soul, data, now, KidoLogic.Form.NAME) == null
                            && !"in_body".equals(JinzenLogic.refusal(soul, data, soul.getMainHandItem(), now))
                            && ShinigamiLogic.canUseReishiFooting(data, now) && ShinigamiLogic.canFlashStep(data, now)
                            && ShinigamiEvents.konsoPlus(soul, plus), "out of its body an art is still shut away");
            helper.assertTrue(SoulForm.goBack(soul, body) == null
                            && BankaiReleaseTests.stage(soul.getMainHandItem()) == ZanpakutoStage.SEALED,
                    "back in its body its blade is " + BankaiReleaseTests.stage(soul.getMainHandItem()));
        });
        helper.succeed();
    }
}
