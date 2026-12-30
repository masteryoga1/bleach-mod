package io.github.masteryoga1.bleach.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** One of Xcution does nothing at all for as long as its Fullbring has it so ({@link XcutionStyle#still}). */
final class StandsStill extends Goal {
    private final XcutionMember member;

    StandsStill(XcutionMember member) {
        this.member = member;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return member.style() != null && member.style().still();
    }

    @Override
    public void start() {
        member.getNavigation().stop();
    }
}
