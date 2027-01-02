package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.RideBeast;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.ride.Ride;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.ride.RidePage;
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
import org.joml.Quaternionf;

/**
 * The page of the animals to ride, opened from the page of fun things or by {@code /rides}: a stall for each kind side by side,
 * with the player's own in it, or the shadow of one not met yet; and under them, of the one last clicked, its name to write
 * over, a button to whistle for it, how far it is to its next heart and what it can do. The server says how each is
 * ({@link RidePage}) and is asked again while the page is open.
 */
public final class RideScreen extends Screen {
    private static final int MAX_PANEL = 420, TITLE_Y = 8, TOP = 26, LINE = 10, GAP = 6;
    /** How far above the bottom the Back button's top edge is, as the other pages'. */
    private static final int BACK_TOP = 28, BUTTON = 20;
    /** The stalls' height, and in a window lower than that. */
    private static final int STALL = 104, LOW_STALL = 80, LOW = 260;
    /** What of a stall is for the name and the hearts. */
    private static final int PLATE = 25;
    /** How long an answer of the server's is there to read. */
    private static final int SAID_TICKS = 120;
    private static final int ASK_TICKS = 20;
    private static final int WHITE = 0xFFFFFF, GREY = 0xB0B0B0, TEXT = 0xD8D8D8, GOLD = 0xFFD27F, NOT = 0xFF8080;
    private static final int PLATE_FILL = 0xB0181820, OUT_FILL = 0xC0605018, HOVER_FILL = 0x28FFFFFF, EDGE = 0xFF3A3A48, CHOSEN_EDGE = 0xFFFFD27F;

    @Nullable
    private final Screen parent;
    /** What the server said last, or null until it has. */
    @Nullable
    private RidePage.Board board;
    private RideKind chosen = RideKind.BOAR;
    private boolean picked;
    private final Map<RideKind, RideBeast> pictures = new EnumMap<>(RideKind.class);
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

