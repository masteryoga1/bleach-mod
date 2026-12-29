package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Mask De Masculine, Sternritter "S", The Superstar: a wrestler who fights with his body, and with stars. His strength is
 * his fan's: while {@link James} cheers him on he mends, hits harder and runs faster, and no blow keeps him down. Silence
 * James and he is a man like any other, until his fan is back.
 */
public class MaskDeMasculine extends Sternritter {
    public static final Art LARIAT = new Art("star_lariat", Pose.SPREAD, 16, 8, 1, 14, 22),
            KICK = new Art("star_eagle_kick", Pose.LIFT, 20, 15, 1, 14, 26),
            FLASH = new Art("star_flash", Pose.POINT, 22, 10, 28),
            NOVA = new Art("star_flash_supernova", Pose.SPREAD, 42, 18, 50),
            CHEERED = new Art("cheered_up", Pose.GROUND, 50, 6, 10);
    private static final List<Art> ARTS = List.of(RELEASE, LARIAT, KICK, FLASH, NOVA, CHEERED);

    private static final ResourceKey<DamageType> STARS = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_superstar"));
    private static final CeroBeam.Kind STAR = new CeroBeam.Kind(STARS, true, Integer.MAX_VALUE);
    private static final ParticleOptions GOLD = new DustParticleOptions(Vec3.fromRGB24(0xFFD23C).toVector3f(), 1.4F);
    /** What each deals of his blow: the lariat, where the kick lands, the star, the great star. */
    private static final double ARM = 1.0, FOOT = 1.2, LIGHT = 0.9, GREAT_LIGHT = 1.8;
    /** Where the kick lands: how wide, how far off at most, and how high he leaps on the way. */
    public static final double KICK_REACH = 3.0;
    private static final double KICK_FAR = 14.0, KICK_HEIGHT = 5.0;
    private static final double LARIAT_STEP = 1.25, FLASH_REACH = 22.0, NOVA_REACH = 28.0, NOVA_WIDTH = 2.6;
    private static final int KICK_WAIT = 110, NOVA_WAIT = 320;
    /** One cheer: how many he can feel at once, what each adds to his blow and his pace, and what it mends of him. */
    public static final int MOST_CHEERS = 5;
    private static final double CHEER_BLOW = 0.08, CHEER_PACE = 0.03;
    private static final float CHEER_MENDS = 0.02F, UP_AGAIN = 0.35F;
    private static final ResourceLocation CHEERS = BleachMod.id("cheers");
    /** Ticks until James is back, struck down. */
    public static final int JAMES_WAIT = 400;

    private final Set<UUID> thrown = new HashSet<>();
    private Vec3 from = Vec3.ZERO, lands = Vec3.ZERO;
    private long kickAt, novaAt, jamesAt;
    private int cheers;
    @Nullable
    private James james;

    public MaskDeMasculine(EntityType<? extends MaskDeMasculine> type, Level level) {
        super(type, level);
    }

    /** A head taller than another man, and in his own ring dress. */
    @Override
    protected void setUp() {
        setBase(Attributes.SCALE, 1.15);
        super.setUp();
        equip(EquipmentSlot.CHEST, ItemStack.EMPTY);
        equip(EquipmentSlot.LEGS, ItemStack.EMPTY);
        equip(EquipmentSlot.FEET, ItemStack.EMPTY);
    }

    @Override
    protected double health() {
        return 440.0;
    }

    @Override
    protected double blow() {
        return 15.0;
    }

    @Override
    protected float reiryoku() {
        return 4100.0F;
    }

    @Override
    public String milestone() {
        return Milestones.MASK_DE_MASCULINE;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected double near() {
        return 1.0;
    }

    @Override
    protected double far() {
        return 4.0;
    }

    @Override
    protected ParticleOptions aura() {
        return GOLD;
    }

    @Override
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (released() && now >= novaAt && far < NOVA_REACH - 6.0) {
            return NOVA;
        }
        if (far > 5.0 && far < KICK_FAR - 1.0 && now >= kickAt) {
            return KICK;
        }
        if (far < 7.0) {
            return LARIAT;
        }
        return far < FLASH_REACH - 4.0 ? FLASH : null;
    }

    // ---- His arts ----

