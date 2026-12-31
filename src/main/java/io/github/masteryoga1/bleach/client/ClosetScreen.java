package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.closet.ClothesLook;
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
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A closet's page: on the left the player as it stands before the mirror, which can be turned around, on the right what it has on of the
 * mod's clothes and the colours, pictures and cuts to choose for them. A click is seen at once, here and by everyone else.
 */
public final class ClosetScreen extends Screen {
    /** The page is as large as the smallest screen, and in the middle of a larger one. */
    private static final int WIDE = 304, HIGH = 240, TITLE_Y = 8, TOP = 24, BOTTOM = 206, DONE_TOP = 212, BUTTON = 20;
    private static final int MIRROR = 92, CHOICES_X = 100, CHOICES = WIDE - CHOICES_X;
    private static final int MIRROR_BOTTOM = BOTTOM - 2 * BUTTON - 5;
    private static final int PIECE = 20, TABS_Y = TOP + 24, PALETTE_Y = TABS_Y + 24, CUTS_Y = BOTTOM - BUTTON;
    /** So many colours in a row, and how far one is from the next. */
    private static final int COLUMNS = 13, PITCH = 15, ROWS = 4, TALL = 21, LOW = 14;
    private static final int PICTURES = 8, PICTURE = 25, PICTURE_HIGH = 20, INKS_Y = PALETTE_Y + 2 * PICTURE_HIGH + 4;
    /** The back of a worn sheet, whose upper part shows a picture best. */
    private static final int BACK_U = 64, BACK_V = 43, BACK = 16, SHEET_WIDE = 128, SHEET_HIGH = 64;
    private static final int WHITE = 0xFFFFFF, TEXT = 0xD8D8D8, FRAME = 0xFF09090E, CELL = 0xFF5C5C78, CHOSEN = 0xFFFFD27F, OVER = 0xFFFFFFFF, OWN_MARK = 0xFFC9A45C;
    /** The colours there are, a row each of pale, bright, deep and dark ones; the first is that the piece was sewn in. */
    static final int[] COLOURS = {
            ClothesLook.OWN, 0xF4F4F0, 0xF2B8B8, 0xF8CFA8, 0xF6E0A0, 0xFAF4B8, 0xD8F0B0, 0xB4ECE4, 0xBCE4F8, 0xBCCCF8, 0xD8C4F8, 0xF8C4E0, 0xE8D4BC,
            0xC4C4CC, 0x9A9AA2, 0xE03C3C, 0xF08430, 0xE8B838, 0xF4E040, 0x7CC83C, 0x30BCAC, 0x48B0E8, 0x3C68E0, 0x8C50DC, 0xF060A8, 0xB08050,
            0x6E6E78, 0x4A4A54, 0xA81E28, 0xB85418, 0xA87C1C, 0xB4A024, 0x3E8A2C, 0x187870, 0x2274AC, 0x2344A0, 0x5C2CA0, 0xB02C74, 0x74502C,
            0x2E2E36, 0x16161A, 0x5C1018, 0x683010, 0x5C4410, 0x64580F, 0x1C4A1C, 0x0C403E, 0x103E60, 0x121F5C, 0x301458, 0x5E143E, 0x3E2814};

    /** What the colours, or pictures, below are for. */
    private enum Tab {
        CLOTH, EDGE, PICTURE
    }

    private final BlockPos closet;
    private final RandomSource random = RandomSource.create();
    /** What is being changed, or null for all of it. */
    @Nullable
    private EquipmentSlot chosen;
    private Tab tab = Tab.CLOTH;
    /** How far the player is turned from facing the glass, and how far it is turning to, in degrees. */
    private float turned = -20.0F, turning = -20.0F;
    private boolean dragging;
    private final Map<Tab, Button> tabs = new EnumMap<>(Tab.class);
    private final Map<ClothesLook.Cut, Button> cuts = new EnumMap<>(ClothesLook.Cut.class);
    private Button sewn, surprise;

    public ClosetScreen(BlockPos closet) {
        super(Component.translatable("block.bleach.closet"));
        this.closet = closet;
    }

    // ---- What the player has on ----

    private LocalPlayer player() {
        return minecraft.player;
    }

    /** Where the player has some of the mod's clothes on. */
    private List<EquipmentSlot> worn() {
        return Closet.SLOTS.stream().filter(slot -> Closet.dresses(player().getItemBySlot(slot))).toList();
    }

    /** What a click changes now. */
    private List<EquipmentSlot> changing() {
        List<EquipmentSlot> worn = worn();
        return chosen == null || !worn.contains(chosen) ? worn : List.of(chosen);
    }

    /** The piece whose colours and cut the page shows as chosen: with all of them, the top, else the trousers, which can be cut too, else the first there is. */
    private ItemStack shown() {
        List<EquipmentSlot> changing = changing();
        return changing.isEmpty() ? ItemStack.EMPTY : player().getItemBySlot(changing.contains(EquipmentSlot.CHEST) ? EquipmentSlot.CHEST
                : changing.contains(EquipmentSlot.LEGS) ? EquipmentSlot.LEGS : changing.getFirst());
    }

