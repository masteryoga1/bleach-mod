package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.squad.FlagStyle;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import io.github.masteryoga1.bleach.squad.SquadLook;
import io.github.masteryoga1.bleach.squad.SquadPage;
import io.github.masteryoga1.bleach.squad.SquadPage.Act;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.lwjgl.glfw.GLFW;

/**
 * The page of a player's squad: its flag on a pole, its name, and who is in it. Who has made none yet is shown one made by chance, to take as it is or to change; and who
 * goes with a friend's sees that one, and its own on a second press. Opened from the page of fun things, from the Friends page and by {@code /squad}.
 */
public final class SquadScreen extends Screen {
    private static final int MAX_PANEL = 340, TITLE_Y = 9, TOP = 24, FOOT = 28, BUTTON = 20, GAP = 3, LINE = 10, FACE = 8, MEMBER = 11, ROWS = 4;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, GOLD = 0xFFD27F, GREEN = 0x7FCF6F, POLE = 0xFF8A6238, POLE_LIT = 0xFFB98A55, KNOB = 0xFFE8C45C;
    private static final int ASK_TICKS = 20;
    /** How long what the server said stays, in milliseconds. */
    private static final long SAID = 6_000L;

    @Nullable
    private final Screen parent;
    private final RandomSource random = RandomSource.create();
    /** What a player who has no squad yet is offered. */
    private SquadLook draft = SquadLook.surprise(random);
    /** Null until the server has said. */
    @Nullable
    private SquadPage.Board board;
    /** Whether the player's own is seen while it goes with a friend's. */
    private boolean own;
    /** The name that stood in the box at first. */
    private String called = "";
    private long saidAt;
    private int ticks;
    @Nullable
    private EditBox name;
    @Nullable
    private Button named, cheer, paint, friends;

