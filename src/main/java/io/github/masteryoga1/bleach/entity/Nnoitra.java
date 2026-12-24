package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Nnoitra Gilga, the Quinto Espada: very tall, thin and long-limbed, with long black hair, a wide grin, a white patch over
 * his left eye, a great round hood behind his head, a white jacket open at the chest, wide hakama and boots with curled
 * toes, his sealed blade, Santa Teresa, a pole taller than he is, in his hand. He is kept at his post on bare floor ({@code
 * EspadaKeeper.NNOITRA}), and an operator's summons may make another.
 *
 * <p>Sealed, his skin turns most of a soul's first blow by hand, and less of each after it ({@link #skin}), and his own
 * plain blow is a weak one. He sweeps his blade ({@link GreatSweepGoal}) over whoever steps in under it, boots one there
 * back out ({@link #doHurtTarget}), and throws it on its chain ({@link CrescentGoal}) at whoever stands off, his hands empty
 * until it is home.
 *
 * <p>At half his health he releases Santa Teresa ({@link #release}): half as tall again as a man, horned, his chest bare,
 * with four arms ({@link Arm}), a scythe in each. He keeps his sweep, one arm raised, and with all four raised brings them
 * down one after another ({@link ScythesGoal}). His skin, his boot and his throw are gone, his plain blow is whole, and he
 * sends off the one who guarded him.
 */
public class Nnoitra extends NamedEspada {
    /**
     * How large he is beside any Arrancar NPC, sealed and released: 2.07 blocks tall, then 2.7. His box, eyes, muzzle and
     * drawing all follow it, so nothing asks his type's height for his.
     */
    public static final float SIZE = 1.15F, RELEASED_SIZE = 1.5F;
    /**
     * His arms once released, in the order his strokes will fall: the side each hangs from, his own left or right, and its
     * pair, the upper 0 and the lower 1. His look draws each a part by itself, named as it is here.
     */
    public enum Arm {
        UPPER_RIGHT(false, 0), UPPER_LEFT(true, 0), LOWER_RIGHT(false, 1), LOWER_LEFT(true, 1);

        public final boolean left;
        public final int pair;

        Arm(boolean left, int pair) {
            this.left = left;
            this.pair = pair;
        }
    }

    private static final ResourceLocation RELEASED_SIZE_ID = BleachMod.id("nnoitra_released_size");
    /** His blade's name and his Cero, which every other Arrancar NPC fires red. */
    static final int GOLD = 0xE8C84A;
    /**
     * What he winds up to, synced so a client may pose him for it, his sweep or his throw; or his blade away, thrown; or
     * his four scythes, all raised, and from there one more for each that has fallen.
     */
    public static final byte NOTHING = 0, SWEEP = 1, THROW = 2, AWAY = 3, SCYTHES = 4;
    private static final EntityDataAccessor<Byte> DATA_WINDS =
            SynchedEntityData.defineId(Nnoitra.class, EntityDataSerializers.BYTE);
    public static final ResourceKey<DamageType> SWEEP_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("santa_teresa"));
    /** The cut of his uniform, and what his release leaves of it, no jacket. Declared before his row, which reads them. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("nnoitra_uniform")),
            BARE = new ArmorMaterial.Layer(BleachMod.id("nnoitra_uniform"), "_released", false);
    /**
     * The fifth seat and 2,200 maximum reiryoku, over Grimmjow's, as his health is. An Adjuchas's origin only because a row
     * needs one: what Menos he was is stated nowhere, nor claimed anywhere here. No hole, number or mark is drawn on him.
     * His bar is white, yellow from his release on, and Santa Teresa is the Arrancar blade's model 6. His one release comes
     * at half his health and leaves him 0.85 of what he had. His numbers are a Privaron Espada's in both forms, and he never
     * fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(5, HollowTier.ADJUCHAS, 2_200.0F, BleachConfig.NNOITRA_HEALTH,
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.YELLOW, EspadaGround.NNOITRA,
            new Look(-1, null, UNIFORM, BARE, "santa_teresa", GOLD, 6, 5), List.of(RELEASE_SHARE), 0.85F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** The step of his skin, up to this one, that lets all of a blow through. */
    private static final int WHOLE = 3;
    /** How long after his boot has shoved a foe it may shove again, in ticks. */
    private static final int SHOVE_WAIT_TICKS = 80;
    /** The step each soul he has met by hand in this fight has won of it, and when. Server side; never saved. */
    private final Map<UUID, Learnt> learnt = new HashMap<>();
    /** The one this body brought, whatever became of him since, or null. */
    @Nullable
    private Tesla tesla;
    /** When his boot may shove again. Server side; never saved. */
    private long shoveReadyAt;
    /** What he wound up to as a client last drew his arms, what before that, and his age as it changed ({@link #raise}). */
    private byte winds, wound;
    private float windsAt;

    /** His size stands from the first: a body just made has its type's until its dimensions are asked for again. */
    public Nnoitra(EntityType<? extends Nnoitra> type, Level level) {
        super(type, level);
        refreshDimensions();
    }

    /** An Arrancar NPC's, at his size. */
    public static AttributeSupplier.Builder createAttributes() {
        return ArrancarNpc.createAttributes().add(Attributes.SCALE, SIZE);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    /** The frame's, at home or away, in his gold. */
    @Override
    public CeroBeam.Spec ceroSpec() {
        CeroBeam.Spec spec = super.ceroSpec();
        return new CeroBeam.Spec(spec.damage(), spec.range(), spec.radius(), spec.blastRadius(), spec.blastShare(),
                spec.maxBlocks(), spec.knockback(), GOLD, spec.chargeTicks(), spec.aimLockTicks(), spec.breaksBlocks());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WINDS, NOTHING);
    }

    /** His arts' goals after his Cero's, at its priority, so that one wins a tie, then his sweep: two never start at once. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new GreatSweepGoal(this));
        goalSelector.addGoal(1, new CrescentGoal(this));
        goalSelector.addGoal(1, new ScythesGoal(this));
    }

    /** The kept body brings Tesla, behind his post and to its left, in its chunk: one a command makes has nobody. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Vec3 at = EspadaGround.NNOITRA.post().add(1.5, 0.0, 1.0);
        if (tickCount % 20 == 0 && level() instanceof ServerLevel server && standsOnGround(this)
                && EspadaKeeper.keeping(this) != null && server.isPositionEntityTicking(BlockPos.containing(at))) {
            bring(server, at);
        }
    }

    /**
     * Brings Tesla to stand here, once for each body of his, so that one felled stays away for the whole fight: only one
     * who went with his chunk alone is brought again. Null for none: he has had his, or {@code nnoitra_tesla_health} is 0.
     */
    @Nullable
    public Tesla bring(ServerLevel level, Vec3 at) {
        if (tesla != null && tesla.getRemovalReason() != RemovalReason.UNLOADED_TO_CHUNK
                || BleachConfig.get(BleachConfig.NNOITRA_TESLA_HEALTH) <= 0.0) {
            return null;
        }
        tesla = new Tesla(ModEntities.TESLA.get(), level);
        tesla.comeWith(this, at);
        return level.addFreshEntity(tesla) ? tesla : null;
    }

    /**
     * Takes his release's size by a modifier, never saved, as his form is not, and its box at once, moved clear of a wall he
     * stands by. Set on a client too, where the server's own word of it comes after his form's.
     */
    @Override
    protected void formChanged() {
        AttributeInstance size = getAttribute(Attributes.SCALE);
        if (size != null && isReleased()) {
            size.addOrUpdateTransientModifier(new AttributeModifier(RELEASED_SIZE_ID, RELEASED_SIZE - SIZE,
                    AttributeModifier.Operation.ADD_VALUE));
        }
        refreshDimensions();
    }

    /** Tells the one he brought, if he still stands, to keep out of it, as from then on he does ({@link Tesla}). */
    @Override
    public void release(int untouchableTicks) {
        boolean sealed = !isReleased();
        super.release(untouchableTicks);
        if (sealed && isReleased() && tesla != null && tesla.isAlive() && level() instanceof ServerLevel server) {
            say(hearers(server), "mine");
        }
    }

    /** Public for the smoke test. */
    public void setWinds(byte art) {
        entityData.set(DATA_WINDS, art);
    }

    @Override
    public boolean windingUp() {
        return entityData.get(DATA_WINDS) != NOTHING;
    }

    /** Whether his blade is out on its chain, and so shown there and not in his hand ({@link ThrownCrescent}). */
    public boolean away() {
        return entityData.get(DATA_WINDS) == AWAY;
    }

    @Override
    protected void endWindUp() {
        setWinds(NOTHING);
    }

    /** Whether this arm of his is up for his four scythes and has yet to fall. */
    public boolean raises(Arm arm) {
        return raises(entityData.get(DATA_WINDS), arm);
    }

    private static boolean raises(byte winds, Arm arm) {
        return winds >= SCYTHES && arm.ordinal() >= winds - SCYTHES;
    }

    /** How far up a client draws it at this age of his, 0 to 1: it rises, and falls, over 5 ticks. */
    public float raise(Arm arm, float age) {
        if (winds != entityData.get(DATA_WINDS)) {
            wound = winds;
            winds = entityData.get(DATA_WINDS);
            windsAt = age;
        }
        return Mth.clampedLerp(raises(wound, arm) ? 1.0F : 0.0F, raises(winds, arm) ? 1.0F : 0.0F, (age - windsAt) / 5.0F);
    }

    /** One arm for his sweep, which a foe steps in under; both for his throw, which it steps aside from. */
    @Override
    public boolean raisesArm(boolean main) {
        return entityData.get(DATA_WINDS) == THROW || main && entityData.get(DATA_WINDS) == SWEEP;
    }

    /**
     * The share of this blow his skin lets through, all of any but, sealed, what a soul's own hand deals, a fist or a blade
     * in any state. A full swing, of this much, wins that soul alone the next step up, until {@code nnoitra_skin_seconds}
     * pass without one. Asked once of each blow that has reached him ({@code ReiatsuEvents}), though his pause after
     * another's may yet swallow it, so two souls win theirs as fast as one.
     */
    public float skin(DamageSource source, float swung) {
        double first = BleachConfig.get(BleachConfig.NNOITRA_SKIN_FIRST_SHARE);
        if (isReleased() || first >= 1.0 || !(source.getEntity() instanceof Player striker)
                || !BakudoEffect.ownBlow(source)) {
            return 1.0F;
        }
        // Whole, as after a rest, he is at a fight's start, and forgets the last.
        if (getHealth() >= getMaxHealth()) {
            learnt.clear();
        }
        long now = level().getGameTime();
        Learnt was = learnt.get(striker.getUUID());
        int step = was != null && now - was.at() < BleachConfig.get(BleachConfig.NNOITRA_SKIN_SECONDS) * 20L ? was.step() : 0;
        boolean full = Grimmjow.fullSwing(striker, swung);
        if (full || was == null) {
            learnt.put(striker.getUUID(), new Learnt(full ? Math.min(step + 1, WHOLE) : step, now));
        }
        if (was == null) {
            striker.displayClientMessage(Component.translatable(line("skin"), getDisplayName())
                    .withStyle(ChatFormatting.GRAY), true);
        }
        return (float) (first + (1.0 - first) * step / WHOLE);
    }

    /** Sealed, so long a blade is a poor one up close: his plain blow has {@code nnoitra_hand_share} of his strength. */
    @Override
    public double getAttributeValue(Holder<Attribute> attribute) {
        double value = super.getAttributeValue(attribute);
        return attribute == Attributes.ATTACK_DAMAGE && !isReleased()
                ? value * BleachConfig.get(BleachConfig.NNOITRA_HAND_SHARE) : value;
    }

    /** Sealed, his boot follows a plain blow that lands, if it may shove that foe ({@link NnoitraArts#shove}). */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean landed = super.doHurtTarget(target);
        long now = level().getGameTime();
        if (landed && !isReleased() && now >= shoveReadyAt && target instanceof LivingEntity foe
                && level() instanceof ServerLevel server && NnoitraArts.shove(server, this, foe)) {
            shoveReadyAt = now + SHOVE_WAIT_TICKS;
        }
        return landed;
    }

    private record Learnt(int step, long at) {
    }
}
