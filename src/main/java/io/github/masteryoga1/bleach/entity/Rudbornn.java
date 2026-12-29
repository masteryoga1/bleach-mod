package io.github.masteryoga1.bleach.entity;

import java.util.List;
import java.util.UUID;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.SpawnSpots;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import javax.annotation.Nullable;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Rudbornn Chelute, Arrancar 61, who leads the Exequias, Las Noches' executioners, a bull's skull over his whole head. He serves no
 * Espada and has no ground: he goes after whoever was handed to him ({@code soul/Exequias}), wherever that is, with his
 * {@link Calavera}s before him. He cuts and lunges. Released, Árbol, a tree of skulls grows out of his back: its branches
 * sweep all about him, and burst out of the ground one after another towards his foe; and he shakes more soldiers out of it,
 * unless frost has hold of it.
 */
public class Rudbornn extends Fraccion {
    public static final Art CORTE = new Art("corte", true, false, 14, 7, 3, 0.0, 3.4, 6.0F),
            ESTOCADA = new Art("estocada", true, false, 14, 10, 5, 2.0, 7.0, 7.0F),
            COSECHA = new Art("cosecha", false, true, 24, 10, 14, 0.0, 14.0, 3.0F),
            RAMAZO = new Art("ramazo", false, true, 18, 8, 5, 0.0, 4.2, 7.0F),
            RAMAS = new Art("ramas", false, true, 18, 22, 6, 2.0, 11.0, 7.0F);
    private static final List<Art> ARTS = List.of(COSECHA, RAMAZO, RAMAS, ESTOCADA, CORTE);
    public static final Row ROW = row("rudbornn", 61, 1000.0F, BleachConfig.RUDBORNN_HEALTH, BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarColor.GREEN, EspadaGround.SEXTA, "arbol", 0xC8BFA6);
    /** How many soldiers he comes with, how many a harvest shakes out, and with how many standing he shakes out no more. */
    public static final int COMES_WITH = 4, HARVEST = 3, MOST = 6;
    /** The branches out of the ground: from one to the next, in ticks and in blocks, how many, and how far about each strikes. */
    public static final int EVERY = 5;
    public static final double APART = 2.4, ABOUT = 1.5;
    private static final int BRANCHES = 4;

    /** The soul he was sent for, fair game whatever it is. Server side. */
    @Nullable
    private UUID quarry;
    /** The way his branches go, laid as they burst from the first. Server side. */
    private Vec3 row = Vec3.ZERO;

    public Rudbornn(EntityType<? extends Rudbornn> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected double size() {
        return 1.08;
    }

    /** Beside nobody. */
    @Override
    protected Vec3 place() {
        return Vec3.ZERO;
    }

    @Override
    protected String milestone() {
        return Milestones.EXEQUIAS;
    }

    /** Las Noches' law goes everywhere in it: no ground binds him. */
    @Override
    protected boolean roams() {
        return true;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    // ---- Whom he comes for ----

    /** Tells this soul what he has come for, and goes for it with his first soldiers about him. Server side, once in the world. */
    public void comesFor(ServerPlayer soul) {
        quarry = soul.getUUID();
        say(List.of(soul), "challenge");
        setTarget(soul);
        if (level() instanceof ServerLevel server) {
            shakes(server, COMES_WITH);
        }
    }

    /** Sent for a soul, that one whatever it is, and besides it only who strikes him; else whom any Arrancar hunts. */
    @Override
    public boolean hunts(LivingEntity target) {
        return target.getUUID().equals(quarry) || super.hunts(target) && (quarry == null || target == getLastHurtByMob());
    }

    /** Sent for a soul, he shows his bar from the first. */
    @Override
    protected boolean fights() {
        return quarry != null || super.fights();
    }

    // ---- His soldiers ----

    /** Those of his that stand. */
    public List<Calavera> soldiers() {
        return Calavera.standing(this);
    }

    /** Whether frost has hold of him, and nothing grows on him. */
    public boolean frozen() {
        return hasEffect(ModEffects.RIME) || getTicksFrozen() > 0;
    }

    private void shakes(ServerLevel server, int many) {
        for (int i = 0; i < many; i++) {
            Vec3 at = SpawnSpots.floorNear(server, this, getType(), 1.0, 4.0, 12, 2);
            Calavera.grow(this, at == null ? position() : at);
        }
    }

    @Override
    protected boolean wants(Art art, LivingEntity foe) {
        if (art == COSECHA && frozen()) {
            names((ServerLevel) level(), "frozen");
            return false;
        }
        return super.wants(art, foe) && (art != COSECHA || soldiers().size() < MOST);
    }

    // ---- His arts ----

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art.sealed() ? SoundEvents.PLAYER_ATTACK_WEAK : SoundEvents.CHERRY_WOOD_BREAK, getSoundSource(),
                    1.5F, 0.6F, false);
        }
        if (art.released()) {
            bark(server, position(), art == RAMAZO ? 1.6 : 0.7, 3);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == CORTE) {
            cuts(server, art, ticks, way, 3.9, 80.0F, 0.7F, 0.8F);
        } else if (art == ESTOCADA) {
            if (ticks < 7) {
                rushes(server, art, way, 0.75, 2.8, 0.6F, 0.0);
            }
        } else if (art == RAMAZO) {
            if (ticks == 0) {
                SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1.6F, 0.5F, false);
                bark(server, position(), 2.6, 30);
                sweep(server, art, BLOW, flat(way), 4.8, 360.0F, 1.4F);
            }
        } else if (art == RAMAS) {
            row = ticks == 0 ? flat(way) : row;
            if (ticks % EVERY == 0 && ticks / EVERY < BRANCHES) {
                harmed().clear();
                bursts(server, art, position().add(row.scale(APART * (1 + ticks / EVERY))));
            }
        } else if (art == COSECHA && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.SKELETON_AMBIENT, getSoundSource(), 1.6F, 0.5F, false);
            sweep(server, art, BLOW, flat(way), 2.8, 360.0F, 0.6F);
            shakes(server, Math.min(HARVEST, MOST - soldiers().size()));
        }
    }

    /** A branch out of the ground there. */
    private void bursts(ServerLevel server, Art art, Vec3 at) {
        SpiritSenses.play(this, SoundEvents.CHERRY_WOOD_PLACE, getSoundSource(), 1.6F, 0.5F, false);
        for (double up = 0.0; up < 2.5; up += 0.5) {
            bark(server, at.add(0.0, up, 0.0), 0.25, 6);
        }
        toss(sweep(server, art, BLOW, at.add(0.0, 0.6, 0.0), row, ABOUT, 360.0F, 0.2F), 0.35);
    }

    private void bark(ServerLevel server, Vec3 at, double about, int many) {
        SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState()),
                at.x, at.y + 0.2, at.z, many, about * 0.5, 0.1, about * 0.5, 0.1);
    }
}