    public SquadScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.bleach.squad"));
        this.parent = parent;
    }

    SquadScreen(@Nullable Screen parent, SquadPage.Board board) {
        this(parent);
        this.board = board;
    }

    /** What the server says the page holds now. */
    public void update(SquadPage.Board fresh) {
        boolean same = board != null && board.flies().equals(fresh.flies()) && board.own().equals(fresh.own()) && board.members().equals(fresh.members());
        if (fresh.said().isPresent()) {
            saidAt = Util.getMillis();
        }
        // A mere look takes nothing away that is still being read.
        board = fresh.said().isPresent() || board == null ? fresh : new SquadPage.Board(fresh.flies(), fresh.own(), fresh.members(), board.said());
        if (!same && minecraft != null && minecraft.screen == this) {
            rebuildWidgets();
        }
    }

    /** What the page holds, or null before the server has said (the smoke test reads it). */
    @Nullable
    public SquadPage.Board board() {
        return board;
    }

    /** Whether the player's own squad is what is seen. */
    private boolean mine() {
        return own || board == null || board.flies().isEmpty() || minecraft != null && minecraft.player != null && board.flies().get().owner().equals(minecraft.player.getUUID());
    }

    /** Whether there is a squad there, and not a mere offer. */
    private boolean made() {
        return board != null && (mine() ? board.own().isPresent() : board.flies().isPresent());
    }

    /** What is seen. */
    private SquadLook look() {
        return board == null ? draft : mine() ? board.own().orElse(draft) : board.flies().map(Squad::look).orElse(draft);
    }

    /** How its flag is done up. One that rests is seen plain. */
    private FlagStyle style() {
        return board == null || board.flies().isEmpty() || mine() && !flies() ? FlagStyle.PLAIN : board.flies().get().style();
    }

    // ---- Where things are ----

    private int panelWidth() {
        return Math.min(width - 16, MAX_PANEL);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    /** How large a dot of the flag is. */
    private int dot() {
        return height >= 300 ? 5 : 4;
    }

    private int flagLeft() {
        return left() + 8;
    }

    private int flagWidth() {
        return SquadFlag.WIDE * dot();
    }

    private int flagBottom() {
        return TOP + 5 + SquadFlag.HIGH * dot();
    }

    private int buttonsLeft() {
        return flagLeft() + flagWidth() + 12;
    }

    private int buttonsWidth() {
        return left() + panelWidth() - buttonsLeft();
    }

    private int membersTop() {
        return Math.max(flagBottom() + 32, TOP + ROWS * (BUTTON + GAP)) + 4;
    }

    // ---- The page ----

    @Override
    protected void init() {
        name = null;
        named = cheer = paint = friends = null;
        boolean mine = mine(), made = made();
        int row = 0;
        if (board != null && mine) {
            name = addRenderableWidget(new EditBox(font, flagLeft() - 3, flagBottom() + 7, flagWidth() + 6, 18, Component.translatable("screen.bleach.squad.name")));
            name.setMaxLength(SwordNames.LONGEST);
            name.setFilter(words -> words.chars().allMatch(sign -> SwordNames.may((char) sign)));
            called = look().name();
            name.setValue(called);
            name.setResponder(words -> typed());
            if (!made) {
                button(row++, "make", GOLD, this::make);
            }
            paint = button(row++, "paint", WHITE, this::paint);
            if (!made) {
                button(row++, "surprise", WHITE, () -> {
                    // A name of the player's own stays.
                    SquadLook other = SquadLook.surprise(random);
                    draft = typedName().equals(called) ? other : new SquadLook(typedName(), other.flag());
                    name = null;
                    rebuildWidgets();
                });
            }
        }
        if (board != null && board.flies().isPresent() && (!mine || flies())) {
            cheer = button(row++, "cheer", GREEN, () -> BleachNetwork.requestSquadAct(Act.CHEER));
        }
        if (board != null && board.flies().isPresent() && (!mine || made)) {
            Button badges = button(row, "badges", WHITE, () -> minecraft.setScreen(new BadgeScreen(this)));
            if (!mine || flies()) {
                // The stars of the squad the player goes with share the row.
                int half = (buttonsWidth() - GAP) / 2;
                badges.setWidth(half);
                Button extras = button(row, "extras", GOLD, () -> minecraft.setScreen(new StyleScreen(this)));
                extras.setRectangle(half, BUTTON, buttonsLeft() + buttonsWidth() - half, extras.getY());
                extras.setMessage(Component.translatable("screen.bleach.squad.extras", board.flies().get().stars()));
            }
            row++;
        }
        if (board != null && board.flies().isPresent() && !flies()) {
            button(row++, own ? "theirs" : board.own().isPresent() ? "own" : "own.new", WHITE, () -> {
                keepName();
                name = null;
                own = !own;
                rebuildWidgets();
            });
        }
        if (board != null && made && row < ROWS) {
            friends = button(row, "friends", WHITE, () -> {
                if (parent instanceof FriendsScreen) {
                    onClose();
                } else {
                    minecraft.setScreen(new FriendsScreen(this));
                }
            });
        }
        if (mine && made) {
            // In the same place as the way to the friends, as long as there is a new name.
            named = button(row, "named", GOLD, this::keepName);
            typed();
        }
        addRenderableWidget(Button.builder(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> onClose())
                .bounds(width / 2 - 100, height - FOOT, 200, BUTTON).build(PageLook.Plate::new));
        if (board == null) {
            BleachNetwork.requestSquadAct(Act.LOOK);
        }
    }

    /** Whether the player goes with its own squad. */
    private boolean flies() {
        return board != null && board.flies().isPresent() && minecraft.player != null && board.flies().get().owner().equals(minecraft.player.getUUID());
    }

    private Button button(int row, String word, int colour, Runnable does) {
        Button button = addRenderableWidget(Button.builder(Component.translatable("screen.bleach.squad." + word), pressed -> does.run())
                .bounds(buttonsLeft(), TOP + row * (BUTTON + GAP), buttonsWidth(), BUTTON).build(PageLook.Plate::new));
        button.setFGColor(colour);
        return button;
    }

    private String typedName() {
        return name == null ? look().name() : SwordNames.clean(name.getValue(), look().name());
    }

    /** The button that keeps a new name is there only while there is one. */
    private void typed() {
        if (named != null) {
            named.visible = !typedName().equals(look().name());
            if (friends != null) {
                friends.visible = !named.visible;
            }
        }
    }

    /** Has the squad called what is written in the box, if that is something new. */
    private void keepName() {
        if (name != null && made() && mine() && !typedName().equals(look().name())) {
            BleachNetwork.requestSquadMade(new SquadLook(typedName(), look().flag()));
        }
    }

    /** Makes the squad that is offered. (The smoke test presses it.) */
    public void make() {
        draft = new SquadLook(typedName(), draft.flag());
        BleachNetwork.requestSquadMade(draft);
    }

    /** Opens the page to paint the flag on. (The smoke test presses it.) */
    public void paint() {
        keepName();
        if (!made()) {
            draft = new SquadLook(typedName(), draft.flag());
        }
        minecraft.setScreen(new FlagScreen(this, new SquadLook(typedName(), look().flag())));
    }

    /** What was painted is the squad's flag from now on. Whoever paints one while there is no squad yet has made it by that, so that no painting is ever lost. */
    void painted(SquadFlag flag) {
        draft = new SquadLook(typedName(), flag);
        BleachNetwork.requestSquadMade(draft);
    }

    @Override
    public void tick() {
        if (++ticks % ASK_TICKS == 0) {
            BleachNetwork.requestSquadAct(Act.LOOK);
        }
    }

    /** What was typed stays, and whoever is writing goes on writing, in a window of another size and after the server has said something new. */
    @Override
    protected void rebuildWidgets() {
        boolean writes = name != null && name.isFocused();
        String typed = name == null || !writes && name.getValue().equals(called) ? null : name.getValue();
        super.rebuildWidgets();
        if (typed != null && name != null) {
            name.setValue(typed);
            if (writes) {
                setFocused(name);
            }
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && name != null && name.isFocused()) {
            if (made()) {
                keepName();
            } else {
                make();
            }
            setFocused(null);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Back to the page it came from, by the button or Escape. */
    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    /** A name that was typed is kept, however the page was left. */
    @Override
    public void removed() {
        if (minecraft.getConnection() != null) {
            keepName();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PageLook.sheet(graphics, left() - 7, 3, left() + panelWidth() + 7, height - FOOT - 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        PageLook.title(graphics, font, title, width / 2, TITLE_Y, panelWidth() / 2);
        if (board == null) {
            return;
        }
        int x = flagLeft(), top = TOP + 2, foot = flagBottom() + 4;
        FlagStyle style = style();
        // The pole is clear of a gold edge.
        int pole = FlagTextures.isFramed(style) ? x - dot() : x;
        graphics.fill(pole - 4, top, pole - 1, foot, POLE);
        graphics.fill(pole - 4, top, pole - 3, foot, POLE_LIT);
        String[] rows = style.top().rows();
        if (rows.length == 0) {
            graphics.fill(pole - 5, top - 2, pole, top + 2, KNOB);
        }
        for (int dot = 0; dot < rows.length * 7; dot++) {
            if (rows[dot / 7].length() > dot % 7 && rows[dot / 7].charAt(dot % 7) == '#') {
                int dotX = pole - 3 + (dot % 7) * 2 - rows[dot / 7].length(), dotY = top + 2 + (dot / 7 - rows.length) * 2;
                graphics.fill(dotX, dotY, dotX + 2, dotY + 2, KNOB);
            }
        }
        FlagTextures.draw(graphics, look().flag(), style, x, TOP + 5, dot());
        if (!FlagTextures.isFramed(style)) {
            graphics.renderOutline(x - 1, TOP + 4, flagWidth() + 2, flagBottom() - TOP - 3, 0xFF14141A);
        }
        if (!mine()) {
            PageLook.fitted(graphics, font, Component.literal(look().name()), x, flagBottom() + 8, flagWidth(), GOLD);
            board.flies().ifPresent(flies -> PageLook.fitted(graphics, font, Component.translatable("screen.bleach.squad.by", flies.by()), x, flagBottom() + 19, flagWidth(), GREY));
        }
        members(graphics, words(graphics));
    }

    /** What there is to say: of what was just done, and else of how this squad stands. Returns where it ends. */
    private int words(GuiGraphics graphics) {
        boolean said = board.said().isPresent() && Util.getMillis() - saidAt < SAID;
        Component words = said ? board.said().get() : Component.translatable("screen.bleach.squad.why." + (!made() ? board.members().size() > 1 && board.flies().isEmpty() ? "team" : "none"
                : !mine() ? "theirs" : own && !flies() ? "rests" : board.members().size() > 1 ? "ours" : "alone"));
        int y = membersTop();
        for (FormattedCharSequence line : font.split(words, panelWidth())) {
            graphics.drawString(font, line, left(), y, said ? GOLD : GREY);
            y += LINE;
        }
        return y;
    }

    /** Who is in it, in as many columns as there is need for. */
    private void members(GuiGraphics graphics, int from) {
        if (board.flies().isEmpty() || own && !flies()) {
            return;
        }
        List<SquadPage.Member> members = board.members();
        PageLook.heading(graphics, font, Component.translatable("screen.bleach.squad.who"), left(), from + 3, panelWidth(), PageLook.TITLE);
        int top = from + 15, rows = Math.max(1, (height - FOOT - 5 - top) / MEMBER), columns = Mth.clamp(Mth.positiveCeilDiv(members.size(), rows), 2, 4), wide = panelWidth() / columns;
        for (int index = 0; index < Math.min(members.size(), rows * columns); index++) {
            SquadPage.Member member = members.get(index);
            int x = left() + index / rows * wide, y = top + index % rows * MEMBER;
            PlayerInfo info = Optional.ofNullable(minecraft.getConnection()).map(connection -> connection.getPlayerInfo(member.soul())).orElse(null);
            if (info != null) {
                PlayerFaceRenderer.draw(graphics, info.getSkin(), x, y, FACE);
            }
            PageLook.fitted(graphics, font, Component.literal(member.name()), x + FACE + 4, y, wide - FACE - 8, member.here() ? GREEN : GREY);
        }
    }
}
