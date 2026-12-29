package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Menoly Mallia, Arrancar 34, who goes where Loly goes: short fair hair, a mask with a horn over her right eye, and less sure
 * of it all. Nobody has seen her release. She punches, throws herself at her foe feet first, and holds it fast for Loly.
 */
public class Menoly extends Warden {
    public static final Art GOLPE = new Art("golpe", true, false, 14, 7, 3, 0.0, 3.4, 5.0F),
            AGARRE = new Art("agarre", true, false, 16, 8, 8, 0.0, 3.0, 2.0F),
            VUELO = new Art("vuelo", true, false, 16, 22, 6, 2.0, 9.0, 6.0F);
    private static final List<Art> ARTS = List.of(AGARRE, VUELO, GOLPE);
    public static final Row ROW = row("menoly", 34, 650.0F, BleachConfig.CELL_WARDENS_HEALTH, BossEvent.BossBarColor.YELLOW,
            EspadaGround.MENOLY, 0xE6D27A);
    /** How long she holds one she has caught, in ticks. */
    public static final int HELD = 45;

    public Menoly(EntityType<? extends Menoly> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected double size() {
        return 0.95;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_WEAK, getSoundSource(), 1.2F, art == AGARRE ? 0.6F : 0.9F, false);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == GOLPE && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 1.2F, 1.1F, false);
            sweep(server, art, BLOW, flat(way), 3.9, 70.0F, 0.9F);
        } else if (art == VUELO && leaps(art, ticks, 16, 0.48, 0.6)) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_CRIT, getSoundSource(), 1.2F, 0.8F, false);
            breaks(server, art, position(), 2.2, 0.9F, 0.0, 1.4F);
        } else if (art == AGARRE && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.ARMOR_EQUIP_LEATHER.value(), getSoundSource(), 1.5F, 0.7F, false);
            for (LivingEntity caught : sweep(server, art, BLOW, flat(way), 3.5, 60.0F, 0.0F)) {
                caught.setDeltaMovement(Vec3.ZERO);
                caught.hurtMarked = true;
                caught.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HELD, 5), this);
            }
        }
    }
}
