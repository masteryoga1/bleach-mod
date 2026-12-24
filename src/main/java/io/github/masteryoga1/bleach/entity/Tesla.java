package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Tesla Lindocruz, the man at Nnoitra's shoulder ({@link Nnoitra#bring}). He follows him, fights nobody but the soul who
 * last struck himself, with his sword alone, and goes when he goes. All that counts, takes or pays for an Arrancar NPC
 * leaves him out by his class.
 */
public class Tesla extends ArrancarNpc {
    /**
     * The one body he belongs to, by its entity id: each kept at the post has the last one's UUID, which his following asks
     * for, and must not take on the last one's man. Server side.
     */
    private int masterId = -1;

    public Tesla(EntityType<? extends Tesla> type, Level level) {
        super(type, level);
    }

    /** Sets him here as this body's, whole, before he joins its world. */
    void comeWith(Nnoitra his, Vec3 at) {
        masterId = his.getId();
        setLeader(his.getUUID());
        moveTo(at.x, at.y, at.z, his.getYRot(), 0.0F);
        // His circle, if he has one: a stroll asks for that before it asks for the ground.
        restrictTo(his.getRestrictCenter(), (int) his.getRestrictRadius());
        setUp(ArrancarRank.NONE, random, NEVER);
    }

    /** His Nnoitra while he stands in his world, unbeaten, or null. Server side. */
    @Nullable
    private Nnoitra master() {
        return level().getEntity(masterId) instanceof Nnoitra his && his.isAlive() && !his.isBeaten() ? his : null;
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel && master() == null) {
            discard();
            return;
        }
        super.tick();
    }

    /** A Número's, but its Cero: those that take a target all ask {@link #canAttack}. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(CeroGoal.class::isInstance);
    }

    /** The soul who last struck him, for the 5 seconds a mob remembers it, while his master may fight it: nobody else. */
    @Override
    public boolean hunts(LivingEntity target) {
        Nnoitra his = master();
        return target == getLastHurtByMob() && his != null && his.canAttack(target);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return hunts(target) && super.canAttack(target);
    }

    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return false;
    }

    @Override
    public boolean fireBala(LivingEntity target) {
        return false;
    }

    /** His master's ground is his. */
    @Override
    public boolean isWithinRestriction(BlockPos pos) {
        Nnoitra his = master();
        return his == null || his.isWithinRestriction(pos);
    }

    @Override
    protected double baseHealth() {
        return BleachConfig.get(BleachConfig.NNOITRA_TESLA_HEALTH);
    }

    /** A Número's, but for a blow of 4, whatever its bonus and its blade make of one, and no armour. */
    @Override
    public double getAttributeValue(Holder<Attribute> attribute) {
        return attribute == Attributes.ARMOR ? 0.0 : attribute == Attributes.ATTACK_DAMAGE
                ? 4.0 * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER) : super.getAttributeValue(attribute);
    }

    /** Neither the uniform's jacket nor a blade: his coat is in his skin, and his sword is a part of his look. */
    @Override
    protected boolean wearsJacket(RandomSource random) {
        return false;
    }

    @Override
    protected ItemStack sealedBlade(HollowTier origin) {
        return ItemStack.EMPTY;
    }

    /** No hole, number or remnant of a player's kind shows on him, nor his rank in his name. */
    @Override
    public int holePlace() {
        return -1;
    }

    @Override
    public int tattooNumber() {
        return 0;
    }

    @Override
    public int remnantShape() {
        return -1;
    }

    @Override
    protected Component getTypeName() {
        return getType().getDescription();
    }

    /** Nobody's: vanilla's total of kills and its advancements ask this, though not its statistic for his type. */
    @Override
    @Nullable
    public LivingEntity getKillCredit() {
        return null;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }
}
