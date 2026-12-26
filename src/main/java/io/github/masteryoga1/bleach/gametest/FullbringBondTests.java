package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the bond between a Fullbringer and an object it cherishes: what may be cherished and where,
 * and how the bond is saved.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FullbringBondTests {
    private FullbringBondTests() {
    }

    /**
     * Which objects a Fullbringer may cherish, and where each must be for its bond to grow: a weapon in the
     * main hand, boots on the feet, a keepsake in either hand, and nothing at all for an ordinary tool or an
     * object of this mod that already holds a power of its own.
     */
    @GameTest(template = "empty")
    public static void kindsOfCherishedObjects(GameTestHelper helper) {
        for (ItemStack stack : List.of(new ItemStack(Items.IRON_SWORD), new ItemStack(Items.GOLDEN_AXE),
                new ItemStack(Items.TRIDENT), new ItemStack(Items.MACE))) {
            helper.assertTrue(FullbringKind.of(stack).orElse(null) == FullbringKind.WEAPON,
                    stack.getItem() + " is " + FullbringKind.of(stack).orElse(null) + ", not a weapon");
        }
        for (ItemStack stack : List.of(new ItemStack(Items.LEATHER_BOOTS), new ItemStack(Items.DIAMOND_BOOTS))) {
            helper.assertTrue(FullbringKind.of(stack).orElse(null) == FullbringKind.FOOTWEAR,
                    stack.getItem() + " is " + FullbringKind.of(stack).orElse(null) + ", not footwear");
        }
        for (ItemStack stack : List.of(new ItemStack(Items.CLOCK), new ItemStack(Items.COMPASS),
                new ItemStack(Items.WRITABLE_BOOK), new ItemStack(Items.GOAT_HORN))) {
            helper.assertTrue(FullbringKind.of(stack).orElse(null) == FullbringKind.KEEPSAKE,
                    stack.getItem() + " is " + FullbringKind.of(stack).orElse(null) + ", not a keepsake");
        }
        // Written books and filled maps can be copied by crafting, and a copy would carry the same bond.
        for (ItemStack stack : List.of(ItemStack.EMPTY, new ItemStack(Items.DIRT), new ItemStack(Items.IRON_PICKAXE),
                new ItemStack(Items.BOW), new ItemStack(Items.IRON_HELMET), new ItemStack(ModItems.ASAUCHI.get()),
                new ItemStack(Items.WRITTEN_BOOK), new ItemStack(Items.FILLED_MAP))) {
            helper.assertTrue(FullbringKind.of(stack).isEmpty(), stack.getItem() + " can be cherished");
        }
        // The game's tags count no item of this mod as a weapon today, so try one of its own that they would.
        helper.assertTrue(FullbringKind.of(new ItemStack(Items.IRON_SWORD), BleachMod.MODID).isEmpty(),
                "a sword of this mod could be cherished");
        helper.assertTrue(FullbringKind.of(new ItemStack(Items.CLOCK), BleachMod.MODID).orElse(null)
                == FullbringKind.KEEPSAKE, "a keepsake of this mod, tagged as one, is not a keepsake");

        Optional<FullbringKind> weapon = FullbringKind.of(new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(weapon.isPresent(), "a sword is no kind of cherished object");
        helper.assertTrue(weapon.get().countsIn(EquipmentSlot.MAINHAND), "a weapon does not count in the main hand");
        helper.assertFalse(weapon.get().countsIn(EquipmentSlot.OFFHAND), "a weapon counts in the off hand");
        helper.assertFalse(weapon.get().countsIn(EquipmentSlot.FEET), "a weapon counts on the feet");

        Optional<FullbringKind> boots = FullbringKind.of(new ItemStack(Items.LEATHER_BOOTS));
        helper.assertTrue(boots.isPresent(), "boots are no kind of cherished object");
        helper.assertTrue(boots.get().countsIn(EquipmentSlot.FEET), "boots do not count on the feet");
        helper.assertFalse(boots.get().countsIn(EquipmentSlot.MAINHAND), "boots count in the main hand");

        Optional<FullbringKind> keepsake = FullbringKind.of(new ItemStack(Items.CLOCK));
        helper.assertTrue(keepsake.isPresent(), "a clock is no kind of cherished object");
        helper.assertTrue(keepsake.get().countsIn(EquipmentSlot.MAINHAND), "a keepsake does not count in the main hand");
        helper.assertTrue(keepsake.get().countsIn(EquipmentSlot.OFFHAND), "a keepsake does not count in the off hand");
        helper.assertFalse(keepsake.get().countsIn(EquipmentSlot.FEET), "a keepsake counts on the feet");
        helper.succeed();
    }

    /**
     * A bond is saved with the object and sent to the owner's client whole, on its own and on a stack, a bond of
     * fewer than no minutes counts as no minutes, and a soul keeps the object it cherishes through a save and through
     * its birth trait being given or taken; a bad cherished value falls back on its own and keeps the trait.
     */
    @GameTest(template = "empty")
    public static void bondSurvivesSaving(GameTestHelper helper) {
        FullbringBond bond = new FullbringBond(UUID.randomUUID(), UUID.randomUUID(), 7);
        Tag saved = FullbringBond.CODEC.encodeStart(NbtOps.INSTANCE, bond).getOrThrow();
        FullbringBond loaded = FullbringBond.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(loaded.equals(bond), "the bond loaded as " + loaded);
        ByteBuf buffer = Unpooled.buffer();
        try {
            FullbringBond.STREAM_CODEC.encode(buffer, bond);
            FullbringBond received = FullbringBond.STREAM_CODEC.decode(buffer);
            helper.assertTrue(received.equals(bond), "the bond came through the network as " + received);
            helper.assertTrue(buffer.readableBytes() == 0, "the bond left " + buffer.readableBytes() + " bytes");
        } finally {
            buffer.release();
        }
        helper.assertTrue(new FullbringBond(bond.owner(), bond.id(), -3).minutes() == 0,
                "a bond of fewer than no minutes is not no minutes");
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(ModComponents.FULLBRING_BOND.get(), bond);
        Tag savedSword = sword.save(helper.getLevel().registryAccess());
        ItemStack loadedSword = ItemStack.parse(helper.getLevel().registryAccess(), savedSword).orElse(ItemStack.EMPTY);
        helper.assertTrue(bond.equals(loadedSword.get(ModComponents.FULLBRING_BOND.get())),
                "the sword's bond loaded as " + loadedSword.get(ModComponents.FULLBRING_BOND.get()));

        UUID cherished = UUID.randomUUID();
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        data.setFullbring(new FullbringProgress(true, Optional.of(cherished)));
        Tag soulTag = SoulData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        SoulData soul = SoulData.CODEC.parse(NbtOps.INSTANCE, soulTag).getOrThrow();
        helper.assertTrue(soul.fullbring().cherished().equals(Optional.of(cherished)),
                "the cherished object loaded as " + soul.fullbring().cherished());
        helper.assertTrue(soul.fullbring().withBorn(false).cherished().equals(Optional.of(cherished))
                        && soul.fullbring().withBorn(true).cherished().equals(Optional.of(cherished)),
                "giving or taking the birth trait forgot the cherished object");
        CompoundTag bad = ((CompoundTag) soulTag).copy();
        CompoundTag fullbring = bad.getCompound("fullbring");
        fullbring.putString("cherished", "nonsense");
        SoulData badSoul = SoulData.CODEC.parse(NbtOps.INSTANCE, bad).getOrThrow();
        helper.assertTrue(badSoul.fullbring().born() && badSoul.fullbring().cherished().isEmpty(),
                "a bad cherished value loaded as " + badSoul.fullbring());

        SoulData plain = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        Tag plainTag = SoulData.CODEC.encodeStart(NbtOps.INSTANCE, plain).getOrThrow();
        SoulData read = SoulData.CODEC.parse(NbtOps.INSTANCE, plainTag).getOrThrow();
        helper.assertTrue(read.fullbring().equals(FullbringProgress.NONE),
                "a soul without a Fullbring loaded it as " + read.fullbring());
        helper.succeed();
    }

    /**
     * {@code /bleach info} says whether a soul was born with the Fullbring trait, counting a soul given Fullbring power by
     * command, and whether it cherishes an object; and says neither for a soul with no Fullbring at all.
     */
    @GameTest(template = "empty")
    public static void infoTellsTheFullbring(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        String target = BossLedgerTests.named(player, "bleach_fullbring_info");
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        data.setFullbring(new FullbringProgress(true, Optional.of(UUID.randomUUID())));
        player.setData(SoulAttachments.SOUL, data);
        assertInfo(helper, target, "commands.bleach.info.fullbring.born", "commands.bleach.info.fullbring.cherishing");

        SoulData given = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        given.setTier(PowerPath.FULLBRING, 1);
        player.setData(SoulAttachments.SOUL, given);
        assertInfo(helper, target, "commands.bleach.info.fullbring.born", "commands.bleach.info.fullbring.nothing");

        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        assertInfo(helper, target, "commands.bleach.info.fullbring.not_born", "commands.bleach.info.fullbring.nothing");
        helper.succeed();
    }

    /** Asserts {@code /bleach info} on this target says one Fullbring line, with these two words in it. */
    private static void assertInfo(GameTestHelper helper, String target, String trait, String object) {
        List<Component> said = GateTests.run(helper.getLevel(), "bleach info " + target);
        List<Component> lines = said.stream().filter(line -> line.getContents() instanceof TranslatableContents words
                && words.getKey().equals("commands.bleach.info.fullbring")).toList();
        boolean right = lines.size() == 1 && lines.get(0).getContents() instanceof TranslatableContents words
                && words.getArgs().length == 2 && words.getArgs()[0] instanceof Component first
                && words.getArgs()[1] instanceof Component second && first.getContents() instanceof TranslatableContents a
                && a.getKey().equals(trait) && second.getContents() instanceof TranslatableContents b
                && b.getKey().equals(object);
        helper.assertTrue(right, "the info said " + said.stream().map(Component::getString).toList() + ", not " + trait
                + " and " + object);
    }
}