    @Override
    protected void tell(ServerLevel level, Art art, int age) {
        if (art == KICK) {
            LivingEntity foe = getTarget();
            if (foe != null && age < KICK.tell() - LOCK_TICKS) {
                Vec3 to = foe.position().subtract(position());
                lands = to.length() <= KICK_FAR ? foe.position() : position().add(to.scale(KICK_FAR / to.length()));
            }
            if (age % 3 == 0) {
                star(level, lands.add(0.0, 0.15, 0.0), new Vec3(1.0, 0.0, 0.0), new Vec3(0.0, 0.0, 1.0), KICK_REACH, 0.4);
            }
        } else if (art == CHEERED) {
            if (james == null || !james.isAlive()) {
                // Nobody calls him: he stays down, with the last of his strength.
                begin(null);
                return;
            }
            if (age % 10 == 0) {
                james.cheer(this);
            }
        } else if (age % 2 == 0) {
            boolean about = art == NOVA || art == LARIAT;
            puff(level, GOLD, about ? chest() : hand(), about ? 8 : 4, about ? 0.9 : 0.2, 0.0);
            if (art == NOVA && age % 6 == 0) {
                star(level, chest().add(way), side(), up(), 0.6 + age * 0.05, 0.25);
            }
        }
    }

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == LARIAT) {
            lariat(level, beat);
        } else if (art == KICK) {
            fly(level, beat);
        } else if (art == FLASH) {
            shine(level, FLASH_REACH, 0.9, LIGHT);
        } else if (art == NOVA) {
            novaAt = level.getGameTime() + NOVA_WAIT;
            shine(level, NOVA_REACH, NOVA_WIDTH, GREAT_LIGHT);
        } else {
            setHealth(getMaxHealth() * UP_AGAIN);
            playSound(ModSounds.SUPERSTAR_RISES.get(), 2.0F, 1.0F);
            star(level, chest(), side(), up(), 2.5, 0.2);
            say(level, "message.bleach.superstar.up");
        }
    }

    /** His arm out, straight on, and whoever is in the way goes flying. */
    private void lariat(ServerLevel level, int beat) {
        if (beat == 0) {
            thrown.clear();
            playSound(ModSounds.SUPERSTAR_LEAPS.get(), 1.5F, 1.2F);
        }
        Vec3 along = way.multiply(1.0, 0.0, 1.0);
        along = along.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : along.normalize();
        boolean last = beat == LARIAT.times() - 1;
        setDeltaMovement(last ? Vec3.ZERO : along.scale(LARIAT_STEP).add(0.0, getDeltaMovement().y, 0.0));
        puff(level, GOLD, chest(), 5, 0.5, 0.0);
        for (LivingEntity met : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.9, 0.2, 0.9),
                one -> SpiritProjectiles.mayStrike(this, one) && !thrown.contains(one.getUUID()))) {
            thrown.add(met.getUUID());
            if (met.hurt(source(STARS), harm(ARM))) {
                fling(met, along, 2.0, 0.55);
            }
        }
    }

    private void fling(LivingEntity met, Vec3 along, double far, double high) {
        double give = 1.0 - Mth.clamp(met.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0, 1.0);
        met.setDeltaMovement(along.scale(far * give).add(0.0, high * give, 0.0));
        met.hurtMarked = true;
        met.playSound(ModSounds.SUPERSTAR_LANDS.get(), 1.0F, 1.3F);
    }

    /** The leap of his kick, and at its end the landing: nothing he passes over on the way is touched. */
    private void fly(ServerLevel level, int beat) {
        if (beat == 0) {
            from = position();
            if (lands.distanceTo(from) > KICK_FAR + 4.0) {
                // He never saw where his foe stood, and the mark is an old one: up and down on the spot.
                lands = from;
            }
            kickAt = level.getGameTime() + KICK_WAIT;
            setNoGravity(true);
            playSound(ModSounds.SUPERSTAR_LEAPS.get(), 2.0F, 0.9F);
        }
        int steps = KICK.times() - 1;
        if (beat < steps) {
            double share = (beat + 1.0) / steps;
            Vec3 next = from.lerp(lands, share).add(0.0, 4.0 * KICK_HEIGHT * share * (1.0 - share), 0.0);
            setDeltaMovement(next.subtract(position()));
            puff(level, GOLD, position(), 4, 0.2, 0.0);
            return;
        }
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
        land(level);
    }

    /** Where he comes down: a star in the ground, and whoever stands on it is struck. Returns whom he struck. */
    public List<LivingEntity> land(ServerLevel level) {
        Vec3 at = position();
        star(level, at.add(0.0, 0.15, 0.0), new Vec3(1.0, 0.0, 0.0), new Vec3(0.0, 0.0, 1.0), KICK_REACH, 0.15);
        puff(level, ParticleTypes.EXPLOSION, at.add(0.0, 0.3, 0.0), 4, 1.0, 0.0);
        playSound(ModSounds.SUPERSTAR_LANDS.get(), 2.5F, 0.8F);
        List<LivingEntity> met = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(at, at).inflate(KICK_REACH, 1.0, KICK_REACH).expandTowards(0.0, 1.5, 0.0),
                one -> SpiritProjectiles.mayStrike(this, one)
                        && one.position().subtract(at).horizontalDistance() <= KICK_REACH + one.getBbWidth() * 0.5);
        for (LivingEntity one : met) {
            if (one.hurt(source(STARS), harm(FOOT))) {
                Vec3 out = one.position().subtract(at).multiply(1.0, 0.0, 1.0);
                fling(one, out.lengthSqr() < 1.0E-4 ? way.multiply(1.0, 0.0, 1.0) : out.normalize(), 0.7, 0.5);
            }
        }
        return met;
    }

    /** A star shot from his hand the way he aims, through all it meets. Returns whom it struck. */
    public List<LivingEntity> shine(ServerLevel level, double reach, double width, double share) {
        playSound(ModSounds.SUPERSTAR_SHINES.get(), 2.5F, width > 1.5 ? 0.7F : 1.1F);
        CeroBeam.Shot shot = CeroBeam.fire(level, this, null, hand(), way,
                new CeroBeam.Spec(harm(share), reach, (float) width, 0.0F, 0.0F, 0, 0.8F, 0xFFD23C, 1, 0, false), STAR);
        CeroBeam.trace(level, this, shot, (float) width, 0xFFD23C, width > 1.5 ? 14 : 8);
        double far = shot.from().distanceTo(shot.to());
        for (double at = 1.0; at < far; at += width > 1.5 ? 3.5 : 2.5) {
            star(level, hand().add(way.scale(at)), side(), up(), width * 1.2, 0.3);
        }
        return shot.struck();
    }

    private Vec3 side() {
        Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0));
        return side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
    }

    private Vec3 up() {
        return side().cross(way).normalize();
    }

    /** The outline of a five-pointed star in this plane. */
    private void star(ServerLevel level, Vec3 middle, Vec3 across, Vec3 over, double size, double gap) {
        Vec3 last = null;
        for (int i = 0; i <= 10; i++) {
            double angle = Math.PI * i / 5.0, out = i % 2 == 0 ? size : size * 0.42;
            Vec3 point = middle.add(across.scale(Math.sin(angle) * out)).add(over.scale(Math.cos(angle) * out));
            if (last != null) {
                line(level, GOLD, last, point, gap);
            }
            last = point;
        }
    }

    // ---- His fan ----

    /** James cheers for him: a little of him mends, and he is a little stronger. */
    public void hearsCheer() {
        cheers = Math.min(MOST_CHEERS, cheers + 1);
        feelCheers();
        heal(getMaxHealth() * CHEER_MENDS);
        if (level() instanceof ServerLevel server) {
            puff(server, GOLD, chest(), 8, 0.6, 0.0);
        }
    }

    /** How many cheers he feels now. */
    public int cheers() {
        return cheers;
    }

    /** His fan, or null while he has none. */
    @Nullable
    public James james() {
        return james;
    }

    /** Ticks until James is here, or 0. */
    public int jamesIn() {
        return james == null ? (int) Mth.clamp(jamesAt - level().getGameTime(), 0L, JAMES_WAIT) : 0;
    }

    private void feelCheers() {
        feel(getAttribute(Attributes.ATTACK_DAMAGE), CHEER_BLOW);
        feel(getAttribute(Attributes.MOVEMENT_SPEED), CHEER_PACE);
    }

    private void feel(@Nullable AttributeInstance of, double each) {
        if (of != null) {
            of.removeModifier(CHEERS);
            if (cheers > 0) {
                of.addTransientModifier(new AttributeModifier(CHEERS, each * cheers, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    /** His fan is down, or gone: so is all that the cheers gave him, until he is back. */
    private void losesJames(ServerLevel level) {
        james = null;
        jamesAt = level.getGameTime() + JAMES_WAIT;
        cheers = 0;
        feelCheers();
        say(level, "message.bleach.superstar.silent");
    }

    private void say(ServerLevel level, String key) {
        BossBar.viewers(level, position()).forEach(each -> each.displayClientMessage(
                Component.translatable(key).withStyle(ChatFormatting.GOLD), true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (art() != KICK && isNoGravity()) {
            setNoGravity(false);
        }
        if (james != null && !james.isAlive()) {
            losesJames(server);
        } else if (james == null && server.getGameTime() >= jamesAt) {
            james = ModEntities.JAMES.get().create(server);
            james.follow(this);
            if (!server.addFreshEntity(james)) {
                james = null;
                jamesAt = server.getGameTime() + 40;
            }
        }
    }

    /** No bind keeps him down while James calls him. */
    @Override
    protected boolean unbroken(Art art) {
        return art == CHEERED || super.unbroken(art);
    }

    /** James's wait is kept, and one who was about to get up comes back on his feet. */
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("GettingUp", art() == CHEERED);
        tag.putInt("JamesIn", jamesIn());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        jamesAt = level().getGameTime() + tag.getInt("JamesIn");
        if (tag.getBoolean("GettingUp")) {
            setHealth(getMaxHealth() * UP_AGAIN);
        }
    }

    /** Nothing harms him while James calls him back to his feet, but what harms anything. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || art() == CHEERED && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** With James to cheer for him he goes down and gets up again; without, he falls as anyone does. */
    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide() && !dead && james != null && james.isAlive() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            setHealth(1.0F);
            begin(CHEERED);
            say((ServerLevel) level(), "message.bleach.superstar.down");
            return;
        }
        super.die(source);
    }

    /** His fan does not outstay him. */
    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (james != null && !level().isClientSide()) {
            james.withdraw();
        }
    }
}