    /** Changes the looks of what is chosen, here at once and then for everyone. */
    private void change(UnaryOperator<ClothesLook> how) {
        List<Closet.Piece> pieces = new ArrayList<>();
        for (EquipmentSlot slot : changing()) {
            ItemStack stack = player().getItemBySlot(slot);
            if (Closet.dress(stack, slot, how.apply(Closet.look(stack)))) {
                pieces.add(new Closet.Piece(slot, Closet.look(stack)));
            }
        }
        if (!pieces.isEmpty()) {
            BleachNetwork.requestClosetAct(closet, pieces);
        }
        buttons();
    }

    /** One look for all that is chosen, drawn by lot: cloth, edges that show on it, and more often than not a picture. */
    private void surprise() {
        int cloth = any(), edge = any();
        while (Math.abs(brightness(edge) - brightness(cloth)) < 60) {
            edge = any();
        }
        ClothesLook.Picture[] pictures = ClothesLook.Picture.values();
        ClothesLook.Picture picture = random.nextInt(3) == 0 ? ClothesLook.Picture.NONE : pictures[1 + random.nextInt(pictures.length - 1)];
        ClothesLook.Cut cut = random.nextInt(3) > 0 ? ClothesLook.Cut.WHOLE : ClothesLook.Cut.values()[random.nextInt(ClothesLook.Cut.values().length)];
        ClothesLook look = new ClothesLook(cloth, edge, picture, random.nextBoolean() ? edge : ClothesLook.OWN, cut);
        change(old -> look);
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
        plate(Component.translatable("screen.bleach.closet.turn"), 0, MIRROR_BOTTOM + 3, MIRROR, () -> turning += 180.0F);
        surprise = plate(Component.translatable("screen.bleach.closet.surprise"), 0, BOTTOM - BUTTON, MIRROR, this::surprise);
        sewn = plate(Component.translatable("screen.bleach.closet.sewn"), CHOICES_X + 5 * (PIECE + 2) + 2, TOP, CHOICES - 5 * (PIECE + 2) - 2, () -> change(old -> ClothesLook.PLAIN));
        int wide = (CHOICES - 4) / 3, x = CHOICES_X;
        for (Tab each : Tab.values()) {
            tabs.put(each, plate(Component.translatable("screen.bleach.closet.tab." + name(each)), x, TABS_Y, wide, () -> open(each)));
            x += wide + 2;
        }
        int[] room = {44, 44, 66, 44};
        x = CHOICES_X;
        for (ClothesLook.Cut each : ClothesLook.Cut.values()) {
            cuts.put(each, plate(Component.translatable("screen.bleach.closet.cut." + each.getSerializedName()), x, CUTS_Y, room[each.ordinal()], () -> change(old -> old.withCut(each))));
            x += room[each.ordinal()] + 2;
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

    /** A tab or a cut that is chosen already is a dead button; and there is none for what the chosen piece cannot have. */
    private void buttons() {
        List<EquipmentSlot> changing = changing();
        boolean any = !changing.isEmpty();
        tabs.forEach((each, button) -> {
            button.visible = any;
            button.active = each != tab;
        });
        ClothesLook look = Closet.look(shown());
        cuts.forEach((each, button) -> {
            button.visible = any && changing.stream().anyMatch(slot -> slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS) && changing.stream().anyMatch(each::fits);
            button.active = each != look.cut();
        });
        sewn.visible = surprise.visible = any;
        sewn.active = changing.stream().anyMatch(slot -> !Closet.look(player().getItemBySlot(slot)).isPlain());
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

    private boolean inks() {
        return tab == Tab.PICTURE;
    }

    private int coloursY() {
        return top() + (inks() ? INKS_Y : PALETTE_Y);
    }

    private int colourHigh() {
        return inks() ? LOW : TALL;
    }

    /** The place in {@link #COLOURS} of the one here, or -1. */
    private int colourAt(double x, double y) {
        if (inks() && Closet.look(shown()).picture() == ClothesLook.Picture.NONE) {
            return -1;
        }
        return cell(x, y, coloursY(), COLUMNS, PITCH, ROWS, colourHigh());
    }

    private int pictureAt(double x, double y) {
        int cell = inks() ? cell(x, y, top() + PALETTE_Y, PICTURES, PICTURE, 2, PICTURE_HIGH) : -1;
        return cell < ClothesLook.Picture.values().length ? cell : -1;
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
        });
    }

    /** Clicks this picture (the smoke test does), and shows where it goes. */
    public void pick(ClothesLook.Picture picture) {
        open(Tab.PICTURE);
        change(old -> old.withPicture(picture));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) {
            return true;
        }
        int colour = colourAt(x, y), picture = pictureAt(x, y), piece = pieceAt(x, y);
        if (colour >= 0) {
            pick(colour);
        } else if (picture >= 0) {
            pick(ClothesLook.Picture.values()[picture]);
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
            for (String each : List.of("none", hollow ? "none.hollow" : "none.sew")) {
                for (FormattedCharSequence line : font.split(Component.translatable("screen.bleach.closet." + each), CHOICES - 8)) {
                    graphics.drawString(font, line, left() + CHOICES_X + 4, y, each.equals("none") ? WHITE : TEXT);
                    y += 11;
                }
                y += 8;
            }
            return;
        }
        pieces(graphics, mouseX, mouseY);
        if (inks()) {
            pictures(graphics, mouseX, mouseY);
        }
        if (!inks() || Closet.look(shown()).picture() != ClothesLook.Picture.NONE) {
            colours(graphics, mouseX, mouseY);
        }
    }

