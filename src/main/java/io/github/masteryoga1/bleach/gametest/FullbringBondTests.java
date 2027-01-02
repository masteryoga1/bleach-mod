package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.FullbringEvents;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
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
import net.minecraft.network.RegistryFriendlyByteBuf;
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
 * how the bond is saved, and how holding or wearing it a minute at a time awakens the Fullbring.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FullbringBondTests {
    /** How long a bond is in the tests that grow one. */
    private static final int MINUTES = 4;

    private FullbringBondTests() {
    }

    /** A Human born a Fullbringer, joined to the test with that soul. */
    private static ServerPlayer fullbringer(GameTestHelper helper, double x) {
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        data.setFullbring(new FullbringProgress(true));
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(x, 2.0, 1.5));
        player.setData(SoulAttachments.SOUL, data);
        return player;
    }

    /** How many minutes this object has been held or worn, or -1 if it has no bond at all. */
    /** Makes this the object this player cherishes, its bond whole. */
    static void bond(ItemStack stack, ServerPlayer player, UUID id) {
        stack.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(player.getUUID(), id, FullbringLogic.bondMinutes()));
    }

    private static int minutes(ItemStack stack) {
        return FullbringLogic.bond(stack).map(FullbringBond::minutes).orElse(-1);
    }

    /** Whether this player was told something in chat, by the key of the message. */
    private static boolean told(ServerPlayer player, String key) {
        for (Component line : TestPlayers.chat(player)) {
            if (line.getContents() instanceof TranslatableContents contents && key.equals(contents.getKey())) {
                return true;
            }
        }
        return false;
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
        helper.assertFalse(boots.get().countsIn(EquipmentSlot.OFFHAND), "boots count in the off hand");
        helper.assertFalse(boots.get().countsIn(EquipmentSlot.MAINHAND), "boots count in the main hand");

        Optional<FullbringKind> keepsake = FullbringKind.of(new ItemStack(Items.CLOCK));
        helper.assertTrue(keepsake.isPresent(), "a clock is no kind of cherished object");
        helper.assertTrue(keepsake.get().countsIn(EquipmentSlot.MAINHAND), "a keepsake does not count in the main hand");
        helper.assertTrue(keepsake.get().countsIn(EquipmentSlot.OFFHAND), "a keepsake does not count in the off hand");
        helper.assertFalse(keepsake.get().countsIn(EquipmentSlot.FEET), "a keepsake counts on the feet");
        helper.succeed();
    }

    /**
     * A bond is saved with the object and sent to the owner's client whole, on its own and on a stack; a bond of
     * fewer than no minutes, or with its minutes missing or unreadable, counts as no minutes; and a soul keeps the
     * object it cherishes through a save and through its birth trait being given or taken; a bad cherished value
     * falls back on its own and keeps the trait.
     */
    @GameTest(template = "empty")
    public static void bondSurvivesSaving(GameTestHelper helper) {
        FullbringBond bond = new FullbringBond(UUID.randomUUID(), UUID.randomUUID(), 7, true, true);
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
        helper.assertTrue(bond.withMinutes(9).complete() && !bond.withComplete(false).complete()
                        && !bond.withReleased(false).complete() && !bond.withReleased(false).withComplete(true).complete(),
                "a bond is in Complete Fullbring while sealed, or loses it while drawn out");
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(ModComponents.FULLBRING_BOND.get(), bond);
        Tag savedSword = sword.save(helper.getLevel().registryAccess());
        ItemStack loadedSword = ItemStack.parse(helper.getLevel().registryAccess(), savedSword).orElse(ItemStack.EMPTY);
        helper.assertTrue(bond.equals(loadedSword.get(ModComponents.FULLBRING_BOND.get())),
                "the sword's bond loaded as " + loadedSword.get(ModComponents.FULLBRING_BOND.get()));
        RegistryFriendlyByteBuf stackBuffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
                helper.getLevel().registryAccess());
        try {
            ItemStack.STREAM_CODEC.encode(stackBuffer, sword);
            ItemStack sentSword = ItemStack.STREAM_CODEC.decode(stackBuffer);
            helper.assertTrue(bond.equals(sentSword.get(ModComponents.FULLBRING_BOND.get())),
                    "the sword's bond came through the network as " + sentSword.get(ModComponents.FULLBRING_BOND.get()));
        } finally {
            stackBuffer.release();
        }
        // Minutes missing or unreadable start the bond again, and keep whose it is.
        CompoundTag badMinutes = ((CompoundTag) saved).copy();
        badMinutes.putString("minutes", "nonsense");
        CompoundTag noMinutes = ((CompoundTag) saved).copy();
        noMinutes.remove("minutes");
        for (CompoundTag tag : List.of(badMinutes, noMinutes)) {
            FullbringBond read = FullbringBond.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
            helper.assertTrue(read.owner().equals(bond.owner()) && read.id().equals(bond.id()) && read.minutes() == 0,
                    "a bond saved as " + tag + " loaded as " + read);
        }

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
     * command, and whether it cherishes an object, and how far its mastery has come of what Complete Fullbring needs;
     * and says neither for a soul with no Fullbring at all.
     */
    @GameTest(template = "empty")
    public static void infoTellsTheFullbring(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        String target = BossLedgerTests.named(player, "bleach_fullbring_info");
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        data.setFullbring(new FullbringProgress(true, Optional.of(UUID.randomUUID())).withMastery(412));
        player.setData(SoulAttachments.SOUL, data);
        assertInfo(helper, target, "commands.bleach.info.fullbring.born",
                "commands.bleach.info.fullbring.cherishing", 412);

        SoulData given = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        given.setTier(PowerPath.FULLBRING, 1);
        player.setData(SoulAttachments.SOUL, given);
        assertInfo(helper, target, "commands.bleach.info.fullbring.born", "commands.bleach.info.fullbring.nothing", 0);

        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        assertInfo(helper, target, "commands.bleach.info.fullbring.not_born",
                "commands.bleach.info.fullbring.nothing", 0);
        helper.succeed();
    }

    /**
     * Asserts {@code /bleach info} on this target says one Fullbring line, with these two words and this mastery in it,
     * of the mastery Complete Fullbring needs.
     */
    private static void assertInfo(GameTestHelper helper, String target, String trait, String object, int mastery) {
        List<Component> said = GateTests.run(helper.getLevel(), "bleach info " + target);
        List<Component> lines = said.stream().filter(line -> line.getContents() instanceof TranslatableContents words
                && words.getKey().equals("commands.bleach.info.fullbring")).toList();
        boolean right = lines.size() == 1 && lines.get(0).getContents() instanceof TranslatableContents words
                && words.getArgs().length == 4 && words.getArgs()[0] instanceof Component first
                && words.getArgs()[1] instanceof Component second && first.getContents() instanceof TranslatableContents a
                && a.getKey().equals(trait) && second.getContents() instanceof TranslatableContents b
                && b.getKey().equals(object) && words.getArgs()[2] instanceof Integer had && had == mastery
                && words.getArgs()[3] instanceof Integer of && of == FullbringLogic.completeMastery();
        helper.assertTrue(right, "the info said " + said.stream().map(Component::getString).toList() + ", not " + trait
                + " and " + object + " at " + mastery + " mastery");
    }

    /**
     * A Fullbringer holding an object it has never cherished bonds with it a minute at a time, feels it stir
     * halfway and only then, and awakens its Fullbring when the bond is whole, its maximum reiryoku growing; after
     * that the object stays as it is.
     */
    @GameTest(template = "field", batch = "fullbring_bond")
    public static void holdingWhatYouCherishAwakens(GameTestHelper helper) {
        ServerPlayer player = fullbringer(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));

        int before = BleachConfig.get(BleachConfig.FULLBRING_BOND_MINUTES);
        float maxBefore = data.maxReiryoku();
        try {
            BleachConfig.FULLBRING_BOND_MINUTES.set(MINUTES);
            FullbringEvents.carry(player, data);
            ItemStack held = player.getMainHandItem();
            helper.assertFalse(told(player, "message.bleach.fullbring.stirs"), "the bond stirred after one minute");
            helper.assertTrue(minutes(held) == 1, "the sword was held for " + minutes(held) + " minutes");
            helper.assertTrue(FullbringLogic.bond(held).map(b -> b.ownedBy(player.getUUID())).orElse(false),
                    "the sword's bond is not this Fullbringer's own");
            helper.assertTrue(FullbringLogic.tier(data) == 0, "the Fullbring awakened after one minute");

            FullbringEvents.carry(player, data);
            helper.assertTrue(minutes(player.getMainHandItem()) == 2,
                    "the sword was held for " + minutes(player.getMainHandItem()) + " minutes");
            helper.assertTrue(told(player, "message.bleach.fullbring.stirs"),
                    "the Fullbringer was not told the bond stirs");

            FullbringEvents.carry(player, data);
            helper.assertTrue(minutes(player.getMainHandItem()) == 3,
                    "the sword was held for " + minutes(player.getMainHandItem()) + " minutes");
            helper.assertTrue(FullbringLogic.tier(data) == 0, "the Fullbring awakened before the bond was whole");
            helper.assertFalse(told(player, "message.bleach.fullbring.awakened"),
                    "the Fullbringer was told it awakened before the bond was whole");
            helper.assertTrue(TestPlayers.chat(player).stream().filter(line -> line.getContents()
                            instanceof TranslatableContents words && words.getKey().equals("message.bleach.fullbring.stirs"))
                    .count() == 1, "the bond stirred more than once");
            helper.assertTrue(data.maxReiryoku() == maxBefore, "the soul grew before its Fullbring awakened");

            FullbringEvents.carry(player, data);
            ItemStack whole = player.getMainHandItem();
            helper.assertTrue(minutes(whole) == MINUTES, "the sword was held for " + minutes(whole) + " minutes");
            helper.assertTrue(FullbringLogic.tier(data) == 1, "the Fullbring did not awaken when the bond was whole");
            helper.assertTrue(data.fullbring().cherished().equals(FullbringLogic.bond(whole).map(FullbringBond::id)),
                    "the soul cherishes " + data.fullbring().cherished() + " instead of the sword");
            helper.assertTrue(told(player, "message.bleach.fullbring.awakened"),
                    "the Fullbringer was not told it awakened");
            double growth = BleachConfig.get(BleachConfig.FULLBRING_AWAKEN_GROWTH);
            helper.assertTrue(Math.abs(data.maxReiryoku() - maxBefore - growth) < 0.01,
                    "the awakening grew the soul from " + maxBefore + " to " + data.maxReiryoku());

            helper.assertTrue(FullbringEvents.carry(player, data).isEmpty(),
                    "a bond that is already whole still grew");
            helper.assertTrue(minutes(player.getMainHandItem()) == MINUTES,
                    "the whole bond grew past " + MINUTES + " minutes");
        } finally {
            BleachConfig.FULLBRING_BOND_MINUTES.set(before);
        }
        helper.succeed();
    }

    /**
     * Only one object's bond grows at a time: the one held where it counts, the cherished one first if it is
     * there, else the one held longest, the main hand first on a tie, then the off hand, then the feet. A keepsake
     * bonded stops stacking.
     */
    @GameTest(template = "field", batch = "fullbring_bond")
    public static void oneObjectAtATime(GameTestHelper helper) {
        ServerPlayer player = fullbringer(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.CLOCK));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));

        int before = BleachConfig.get(BleachConfig.FULLBRING_BOND_MINUTES);
        try {
            BleachConfig.FULLBRING_BOND_MINUTES.set(MINUTES);
            FullbringEvents.carry(player, data);
            helper.assertTrue(minutes(player.getMainHandItem()) == 1,
                    "the sword in the main hand was held for " + minutes(player.getMainHandItem()) + " minutes");
            helper.assertTrue(minutes(player.getOffhandItem()) == -1, "the clock in the off hand grew too");
            helper.assertTrue(minutes(player.getItemBySlot(EquipmentSlot.FEET)) == -1, "the boots grew too");

            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            helper.assertTrue(player.getOffhandItem().getMaxStackSize() == 64, "a clock never stacked");
            FullbringEvents.carry(player, data);
            helper.assertTrue(minutes(player.getOffhandItem()) == 1,
                    "the clock in the off hand was held for " + minutes(player.getOffhandItem()) + " minutes");
            helper.assertTrue(player.getOffhandItem().getMaxStackSize() == 1, "the bonded clock still stacks");
            helper.assertTrue(minutes(player.getItemBySlot(EquipmentSlot.FEET)) == -1, "the boots grew beside it");

            player.setItemSlot(EquipmentSlot.MAINHAND, sword);
            FullbringEvents.carry(player, data);
            helper.assertTrue(minutes(sword) == 2, "the sword came back at " + minutes(sword) + " minutes");
            helper.assertTrue(minutes(player.getOffhandItem()) == 1, "the clock lost the minutes it had");

            // The one held longest grows before a new object in the main hand.
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            FullbringEvents.carry(player, data);
            helper.assertTrue(minutes(player.getOffhandItem()) == 2 && minutes(player.getMainHandItem()) == -1,
                    "a new axe grew before the clock held longer, which has " + minutes(player.getOffhandItem()));

            // Once awakened, the cherished one is taken first, and nothing else grows while it is at hand.
            FullbringLogic.bond(player.getOffhandItem()).ifPresent(clock -> data.setFullbring(
                    data.fullbring().withCherished(clock.id())));
            data.setTier(PowerPath.FULLBRING, 1);
            player.setItemSlot(EquipmentSlot.MAINHAND, sword);
            helper.assertTrue(FullbringEvents.carry(player, data).isEmpty() && minutes(sword) == 2,
                    "with the cherished clock in hand the sword grew to " + minutes(sword) + " minutes");

            // With nothing in either hand, the boots on the feet are the ones that grow.
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            ItemStack boots = FullbringEvents.carry(player, data);
            helper.assertTrue(boots == player.getItemBySlot(EquipmentSlot.FEET) && minutes(boots) == 1,
                    "the boots on the feet were worn for " + minutes(player.getItemBySlot(EquipmentSlot.FEET))
                            + " minutes");
        } finally {
            BleachConfig.FULLBRING_BOND_MINUTES.set(before);
        }
        helper.succeed();
    }

    /**
     * Nothing bonds for a soul that was not born a Fullbringer or that is out of its body, and nothing bonds
     * for a stack of many objects, an object bonded to another Fullbringer, a weapon in the off hand or boots
     * in the main hand.
     */
    @GameTest(template = "field", batch = "fullbring_bond")
    public static void whatCannotBond(GameTestHelper helper) {
        ServerPlayer player = fullbringer(helper, 1.5);
        int before = BleachConfig.get(BleachConfig.FULLBRING_BOND_MINUTES);
        try {
            BleachConfig.FULLBRING_BOND_MINUTES.set(MINUTES);

            SoulData human = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
            player.setData(SoulAttachments.SOUL, human);
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            helper.assertTrue(FullbringEvents.carry(player, human).isEmpty(),
                    "a Human who was not born one bonded with a sword");
            helper.assertTrue(minutes(player.getMainHandItem()) == -1, "a Human who was not born one grew a bond");

            SoulData ghost = ShinigamiTests.soul(SoulState.PLUS, 40.0F);
            ghost.setFullbring(new FullbringProgress(true));
            player.setData(SoulAttachments.SOUL, ghost);
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            helper.assertTrue(FullbringEvents.carry(player, ghost).isEmpty(),
                    "a ghost out of its body bonded with a sword");
            helper.assertTrue(minutes(player.getMainHandItem()) == -1, "a ghost out of its body grew a bond");

            SoulData born = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
            born.setFullbring(new FullbringProgress(true));
            player.setData(SoulAttachments.SOUL, born);

            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOOK, 2));
            helper.assertTrue(FullbringEvents.carry(player, born).isEmpty(), "a stack of books bonded");
            helper.assertTrue(minutes(player.getMainHandItem()) == -1, "a stack of books grew a bond");

            ItemStack theirs = new ItemStack(Items.IRON_SWORD);
            theirs.set(ModComponents.FULLBRING_BOND.get(),
                    new FullbringBond(UUID.randomUUID(), UUID.randomUUID(), 2));
            player.setItemSlot(EquipmentSlot.MAINHAND, theirs);
            helper.assertTrue(FullbringEvents.carry(player, born).isEmpty(),
                    "a sword bonded to another Fullbringer grew for this one");
            helper.assertTrue(minutes(theirs) == 2, "another's sword became " + minutes(theirs) + " minutes");

            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.IRON_SWORD));
            helper.assertTrue(FullbringEvents.carry(player, born).isEmpty(), "a sword in the off hand bonded");
            helper.assertTrue(minutes(player.getOffhandItem()) == -1, "a sword in the off hand grew a bond");

            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.LEATHER_BOOTS));
            helper.assertTrue(FullbringEvents.carry(player, born).isEmpty(), "boots in the main hand bonded");
            helper.assertTrue(minutes(player.getMainHandItem()) == -1, "boots in the main hand grew a bond");
        } finally {
            BleachConfig.FULLBRING_BOND_MINUTES.set(before);
        }
        helper.succeed();
    }

    /**
     * An awakened Fullbringer whose cherished object is lost bonds with a new one in its place, and is told
     * its bond has moved rather than that it awakened again, growing no stronger. The object given up, found again,
     * starts its bond from nothing rather than taking the soul back at once.
     */
    @GameTest(template = "field", batch = "fullbring_bond")
    public static void aNewObjectTakesTheOldOnesPlace(GameTestHelper helper) {
        ServerPlayer player = fullbringer(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        data.setTier(PowerPath.FULLBRING, 1);
        UUID lost = UUID.randomUUID();
        data.setFullbring(data.fullbring().withCherished(lost));
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        float maxBefore = data.maxReiryoku();
        ItemStack old = new ItemStack(Items.IRON_SWORD);
        old.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(player.getUUID(), lost, MINUTES));

        int before = BleachConfig.get(BleachConfig.FULLBRING_BOND_MINUTES);
        try {
            BleachConfig.FULLBRING_BOND_MINUTES.set(MINUTES);
            for (int i = 0; i < MINUTES; i++) {
                FullbringEvents.carry(player, data);
            }
            ItemStack axe = player.getMainHandItem();
            player.setItemSlot(EquipmentSlot.MAINHAND, old);
            FullbringEvents.carry(player, data);
            helper.assertTrue(minutes(old) == 1 && data.fullbring().cherished().equals(FullbringLogic.bond(axe)
                    .map(FullbringBond::id)), "the object given up came back at " + minutes(old) + " minutes");
            player.setItemSlot(EquipmentSlot.MAINHAND, axe);
        } finally {
            BleachConfig.FULLBRING_BOND_MINUTES.set(before);
        }

        ItemStack axe = player.getMainHandItem();
        helper.assertTrue(minutes(axe) == MINUTES, "the axe was held for " + minutes(axe) + " minutes");
        helper.assertTrue(data.fullbring().cherished().equals(FullbringLogic.bond(axe).map(FullbringBond::id)),
                "the soul still cherishes the object it lost");
        helper.assertTrue(FullbringLogic.tier(data) == 1, "the awakened Fullbring changed tier again");
        helper.assertTrue(told(player, "message.bleach.fullbring.rebound"),
                "the Fullbringer was not told its bond moved to the axe");
        helper.assertFalse(told(player, "message.bleach.fullbring.awakened"),
                "an awakened Fullbringer was told it awakened again");
        helper.assertTrue(data.maxReiryoku() == maxBefore, "the soul grew again when its bond moved");
        helper.succeed();
    }

    /**
     * A soul that has not awakened has given nothing up: set back to before its awakening, or with the bond time made
     * shorter than a bond it has grown, holding that object one minute more awakens it.
     */
    @GameTest(template = "field", batch = "fullbring_bond")
    public static void whatWasGrownIsKept(GameTestHelper helper) {
        ServerPlayer player = fullbringer(helper, 1.5);
        SoulData data = SoulLogic.get(player);
        UUID cherished = UUID.randomUUID();
        data.setFullbring(data.fullbring().withCherished(cherished));
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(player.getUUID(), cherished, MINUTES));
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);

        int before = BleachConfig.get(BleachConfig.FULLBRING_BOND_MINUTES);
        try {
            BleachConfig.FULLBRING_BOND_MINUTES.set(MINUTES);
            helper.assertTrue(FullbringEvents.carry(player, data) == sword && FullbringLogic.tier(data) == 1,
                    "a soul set back with its cherished sword in hand did not awaken again, its bond at "
                            + minutes(sword));

            SoulData shorter = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
            shorter.setFullbring(new FullbringProgress(true));
            player.setData(SoulAttachments.SOUL, shorter);
            ItemStack axe = new ItemStack(Items.IRON_AXE);
            axe.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(player.getUUID(), UUID.randomUUID(), 3));
            player.setItemSlot(EquipmentSlot.MAINHAND, axe);
            BleachConfig.FULLBRING_BOND_MINUTES.set(2);
            helper.assertTrue(FullbringEvents.carry(player, shorter) == axe && FullbringLogic.tier(shorter) == 1
                    && minutes(axe) == 2, "with the bond time cut to 2, an axe held 3 minutes became " + minutes(axe)
                    + " and the tier " + FullbringLogic.tier(shorter));
        } finally {
            BleachConfig.FULLBRING_BOND_MINUTES.set(before);
        }
        helper.succeed();
    }

    /**
     * The minute comes by itself: a Fullbringer holding a sword as a minute turns finds its bond grown by one, and
     * one holding a sword as half a minute turns finds nothing grown.
     */
    @GameTest(template = "field", batch = "fullbring_bond")
    public static void theMinuteComesByItself(GameTestHelper helper) {
        ServerPlayer player = fullbringer(helper, 1.5);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        ServerPlayer half = fullbringer(helper, 3.5);
        half.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        // The bond grows on a tick that is a whole minute, so start one player just short of one, and the other
        // just short of half of one.
        player.tickCount = 1200 * (player.tickCount / 1200 + 1) - 3;
        half.tickCount = 1200 * (half.tickCount / 1200 + 1) + 600 - 3;
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(minutes(player.getMainHandItem()) == 1,
                    "a minute turned and the sword was held for " + minutes(player.getMainHandItem()) + " minutes");
            helper.assertTrue(minutes(half.getMainHandItem()) == -1,
                    "half a minute turned and the sword was held for " + minutes(half.getMainHandItem()) + " minutes");
            helper.succeed();
        });
    }
}
