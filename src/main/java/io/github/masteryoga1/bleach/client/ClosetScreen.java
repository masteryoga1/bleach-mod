package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.closet.ClothesLook;
import io.github.masteryoga1.bleach.closet.Cover;
import io.github.masteryoga1.bleach.closet.Extra;
import io.github.masteryoga1.bleach.closet.Outfits;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.ClientHooks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A closet's page: on the left the player as it stands before the mirror, which can be turned around, on the right what it has on of the
 * mod's clothes, or armour, and the colours, pictures and cuts to choose for them, or the clothes to show over it. A click is seen at once,
 * here and by everyone else.
 */
public final class ClosetScreen extends Screen {
    /** The page is as large as the smallest screen, and in the middle of a larger one. */
    private static final int WIDE = 304, HIGH = 240, TITLE_Y = 8, TOP = 24, BOTTOM = 206, DONE_TOP = 212, BUTTON = 20;
    private static final int MIRROR = 92, CHOICES_X = 100, CHOICES = WIDE - CHOICES_X;
    private static final int MIRROR_BOTTOM = BOTTOM - 2 * BUTTON - 5, TURN = 30;
    /** How wide the tabs are, and the buttons of the cuts. */
    private static final int[] TAB_WIDE = {34, 36, 42, 40, 44}, CUT_WIDE = {44, 44, 66, 44};
    private static final int PIECE = 20, TABS_Y = TOP + 24, PALETTE_Y = TABS_Y + 24, CUTS_Y = BOTTOM - BUTTON;
    /** So many colours in a row, and how far one is from the next. */
    private static final int COLUMNS = 13, PITCH = 15, ROWS = 4, TALL = 21, LOW = 14;
    private static final int PICTURES = 8, PICTURE = 25, PICTURE_HIGH = 20, INKS_Y = PALETTE_Y + 2 * PICTURE_HIGH + 4;
    /** What can be seen over armour, under three lines of words. */
    private static final int CHOICES_Y = PALETTE_Y + 34, CHOICE_COLUMNS = 9, CHOICES_MOST = 3 * CHOICE_COLUMNS;
    /** The back of a worn sheet, whose upper part shows a picture best. */
    private static final int BACK_U = 64, BACK_V = 43, BACK = 16, SHEET_WIDE = 128, SHEET_HIGH = 64;
    private static final int WHITE = 0xFFFFFF, TEXT = 0xD8D8D8, FRAME = 0xFF09090E, CELL = 0xFF5C5C78, CELL_LIT = 0xFF8886B0, CHOSEN = 0xFFFFD27F, OVER = 0xFFFFFFFF, OWN_MARK = 0xFFC9A45C;
    /** The colours there are, a row each of pale, bright, deep and dark ones; the first is that the piece was sewn in. */
    static final int[] COLOURS = {
            ClothesLook.OWN, 0xF4F4F0, 0xF2B8B8, 0xF8CFA8, 0xF6E0A0, 0xFAF4B8, 0xD8F0B0, 0xB4ECE4, 0xBCE4F8, 0xBCCCF8, 0xD8C4F8, 0xF8C4E0, 0xE8D4BC,
            0xC4C4CC, 0x9A9AA2, 0xE03C3C, 0xF08430, 0xE8B838, 0xF4E040, 0x7CC83C, 0x30BCAC, 0x48B0E8, 0x3C68E0, 0x8C50DC, 0xF060A8, 0xB08050,
            0x6E6E78, 0x4A4A54, 0xA81E28, 0xB85418, 0xA87C1C, 0xB4A024, 0x3E8A2C, 0x187870, 0x2274AC, 0x2344A0, 0x5C2CA0, 0xB02C74, 0x74502C,
            0x2E2E36, 0x16161A, 0x5C1018, 0x683010, 0x5C4410, 0x64580F, 0x1C4A1C, 0x0C403E, 0x103E60, 0x121F5C, 0x301458, 0x5E143E, 0x3E2814};

    /** The coat's icon: its back, both sleeves' and its skirt's, each where its net has them, which begins as far to the left and up as it is deep. */
    private static final List<ExtrasModel.Box> COAT = List.of(new ExtrasModel.Box(Extra.COAT, false, 32, 20, 8, 12, 0, 0.0F, 0.0F, 0.0F, 0.0F),
            new ExtrasModel.Box(Extra.COAT, false, 52, 20, 4, 9, 0, -4.0F, 0.0F, 0.0F, 0.0F), new ExtrasModel.Box(Extra.COAT, false, 52, 20, 4, 9, 0, 8.0F, 0.0F, 0.0F, 0.0F),
            new ExtrasModel.Box(Extra.COAT, false, 16, 36, 8, 6, 0, 0.0F, 12.0F, 0.0F, 0.0F));

