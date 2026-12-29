package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Yylfordt Granz, Arrancar 15, of Grimmjow's Fracción and Szayelaporro's elder brother: long fair hair, a horned piece of a
 * mask, and everybody is "brother" to him. He cuts, and lunges. Released, Del Toro, he is a bull: he runs at his foe, turns
 * and runs at it again, and tosses who stands close on his horns.
 */
public class Yylfordt extends Raider {
    public static final Art TAJO = new Art("tajo", true, false, 14, 8, 3, 0.0, 3.6, 6.0F),
            ESTOQUE = new Art("estoque", true, false, 15, 12, 6, 2.5, 9.0, 7.0F),
            EMBESTIDA = new Art("embestida", false, true, 20, 44, 7, 3.0, 16.0, 8.0F),
            CORNADA = new Art("cornada", false, true, 14, 8, 4, 0.0, 3.8, 8.0F);
    private static final List<Art> ARTS = List.of(EMBESTIDA, CORNADA, ESTOQUE, TAJO);
    public static final Row ROW = row("yylfordt", 15, 950.0F, BossEvent.BossBarColor.WHITE, "del_toro", 0xE8D9A8);
    /** How long each of his runs is, when the second begins, and how long before it his aim is fixed, in ticks. */
    public static final int RUNS = 14, TURNS = 28, FIXED = 7;

    public Yylfordt(EntityType<? extends Yylfordt> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art.sealed() ? SoundEvents.ARMOR_EQUIP_IRON.value() : SoundEvents.RAVAGER_AMBIENT, getSoundSource(),
                    1.2F, 0.8F, false);
        }
        if (art == EMBESTIDA) {
            paws(server, ticks);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        LivingEntity foe = getTarget();
        if (art == TAJO) {
            cuts(server, art, ticks, way, 4.1, 90.0F, 0.6F, 0.9F);
        } else if (art == ESTOQUE && ticks < 8) {
            rushes(server, art, way, 0.9, 2.8, 0.8F, 0.0);
        } else if (art == CORNADA && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.RAVAGER_ATTACK, getSoundSource(), 1.5F, 0.9F, false);
            toss(sweep(server, art, BLOW, flat(way), 4.3, 80.0F, 0.5F), 0.85);
        } else if (art == EMBESTIDA && ticks % TURNS < RUNS) {
            if (ticks == TURNS) {
                harmed().clear();
            }
            if (ticks % TURNS == 0) {
                SpiritSenses.play(this, SoundEvents.RAVAGER_ROAR, getSoundSource(), 1.0F, 1.2F, false);
            }
            rushes(server, art, way, 1.1, 3.0, 1.6F, 0.4);
        } else if (art == EMBESTIDA && ticks < TURNS) { // He turns about, and looks at where it is now.
            if (foe != null && ticks <= TURNS - FIXED) {
                reaim(foe.getBoundingBox().getCenter().subtract(chest()));
            }
            paws(server, ticks);
        }
    }

    /** One hoof scrapes the ground. */
    private void paws(ServerLevel server, int ticks) {
        if (ticks % 5 == 0) {
            SpiritSenses.play(this, SoundEvents.RAVAGER_STEP, getSoundSource(), 1.0F, 1.2F, false);
            Vec3 at = position().subtract(flat(getForward()).scale(0.5));
            SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()),
                    at.x, at.y + 0.1, at.z, 8, 0.2, 0.05, 0.2, 0.1);
        }
    }
}
