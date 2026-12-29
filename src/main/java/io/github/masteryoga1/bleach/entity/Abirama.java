package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Abirama Redder, Arrancar 22, of Baraggan's Fracción: loud and quick to anger, an eagle's beak of bone over his face, who
 * holds that a fight is won by shouting before it. He cuts, and runs his foe down shoulder first. Released, Águila, he is an
 * eagle: his wings beat back who is near, throw volleys of feathers hard as steel, Devorar Pluma, and carry him up, to stoop.
 */
public class Abirama extends Vasallo {
    public static final Art TAJO = new Art("tajo", true, false, 16, 8, 3, 0.0, 3.6, 7.0F),
            EMBESTIDA = new Art("embestida", true, false, 18, 13, 7, 2.5, 11.0, 8.0F),
            PLUMA = new Art("devorar_pluma", false, true, 18, 27, 6, 3.0, 15.0, 5.0F),
            PICADO = new Art("picado", false, true, 16, 30, 9, 2.5, 18.0, 10.0F),
            ALETAZO = new Art("aletazo", false, true, 13, 8, 7, 0.0, 4.5, 5.0F);
    private static final List<Art> ARTS = List.of(PICADO, PLUMA, ALETAZO, EMBESTIDA, TAJO);
    public static final Row ROW = row("abirama", 22, 1000.0F, BossEvent.BossBarColor.YELLOW, "aguila", 0xD2622A);
    /** From one volley to the next of three, past the ticks one struck is safe, and how long before each its aim is fixed. */
    public static final int VOLLEY = 11, FIXED = 5;
    /** How many feathers fly at once, how far apart, in degrees, and how far. */
    private static final int FEATHERS = 5;
    private static final double SPREAD = 9.0, FLIES = 16.0;
    private static final ItemParticleOption FEATHER = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER));

    public Abirama(EntityType<? extends Abirama> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected boolean atHisLeft() {
        return true;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art.sealed() ? SoundEvents.ARMOR_EQUIP_IRON.value() : SoundEvents.PHANTOM_FLAP, getSoundSource(),
                    1.5F, 0.8F, false);
            if (art == PLUMA) {
                names(server, art.name());
            }
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == TAJO) {
            cuts(server, art, ticks, way, 4.1, 80.0F, 0.6F, 0.8F);
        } else if (art == EMBESTIDA) {
            rushes(server, art, way, 0.85, 2.8, 1.4F, 0.25);
        } else if (art == PLUMA && ticks <= 2 * VOLLEY) {
            LivingEntity foe = getTarget();
            if (ticks % VOLLEY == VOLLEY - FIXED && foe != null) {
                reaim(foe.getBoundingBox().getCenter().subtract(chest()));
            } else if (ticks % VOLLEY == 0) {
                throwsFeathers(server, art, way);
            }
        } else if (art == PICADO && leaps(art, ticks, 26, 0.95, 0.5)) {
            SpiritSenses.play(this, SoundEvents.PHANTOM_BITE, getSoundSource(), 1.5F, 0.7F, false);
            breaks(server, art, position(), 3.0, 0.9F, 0.0, 1.1F);
        } else if (art == ALETAZO && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), getSoundSource(), 1.5F, 0.8F, false);
            Vec3 at = chest().add(flat(way).scale(2.0));
            SpiritSenses.particles(server, ParticleTypes.CLOUD, at.x, at.y, at.z, 30, 0.8, 0.5, 0.8, 0.2);
            sweep(server, art, SPIRIT, flat(way), 6.0, 160.0F, 2.4F);
        }
    }

    /** One volley, a fan about that way; each strikes a foe once, however many of it meet it. */
    private void throwsFeathers(ServerLevel server, Art art, Vec3 way) {
        harmed().clear();
        SpiritSenses.play(this, SoundEvents.ARROW_SHOOT, getSoundSource(), 1.5F, 0.6F, false);
        Vec3 from = chest();
        for (int i = 0; i < FEATHERS; i++) {
            float off = (float) Math.toRadians(SPREAD * (i - (FEATHERS - 1) / 2.0));
            trail(server, FEATHER, from, line(server, art, BLOW, from, way.yRot(off), FLIES, 0.3, 0.2F, foe -> false));
        }
    }
}