    public RideScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.rides"));
        this.parent = parent;
    }

    /** What the server says. Until something is clicked, the one that is out is shown, else the first there is. */
    public void update(RidePage.Board fresh) {
        board = fresh;
        fresh.said().ifPresent(why -> {
            said = why;
            saidTicks = SAID_TICKS;
        });
        // Nor while a name is being written: it would be another's.
        if (!picked && (name == null || !name.isFocused())) {
            chosen = fresh.out().or(() -> fresh.cards().stream().filter(card -> card.ride().isPresent()).map(RidePage.Card::kind).findFirst()).orElse(chosen);
        }
        show();
    }

    /** What the page shows, or null before the server has said (the smoke test reads it). */
    @Nullable
    public RidePage.Board board() {
        return board;
    }

    private RidePage.Card card(RideKind kind) {
        return board.cards().get(kind.ordinal());
    }

    private boolean isOut(RideKind kind) {
        return board.out().filter(kind::equals).isPresent();
    }

    /** Puts the chosen one's name in the box, unless it is being written, and on the button what it would do. */
    private void show() {
        if (board == null || press == null || name == null) {
            return;
        }
        Ride ride = card(chosen).ride().orElse(null);
        press.visible = name.visible = ride != null;
        press.setMessage(Component.translatable("message.bleach.ride.click." + (isOut(chosen) ? "home" : "call")));
        if (ride != null && name.getValue().equals(called) && !called.equals(ride.name())) {
            called = ride.name();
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

    private int stallHeight() {
        return height < LOW ? LOW_STALL : STALL;
    }

    private int stallWidth() {
        int many = RideKind.values().length;
        return (panelWidth() - GAP * (many - 1)) / many;
    }

    private int stallLeft(RideKind kind) {
        return left() + kind.ordinal() * (stallWidth() + GAP);
    }

    /** Where what is said of the chosen one begins. */
    private int underTop() {
        return TOP + stallHeight() + 6;
    }

    @Nullable
    private RideKind at(double x, double y) {
        if (board != null && y >= TOP && y < TOP + stallHeight()) {
            for (RideKind kind : RideKind.values()) {
                if (x >= stallLeft(kind) && x < stallLeft(kind) + stallWidth()) {
                    return kind;
                }
            }
        }
        return null;
    }

    // ---- The page ----

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).bounds(width / 2 - 100, height - BACK_TOP, 200, BUTTON).build(PageLook.Plate::new));
        int half = (panelWidth() - GAP) / 2;
        press = addRenderableWidget(Button.builder(Component.empty(), button -> press()).bounds(left() + panelWidth() - half, underTop(), half, BUTTON).build(PageLook.Plate::new));
        // What is being written outlasts a window of another size.
        String written = name == null ? "" : name.getValue();
        name = addRenderableWidget(new EditBox(font, left() + 1, underTop() + 1, half - 2, BUTTON - 2, Component.translatable("screen.bleach.pets.name")));
        name.setMaxLength(Ride.NAME_LENGTH);
        name.setValue(written);
        press.visible = name.visible = false;
        show();
        ask(RidePage.Act.LOOK, "");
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

    private void ask(RidePage.Act act, String words) {
        BleachNetwork.requestRideAct(act, chosen, words);
    }

    private void press() {
        if (board != null) {
            picked = true;
            said = null;
            saveName();
            ask(isOut(chosen) ? RidePage.Act.HOME : RidePage.Act.CALL, "");
        }
    }

    /** The button to whistle for the chosen one (the smoke test presses it). */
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
                ask(RidePage.Act.RENAME, written);
            }
        }
    }

    private void choose(RideKind kind) {
        saveName();
        setFocused(null);
        boolean again = chosen == kind;
        chosen = kind;
        picked = true;
        said = null;
        called = "";
        if (name != null) {
            name.setValue("");
        }
        show();
        // One's own says something as it is clicked again.
        boolean speaks = again && board != null && card(kind).ride().isPresent();
        Minecraft.getInstance().getSoundManager().play(speaks ? SimpleSoundInstance.forUI(kind.glad(), 1.0F, 0.6F) : SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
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
            ask(RidePage.Act.LOOK, "");
        }
        pictures.forEach((kind, beast) -> beast.tickPicture(kind == chosen && board != null && card(kind).ride().isPresent()));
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
            for (RideKind kind : RideKind.values()) {
                graphics.fillGradient(stallLeft(kind), TOP, stallLeft(kind) + stallWidth(), TOP + stallHeight(), 0xC0000000 | air(kind), 0xE0000000 | land(kind));
            }
        }
    }

    /** What is behind a kind, above and below. */
    private static int air(RideKind kind) {
        return switch (kind) {
            case BOAR -> 0x5C8A58;
            case EEL -> 0x8A7FB0;
            case RAY -> 0x4C86C8;
        };
    }

    private static int land(RideKind kind) {
        return switch (kind) {
            case BOAR -> 0x2C4426;
            case EEL -> 0xA89468;
            case RAY -> 0xA8CCE8;
        };
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        if (board == null) {
            return;
        }
        RideKind hovered = at(mouseX, mouseY);
        for (RidePage.Card card : board.cards()) {
            stall(graphics, card, card.kind() == hovered, mouseX, partialTick);
        }
        under(graphics, card(chosen));
    }

    private void stall(GuiGraphics graphics, RidePage.Card card, boolean hovered, int mouseX, float partialTick) {
        RideKind kind = card.kind();
        int x = stallLeft(kind), wide = stallWidth(), high = stallHeight(), plate = TOP + high - PLATE, middle = x + wide / 2;
        picture(graphics, card, middle, plate - (kind == RideKind.RAY ? 17 : 7), high - PLATE, Mth.clamp((middle - mouseX) * 0.004F, -0.5F, 0.5F), partialTick);
        graphics.pose().pushPose();
        // Over the picture.
        graphics.pose().translate(0.0F, 0.0F, 200.0F);
        graphics.fill(x, plate, x + wide, TOP + high, isOut(kind) ? OUT_FILL : PLATE_FILL);
        if (hovered) {
            graphics.fill(x, TOP, x + wide, TOP + high, HOVER_FILL);
        }
        Component title = card.ride().<Component>map(ride -> Component.literal(ride.name())).orElse(kind.title());
        int shown = Math.min(font.width(title), wide - 6);
        PageLook.fitted(graphics, font, title, middle - shown / 2, plate + 4, wide - 6, card.ride().isEmpty() ? GREY : isOut(kind) ? GOLD : WHITE);
        if (card.ride().isPresent()) {
            PetScreen.hearts(graphics, card.ride().get().hearts(), middle - Ride.MOST_HEARTS * 9 / 2, plate + 15);
        } else {
            Component not = Component.translatable("screen.bleach.pets.not_met");
            int room = Math.min(font.width(not), wide - 6);
            PageLook.fitted(graphics, font, not, middle - room / 2, plate + 14, wide - 6, GREY);
        }
        graphics.renderOutline(x, TOP, wide, high, kind == chosen ? CHOSEN_EDGE : EDGE);
        graphics.pose().popPose();
    }

    /** What there is to say of the chosen one. */
    private void under(GuiGraphics graphics, RidePage.Card card) {
        int x = left(), y = underTop(), wide = panelWidth();
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (said != null) {
            lines.addAll(font.split(said.copy().withColor(NOT), wide));
        }
        if (card.ride().isPresent()) {
            Ride ride = card.ride().get();
            y += BUTTON + 5;
            int[] between = ride.between();
            boolean best = between[1] == between[0];
            Component next = best ? Component.translatable("screen.bleach.rides.best") : Component.translatable("screen.bleach.rides.next", between[1] - ride.bond());
            int words = Math.min(font.width(next), wide * 2 / 3);
            PageLook.fitted(graphics, font, next, x, y, words, GOLD);
            PageLook.bar(graphics, x + words + 6, y + 2, wide - words - 7, 4, best ? 1.0F : (ride.bond() - between[0]) / (float) (between[1] - between[0]), 0xFFE8405A);
            y += LINE + 3;
            if (card.rests() > 0) {
                lines.addAll(font.split(Component.translatable("screen.bleach.rides.rests", card.rests()).withColor(GOLD), wide));
            }
            lines.addAll(font.split(card.kind().help(), wide));
            lines.addAll(font.split(Component.translatable("screen.bleach.rides.key", RideKeys.WHISTLE.getTranslatedKeyMessage()), wide));
            lines.addAll(font.split(Component.translatable("screen.bleach.rides.dye"), wide));
        } else {
            lines.addAll(font.split(Component.translatable("screen.bleach.pets.home", card.kind().home()), wide));
            lines.addAll(font.split(Component.translatable("screen.bleach.rides.find", card.kind().snack().getDescription()).withColor(GOLD), wide));
            lines.addAll(font.split(card.kind().help(), wide));
        }
        for (FormattedCharSequence line : lines) {
            if (y + LINE > bottom()) {
                break;
            }
            graphics.drawString(font, line, x, y, TEXT);
            y += LINE;
        }
    }

    /** One standing with its feet here, in this much room, turned so; a shadow of it where it was never met. */
    private void picture(GuiGraphics graphics, RidePage.Card card, int x, int feet, int room, float turn, float partialTick) {
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        RideBeast beast = pictures.computeIfAbsent(card.kind(), kind -> RideBeast.picture(minecraft.level, kind));
        beast.wear(card.ride().map(Ride::cloth).orElse(Ride.AS_IT_COMES));
        float scale = Math.min(room * 0.42F, stallWidth() * 0.27F) * (card.kind() == RideKind.BOAR ? 1.0F : card.kind() == RideKind.EEL ? 0.85F : 0.77F);
        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, feet, 100.0F);
        pose.scale(scale, scale, -scale);
        pose.mulPose(new Quaternionf().rotateZ(Mth.PI).rotateX(-0.3F).rotateY(Mth.PI - 0.75F + turn));
        graphics.flush();
        Lighting.setupForEntityInInventory();
        dispatcher.setRenderShadow(false);
        if (card.ride().isEmpty()) {
            RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 1.0F);
        }
        RenderSystem.runAsFancy(() -> dispatcher.render(beast, beast.pictureOffset(), 0.0, 0.0, 0.0F, partialTick, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT));
        graphics.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        dispatcher.setRenderShadow(true);
        pose.popPose();
        Lighting.setupFor3DItems();
    }

    // ---- Mouse and keys ----

    /** A left click on a stall chooses who is in it. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        RideKind at = button == 0 ? at(mouseX, mouseY) : null;
        if (at != null) {
            choose(at);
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
