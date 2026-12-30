package io.github.masteryoga1.bleach.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** What the Fullbring of one of Xcution does all through a game, besides its arts ({@link XcutionArt}). One is made for each game. */
public class XcutionStyle {
    protected final XcutionMember member;

    XcutionStyle(XcutionMember member) {
        this.member = member;
    }

    static XcutionStyle of(XcutionMember member) {
        return switch (member.person()) {
            case JACKIE -> new DirtyBoots(member);
            case GIRIKO -> new TimeTellsNoLies(member);
            default -> new XcutionStyle(member);
        };
    }

    /** Each tick while the two fight. */
    void tick(ServerLevel level, Player foe) {
    }

    /** An art of its has landed. */
    void landed() {
    }

    /** What a blow of its foe's that would do this much does to it. */
    float taken(float harm) {
        return harm;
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

    protected long now() {
        return member.level().getGameTime();
    }

    /** Five marks in a row, so many of them full. */
    protected static String marks(int full) {
        return "●".repeat(Mth.clamp(full, 0, 5)) + "○".repeat(5 - Mth.clamp(full, 0, 5));
    }
}
