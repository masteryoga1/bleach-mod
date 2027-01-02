package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.SpiritPet;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.pet.Pet;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.PetPage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/**
 * The Little Friends page, opened from the page of fun things or by {@code /pets}: the six kinds down the left, those not met yet as
 * shadows, and down the right the one last clicked, to look at and to tickle: how fond it is, how full, what it does, its name to
 * write over and a button to have it come along. The server says how each is ({@link PetPage}) and is asked again while the page is open.
 */
public final class PetScreen extends Screen {
    private static final int MAX_PANEL = 420, LEAST_LIST = 132, MOST_LIST = 180;
    private static final int TITLE_Y = 8, TOP = 26, LINE = 10;
    /** How high a kind's row stands, where there is room, and at the least. */
    private static final int ROW = 28, LOW_ROW = 24;
    /** How far above the bottom the Back button's top edge is, as the other pages'. */
    private static final int BACK_TOP = 28, BUTTON = 20;
    /** The picture's height, and the box of the name under it. */
    private static final int PICTURE = 62, SMALL_PICTURE = 46, NAME = 16;
    /** Where the window is this low and the details this narrow, the picture makes room for the words. */
    private static final int LOW = 260, NARROW = 200;
    /** How long an answer of the server's is there to read. */
    private static final int SAID_TICKS = 120;
    private static final int ASK_TICKS = 20;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, NOT = 0xFF8080;
    private static final int ROW_FILL = 0x38B0B0D0, ALONG_FILL = 0x70806020, HOVER_FILL = 0x40FFFFFF, CHOSEN_EDGE = 0xFFFFD27F, MEADOW = 0x50406848, MEADOW_LOW = 0x90203828;
    private static final int HEART = 0xFFE8405A, NO_HEART = 0xFF3A2A34, FOOD = 0xFFE0A040;
    /** A heart, seven pixels wide, row by row. */
    private static final String[] HEART_SHAPE = {".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."};

    @Nullable
    private final Screen parent;
    /** What the server said last, or null until it has. */
    @Nullable
    private PetPage.Board board;
    private PetKind chosen = PetKind.WISP;
    private boolean picked;
    private final Map<PetKind, SpiritPet> pictures = new EnumMap<>(PetKind.class);
    private int ticks;
    @Nullable
    private Button press;
    @Nullable
    private EditBox name;
    /** The chosen one's name as the server knows it. */
    private String called = "";
    /** Why what was asked for last could not be done, and how long that stands there. */
    @Nullable
    private Component said;
    private int saidTicks;

