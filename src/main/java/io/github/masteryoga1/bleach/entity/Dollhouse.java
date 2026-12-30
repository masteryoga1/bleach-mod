package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.soul.SafeLanding;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Riruka Dokugamine's Dollhouse: what she calls cute she can put in a box, and herself too. Twice in a game, with a third of
 * her health gone and with two, she hides in one of the four toy boxes on her stage. Hearts rise out of the right one: a soul
 * that strikes it has her out, dazed. Out of a wrong one springs something else. Left alone long enough she comes out by
 * herself, the better for it.
 */
public final class Dollhouse extends XcutionStyle {
    /** How long she stays in it, how long she is dazed once found, and how long the hint takes to come again. */
    private static final int HIDES_TICKS = 200, DAZED_TICKS = 80, HINT_TICKS = 10;
    /** What rest in her box gives her, of her health, and what a wrong one does, of a blow of hers. */
    private static final float RESTED = 0.08F;
    private static final double SPRUNG = 0.5;
    /** The shares of her health at which she hides. */
    private static final float[] HIDES_AT = {0.67F, 0.34F};

    private int hidden;
    /** The box she is in, from 0, or -1 for none, and since when; and the wrong ones already struck. */
    private int box = -1;
    private long since;
    private final Set<Integer> sprung = new HashSet<>();

    Dollhouse(XcutionMember riruka) {
        super(riruka);
    }

    /** Which of the four boxes she hides in, from 0, or -1. */
    public int box() {
        return box;
    }

    @Override
    boolean hidden() {
        return box >= 0;
    }

    @Override
    boolean still() {
        return hidden() || super.still();
    }

    @Override
    void tick(ServerLevel level, Player foe) {
        if (box >= 0) {
            Vec3 lid = lid(box);
            member.setPos(lid.subtract(0.0, 2.0, 0.0));
            member.setDeltaMovement(Vec3.ZERO);
            long age = now() - since;
            if (age % HINT_TICKS == 0) {
                // From one corner of the stage to the other is further than particles are sent else.
                if (foe instanceof ServerPlayer soul) {
                    level.sendParticles(soul, ParticleTypes.HEART, true, lid.x, lid.y + 0.9, lid.z, 5, 0.7, 0.6, 0.7, 0.0);
                }
            }
            if (age % 40 == 20) {
                level.playSound(null, lid.x, lid.y, lid.z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 3.0F, 1.6F);
            }
            if (age >= HIDES_TICKS) {
                member.setHealth(Math.min(member.getMaxHealth(), member.getHealth() + member.getMaxHealth() * RESTED));
                comeOut(level);
                say("rested");
            }
        } else if (hidden < HIDES_AT.length && member.stage() != null && !member.telling() && member.getHealth() <= member.getMaxHealth() * HIDES_AT[hidden]) {
            hidden++;
            hide(level, member.getRandom().nextInt(GameStage.BOXES));
        }
    }

    /** Into this box with her; public for the tests. */
    public void hide(ServerLevel level, int into) {
        level.sendParticles(ParticleTypes.POOF, member.getX(), member.getY() + 0.8, member.getZ(), 30, 0.3, 0.5, 0.3, 0.05);
        level.playSound(null, member.blockPosition(), SoundEvents.CHEST_CLOSE, SoundSource.PLAYERS, 1.2F, 1.4F);
        box = into;
        since = now();
        sprung.clear();
        member.setInvisible(true);
        member.noPhysics = true;
        show(word("hides").copy().withStyle(ChatFormatting.LIGHT_PURPLE), word("hides.under"), 60);
        say("hiding");
    }

    /** She is beside her box, on the side of the middle. */
    private void comeOut(ServerLevel level) {
        Vec3 lid = lid(box), middle = Vec3.atBottomCenterOf(member.stage().middle().above());
        Vec3 beside = lid.subtract(0.0, 3.0, 0.0).add(middle.subtract(lid).multiply(1.0, 0.0, 1.0).normalize().scale(3.6));
        Vec3 spot = SafeLanding.landingSpot(member, level, beside);
        box = -1;
        member.setInvisible(false);
        member.noPhysics = false;
        member.setPos(spot == null ? middle : spot);
        level.sendParticles(ParticleTypes.POOF, member.getX(), member.getY() + 0.8, member.getZ(), 30, 0.3, 0.5, 0.3, 0.05);
        level.playSound(null, member.blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 1.2F, 1.4F);
    }

    /** The middle of the top of this box. */
    private Vec3 lid(int of) {
        return Vec3.atBottomCenterOf(member.stage().middle().offset(GameStage.box(of)).above(4));
    }

    @Override
    public void touched(ServerLevel level, BlockPos at) {
        int struck = box < 0 ? -1 : GameStage.boxAt(at.subtract(member.stage().middle()));
        if (struck < 0) {
            return;
        }
        if (struck == box) {
            comeOut(level);
            open(DAZED_TICKS, true);
            say("found");
        } else if (sprung.add(struck) && member.foe() != null) {
            Vec3 lid = lid(struck), away = member.foe().position().subtract(lid).multiply(1.0, 0.0, 1.0).normalize();
            level.sendParticles(ParticleTypes.EXPLOSION, lid.x, lid.y, lid.z, 4, 0.5, 0.3, 0.5, 0.0);
            level.playSound(null, lid.x, lid.y, lid.z, SoundEvents.WITCH_CELEBRATE, SoundSource.PLAYERS, 1.5F, 1.3F);
            member.foe().hurt(BoutArts.source(member), (float) (member.getAttributeValue(Attributes.ATTACK_DAMAGE) * SPRUNG));
            BoutArt.push(member.foe(), away.scale(0.9).add(0.0, 0.4, 0.0));
            say("wrong");
        }
    }

    @Override
    void end() {
        if (box >= 0) {
            box = -1;
            member.setInvisible(false);
            member.noPhysics = false;
        }
    }
}