    /** The player as others see it, turned as far as it was turned. */
    private void mirror(GuiGraphics graphics) {
        int x = left(), y = top() + TOP, bottom = top() + MIRROR_BOTTOM;
        graphics.fill(x, y, x + MIRROR, bottom, FRAME);
        graphics.fillGradient(x + 1, y + 1, x + MIRROR - 1, bottom - 1, 0xFF3C4660, 0xFF1C2030);
        turned += (turning - turned) * Math.min(1.0F, minecraft.getTimer().getRealtimeDeltaTicks() * 0.35F);
        LocalPlayer player = player();
        float body = player.yBodyRot, yaw = player.getYRot(), pitch = player.getXRot(), oldHead = player.yHeadRotO, head = player.yHeadRot;
        player.yBodyRot = 180.0F + turned;
        player.setYRot(180.0F + turned);
        player.setXRot(0.0F);
        player.yHeadRot = player.yHeadRotO = player.getYRot();
        graphics.enableScissor(x + 1, y + 1, x + MIRROR - 1, bottom - 1);
        float high = player.getBbHeight();
        InventoryScreen.renderEntityInInventory(graphics, x + MIRROR / 2.0F, (y + bottom) / 2.0F, (bottom - y) / (high * 1.25F), new Vector3f(0.0F, high / 2.0F, 0.0F),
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
        List<EquipmentSlot> worn = worn();
        for (int each = 0; each <= Closet.SLOTS.size(); each++) {
            int x = left() + CHOICES_X + each * (PIECE + 2);
            EquipmentSlot slot = each == 0 ? null : Closet.SLOTS.get(each - 1);
            boolean there = slot == null || worn.contains(slot);
            frame(graphics, x, y, PIECE, PIECE, there ? CELL : 0x60000000, there && (slot == null ? changing().size() == worn.size() && (chosen == null || worn.size() > 1) : slot == chosen), over == each);
            if (slot == null) {
                Component all = Component.translatable("screen.bleach.closet.all");
                graphics.drawCenteredString(font, all, x + PIECE / 2, y + 6, WHITE);
            } else if (there) {
                graphics.renderItem(player().getItemBySlot(slot), x + 2, y + 2);
            }
        }
        if (over > 0) {
            setTooltipForNextRenderPass(player().getItemBySlot(Closet.SLOTS.get(over - 1)).getHoverName());
        } else if (over == 0) {
            setTooltipForNextRenderPass(Component.translatable("screen.bleach.closet.all.tip"));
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

    private void colours(GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack shown = shown();
        ClothesLook look = Closet.look(shown);
        int now = switch (tab) {
            case CLOTH -> look.cloth();
            case EDGE -> look.edge();
            case PICTURE -> look.ink();
        };
        // The first shows the colour it would bring back.
        int own = switch (tab) {
            case CLOTH -> ClothesTextures.cloth(shown, look.withCloth(ClothesLook.OWN));
            case EDGE -> ClothesTextures.edge(shown, look.withEdge(ClothesLook.OWN));
            case PICTURE -> ClothesTextures.ink(shown, look.withInk(ClothesLook.OWN));
        };
        int over = colourAt(mouseX, mouseY), high = colourHigh();
        for (int each = 0; each < COLOURS.length; each++) {
            int x = left() + CHOICES_X + each % COLUMNS * PITCH, y = coloursY() + each / COLUMNS * high;
            frame(graphics, x, y, PITCH - 1, high - 1, 0xFF000000 | (each == 0 ? own : COLOURS[each]), COLOURS[each] == now, over == each);
            if (each == 0) {
                // A small arrow back, or the nearest to one: a brass corner.
                for (int row = 0; row < 5; row++) {
                    graphics.fill(x + 2, y + 2 + row, x + 7 - row, y + 3 + row, OWN_MARK);
                }
            }
        }
        if (over == 0) {
            setTooltipForNextRenderPass(Component.translatable(inks() ? "screen.bleach.closet.own.ink" : "screen.bleach.closet.own"));
        }
    }

    private static void frame(GuiGraphics graphics, int x, int y, int wide, int high, int colour, boolean chosen, boolean over) {
        graphics.fill(x, y, x + wide, y + high, chosen ? CHOSEN : over ? OVER : FRAME);
        int edge = chosen ? 2 : 1;
        graphics.fill(x + edge, y + edge, x + wide - edge, y + high - edge, colour);
    }
}
