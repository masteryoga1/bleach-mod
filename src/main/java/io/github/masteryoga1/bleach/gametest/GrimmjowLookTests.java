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
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
 * Tests for Grimmjow's look: what his class fixes whatever his UUID, his uniform's own cut in each form, and the files
 * his look is drawn from, at their sizes and read by texel. L2's body is swept as it ends, passed or failed; every other
 * is made and never added to a level, so none is left behind.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowLookTests {
    /** Bodies made of each type, each under its own id: enough that a Número's look by its id takes every hole. */
    private static final int BODIES = 200;
    private static final int PANTERA_BLUE = 0x549CD6;
    /** Every PNG's first eight bytes, the name of the chunk after them, which gives its size, and of its data's chunks. */
    private static final long PNG_SIGNATURE = 0x89504E470D0A1A0AL;
    private static final int IHDR = 0x49484452, IDAT = 0x49444154;
    /** The uniform's white and black, opaque, as the art script draws them. */
    private static final int WHITE = 0xFFF2F2EE, BLACK = 0xFF1E1E22;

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

    /**
     * Test L2. His jacket, hakama and zōri (worn, so no "none" is for want of them) draw his own cut while he is sealed
     * and its released cut once he is released, and his synced form alone chooses: a copy never added, given only his
     * synced data as a client's copy is, draws the released cut too. Kills: the armour hook asking his row's sealed cut
     * whatever his form, or the released cut while sealed; the released layer naming the sealed files, or its inner and
     * outer files swapped; the cut chosen by anything the server keeps but never sends, as his soul's release.
     */
    @GameTest(template = "field")
    public static void hisReleaseChangesHisCut(GameTestHelper helper) {
        Grimmjow grimmjow = GrimmjowFallTests.grimmjow(helper, 8, 2, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> GrimmjowFallTests.sweep(helper, grimmjow));
        helper.assertTrue(grimmjow.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ARRANCAR_ZORI.get()),
                "he is not dressed in his zori");
        String sealed = cut(grimmjow, grimmjow);
        helper.assertTrue("grimmjow_uniform_layer_1 grimmjow_uniform_layer_2 grimmjow_uniform_layer_1".equals(sealed),
                "sealed, his jacket, hakama and zori draw " + sealed);
        grimmjow.release(0);
        Grimmjow copy = ModEntities.GRIMMJOW.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "no copy of him could be made");
        copy.getEntityData().assignValues(grimmjow.getEntityData().getNonDefaultValues());
        String released = "grimmjow_uniform_layer_1_released grimmjow_uniform_layer_2_released "
                + "grimmjow_uniform_layer_1_released";
        helper.assertTrue(grimmjow.isReleased() && released.equals(cut(grimmjow, grimmjow))
                        && released.equals(cut(grimmjow, copy)),
                "released, his jacket, hakama and zori draw " + cut(grimmjow, grimmjow) + ", and on a copy of his "
                        + "synced data " + cut(grimmjow, copy));
        helper.succeed();
    }

    /**
     * Test L3. His uniform's cuts, sealed and released, are 64 by 32 as every armour layer is, and his look's sheet 64
     * by 64 as GrimmjowModel's layer says, read by texel: released, his jacket's body (16..39, 16..31) is clear and his
     * forearm's (48, 28) and shin's (4, 28) plates opaque; his hakama is white at (4, 20) released, black sealed; the
     * sheet is opaque in an ear (10, 2) and the mane (28, 4), clear before his release was drawn, and at his jaw (1, 1).
     * Kills: a released cut not shipped, misnamed or the wrong size; a released layer copied from the sealed one (the
     * bare body, the white) or left blank (the plates, the white); the sheet not redrawn (ear, mane); the jaw moved.
     */
    @GameTest(template = "empty")
    public static void hisFilesAreThereAtTheirSizes(GameTestHelper helper) {
        String armour = "textures/models/armor/grimmjow_uniform_layer_";
        texels(helper, armour + "1.png", 64, 32);
        int[][] bare = texels(helper, armour + "1_released.png", 64, 32);
        int[][] sealed = texels(helper, armour + "2.png", 64, 32);
        int[][] hakama = texels(helper, armour + "2_released.png", 64, 32);
        int[][] look = texels(helper, "textures/entity/grimmjow_look.png", 64, 64);
        for (int y = 16; y < 32; y++) {
            for (int x = 16; x < 40; x++) {
                helper.assertTrue(bare[y][x] >>> 24 == 0, "released, his jacket's body is drawn at " + x + ", " + y);
            }
        }
        helper.assertTrue(bare[28][48] >>> 24 == 255 && bare[28][4] >>> 24 == 255,
                "released, his forearm or shin has no plate of bone");
        helper.assertTrue(hakama[20][4] == WHITE && sealed[20][4] == BLACK, "his hakama is "
                + Integer.toHexString(sealed[20][4]) + " sealed and " + Integer.toHexString(hakama[20][4]) + " released");
        helper.assertTrue(look[2][10] >>> 24 == 255 && look[4][28] >>> 24 == 255 && look[1][1] >>> 24 == 255,
                "his look's sheet has no ear, mane or jaw where his model reads them");
        helper.succeed();
    }

    /** The files the jacket, hakama and zōri he is dressed in draw on this body, by name, as the armour layer asks. */
    private static String cut(Grimmjow dressed, Grimmjow body) {
        ArmorMaterial.Layer layer = ModArmorMaterials.ARRANCAR_UNIFORM.value().layers().get(0);
        return Stream.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET).map(slot -> {
            ItemStack piece = dressed.getItemBySlot(slot);
            ResourceLocation file = piece.getItem().getArmorTexture(piece, body, slot, layer,
                    slot == EquipmentSlot.LEGS);
            return file == null ? "none" : file.getPath().replace("textures/models/armor/", "").replace(".png", "");
        }).collect(Collectors.joining(" "));
    }

    /**
     * This file's texels by row, as ARGB; it fails unless it is an 8-bit RGBA PNG this wide and high whose data's
     * chunks inflate to rows each filtered by none, as the art script writes every file.
     */
    private static int[][] texels(GameTestHelper helper, String path, int width, int height) {
        ByteBuffer png = ByteBuffer.wrap(BankaiFormTests.asset(helper, path));
        helper.assertTrue(png.limit() >= 26 && png.getLong(0) == PNG_SIGNATURE && png.getInt(12) == IHDR
                        && png.getInt(16) == width && png.getInt(20) == height && png.get(24) == 8 && png.get(25) == 6,
                path + " is not an 8-bit RGBA PNG " + width + " by " + height);
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        for (int at = 8; at + 8 <= png.limit() && png.getInt(at) >= 0; at += 12 + png.getInt(at)) {
            if (png.getInt(at + 4) == IDAT) {
                data.write(png.array(), at + 8, png.getInt(at));
            }
        }
        Inflater inflater = new Inflater();
        inflater.setInput(data.toByteArray());
        byte[] rows = new byte[height * (1 + width * 4)];
        int read = 0;
        try {
            for (int got = 1; got > 0 && read < rows.length; read += got) {
                got = inflater.inflate(rows, read, rows.length - read);
            }
        } catch (DataFormatException e) {
            read = -1;
        } finally {
            inflater.end();
        }
        helper.assertTrue(read == rows.length, path + "'s data does not inflate to " + height + " rows");
        int[][] argb = new int[height][width];
        for (int y = 0; y < height; y++) {
            int row = y * (1 + width * 4);
            helper.assertTrue(rows[row] == 0, path + "'s row " + y + " is filtered by " + rows[row] + ", not none");
            for (int x = 0; x < width; x++) {
                int at = row + 1 + x * 4;
                argb[y][x] = (rows[at + 3] & 0xFF) << 24 | (rows[at] & 0xFF) << 16 | (rows[at + 1] & 0xFF) << 8
                        | rows[at + 2] & 0xFF;
            }
        }
        return argb;
    }
}
