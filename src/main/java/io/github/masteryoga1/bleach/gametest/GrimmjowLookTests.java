package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModArmorMaterials;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Grimmjow's look: what his class fixes whatever his UUID, his uniform's own cut, and the files his look is
 * drawn from. Every body is made and never added to a level, so none is left behind.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowLookTests {
    /** Bodies made of each type, each under its own id: enough that a Número's look by its id takes every hole. */
    private static final int BODIES = 200;
    private static final int PANTERA_BLUE = 0x549CD6;

    private GrimmjowLookTests() {
    }

    /** The i-th of a fixed run of ids, spread over every bit a look is read from. */
    private static UUID id(int i) {
        return new UUID(i * 0x9E3779B97F4A7C15L, ~i * 0xC2B2AE3D27D4EB4FL);
    }

    /**
     * One of this type under this id, set up as a bare summons or a spawn egg sets one up. It is made left-handed first,
     * but Mob's own roll there sets its hand again, left about one time in twenty.
     */
    private static <T extends ArrancarNpc> T made(GameTestHelper helper, EntityType<T> type, UUID id) {
        ServerLevel level = helper.getLevel();
        T npc = type.create(level);
        helper.assertTrue(npc != null, "no " + type.getDescriptionId() + " could be made");
        npc.setUUID(id);
        npc.setLeftHanded(true);
        EventHooks.finalizeMobSpawn(npc, level, level.getCurrentDifficultyAt(npc.blockPosition()), MobSpawnType.COMMAND,
                null);
        return npc;
    }

    /**
     * Test L1. Under each of 200 ids, set up with every NPC set to go bare-chested, he has his hole through his belly,
     * his 6 low on the right of his back and none of an NPC's remnants, wears the whole uniform, is right-handed and
     * holds Pantera, his own, in his hair's blue and its own model; a Número under the same id keeps its id's look and
     * blade and goes bare-chested. His jacket and hakama draw his own cut, a Número's hakama the uniform's; his files,
     * his jaw's texture among them, are there; and Pantera on a hotbar is worn sheathed as a plain blade. Kills: a look
     * hook not overridden (an id's remnant is never -1), or not asked by {@code dress} (the Números' holes and spots
     * vary, so no id's passes for his); a plain NPC's hook off its id; {@code finalizeSpawn} not making him
     * right-handed (each body rolls left at 5%); Pantera wrong in name, colour, model or owner, or the plain blade
     * changed; the armour hook missing or on everyone; a file or the override missing; the sheath reading model 1.
     */
    @GameTest(template = "empty")
    public static void hisLookIsHisWhateverHisId(GameTestHelper helper) {
        Set<Integer> holes = new HashSet<>();
        Set<ArrancarRank.Spot> spots = new HashSet<>();
        Grimmjow[] last = new Grimmjow[1];
        ArrancarNpc[] numero = new ArrancarNpc[1];
        Component pantera = Component.translatable("arrancar_blade.bleach.pantera").withColor(PANTERA_BLUE);
        KidoTests.withConfig(BleachConfig.ARRANCAR_NPC_BARE_CHESTED_SHARE, 1.0, () -> {
            for (int i = 0; i < BODIES; i++) {
                UUID id = id(i);
                Grimmjow grimmjow = made(helper, ModEntities.GRIMMJOW.get(), id);
                ItemStack blade = grimmjow.getMainHandItem();
                helper.assertTrue(grimmjow.holePlace() == 2 && grimmjow.tattooSpot() == ArrancarRank.Spot.LOWER_BACK_RIGHT
                                && grimmjow.tattooNumber() == 6 && grimmjow.remnantShape() == -1,
                        "under " + id + " his hole is at " + grimmjow.holePlace() + ", his " + grimmjow.tattooNumber()
                                + " at " + grimmjow.tattooSpot() + " and his remnant " + grimmjow.remnantShape());
                helper.assertTrue(grimmjow.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ARRANCAR_JACKET.get())
                                && grimmjow.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ARRANCAR_HAKAMA.get())
                                && grimmjow.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ARRANCAR_ZORI.get())
                                && !grimmjow.isLeftHanded(),
                        "under " + id + " he wears not the whole uniform, or is left-handed");
                helper.assertTrue(ArrancarLogic.isArrancarBlade(blade) && ZanpakutoTests.model(blade) == 1
                                && pantera.equals(blade.get(DataComponents.ITEM_NAME))
                                && ZanpakutoItem.blade(blade).colour() == PANTERA_BLUE && ZanpakutoItem.isOwnedBy(blade, id),
                        "under " + id + " he holds " + blade.getHoverName().getString() + " in model "
                                + ZanpakutoTests.model(blade) + ", not his own Pantera");
                ArrancarNpc plain = made(helper, ModEntities.ARRANCAR.get(), id);
                ItemStack own = plain.getMainHandItem();
                helper.assertTrue(plain.holePlace() == ArrancarLogic.holePlace(id)
                                && plain.tattooSpot() == ArrancarRank.tattooSpot(id)
                                && plain.remnantShape() == HollowPlayerLogic.maskVariant(id)
                                && plain.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && ZanpakutoTests.model(own) == 0
                                && ArrancarLogic.blade(id).displayName().equals(own.get(DataComponents.ITEM_NAME)),
                        "under " + id + " a Número's look is not its id's, or it wears a jacket when all go bare-chested");
                holes.add(plain.holePlace());
                spots.add(plain.tattooSpot());
                last[0] = grimmjow;
                numero[0] = plain;
            }
        });
        helper.assertTrue(holes.size() == 3 && spots.size() > 1,
                "the ids gave a Número only holes " + holes + " and spots " + spots + ", so an id's could pass for his");

        ArmorMaterial.Layer layer = ModArmorMaterials.ARRANCAR_UNIFORM.value().layers().get(0);
        ItemStack jacket = last[0].getItemBySlot(EquipmentSlot.CHEST);
        ItemStack hakama = last[0].getItemBySlot(EquipmentSlot.LEGS);
        helper.assertTrue(BleachMod.id("textures/models/armor/grimmjow_uniform_layer_1.png").equals(
                        jacket.getItem().getArmorTexture(jacket, last[0], EquipmentSlot.CHEST, layer, false))
                        && BleachMod.id("textures/models/armor/grimmjow_uniform_layer_2.png").equals(
                        hakama.getItem().getArmorTexture(hakama, last[0], EquipmentSlot.LEGS, layer, true)),
                "his jacket and hakama do not draw his own cut");
        helper.assertTrue(hakama.getItem().getArmorTexture(hakama, numero[0], EquipmentSlot.LEGS, layer, true) == null,
                "a Número's hakama draws a cut of its own");
        for (String path : new String[]{"textures/models/armor/grimmjow_uniform_layer_1.png",
                "textures/models/armor/grimmjow_uniform_layer_2.png", "textures/item/pantera.png",
                "models/item/pantera.json", "textures/entity/grimmjow_look.png"}) {
            BankaiFormTests.asset(helper, path);
        }
        String blades = new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8);
        String drawn = "nothing";
        for (JsonElement override : JsonParser.parseString(blades).getAsJsonObject().getAsJsonArray("overrides")) {
            JsonObject entry = override.getAsJsonObject();
            if (entry.getAsJsonObject("predicate").get("custom_model_data").getAsInt() == 1) {
                drawn = entry.get("model").getAsString();
            }
        }
        helper.assertTrue("bleach:item/pantera".equals(drawn), "the Arrancar blade draws its model 1 as " + drawn);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(1, last[0].getMainHandItem().copy());
        helper.assertTrue(ShinigamiLogic.sheathedModel(player) == 0,
                "Pantera on the hotbar is worn sheathed as model " + ShinigamiLogic.sheathedModel(player));
        helper.succeed();
    }
}