    /** What the colours, pictures or clothes below are for. */
    private enum Tab {
        CLOTH, EDGE, PICTURE, EXTRA, OVER
    }

    /** Something to be seen over armour, from this place of the bag, or {@link Closet#ARMOUR} or {@link Closet#NOTHING}. */
    private record Choice(ItemStack icon, int from, Component name) {
    }

    private final BlockPos closet;
    private final RandomSource random = RandomSource.create();
    /** What is being changed, or null for all of it. */
    @Nullable
    private EquipmentSlot chosen;
    private Tab tab = Tab.CLOTH;
    /** The extra put on last, which the colours are for, or null. */
    @Nullable
    private Extra extra;
    /** How far the player is turned from facing the glass, and how far it is turning to, in degrees. */
    private float turned = -20.0F, turning = -20.0F;
    private boolean dragging;
    private final Map<Tab, Button> tabs = new EnumMap<>(Tab.class);
    private final Map<ClothesLook.Cut, Button> cuts = new EnumMap<>(ClothesLook.Cut.class);
    private Button sewn, surprise, keep;
    private Outfits outfits;
    /** Whether the next click on a place for a look keeps the one there is now, though the place is taken. */
    private boolean keeping;

    public ClosetScreen(BlockPos closet, Outfits outfits) {
        super(Component.translatable("block.bleach.closet"));
        this.closet = closet;
        this.outfits = outfits;
    }

    /** The looks as the server has kept them. */
    public void update(Outfits fresh) {
        outfits = fresh;
    }

    // ---- What the player has on ----

    private LocalPlayer player() {
        return minecraft.player;
    }

    /** Where the player has something on that a closet can change. */
    private List<EquipmentSlot> worn() {
        return Closet.SLOTS.stream().filter(slot -> dresses(slot) || isArmour(slot)).toList();
    }

    private boolean dresses(EquipmentSlot slot) {
        return Closet.dresses(player().getItemBySlot(slot));
    }

    private boolean isArmour(EquipmentSlot slot) {
        return Closet.isArmour(player().getItemBySlot(slot), slot);
    }

    /** What a click changes now. */
    private List<EquipmentSlot> changing() {
        List<EquipmentSlot> worn = worn();
        return chosen == null || !worn.contains(chosen) ? worn : List.of(chosen);
    }

    /** What of that shows clothes, to be given colours and cuts. */
    private List<EquipmentSlot> dressing() {
        return changing().stream().filter(this::dresses).toList();
    }

    /** What of that is armour, to have clothes over it. */
    private List<EquipmentSlot> covering() {
        return changing().stream().filter(this::isArmour).toList();
    }

    /** The garment whose colours and cut the page shows as chosen: with all of them, the top, else the trousers, which can be cut too, else the first there is. */
    private ItemStack shown() {
        List<EquipmentSlot> dressing = dressing();
        return dressing.isEmpty() ? ItemStack.EMPTY : Closet.seen(player(), dressing.contains(EquipmentSlot.CHEST) ? EquipmentSlot.CHEST
                : dressing.contains(EquipmentSlot.LEGS) ? EquipmentSlot.LEGS : dressing.getFirst());
    }

    /** Changes the looks of what is chosen, here at once and then for everyone. */
    private void change(UnaryOperator<ClothesLook> how) {
        List<Closet.Piece> pieces = new ArrayList<>();
        for (EquipmentSlot slot : dressing()) {
            ItemStack stack = player().getItemBySlot(slot);
            if (Closet.dress(stack, slot, how.apply(Closet.look(stack)))) {
                pieces.add(new Closet.Piece(slot, Closet.look(stack)));
            }
        }
        if (!pieces.isEmpty()) {
            BleachNetwork.requestClosetAct(closet, Closet.Act.looks(pieces));
        }
        buttons();
    }

