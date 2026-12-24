package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Tier Harribel, the Tercera Espada: tanned, with green eyes, short, untidy fair hair and three thin braids, a piece of bone
 * along her jaw, in a white jacket shut from its very high collar to its black sash. She is kept at her post on the court
 * outside the dome ({@code EspadaKeeper.HARRIBEL}), and an operator's summons may make another.
 *
 * <p>She strikes one blow and steps back out ({@link #doHurtTarget}). The hollow of her blade fills with yellow light by a
 * clock ({@link #keepHollow}) and stays lit, foe or none, until she looses it ({@link OlaAzulGoal}) or bound arms spill it.
 */
public class Harribel extends NamedEspada {
    /** Her blade's light, synced to pose her by: none, lit, drawn back to throw, raised to cut, or spent, as she stands. */
    public static final byte EMPTY = 0, LIT = 1, DRAWN = 2, RAISED = 3, SPENT = 4;
    private static final EntityDataAccessor<Byte> DATA_ACT =
            SynchedEntityData.defineId(Harribel.class, EntityDataSerializers.BYTE);
    /** The model of her blade lit, and the yellow of its light. */
    static final int LIT_MODEL = 9, LIGHT = 0xFFE36B;
    /** The cut of her uniform, whatever her form. Declared before her row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("harribel_uniform"));
    /**
     * The third seat, 2,600 maximum reiryoku and 540 health, over Ulquiorra's. An Adjuchas's origin only because a row needs
     * one: what Hollow she was is told nowhere. Neither hole nor number is drawn on her. She names no release, so she
     * is one phase, with a Privaron Espada's numbers and no Gran Rey Cero.
     */
    public static final Row ROW = new Row(3, HollowTier.ADJUCHAS, 2_600.0F, BleachConfig.HARRIBEL_HEALTH,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.BLUE, EspadaGround.HARRIBEL,
            new Look(-1, null, UNIFORM, UNIFORM, "tiburon", 0x3F9FD8, 8, 3), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** The ticks her hollow has filled for since its light last went. Server side; never saved. */
    private int filled;

    public Harribel(EntityType<? extends Harribel> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, EMPTY);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new OlaAzulGoal(this));
    }

    /** One of the five, any other value read as {@link #EMPTY}. Both sides. */
    public byte act() {
        byte act = entityData.get(DATA_ACT);
        return act > EMPTY && act <= SPENT ? act : EMPTY;
    }

    /** Sets her to this, her blade swapped as its light comes or goes. Server side; public for the tests and the smoke. */
    public void setAct(byte act) {
        boolean lit = act >= LIT && act <= RAISED;
        if (lit != (act() >= LIT && act() <= RAISED)) {
            filled = 0;
            setItemSlot(EquipmentSlot.MAINHAND, lit ? ArrancarEvents.npcBlade(this, ROW.origin(), look().blade(),
                    look().bladeColour(), LIT_MODEL) : sealedBlade(ROW.origin()));
        }
        entityData.set(DATA_ACT, act);
    }

    /** Sealed, her arms free, fills her hollow a tick more, and lights it once full; else spills it. Public for the tests. */
    public void keepHollow() {
        if (isReleased() || BakudoEffect.bound(this)) {
            filled = 0;
            if (act() == LIT) {
                setAct(EMPTY);
            }
        } else if (++filled >= BleachConfig.get(BleachConfig.HARRIBEL_OLA_AZUL_SECONDS) * 20 && act() == EMPTY) {
            setAct(LIT);
            SpiritSenses.play(this, ModSounds.HARRIBEL_HOLLOW.get(), getSoundSource(), 1.0F, 1.0F, false);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        keepHollow();
    }

    @Override
    public boolean windingUp() {
        return act() >= DRAWN;
    }

    @Override
    protected void endWindUp() {
        setAct(EMPTY);
    }

    @Override
    public boolean raisesArm(boolean main) {
        return main && act() == RAISED;
    }

    @Override
    protected void falls(ServerLevel server) {
        setAct(EMPTY);
    }

    /** Sealed, a plain blow that lands takes her a Sonído, if one is ready, 5 blocks off whom it struck, or at least 3. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean landed = super.doHurtTarget(target);
        Vec3 away = position().subtract(target.position());
        for (int out = landed && !isReleased() ? 5 : 0; out >= 3 && !sonido(away, out, 3.0); out--) {
            // Shorter, where the whole of it has no footing or ends off her ground.
        }
        return landed;
    }

    /** No Cero sealed: every Cero's goal asks this before it begins one. */
    @Override
    public boolean keepsCharging() {
        return isReleased() && super.keepsCharging();
    }

    /** No Bala, in any form: her arts go on to her Sonído as if its wait were not over. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return false;
    }
}
