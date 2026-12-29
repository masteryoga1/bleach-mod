package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A soldier of the Exequias, in white, a skull for a face: each is grown by {@link Rudbornn}, and gone when he is. It goes for
 * whomever he fights, at a run, and cuts once a second.
 */
public class Calavera extends EspadaCreature {
    public Calavera(EntityType<? extends Calavera> type, Level level) {
        super(type, level);
    }

    /** Sets one of his here. Whether the level took it. Server side. */
    static boolean grow(Rudbornn his, Vec3 at) {
        Calavera grown = new Calavera(ModEntities.CALAVERA.get(), his.level());
        grown.setUp(his, at, BleachConfig.CALAVERA_HEALTH);
        grown.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BleachConfig.get(BleachConfig.CALAVERA_DAMAGE));
        grown.setItemSlot(EquipmentSlot.MAINHAND, WandenreichQuincy.forShow(new ItemStack(Items.IRON_SWORD)));
        grown.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        return his.level().addFreshEntity(grown);
    }

    /** His that stand now. */
    static List<Calavera> standing(Rudbornn his) {
        return his.level() instanceof ServerLevel level ? List.copyOf(level.getEntities(ModEntities.CALAVERA.get(),
                each -> each.isAlive() && each.owner() == his)) : List.of();
    }

    @Override
    public void tick() {
        super.tick();
        updateSwingTime();
    }

    /** Whomever he may fight, so never him or another of his. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return owner() != null && owner().canAttack(target);
    }

    @Override
    public boolean canDisableShield() {
        return false;
    }

    /** After whom he is after, else back to him. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        NamedEspada his = owner();
        if (his == null) {
            return;
        }
        if (tickCount % 10 == 0) {
            LivingEntity foe = his.getTarget();
            setTarget(foe != null && canAttack(foe) ? foe : null);
            Entity to = getTarget() != null ? getTarget() : his;
            if (getTarget() != null || distanceTo(his) > 5.0F) {
                getNavigation().moveTo(to, 1.0);
            } else {
                getNavigation().stop();
            }
        }
        LivingEntity foe = getTarget();
        if (foe != null && canAttack(foe)) {
            getLookControl().setLookAt(foe, 30.0F, 30.0F);
            if (tickCount % 20 == 0 && isWithinMeleeAttackRange(foe) && getSensing().hasLineOfSight(foe)) {
                swing(InteractionHand.MAIN_HAND);
                doHurtTarget(foe);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }
}
