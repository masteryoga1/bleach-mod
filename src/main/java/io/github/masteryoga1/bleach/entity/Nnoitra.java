package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;

/**
 * Nnoitra Gilga, the Quinto Espada: very tall, thin and long-limbed, with long black hair, a wide grin, a white patch over
 * his left eye, a great round hood behind his head, a white jacket open at the chest, wide hakama and boots with curled
 * toes, his sealed blade, Santa Teresa, a pole taller than he is, in his hand. He is kept at his post on bare floor ({@code
 * EspadaKeeper.NNOITRA}), and an operator's summons may make another.
 *
 * <p>Sealed, his skin turns most of a soul's first blow by hand, and less of each after it ({@link #skin}), and his own
 * plain blow is a weak one. He sweeps his blade ({@link GreatSweepGoal}) over whoever steps in under it, and throws it out
 * on its chain ({@link CrescentGoal}) at whoever stands off, his hands empty until it is home.
 */
public class Nnoitra extends NamedEspada {
    /** How large he is beside any Arrancar NPC: 2.07 blocks tall. His box, eyes, muzzle and drawing all follow it. */
    public static final float SIZE = 1.15F;
    /** His blade's name and his Cero, which every other Arrancar NPC fires red. */
    static final int GOLD = 0xE8C84A;
    /** What he winds up to, synced so a client may pose him for it, his sweep or his throw; or his blade away, thrown. */
    public static final byte NOTHING = 0, SWEEP = 1, THROW = 2, AWAY = 3;
    private static final EntityDataAccessor<Byte> DATA_WINDS =
            SynchedEntityData.defineId(Nnoitra.class, EntityDataSerializers.BYTE);
    public static final ResourceKey<DamageType> SWEEP_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("santa_teresa"));
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("nnoitra_uniform"));
    /**
     * The fifth seat and 2,200 maximum reiryoku, over Grimmjow's, as his health is. An Adjuchas's origin only because a row
     * needs one: what Menos he was is stated nowhere, nor claimed anywhere here. No hole, number or mark is drawn on him.
     * His bar is white, and Santa Teresa is the Arrancar blade's model 6. He names no release, so he is one phase, whole to
     * his fall. His numbers are a Privaron Espada's, and he never fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(5, HollowTier.ADJUCHAS, 2_200.0F, BleachConfig.NNOITRA_HEALTH,
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.YELLOW, EspadaGround.NNOITRA,
            new Look(-1, null, UNIFORM, UNIFORM, "santa_teresa", GOLD, 6, 5), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** The step of his skin, up to this one, that lets all of a blow through. */
    private static final int WHOLE = 3;
    /** The step each soul he has met by hand in this fight has won of it, and when. Server side; never saved. */
    private final Map<UUID, Learnt> learnt = new HashMap<>();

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

    /** His sweep's goal and his throw's after his Cero's, at its priority, so that one wins a tie. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new GreatSweepGoal(this));
        goalSelector.addGoal(1, new CrescentGoal(this));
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

    private record Learnt(int step, long at) {
    }
}
