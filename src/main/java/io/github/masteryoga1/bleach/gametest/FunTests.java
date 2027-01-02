package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.guide.FirstSteps;
import io.github.masteryoga1.bleach.guide.FunBook;
import io.github.masteryoga1.bleach.guide.FunThing;
import io.github.masteryoga1.bleach.guide.GuideEvents;
import io.github.masteryoga1.bleach.network.FunPagePayload;
import io.github.masteryoga1.bleach.quincy.BloodlineMode;
import io.github.masteryoga1.bleach.soul.MenosBody;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** Tests for the page of fun things: it has words and recipes for all of them, and chat tells of it once. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FunTests {
    private FunTests() {
    }

    /** Every soul's page has words for all that is on it, counts no further than there is, and goes over the wire as it is. */
    @GameTest(template = "empty")
    public static void everySoulHasFunThingsWithWordsForAllOfThem(GameTestHelper helper) {
        ServerPlayer player = GuideTests.joined(helper);
        int[] fogs = new int[1];
        GuideTests.souls().forEach((who, soul) -> {
            player.setData(SoulAttachments.SOUL, soul);
            List<FunBook.Row> rows = FunBook.page(player);
            // A Hollow wears no clothes, and a bow and a Fullbring are for who was born to them; all else is there for everybody.
            long foggy = rows.stream().filter(row -> row.notes().stream().anyMatch(note -> GuideTests.key(note).equals("guide.bleach.fun.fog"))).count();
            helper.assertTrue(foggy == (MenosBody.mindless(player) ? 4 : 0), who + " is told of a foggy head " + foggy + " times");
            fogs[0] += foggy > 0 ? 1 : 0;
            int all = FunThing.values().length - (soul.state() == SoulState.HOLLOW ? 1 : 0) - (QuincyLogic.isAwakened(soul) || QuincyLogic.isLatent(soul) ? 0 : 1)
                    - (FullbringLogic.isBorn(soul) ? 0 : 1);
            helper.assertTrue(rows.size() == all, who + " has " + rows.size() + " fun things, not " + all);
            helper.assertTrue(rows.getFirst().may() && rows.stream().dropWhile(FunBook.Row::may).noneMatch(FunBook.Row::may), who + " is not shown first what it can do now");
            for (FunBook.Row row : rows) {
                List<Component> words = new ArrayList<>(row.notes());
                words.add(row.thing().title());
                words.add(row.thing().how());
                for (Component each : words) {
                    Set<String> keys = new HashSet<>();
                    GuideTests.keys(each, keys);
                    helper.assertTrue(!keys.isEmpty() && keys.stream().allMatch(Language.getInstance()::has), who + " is shown words that are not there, one of " + keys);
                    helper.assertTrue(!each.getString().contains("%"), who + " is shown \"" + each.getString() + "\"");
                }
                helper.assertTrue(row.have() >= 0 && row.have() <= row.need(), who + " has " + row.have() + " of " + row.need() + " of " + row.thing());
            }
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
            try {
                FunPagePayload sent = new FunPagePayload(rows);
                FunPagePayload.STREAM_CODEC.encode(buffer, sent);
                helper.assertTrue(FunPagePayload.STREAM_CODEC.decode(buffer).equals(sent) && buffer.readableBytes() == 0, who + "'s page came back changed");
            } finally {
                buffer.release();
            }
        });
        helper.assertTrue(fogs[0] > 0, "no Gillian was looked at");
        helper.succeed();
    }

    /** What the page says can be made is made on a crafting table, of things there are. */
    @GameTest(template = "empty")
    public static void everyFunThingIsMadeOnACraftingTable(GameTestHelper helper) {
        for (FunThing thing : FunThing.values()) {
            for (ResourceLocation recipe : thing.recipes()) {
                CraftingRecipe crafting = helper.getLevel().getRecipeManager().byKey(recipe)
                        .map(holder -> holder.value() instanceof CraftingRecipe found ? found : null).orElse(null);
                helper.assertTrue(crafting != null, thing + " shows " + recipe + ", which is made on no crafting table");
                helper.assertFalse(crafting.getResultItem(helper.getLevel().registryAccess()).isEmpty(), recipe + " makes nothing");
                helper.assertTrue(crafting.getIngredients().stream().allMatch(need -> need.isEmpty() || need.getItems().length > 0), recipe + " needs what is not there");
            }
        }
        helper.succeed();
    }

    /** Everything of the mod's made on a crafting table comes into the recipe book some time, so that no one needs a wiki for it. */
    @GameTest(template = "empty")
    public static void theRecipeBookLearnsEveryRecipe(GameTestHelper helper) {
        Set<ResourceLocation> learnt = new HashSet<>();
        helper.getLevel().getServer().getAdvancements().getAllAdvancements().forEach(each -> learnt.addAll(each.value().rewards().recipes()));
        helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().map(RecipeHolder::id).filter(id -> id.getNamespace().equals(BleachMod.MODID))
                .forEach(id -> helper.assertTrue(learnt.contains(id), "no advancement puts " + id + " into the recipe book"));
        helper.succeed();
    }

    /** Chat tells of the page once, and only one that has played for a while. */
    @GameTest(template = "empty")
    public static void chatTellsOfTheFunThingsOnce(GameTestHelper helper) {
        ServerPlayer player = GuideTests.joined(helper);
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 700.0F));
        KidoTests.withConfig(BleachConfig.GUIDE_CHAT, true, () -> {
            helper.assertTrue(told(player) == 0, "one that has just come was told of it");
            player.awardStat(Stats.CUSTOM.get(Stats.PLAY_TIME), 6000);
            helper.assertTrue(told(player) == 1, "one that has played a while was not told of it");
            helper.assertTrue(told(player) == 0, "it was told of it again");
        });
        helper.succeed();
    }

    /** What comes only to be played with waits till one has played a while and has said what it was born as, and is told of at length twice. */
    @GameTest(template = "empty")
    public static void aNewPlayerIsGivenTime(GameTestHelper helper) {
        ServerPlayer player = GuideTests.joined(helper);
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        player.awardStat(Stats.CUSTOM.get(Stats.PLAY_TIME), FirstSteps.PETS);
        helper.assertTrue(QuincyLogic.needsBloodlineChoice(SoulLogic.get(player)) && !FirstSteps.played(player, FirstSteps.PETS), "they come to one that has not said what it was born as");
        KidoTests.withConfig(BleachConfig.QUINCY_BLOODLINE_MODE, BloodlineMode.OFF, () -> helper.assertTrue(FirstSteps.played(player, FirstSteps.PETS), "none comes where nobody is asked"));
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 40.0F));
        helper.assertTrue(FirstSteps.played(player, FirstSteps.PETS) && !FirstSteps.played(player, FirstSteps.RIDES), "little spirits come too late, or beasts to ride too soon");
        helper.assertTrue(!FirstSteps.heard(player, "test") && FirstSteps.atLength(player, "test") && !FirstSteps.heard(player, "test")
                && FirstSteps.atLength(player, "test") && FirstSteps.heard(player, "test") && !FirstSteps.atLength(player, "test"), "it is not told of them at length just twice");
        helper.succeed();
    }

    private static long told(ServerPlayer player) {
        return GuideEvents.look(player).stream().filter(line -> GuideTests.key(line).equals("guide.bleach.fun_page")).count();
    }
}