    public PetScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.pets"));
        this.parent = parent;
    }

    /** What the server says. Until something is clicked, the one that comes along is shown, else the first there is. */
    public void update(PetPage.Board fresh) {
        board = fresh;
        fresh.said().ifPresent(why -> {
            said = why;
            saidTicks = SAID_TICKS;
        });
        // Nor while a name is being written: it would be another's.
        if (!picked && (name == null || !name.isFocused())) {
            chosen = fresh.along().or(() -> fresh.cards().stream().filter(card -> card.pet().isPresent()).map(PetPage.Card::kind).findFirst()).orElse(chosen);
        }
        // One that wears another ribbon now is drawn anew.
        pictures.values().removeIf(picture -> picture.ribbon() != ribbon(card(picture.kind())));
        show();
    }

    /** What the page shows, or null before the server has said (the smoke test reads it). */
    @Nullable
    public PetPage.Board board() {
        return board;
    }

    private static int ribbon(PetPage.Card card) {
        return card.pet().map(Pet::ribbon).orElse(Pet.NO_RIBBON);
    }

    private PetPage.Card card(PetKind kind) {
        return board.cards().get(kind.ordinal());
    }

    /** Puts the chosen one's name in the box, unless it is being written, and on the button what it would do. */
    private void show() {
        if (board == null || press == null || name == null) {
            return;
        }
        Pet pet = card(chosen).pet().orElse(null);
        press.visible = name.visible = pet != null;
        press.setMessage(Component.translatable("message.bleach.pet.click." + (board.along().filter(chosen::equals).isPresent() ? "home" : "call")));
        if (pet != null && name.getValue().equals(called) && !called.equals(pet.name())) {
            called = pet.name();
            name.setValue(called);
        }
    }

    // ---- Where things are ----

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int bottom() {
        return height - BACK_TOP - 6;
    }

    private int listWidth() {
        return Mth.clamp(panelWidth() * 2 / 5, LEAST_LIST, MOST_LIST);
    }

    private int detailsLeft() {
        return left() + listWidth() + 8;
    }

    private int detailsWidth() {
        return left() + panelWidth() - detailsLeft();
    }

    private int rowHeight() {
        return Mth.clamp((bottom() - TOP) / PetKind.values().length, LOW_ROW, ROW);
    }

    @Nullable
    private PetKind at(double x, double y) {
        int index = (int) Math.floor((y - TOP) / rowHeight());
        return board == null || x < left() || x >= left() + listWidth() || index < 0 || index >= board.cards().size() ? null : board.cards().get(index).kind();
    }

    private int pictureHeight() {
        return height < LOW && detailsWidth() < NARROW ? SMALL_PICTURE : PICTURE;
    }

    private boolean onPicture(double x, double y) {
        return x >= detailsLeft() && x < detailsLeft() + detailsWidth() && y >= TOP && y < TOP + pictureHeight();
    }

    // ---- The page ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - BACK_TOP, 200, BUTTON).build(PageLook.Plate::new));
        press = addRenderableWidget(Button.builder(Component.empty(), button -> press()).bounds(detailsLeft(), bottom() - BUTTON, detailsWidth(), BUTTON).build(PageLook.Plate::new));
        // What is being written outlasts a window of another size.
        String written = name == null ? "" : name.getValue();
        name = addRenderableWidget(new EditBox(font, detailsLeft(), TOP + pictureHeight() + 3, detailsWidth(), NAME, Component.translatable("screen.bleach.pets.name")));
        name.setMaxLength(Pet.NAME_LENGTH);
        name.setValue(written);
        press.visible = name.visible = false;
        show();
        ask(PetPage.Act.LOOK, "");
    }

    /** Whoever is writing goes on writing in a window of another size. */
    @Override
    protected void repositionElements() {
        boolean writing = name != null && name.isFocused();
        super.repositionElements();
        if (writing && name.visible) {
            setFocused(name);
        }
    }

    private void ask(PetPage.Act act, String words) {
        BleachNetwork.requestPetAct(act, chosen, words);
    }

    private void press() {
        if (board != null) {
            picked = true;
            said = null;
            saveName();
            ask(board.along().filter(chosen::equals).isPresent() ? PetPage.Act.HOME : PetPage.Act.CALL, "");
        }
    }

    /** The button to have the chosen one come along (the smoke test presses it). */
    @Nullable
    public Button callButton() {
        return press;
    }

    /** Sends the name in the box where it is a new one; an empty box goes back to the old. */
    private void saveName() {
        if (name != null && name.visible && !name.getValue().equals(called)) {
            String written = name.getValue().strip();
            if (written.isEmpty()) {
                name.setValue(called);
            } else {
                called = name.getValue();
                ask(PetPage.Act.RENAME, written);
            }
        }
    }

    private void choose(PetKind kind) {
        saveName();
        setFocused(null);
        chosen = kind;
        picked = true;
        said = null;
        called = "";
        if (name != null) {
            name.setValue("");
        }
        show();
        click();
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Back to the page it came from, by the button or Escape. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    /** A name that was typed is kept, however the page was left: a game that begins shuts it as well. */
    @Override
    public void removed() {
        if (minecraft != null && minecraft.getConnection() != null) {
            saveName();
        }
    }

    @Override
    public void tick() {
        ticks++;
        if (saidTicks > 0 && --saidTicks == 0) {
            said = null;
        }
        if (name != null && !name.isFocused()) {
            // However the box was left, what is in it counts.
            saveName();
        }
        if (ticks % ASK_TICKS == 0) {
            ask(PetPage.Act.LOOK, "");
        }
        pictures.values().forEach(SpiritPet::tickPicture);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, TITLE_Y - 6, left() + panelWidth() + 7, height - BACK_TOP - 2);
        if (board != null) {
            graphics.fillGradient(detailsLeft(), TOP, detailsLeft() + detailsWidth(), TOP + pictureHeight(), MEADOW, MEADOW_LOW);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        if (board == null) {
            return;
        }
        PetKind hovered = at(mouseX, mouseY);
        for (PetPage.Card card : board.cards()) {
            row(graphics, card, TOP + card.kind().ordinal() * rowHeight(), card.kind() == hovered, partialTick);
        }
        details(graphics, card(chosen), mouseX, mouseY, partialTick);
    }

    private void row(GuiGraphics graphics, PetPage.Card card, int y, boolean hovered, float partialTick) {
        int left = left(), wide = listWidth(), high = rowHeight(), up = (ROW - high) / 2;
        boolean along = board.along().filter(card.kind()::equals).isPresent();
        graphics.fill(left, y, left + wide, y + high - 2, along ? ALONG_FILL : ROW_FILL);
        if (hovered) {
            graphics.fill(left, y, left + wide, y + high - 2, HOVER_FILL);
        }
        picture(graphics, card, left + 14, y + high - 4, 20, 25.0F, 0.0F, partialTick);
        int x = left + 29, room = wide - 33;
        if (card.pet().isPresent()) {
            Pet pet = card.pet().get();
            PageLook.fitted(graphics, font, Component.literal(pet.name()), x, y + 4 - up, room, along ? GOLD : WHITE);
            hearts(graphics, pet.hearts(), x, y + 16 - up);
            if (card.fullness() <= 0.0F) {
                graphics.renderItem(new ItemStack(card.kind().snack()), left + wide - 19, y + 5 - up);
            }
        } else {
            PageLook.fitted(graphics, font, card.kind().title(), x, y + 4 - up, room, GREY);
            PageLook.fitted(graphics, font, Component.translatable("screen.bleach.pets.not_met"), x, y + 15 - up, room, GREY);
        }
        if (card.kind() == chosen) {
            graphics.renderOutline(left, y, wide, high - 2, CHOSEN_EDGE);
        }
    }

    private void details(GuiGraphics graphics, PetPage.Card card, int mouseX, int mouseY, float partialTick) {
        int x = detailsLeft(), wide = detailsWidth(), middle = x + wide / 2;
        float yaw = Mth.clamp((middle - mouseX) * 0.5F, -50.0F, 50.0F), pitch = Mth.clamp((mouseY - TOP - 35) * 0.4F, -30.0F, 30.0F);
        int high = pictureHeight();
        picture(graphics, card, middle, TOP + high - (card.kind() == PetKind.WISP ? 2 : 10), 46 * high / PICTURE, yaw, pitch, partialTick);
        int y = TOP + high + 3;
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (card.pet().isPresent()) {
            Pet pet = card.pet().get();
            y += NAME + 5;
            // Its hearts, and how near the next is; its belly, and what goes in it.
            hearts(graphics, pet.hearts(), x, y);
            int[] between = pet.between();
            int from = x + Pet.MOST_HEARTS * 9 + 5, bar = x + wide - 1 - from;
            PageLook.bar(graphics, from, y + 1, bar, 4, between[1] == between[0] ? 1.0F : (pet.bond() - between[0]) / (float) (between[1] - between[0]), HEART);
            y += 11;
            graphics.pose().pushPose();
            graphics.pose().translate(x, y - 1.0F, 0.0F);
            graphics.pose().scale(0.6F, 0.6F, 1.0F);
            graphics.renderItem(new ItemStack(card.kind().snack()), 0, 0);
            graphics.pose().popPose();
            PageLook.bar(graphics, x + 14, y + 2, wide - 15, 4, card.fullness(), FOOD);
            y += 13;
            if (card.fullness() <= 0.0F) {
                lines.addAll(font.split(Component.translatable("screen.bleach.pets.hungry", card.kind().snack().getDescription()).withColor(GOLD), wide));
            }
            lines.addAll(font.split(pet.hearts() < 2 ? Component.translatable("screen.bleach.pets.stranger") : card.kind().help(), wide));
        } else {
            y += 3;
            graphics.drawString(font, card.kind().title(), x, y, PageLook.TITLE);
            y += LINE + 3;
            lines.addAll(font.split(Component.translatable("screen.bleach.pets.home", card.kind().home()), wide));
            lines.addAll(font.split((card.kind().roams() ? Component.translatable("screen.bleach.pets.loves", card.kind().snack().getDescription()) : Component.translatable("screen.bleach.pets.tale")).withColor(GOLD), wide));
        }
        if (said != null) {
            lines.addAll(0, font.split(said.copy().withColor(NOT), wide));
        }
        int foot = card.pet().isPresent() ? bottom() - BUTTON - 2 : bottom();
        for (FormattedCharSequence line : lines) {
            if (y + LINE > foot) {
                break;
            }
            graphics.drawString(font, line, x, y, TEXT);
            y += LINE;
        }
    }

    /** A friend's hearts, so many of them full. */
    static void hearts(GuiGraphics graphics, int full, int x, int y) {
        for (int heart = 0; heart < Pet.MOST_HEARTS; heart++) {
            for (int down = 0; down < HEART_SHAPE.length; down++) {
                for (int over = 0; over < HEART_SHAPE[down].length(); over++) {
                    if (HEART_SHAPE[down].charAt(over) == '#') {
                        int at = x + heart * 9 + over;
                        graphics.fill(at, y + down, at + 1, y + down + 1, heart < full ? down == 1 && over == 1 ? 0xFFFFC0CC : HEART : NO_HEART);
                    }
                }
            }
        }
    }

    /** One standing with its feet here, this large, turned and tilted so; a shadow of it where it was never met. */
    private void picture(GuiGraphics graphics, PetPage.Card card, int x, int feet, int scale, float yaw, float pitch, float partialTick) {
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        SpiritPet pet = pictures.computeIfAbsent(card.kind(), kind -> SpiritPet.picture(minecraft.level, kind, ribbon(card)));
        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, feet, 60.0F);
        pose.scale(scale, scale, -scale);
        pose.mulPose(new Quaternionf().rotateZ(Mth.PI).rotateX(pitch * 0.3F * Mth.DEG_TO_RAD));
        graphics.flush();
        Lighting.setupForEntityInInventory();
        dispatcher.setRenderShadow(false);
        if (card.pet().isEmpty()) {
            RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 1.0F);
        }
        pet.lookAs(180.0F + yaw, yaw * 0.6F, pitch);
        RenderSystem.runAsFancy(() -> dispatcher.render(pet, 0.0, 0.0, 0.0, 0.0F, partialTick, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT));
        graphics.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        dispatcher.setRenderShadow(true);
        pose.popPose();
        Lighting.setupFor3DItems();
    }

    // ---- Mouse and keys ----

    /** A left click on a kind chooses it, and one on its picture tickles it. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        PetKind at = button == 0 ? at(mouseX, mouseY) : null;
        if (at != null) {
            choose(at);
            return true;
        }
        if (button == 0 && board != null && onPicture(mouseX, mouseY) && card(chosen).pet().isPresent()) {
            SpiritPet picture = pictures.get(chosen);
            if (picture != null && picture.trick == 0) {
                picture.trick = SpiritPet.TRICK_TICKS;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(chosen.happy(), chosen.pitch(), 0.6F));
            }
            return true;
        }
        boolean taken = super.mouseClicked(mouseX, mouseY, button);
        if (name != null && !name.isFocused()) {
            saveName();
        }
        return taken;
    }

    /** Enter in the box gives the name; while one is written there, no key does anything else but Escape. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (name != null && name.isFocused() && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER)) {
            saveName();
            setFocused(null);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
