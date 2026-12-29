package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Ggio Vega, Arrancar 26, of Baraggan's Fracción: the smallest and quickest of the six, proud and short of temper, with a
 * long black braid and a sabre-toothed cat's fangs beside his face. He stabs, and shoots a blade out of his sleeve. Released,
 * Tigre Estoque, he runs his foe through three times over with the blades on his arms, and shoots his fangs; hurt badly he
 * swells into a great beast, El Sable, which pounces.
 */
public class Ggio extends Vasallo {
    public static final Art PUNAL = new Art("punal", true, false, 11, 6, 3, 0.0, 3.6, 5.0F),
            MANGA = new Art("manga", true, false, 13, 5, 5, 3.0, 13.0, 5.0F),
            ZARPAZO = new Art("zarpazo", false, true, 15, 34, 7, 2.5, 12.0, 5.0F),
            COLMILLOS = new Art("colmillos", false, true, 14, 15, 6, 4.0, 15.0, 4.5F),
            MORDISCO = new Art("mordisco", false, true, 16, 28, 5, 2.5, 14.0, 10.0F);
    private static final List<Art> ARTS = List.of(MORDISCO, ZARPAZO, COLMILLOS, MANGA, PUNAL);
    public static final Row ROW = row("ggio", 26, 1050.0F, BossEvent.BossBarColor.PURPLE, "tigre_estoque", 0xE0A83C);
    /** His state as El Sable, from this share of his health on. */
    public static final int SABLE = 1;
    public static final float SABLE_SHARE = 0.45F;
    /** How large he is, and as El Sable. */
    public static final double SIZE = 0.92, GREAT = 1.5;
    /** How much of a blow's push he takes no heed of as that. */
    private static final double HEAVY = 0.7;
    /** From one run or fang to the next, how long a run lasts, and how long before each its aim is fixed, in ticks. */
    public static final int EVERY = 12, RUNS = 6, FIXED = 4;
    private static final DustParticleOptions STEEL = new DustParticleOptions(new Vector3f(0.85F, 0.88F, 0.92F), 0.8F);

    public Ggio(EntityType<? extends Ggio> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected boolean atHisLeft() {
        return false;
    }

    @Override
    protected double size() {
        return giant() ? GREAT : SIZE;
    }

    /** As El Sable he strikes as one. */
    @Override
    protected boolean giant() {
        return state() == SABLE;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    /** He pounces only as El Sable, whose fangs stay where they are. */
    @Override
    public boolean wants(Art art, LivingEntity foe) {
        return art == MORDISCO ? giant() : art != COLMILLOS || !giant();
    }

    @Override
    public void tick() {
        super.tick();
        if (isReleased() && state() == 0 && !isRemoved() && !isBeaten() && !windingUp()
                && getHealth() <= getMaxHealth() * SABLE_SHARE && level() instanceof ServerLevel server) {
            setState(SABLE);
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(HEAVY);
            names(server, "el_sable");
            SpiritSenses.play(this, SoundEvents.RAVAGER_ROAR, getSoundSource(), 1.5F, 1.4F, false);
            SpiritSenses.particles(server, ParticleTypes.LARGE_SMOKE, getX(), getY(0.5), getZ(), 30, 0.6, 0.8, 0.6, 0.05);
        }
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art.sealed() ? SoundEvents.ARMOR_EQUIP_IRON.value() : SoundEvents.OCELOT_HURT, getSoundSource(),
                    1.5F, art.sealed() ? 1.4F : 0.6F, false);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == PUNAL) {
            cuts(server, art, ticks, way, 4.1, 60.0F, 0.3F, 1.5F);
        } else if (art == MANGA && ticks == 0) {
            shoots(server, art, chest(), way);
        } else if (art == ZARPAZO) {
            again(ticks, 3);
            if (ticks % EVERY < RUNS) {
                if (ticks % EVERY == 0) {
                    SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1.2F, 1.4F, false);
                }
                rushes(server, art, way, 1.05, 2.8, 0.3F, 0.0);
            }
        } else if (art == COLMILLOS && ticks % EVERY == 0) {
            again(ticks, 2);
            Vec3 side = flat(way).yRot((float) Math.PI * 0.5F).scale(ticks == 0 ? 0.3 : -0.3);
            shoots(server, art, chest().add(side), way);
        } else if (art == COLMILLOS) {
            again(ticks, 2);
        } else if (art == MORDISCO && leaps(art, ticks, 24, 0.55, 0.5)) {
            SpiritSenses.play(this, SoundEvents.PHANTOM_BITE, getSoundSource(), 2.0F, 0.5F, false);
            breaks(server, art, position(), 3.2, 0.7F, 0.2, 1.0F);
        }
    }

    /** Between two of so many blows of one art: aims anew shortly before the next, which may strike the same foe again. */
    private void again(int ticks, int blows) {
        LivingEntity foe = getTarget();
        if (ticks / EVERY < blows - 1 && ticks % EVERY == EVERY - FIXED && foe != null) {
            reaim(foe.getBoundingBox().getCenter().subtract(chest()));
        } else if (ticks % EVERY == 0) {
            harmed().clear();
        }
    }

    private void shoots(ServerLevel server, Art art, Vec3 from, Vec3 way) {
        SpiritSenses.play(this, SoundEvents.TRIDENT_THROW.value(), getSoundSource(), 1.0F, 1.7F, false);
        trail(server, STEEL, from, line(server, art, BLOW, from, way, 16.0, 0.25, 0.3F, foe -> false));
    }
}
