package io.github.masteryoga1.bleach.entity;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

/** What the Fullbring of one of Xcution does all through a game, besides its arts ({@link XcutionArt}). One is made for each game. */
public abstract class XcutionStyle {
    /** What a blow does to one that is open to it. */
    private static final float OPEN = 1.5F;

    protected final XcutionMember member;
    /** Until when it is open to blows, and whether it can do nothing itself meanwhile. */
    private long openUntil;
    private boolean dazed;

    XcutionStyle(XcutionMember member) {
        this.member = member;
    }

    static XcutionStyle of(XcutionMember member) {
        return switch (member.person()) {
            case JACKIE -> new DirtyBoots(member);
            case GIRIKO -> new TimeTellsNoLies(member);
            case RIRUKA -> new Dollhouse(member);
            case YUKIO -> new InvadersMustDie(member);
            case MOE -> new JackpotKnuckle(member);
            case TSUKISHIMA -> new BookOfTheEnd(member);
            case GINJO -> new CrossOfScaffold(member);
        };
    }

    /** Each tick while the two fight. */
    void tick(ServerLevel level, Player foe) {
    }

    /** An art of its has landed. */
    void landed() {
    }

    /** From now on, for so many ticks, blows do more to it, and, dazed, it stands there and takes them. */
    protected void open(int ticks, boolean dazed) {
        openUntil = now() + ticks;
        this.dazed = dazed;
    }

    /** Whether a blow does more to it now than it would else. */
    public boolean open() {
        return now() < openUntil;
    }

    /** Whether it does nothing now, neither blows nor arts nor steps ({@link StandsStill}). */
    boolean still() {
        return dazed && open();
    }

    /** Whether nothing reaches it now. */
    boolean hidden() {
        return false;
    }

    /** What a blow of its foe's that would do this much does to it. */
    float taken(float harm) {
        return open() ? harm * OPEN : harm;
    }

    /** The same, for one to whom it matters what blow it is. */
    float taken(DamageSource source, float harm) {
        return taken(harm);
    }

    /** Its foe has struck this block of the stage. */
    public void touched(ServerLevel level, BlockPos at) {
    }

    /** The game is over, or was broken off: whatever its Fullbring made is gone. */
    void end() {
    }

    /** Its foe has struck it. */
    void struck() {
    }

    /** What stands by its name over its health. */
    MutableComponent named(Component name) {
        return name.copy();
    }

    /** What it says of this to its foe. */
    protected void say(String line) {
        if (member.foe() != null) {
            member.foe().sendSystemMessage(Component.translatable("chat.type.text", member.getDisplayName(),
                    Component.translatable("message.bleach.xcution." + member.person().key() + "." + line)));
        }
    }

    /** Shows this across its foe's screen for so many ticks. */
    protected void show(Component title, Component under, int ticks) {
        show(member.foe(), title, under, ticks);
    }

    /** Shows this across a player's screen for so many ticks. */
    public static void show(@Nullable Player to, Component title, Component under, int ticks) {
        if (to instanceof ServerPlayer soul) {
            soul.connection.send(new ClientboundSetTitlesAnimationPacket(0, ticks, 6));
            soul.connection.send(new ClientboundSetSubtitleTextPacket(under));
            soul.connection.send(new ClientboundSetTitleTextPacket(title));
        }
    }

    protected Component word(String line, Object... about) {
        return Component.translatable("message.bleach.xcution." + member.person().key() + "." + line, about);
    }

    protected long now() {
        return member.level().getGameTime();
    }

    /** Five marks in a row, so many of them full. */
    protected static String marks(int full) {
        return "●".repeat(Mth.clamp(full, 0, 5)) + "○".repeat(5 - Mth.clamp(full, 0, 5));
    }
}