    /** What there is to show over the armour that is chosen: itself, nothing, and the clothes in the bag; for more than one piece one garment of each set, which stands for it. */
    private List<Choice> choices() {
        List<EquipmentSlot> covering = covering();
        List<Choice> choices = new ArrayList<>();
        if (covering.isEmpty()) {
            return choices;
        }
        boolean all = covering.size() > 1;
        ItemStack armour = player().getItemBySlot(covering.contains(EquipmentSlot.CHEST) ? EquipmentSlot.CHEST : covering.getFirst());
        choices.add(new Choice(armour, Closet.ARMOUR, Component.translatable("screen.bleach.closet.armour")));
        choices.add(new Choice(new ItemStack(Items.BARRIER), Closet.NOTHING, Component.translatable("screen.bleach.closet.nothing")));
        for (EquipmentSlot slot : covering.contains(EquipmentSlot.CHEST) ? List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD) : covering) {
            for (int from = 0; from < Inventory.INVENTORY_SIZE && choices.size() < CHOICES_MOST; from++) {
                ItemStack garment = player().getInventory().getItem(from);
                if (covering.contains(slot) && Closet.isClothes(garment) && Closet.goesOn(garment, slot)
                        && choices.stream().noneMatch(each -> all ? isOfOneSet(each.icon(), garment) : ItemStack.isSameItemSameComponents(each.icon(), garment))) {
                    choices.add(new Choice(garment, from, garment.getHoverName()));
                }
            }
        }
        return choices;
    }

    /** Whether these are of one set, and one colour of it: drawn from one sheet where they are worn. */
    private boolean isOfOneSet(ItemStack one, ItemStack other) {
        return one.is(other.getItem()) || one.getItem() instanceof ArmorItem first && other.getItem() instanceof ArmorItem second && first.getMaterial().equals(second.getMaterial())
                && sheet(one, first).equals(sheet(other, second));
    }

    private ResourceLocation sheet(ItemStack stack, ArmorItem garment) {
        return ClientHooks.getArmorTexture(player(), stack, garment.getMaterial().value().layers().getFirst(), false, garment.getEquipmentSlot());
    }

    /** Shows this over the armour that is chosen; of a set, each piece there is in the bag, and with it no helmet that has none. */
    private void cover(Choice choice) {
        List<Closet.Over> covers = new ArrayList<>();
        for (EquipmentSlot slot : covering()) {
            int from = choice.from();
            if (from >= 0 && !Closet.goesOn(choice.icon(), slot)) {
                // The set may lack a piece: then a helmet is hidden, and other armour stays as it is.
                from = slot == EquipmentSlot.HEAD ? Closet.NOTHING : Integer.MIN_VALUE;
                for (int each = 0; each < Inventory.INVENTORY_SIZE; each++) {
                    ItemStack garment = player().getInventory().getItem(each);
                    if (Closet.isClothes(garment) && Closet.goesOn(garment, slot) && isOfOneSet(garment, choice.icon())) {
                        from = each;
                        break;
                    }
                }
            }
            Closet.Over over = new Closet.Over(slot, from);
            if (from >= Closet.NOTHING && Closet.cover(player(), over)) {
                covers.add(over);
            }
        }
        if (!covers.isEmpty()) {
            BleachNetwork.requestClosetAct(closet, Closet.Act.covers(covers));
        }
        buttons();
    }

    /** Whether this is what is seen now. */
    private boolean isSeen(Choice choice) {
        return covering().stream().filter(slot -> choice.from() < 0 || Closet.goesOn(choice.icon(), slot)).allMatch(slot -> {
            ItemStack worn = player().getItemBySlot(slot), seen = Closet.seen(worn);
            return choice.from() == Closet.ARMOUR ? seen == worn : choice.from() == Closet.NOTHING ? seen.isEmpty() : seen.is(choice.icon().getItem());
        });
    }

    /** Puts on the look kept in this place; or keeps the one there is now in it, if there is none or that was asked for. */
    private void outfit(int place) {
        Outfits.Outfit kept = outfits.kept().get(place);
        if (keeping || kept.parts().isEmpty()) {
            keeping = false;
            BleachNetwork.requestClosetAct(closet, Closet.Act.keep(place));
        } else {
            Closet.wear(player(), kept);
            BleachNetwork.requestClosetAct(closet, Closet.Act.wear(place));
        }
        buttons();
    }

    /** One look for all that is chosen, drawn by lot: cloth, edges that show on it, more often than not a picture, and up to two extras. */
    private void surprise() {
        int cloth = any(), edge = any();
        while (Math.abs(brightness(edge) - brightness(cloth)) < 60) {
            edge = any();
        }
        ClothesLook.Picture[] pictures = ClothesLook.Picture.values();
        ClothesLook.Picture picture = random.nextInt(3) == 0 ? ClothesLook.Picture.NONE : pictures[1 + random.nextInt(pictures.length - 1)];
        ClothesLook.Cut cut = random.nextInt(3) > 0 ? ClothesLook.Cut.WHOLE : ClothesLook.Cut.values()[random.nextInt(ClothesLook.Cut.values().length)];
        ClothesLook look = new ClothesLook(cloth, edge, picture, random.nextBoolean() ? edge : ClothesLook.OWN, cut, Map.of());
        for (int each = random.nextInt(3); each > 0; each--) {
            Extra added = Extra.values()[random.nextInt(Extra.values().length)];
            look = look.withExtra(added, random.nextBoolean() ? added.colour() : any());
        }
        ClothesLook drawn = look;
        change(old -> drawn);
    }

    private int any() {
        return COLOURS[1 + random.nextInt(COLOURS.length - 1)];
    }

    private static int brightness(int colour) {
        return (3 * (colour >> 16 & 0xFF) + 6 * (colour >> 8 & 0xFF) + (colour & 0xFF)) / 10;
    }

    // ---- The buttons ----

    private int left() {
        return (width - WIDE) / 2;
    }

    private int top() {
        return Math.max(0, (height - HIGH) / 2);
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(width / 2 - 100, top() + DONE_TOP, 200, BUTTON).build(PageLook.Plate::new));
        plate(Component.translatable("screen.bleach.closet.turn"), 0, MIRROR_BOTTOM + 3, TURN, () -> turning += 180.0F);
        surprise = plate(Component.translatable("screen.bleach.closet.surprise"), TURN + 2, MIRROR_BOTTOM + 3, MIRROR - TURN - 2, this::surprise);
        int places = Outfits.PLACES * (PIECE + 1);
        keep = plate(Component.translatable("screen.bleach.closet.keep"), places, BOTTOM - BUTTON, MIRROR - places, () -> keeping = !keeping);
        sewn = plate(Component.translatable("screen.bleach.closet.sewn"), CHOICES_X + 5 * (PIECE + 2) + 2, TOP, CHOICES - 5 * (PIECE + 2) - 2, () -> change(old -> ClothesLook.PLAIN));
        int x = CHOICES_X;
        for (Tab each : Tab.values()) {
            tabs.put(each, plate(Component.translatable("screen.bleach.closet.tab." + name(each)), x, TABS_Y, TAB_WIDE[each.ordinal()], () -> open(each)));
            x += TAB_WIDE[each.ordinal()] + 2;
        }
        x = CHOICES_X;
        for (ClothesLook.Cut each : ClothesLook.Cut.values()) {
            cuts.put(each, plate(Component.translatable("screen.bleach.closet.cut." + each.getSerializedName()), x, CUTS_Y, CUT_WIDE[each.ordinal()], () -> change(old -> old.withCut(each))));
            x += CUT_WIDE[each.ordinal()] + 2;
        }
        buttons();
    }

    private static String name(Tab tab) {
        return tab.name().toLowerCase(Locale.ROOT);
    }

    private Button plate(Component text, int x, int y, int wide, Runnable press) {
        return addRenderableWidget(Button.builder(text, button -> press.run()).bounds(left() + x, top() + y, wide, BUTTON).build(PageLook.Plate::new));
    }

    private void open(Tab other) {
        tab = other;
        if (other == Tab.PICTURE && Math.abs(Mth.wrapDegrees(turning)) < 90.0F) {
            // A picture shows best on the back.
            turning += 180.0F;
        }
        buttons();
    }

    /** Whether a tab is of use now: extras go with a top. */
    private boolean isOpen(Tab each) {
        return switch (each) {
            case OVER -> !covering().isEmpty();
            case EXTRA -> dressing().contains(EquipmentSlot.CHEST);
            default -> !dressing().isEmpty();
        };
    }

    /** A tab or a cut that is chosen already is a dead button; and there is none for what the chosen piece cannot have, armour no colours and clothes nothing over them. */
    private void buttons() {
        List<EquipmentSlot> dressing = dressing();
        boolean any = !dressing.isEmpty();
        if (!isOpen(tab)) {
            tab = isOpen(Tab.CLOTH) || !isOpen(Tab.OVER) ? Tab.CLOTH : Tab.OVER;
        }
        tabs.forEach((each, button) -> {
            button.visible = isOpen(each);
            button.active = each != tab;
        });
        ClothesLook look = Closet.look(shown());
        cuts.forEach((each, button) -> {
            button.visible = dressing.stream().anyMatch(slot -> slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS) && dressing.stream().anyMatch(each::fits);
            button.active = each != look.cut();
        });
        sewn.visible = surprise.visible = any;
        keep.visible = !worn().isEmpty();
        sewn.active = dressing.stream().anyMatch(slot -> !Closet.look(player().getItemBySlot(slot)).isPlain());
    }

    @Override
    public void tick() {
        if (!Closet.isBy(player(), closet)) {
            onClose();
            return;
        }
        buttons();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- The colours and pictures, by where they are ----

    /** Whether there are cells over the colours, of pictures or extras. */
    private boolean cells() {
        return tab == Tab.PICTURE || tab == Tab.EXTRA;
    }

    /** Whether there are colours to choose now: not over armour, nor for no picture, nor before an extra is on. */
    private boolean coloured() {
        ClothesLook look = Closet.look(shown());
        return !dressing().isEmpty() && switch (tab) {
            case CLOTH, EDGE -> true;
            case PICTURE -> look.picture() != ClothesLook.Picture.NONE;
            case EXTRA -> extra != null && look.extras().containsKey(extra);
            case OVER -> false;
        };
    }

    private int coloursY() {
        return top() + (cells() ? INKS_Y : PALETTE_Y);
    }

    private int colourHigh() {
        return cells() ? LOW : TALL;
    }

    /** The place in {@link #COLOURS} of the one here, or -1. */
    private int colourAt(double x, double y) {
        if (!coloured()) {
            return -1;
        }
        return cell(x, y, coloursY(), COLUMNS, PITCH, ROWS, colourHigh());
    }

    private int pictureAt(double x, double y) {
        int cell = tab == Tab.PICTURE && !dressing().isEmpty() ? cell(x, y, top() + PALETTE_Y, PICTURES, PICTURE, 2, PICTURE_HIGH) : -1;
        return cell < ClothesLook.Picture.values().length ? cell : -1;
    }

    private int extraAt(double x, double y) {
        int cell = tab == Tab.EXTRA && isOpen(tab) ? cell(x, y, top() + PALETTE_Y, PICTURES, PICTURE, 2, PICTURE_HIGH) : -1;
        return cell < Extra.values().length ? cell : -1;
    }

    /** The place among {@link #choices()} of the one here, or -1. */
    private int choiceAt(double x, double y) {
        int cell = tab == Tab.OVER ? cell(x, y, top() + CHOICES_Y, CHOICE_COLUMNS, PIECE + 2, CHOICES_MOST / CHOICE_COLUMNS, PIECE + 2) : -1;
        return cell < choices().size() ? cell : -1;
    }

    /** The place for a look kept that is here, or -1. */
    private int outfitAt(double x, double y) {
        int place = Mth.floor((x - left()) / (PIECE + 1));
        return worn().isEmpty() || y < top() + BOTTOM - PIECE || y >= top() + BOTTOM || place < 0 || place >= Outfits.PLACES ? -1 : place;
    }

    private int cell(double x, double y, int from, int columns, int pitch, int rows, int high) {
        int column = Mth.floor((x - left() - CHOICES_X) / pitch), row = Mth.floor((y - from) / high);
        return worn().isEmpty() || column < 0 || column >= columns || row < 0 || row >= rows ? -1 : row * columns + column;
    }

    /** The place among the pieces of the one here, 0 for all of them, or -1. */
    private int pieceAt(double x, double y) {
        int piece = cell(x, y, top() + TOP, 5, PIECE + 2, 1, PIECE);
        return piece > 0 && !worn().contains(Closet.SLOTS.get(piece - 1)) ? -1 : piece;
    }

    private boolean overMirror(double x, double y) {
        return x >= left() && x < left() + MIRROR && y >= top() + TOP && y < top() + MIRROR_BOTTOM;
    }

    /** Clicks the colour in this place, for what the open tab is about (the smoke test does). */
    public void pick(int colour) {
        int picked = COLOURS[colour];
        change(old -> switch (tab) {
            case CLOTH -> old.withCloth(picked);
            case EDGE -> old.withEdge(picked);
            case PICTURE -> old.withInk(picked);
            case EXTRA -> extra == null ? old : old.withExtra(extra, picked);
            case OVER -> old;
        });
    }

    /** Clicks this picture (the smoke test does), and shows where it goes. */
    public void pick(ClothesLook.Picture picture) {
        open(Tab.PICTURE);
        change(old -> old.withPicture(picture));
    }

    /** Clicks this extra (the smoke test does): puts it on, or takes the one the colours are for off again. */
    public void pick(Extra picked) {
        boolean on = Closet.look(shown()).extras().containsKey(picked);
        if (on && picked == extra) {
            change(old -> old.without(picked));
            return;
        }
        open(Tab.EXTRA);
        extra = picked;
        if (!on) {
            change(old -> old.withExtra(picked, picked.colour()));
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) {
            return true;
        }
        int colour = colourAt(x, y), picture = pictureAt(x, y), piece = pieceAt(x, y), choice = choiceAt(x, y), place = outfitAt(x, y), added = extraAt(x, y);
        if (colour >= 0) {
            pick(colour);
        } else if (picture >= 0) {
            pick(ClothesLook.Picture.values()[picture]);
        } else if (added >= 0) {
            pick(Extra.values()[added]);
        } else if (choice >= 0) {
            cover(choices().get(choice));
        } else if (place >= 0) {
            outfit(place);
        } else if (piece >= 0) {
            chosen = piece == 0 ? null : Closet.SLOTS.get(piece - 1);
            buttons();
        } else {
            dragging = overMirror(x, y);
            return dragging;
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.0F));
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double byX, double byY) {
        if (dragging) {
            turned += (float) byX * 2.5F;
            turning = turned;
            return true;
        }
        return super.mouseDragged(x, y, button, byX, byY);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        dragging = false;
        return super.mouseReleased(x, y, button);
    }

    // ---- What is drawn ----

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, top() + TITLE_Y - 6, left() + WIDE + 7, top() + BOTTOM + 4);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, top() + TITLE_Y, WIDE / 2);
        mirror(graphics);
        if (worn().isEmpty()) {
            int y = top() + TOP + 10;
            boolean hollow = player().getData(SoulAttachments.SOUL).state() == SoulState.HOLLOW;
            String none = BleachConfig.get(BleachConfig.OVER_ARMOUR) ? "none.armour" : "none";
            for (String each : List.of(none, hollow ? "none.hollow" : "none.sew")) {
                for (FormattedCharSequence line : font.split(Component.translatable("screen.bleach.closet." + each), CHOICES - 8)) {
                    graphics.drawString(font, line, left() + CHOICES_X + 4, y, each.equals(none) ? WHITE : TEXT);
                    y += 11;
                }
                y += 8;
            }
            return;
        }
        pieces(graphics, mouseX, mouseY);
        outfits(graphics, mouseX, mouseY);
        if (tab == Tab.PICTURE) {
            pictures(graphics, mouseX, mouseY);
        } else if (tab == Tab.EXTRA) {
            extras(graphics, mouseX, mouseY);
        } else if (tab == Tab.OVER) {
            choices(graphics, mouseX, mouseY);
        }
        if (coloured()) {
            colours(graphics, mouseX, mouseY);
        }
    }

    /** The player as others see it, turned as far as it was turned. */
    private void mirror(GuiGraphics graphics) {
        int x = left(), y = top() + TOP, bottom = top() + MIRROR_BOTTOM;
        graphics.fill(x, y, x + MIRROR, bottom, FRAME);
        graphics.fillGradient(x + 1, y + 1, x + MIRROR - 1, bottom - 1, 0xFF3C4660, 0xFF1C2030);
        turned += (turning - turned) * Math.min(1.0F, minecraft.getTimer().getRealtimeDeltaTicks() * 0.35F);
        stand(graphics, player(), x + 1, y + 1, x + MIRROR - 1, bottom - 1, turned, 1.36F);
    }

    /** The player as it stands there for all to see, turned this far, in this frame, which is so many times as high as it. */
    static void stand(GuiGraphics graphics, LocalPlayer player, int x, int y, int right, int bottom, float turned, float room) {
        float body = player.yBodyRot, yaw = player.getYRot(), pitch = player.getXRot(), oldHead = player.yHeadRotO, head = player.yHeadRot;
        player.yBodyRot = 180.0F + turned;
        player.setYRot(180.0F + turned);
        player.setXRot(0.0F);
        player.yHeadRot = player.yHeadRotO = player.getYRot();
        graphics.enableScissor(x, y, right, bottom);
        float high = player.getBbHeight();
        InventoryScreen.renderEntityInInventory(graphics, (x + right) / 2.0F, (y + bottom) / 2.0F, (bottom - y) / (high * room), new Vector3f(0.0F, high * (room / 2.0F - 0.08F), 0.0F),
                new Quaternionf().rotateZ(Mth.PI), null, player);
        graphics.disableScissor();
        player.yBodyRot = body;
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yHeadRotO = oldHead;
        player.yHeadRot = head;
    }

    private void pieces(GuiGraphics graphics, int mouseX, int mouseY) {
        int over = pieceAt(mouseX, mouseY), y = top() + TOP;
        List<EquipmentSlot> all = worn();
        for (int each = 0; each <= Closet.SLOTS.size(); each++) {
            int x = left() + CHOICES_X + each * (PIECE + 2);
            EquipmentSlot slot = each == 0 ? null : Closet.SLOTS.get(each - 1);
            boolean there = slot == null || all.contains(slot);
            frame(graphics, x, y, PIECE, PIECE, there ? CELL : 0x60000000, there && (slot == null ? changing().size() == all.size() && (chosen == null || all.size() > 1) : slot == chosen), over == each);
            if (slot == null) {
                graphics.drawCenteredString(font, Component.translatable("screen.bleach.closet.all"), x + PIECE / 2, y + 6, WHITE);
            } else if (there) {
                ItemStack worn = player().getItemBySlot(slot), seen = Closet.seen(worn);
                graphics.renderItem(seen.isEmpty() ? worn : seen, x + 2, y + 2);
            }
        }
        if (over > 0) {
            setTooltipForNextRenderPass(player().getItemBySlot(Closet.SLOTS.get(over - 1)).getHoverName());
        } else if (over == 0) {
            setTooltipForNextRenderPass(Component.translatable("screen.bleach.closet.all.tip"));
        }
    }

    /** The looks kept, each as the first garment of it that there is. */
    private void outfits(GuiGraphics graphics, int mouseX, int mouseY) {
        int over = outfitAt(mouseX, mouseY), y = top() + BOTTOM - PIECE;
        for (int each = 0; each < Outfits.PLACES; each++) {
            int x = left() + each * (PIECE + 1);
            ItemStack icon = icon(outfits.kept().get(each));
            frame(graphics, x, y, PIECE, PIECE, CELL, keeping, over == each);
            if (icon.isEmpty()) {
                graphics.drawCenteredString(font, "+", x + PIECE / 2, y + 6, TEXT);
            } else {
                graphics.renderItem(icon, x + 2, y + 2);
            }
        }
        if (over >= 0) {
            boolean wears = !keeping && !outfits.kept().get(over).parts().isEmpty();
            setTooltipForNextRenderPass(Component.translatable(wears ? "screen.bleach.closet.wear.tip" : "screen.bleach.closet.keep.tip"));
        }
    }

    private static ItemStack icon(Outfits.Outfit outfit) {
        for (EquipmentSlot slot : List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD)) {
            Outfits.Part part = outfit.parts().get(slot);
            if (part != null) {
                ItemStack icon = part.garment().equals(Cover.HIDDEN) ? new ItemStack(Items.BARRIER) : new ItemStack(BuiltInRegistries.ITEM.get(part.garment().garment()));
                Closet.dress(icon, slot, part.look());
                return icon;
            }
        }
        return ItemStack.EMPTY;
    }

    /** What can be seen over the armour, under a word on it. */
    private void choices(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Choice> choices = choices();
        int y = top() + PALETTE_Y + 2, over = choiceAt(mouseX, mouseY);
        for (FormattedCharSequence line : font.split(Component.translatable("screen.bleach.closet.over" + (choices.size() > 2 ? "" : ".none")), CHOICES)) {
            graphics.drawString(font, line, left() + CHOICES_X, y, TEXT);
            y += 10;
        }
        for (int each = 0; each < choices.size(); each++) {
            int x = left() + CHOICES_X + each % CHOICE_COLUMNS * (PIECE + 2);
            y = top() + CHOICES_Y + each / CHOICE_COLUMNS * (PIECE + 2);
            frame(graphics, x, y, PIECE, PIECE, CELL, isSeen(choices.get(each)), over == each);
            graphics.renderItem(choices.get(each).icon(), x + 2, y + 2);
        }
        if (over >= 0) {
            setTooltipForNextRenderPass(choices.get(over).name());
        }
    }

    private void pictures(GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack shown = shown();
        ClothesLook look = Closet.look(shown);
        int over = pictureAt(mouseX, mouseY), ink = ClothesTextures.ink(shown, look);
        for (ClothesLook.Picture picture : ClothesLook.Picture.values()) {
            int each = picture.ordinal(), x = left() + CHOICES_X + each % PICTURES * PICTURE, y = top() + PALETTE_Y + each / PICTURES * PICTURE_HIGH;
            frame(graphics, x, y, PICTURE - 1, PICTURE_HIGH - 1, 0xFF000000 | ClothesTextures.cloth(shown, look), picture == look.picture(), over == each);
            if (picture != ClothesLook.Picture.NONE) {
                graphics.setColor((ink >> 16 & 0xFF) / 255.0F, (ink >> 8 & 0xFF) / 255.0F, (ink & 0xFF) / 255.0F, 1.0F);
                graphics.blit(ClothesTextures.picture(picture), x + 4, y + 2, BACK, BACK - 1, BACK_U, BACK_V, BACK, BACK - 1, SHEET_WIDE, SHEET_HIGH);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
        }
        if (over >= 0) {
            setTooltipForNextRenderPass(Component.translatable("screen.bleach.closet.picture." + ClothesLook.Picture.values()[over].getSerializedName()));
        }
    }

    /** The extras, each by the fronts of its boxes, in the colour it has or would have. */
    private void extras(GuiGraphics graphics, int mouseX, int mouseY) {
        Map<Extra, Integer> on = Closet.look(shown()).extras();
        int over = extraAt(mouseX, mouseY);
        for (Extra each : Extra.values()) {
            int x = left() + CHOICES_X + each.ordinal() % PICTURES * PICTURE, y = top() + PALETTE_Y + each.ordinal() / PICTURES * PICTURE_HIGH;
            frame(graphics, x, y, PICTURE - 1, PICTURE_HIGH - 1, each == extra && on.containsKey(each) ? CELL_LIT : CELL, on.containsKey(each), over == each.ordinal());
            int colour = on.getOrDefault(each, each.colour());
            graphics.setColor((colour >> 16 & 0xFF) / 255.0F, (colour >> 8 & 0xFF) / 255.0F, (colour & 0xFF) / 255.0F, 1.0F);
            icon(graphics, each, x + (PICTURE - 1) / 2.0F, y + (PICTURE_HIGH - 1) / 2.0F, ExtrasLayer.DYED);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (each != Extra.COAT) {
                icon(graphics, each, x + (PICTURE - 1) / 2.0F, y + (PICTURE_HIGH - 1) / 2.0F, ExtrasLayer.OWN);
            }
        }
        if (over >= 0) {
            setTooltipForNextRenderPass(Component.translatable("screen.bleach.closet.extra." + Extra.values()[over].getSerializedName()));
        }
        if (Closet.look(shown()).extras().keySet().stream().anyMatch(each -> each.place() == Extra.Place.HEAD) && !Closet.seen(player(), EquipmentSlot.HEAD).isEmpty()) {
            PageLook.fitted(graphics, font, Component.translatable("screen.bleach.closet.extra.under"), left() + CHOICES_X, top() + INKS_Y + ROWS * LOW + 3, CHOICES, TEXT);
        }
    }

    /** An extra as large as its cell has room for, with its middle here; the coat from behind, where it is whole. */
    private static void icon(GuiGraphics graphics, Extra extra, float middleX, float middleY, ResourceLocation sheet) {
        List<ExtrasModel.Box> boxes = extra == Extra.COAT ? COAT : ExtrasModel.BOXES.stream().filter(box -> box.extra() == extra).toList();
        float left = Float.MAX_VALUE, top = left, right = -left, bottom = -left;
        for (ExtrasModel.Box box : boxes) {
            float down = box.tail() ? box.y() + 1.0F : box.y();
            left = Math.min(left, box.x());
            top = Math.min(top, down);
            right = Math.max(right, box.x() + box.wide());
            bottom = Math.max(bottom, down + box.high());
        }
        float scale = Math.min(2.0F, Math.min((PICTURE - 5) / (right - left), (PICTURE_HIGH - 4) / (bottom - top)));
        int wide = extra == Extra.COAT ? 64 : ExtrasModel.SHEET_WIDE, high = 64;
        graphics.pose().pushPose();
        graphics.pose().translate(middleX, middleY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.pose().translate(-(left + right) / 2.0F, -(top + bottom) / 2.0F, 0.0F);
        for (ExtrasModel.Box box : boxes) {
            graphics.pose().pushPose();
            graphics.pose().translate(box.x(), box.tail() ? box.y() + 1.0F : box.y(), 0.0F);
            graphics.blit(extra == Extra.COAT ? ClothesTextures.COAT : sheet, 0, 0, box.wide(), box.high(), box.frontU(), box.frontV(), box.wide(), box.high(), wide, high);
            graphics.pose().popPose();
        }
        graphics.pose().popPose();
    }

    private void colours(GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack shown = shown();
        ClothesLook look = Closet.look(shown);
        int now = switch (tab) {
            case CLOTH -> look.cloth();
            case EDGE -> look.edge();
            case EXTRA -> look.extras().get(extra);
            case PICTURE, OVER -> look.ink();
        };
        // The first shows the colour it would bring back.
        int own = switch (tab) {
            case CLOTH -> ClothesTextures.cloth(shown, look.withCloth(ClothesLook.OWN));
            case EDGE -> ClothesTextures.edge(shown, look.withEdge(ClothesLook.OWN));
            case EXTRA -> extra.colour();
            case PICTURE, OVER -> ClothesTextures.ink(shown, look.withInk(ClothesLook.OWN));
        };
        int over = colourAt(mouseX, mouseY), high = colourHigh();
        for (int each = 0; each < COLOURS.length; each++) {
            int x = left() + CHOICES_X + each % COLUMNS * PITCH, y = coloursY() + each / COLUMNS * high;
            frame(graphics, x, y, PITCH - 1, high - 1, 0xFF000000 | (each == 0 ? own : COLOURS[each]), COLOURS[each] == now || tab == Tab.EXTRA && each == 0 && own == now, over == each);
            if (each == 0) {
                // A small arrow back, or the nearest to one: a brass corner.
                for (int row = 0; row < 5; row++) {
                    graphics.fill(x + 2, y + 2 + row, x + 7 - row, y + 3 + row, OWN_MARK);
                }
            }
        }
        if (over == 0) {
            setTooltipForNextRenderPass(Component.translatable(switch (tab) {
                case PICTURE -> "screen.bleach.closet.own.ink";
                case EXTRA -> "screen.bleach.closet.own.extra";
                default -> "screen.bleach.closet.own";
            }));
        }
    }

    private static void frame(GuiGraphics graphics, int x, int y, int wide, int high, int colour, boolean chosen, boolean over) {
        graphics.fill(x, y, x + wide, y + high, chosen ? CHOSEN : over ? OVER : FRAME);
        int edge = chosen ? 2 : 1;
        graphics.fill(x + edge, y + edge, x + wide - edge, y + high - edge, colour);
    }
}
