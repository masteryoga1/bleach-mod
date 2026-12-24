package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.KidoWard;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Tesla Lindocruz, the man at Nnoitra's shoulder ({@link Nnoitra#bring}). He follows him, fights nobody but the soul who
 * last struck himself, with his sword alone, and goes when he goes. Once his master is released he follows him no more and
 * keeps out of his way. All that counts, takes or pays for an Arrancar NPC leaves him out by his class.
 *
 * <p>The blow that leaves him at half his health is his release ({@link #release}): Verruga, a slow brute who guards no more
 * and charges ({@link VerrugaGoal}), till he falls, a man again, or goes, as he is never saved.
 */
public class Tesla extends ArrancarNpc {
    /** The degrees before him his ring shield covers, and the blows it turns to its cracking. */
    private static final int SHIELD_ARC = 120, SHIELD_BLOWS = 3;
    /** How near he lets his master, released, come before he steps off, and the most he then goes, in blocks. */
    private static final int ROOM = 7, OFF = 10;
    private static final EntityDataAccessor<Boolean> DATA_GUARDS =
            SynchedEntityData.defineId(Tesla.class, EntityDataSerializers.BOOLEAN);
    /** What he is, synced so a client may draw it: a man; or the brute, at large, his head down, charging or spent. */
    public static final byte MAN = 0, VERRUGA = 1, LOWERED = 2, CHARGES = 3, SPENT = 4;
    private static final EntityDataAccessor<Byte> DATA_ACT =
            SynchedEntityData.defineId(Tesla.class, EntityDataSerializers.BYTE);
    private static final ResourceLocation RELEASED_SIZE_ID = BleachMod.id("tesla_released_size");
    /**
     * The one body he belongs to, by its entity id: each kept at the post has the last one's UUID, which his following asks
     * for, and must not take on the last one's man. Server side.
     */
    private int masterId = -1;
    /** The blows his shield has turned since he raised it. Server side. */
    private int turned;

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
    Nnoitra master() {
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
        goalSelector.addGoal(1, new TeslaGuardGoal(this));
        goalSelector.addGoal(1, new VerrugaGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_GUARDS, false);
        builder.define(DATA_ACT, MAN);
    }

    /** What he is now, and does as the brute; and whether he is it. Both sides. */
    public byte act() {
        return entityData.get(DATA_ACT);
    }

    public boolean released() {
        return act() != MAN;
    }

    /**
     * Makes him this: the brute 1.65 times a man's size, 0.99 blocks wide and 2.97 tall, where his master released is 2.7, by
     * a modifier, never saved, and his box at once, moved clear of a wall he stands by.
     */
    void become(byte act) {
        entityData.set(DATA_ACT, act);
        AttributeInstance size = getAttribute(Attributes.SCALE);
        if (size != null) {
            size.addOrUpdateTransientModifier(new AttributeModifier(RELEASED_SIZE_ID, act == MAN ? 0.0 : 0.65,
                    AttributeModifier.Operation.ADD_VALUE));
        }
        refreshDimensions();
    }

    /**
     * His Resurrección, once. No health comes back; his shield goes for good, his soul's Hierro takes its released number,
     * and only the soul he fights hears its call. Server side; public for the tests and the smoke test.
     */
    public void release() {
        if (released() || level().isClientSide) {
            return;
        }
        guard(false);
        become(VERRUGA);
        ArrancarNpcLogic.release(soul());
        if (getLastHurtByMob() instanceof ServerPlayer foe) {
            foe.sendSystemMessage(Component.translatable("chat.type.text", getDisplayName(), Component.translatable(
                    "speech.bleach.release", Component.translatable("arrancar_blade.bleach.verruga.command"),
                    Component.translatable("arrancar_blade.bleach.verruga").withColor(Nnoitra.GOLD))));
        }
        ResurreccionEvents.burst(this, Nnoitra.GOLD, getSoundSource());
    }

    /** Felled, he lies there a man. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        become(dead ? MAN : act()); // Something may yet have refused his death.
    }

    /** Raises his ring shield, whole, or lowers it. Public for the smoke test. */
    public void guard(boolean up) {
        turned = 0;
        entityData.set(DATA_GUARDS, up);
    }

    /** Whether his ring shield is up, and so shown. Both sides. */
    public boolean guarding() {
        return entityData.get(DATA_GUARDS) && isAlive();
    }

    /** His one Sonído: onto this spot, or not at all. A step ends up to a quarter of a block short. */
    boolean stepTo(Vec3 spot) {
        Vec3 way = spot.subtract(position());
        double off = way.horizontalDistance();
        return off < 0.5 || super.sonido(way, off, off - 0.3);
    }

    /**
     * A blow from before his raised shield rings on it and does nothing else: it pays nobody and makes him no foe. The third
     * cracks it, and this guard is over; one that would do no harm counts for nothing. What passes any shield passes this.
     * A blow that lands and leaves him at half his health or under is his release.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        Vec3 from = source.getSourcePosition();
        if (level().isClientSide || !guarding() || from == null || source.is(DamageTypeTags.BYPASSES_SHIELD)
                || !KidoWard.faces(this, from, SHIELD_ARC)) {
            boolean landed = super.hurt(source, amount);
            if (landed && isAlive() && getHealth() <= getMaxHealth() * NamedEspada.RELEASE_SHARE
                    && BleachConfig.get(BleachConfig.NNOITRA_VERRUGA)) {
                release();
            }
            return landed;
        }
        // One counts in half a second. So short a pause swallows no blow, and one from behind still lands.
        if (amount > 0.0F && invulnerableTime == 0) {
            invulnerableTime = Grimmjow.IMMUNE_ABOVE;
            turned++;
        }
        boolean cracks = turned >= SHIELD_BLOWS;
        entityData.set(DATA_GUARDS, !cracks);
        SpiritSenses.play(this, (cracks ? ModSounds.TESLA_SHIELD_CRACKS : ModSounds.TESLA_SHIELD).get(), getSoundSource(),
                0.6F, cracks ? 0.8F : 1.5F, false);
        return false;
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

    /** So for his steps. */
    @Override
    public boolean mayLand(ServerLevel server, Vec3 end) {
        Nnoitra his = master();
        return his == null || his.mayLand(server, end);
    }

    /**
     * Once a second, his master released: he follows him no more, and with no foe of his own and his master near he steps
     * straight off from him, as far as he can, at home to the ground's rim.
     */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Nnoitra his = master();
        if (tickCount % 20 != 0 || his == null || !his.isReleased()) {
            return;
        }
        setLeader(null);
        Vec3 way = position().subtract(his.position());
        boolean stepped = getTarget() != null || act() > VERRUGA || way.length() >= ROOM;
        for (int off = OFF; off > 1 && !stepped; off--) {
            stepped = super.sonido(way, off, 2.0);
        }
    }

    @Override
    protected double baseHealth() {
        return BleachConfig.get(BleachConfig.NNOITRA_TESLA_HEALTH);
    }

    /** A Número's, but for a blow of 4, whatever its bonus and its blade make of one, no armour, and the brute's pace. */
    @Override
    public double getAttributeValue(Holder<Attribute> attribute) {
        return attribute == Attributes.ARMOR ? 0.0 : attribute == Attributes.ATTACK_DAMAGE
                ? 4.0 * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER) : super.getAttributeValue(attribute)
                * (attribute == Attributes.MOVEMENT_SPEED && released() ? 0.6 : 1.0);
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
