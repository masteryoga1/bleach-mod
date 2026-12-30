package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.BankaiForms;
import io.github.masteryoga1.bleach.soul.Medallion;
import io.github.masteryoga1.bleach.soul.PowerLooks;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.world.SternritterKeeper;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit.BankaiAbility;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One of the Sternritter, the star cross knights, the best of the Wandenreich, each with a letter of its own from the
 * emperor. It fights by its letter's arts ({@link Art}), one at a time, each told by its body before it comes and aimed
 * no more in the last {@link #LOCK_TICKS} of the telling; keeps the distance it likes, by Hirenkyaku too; and at half its
 * health, once, puts on its Vollständig ({@link #RELEASE}), wings and halo, after which its arts come faster and harder.
 * Its medallion can take the Bankai of a player that has one out ({@link Medallion}); while it holds one it fights with
 * that too ({@link #STOLEN}), and has no Vollständig.
 * The emperor's own guard has no need of one ({@link Schutzstaffel}).
 * <p>
 * At home in Silbern ({@link SternritterKeeper}) it goes only for who comes into its chamber, and for who has struck it
 * as far as {@link #LEASH} from its seat; further off, or with no foe, it goes back there.
 */
public abstract class Sternritter extends WandenreichQuincy {
    /** How its body tells an art. */
    public enum Pose { POINT, SWING, GROUND, SPREAD, LIFT }

    /**
     * An art: the ticks it is told for, how often it strikes after that and every how many ticks, the ticks it stands
     * there when done, and those until its next.
     */
    public record Art(String name, Pose pose, int tell, int times, int every, int after, int rest) {
        public Art(String name, Pose pose, int tell, int after, int rest) {
            this(name, pose, tell, 1, 1, after, rest);
        }

        public int ticks() {
            return tell + (times - 1) * every + after;
        }
    }

    /** Its Vollständig coming over it: nothing harms it meanwhile. */
    public static final Art RELEASE = new Art("vollstandig", Pose.SPREAD, 30, 20, 10);
    /** Its medallion held up to a Bankai, which is taken as the telling ends. */
    public static final Art MEDALLION = new Art("medallion", Pose.POINT, 50, 10, 30);
    /** The Bankai its medallion holds let loose where its foe stands. */
    public static final Art STOLEN = new Art("stolen_bankai", Pose.SWING, 30, 12, 30);
    /** The arts every one of them has beside its own: {@link #DATA_ART} counts them down from -1. */
    private static final List<Art> SHARED = List.of(MEDALLION, STOLEN);
    private static final ResourceKey<DamageType> STOLEN_BANKAI =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("stolen_bankai"));
    /** How far its medallion reaches, and the share of its health a soul must strike off it to shake it off. */
    public static final double MEDALLION_REACH = 24.0;
    private static final float SHAKEN = 0.05F;
    /** Until its medallion tries again once it was shaken off, and until a stolen Bankai is let loose again. */
    private static final int MEDALLION_WAIT = 400, STOLEN_WAIT = 160;
    /** How wide a stolen Bankai strikes, and how hard, of its blow. */
    private static final double STOLEN_REACH = 3.5, STOLEN_BLOW = 1.4;
    /** What a Bankai with Hollow power in it does to the one whose medallion holds it, of its health. */
    private static final float POISON = 0.08F;
    /** The ticks before a first strike in which it aims no more. */
    public static final int LOCK_TICKS = 6;
    private static final float RELEASE_AT = 0.5F;
    /** In its Vollständig: what its rests shrink to, and its harm grows to. */
    private static final double RELEASED_REST = 0.65, RELEASED_BLOW = 1.2;
    protected static final int FLAG_RELEASED = 2;
    private static final int TIER = 5, EXPERIENCE = 120;
    /** Between one step of Hirenkyaku and the next; further off than this it steps up. */
    private static final int STEP_REST = 60;
    private static final double STEP_FAR = 16.0, STEP_MOST = 12.0, STEP_LEAST = 2.5;
    /** Ticks with no foe after which it mends, and how much of itself each second. */
    private static final int MENDS_AFTER = 300;
    /** How far from its seat it goes after a foe, how far it strolls, and the ticks with no foe after which it is back. */
    public static final double LEASH = 48.0;
    private static final int STROLLS = 6, HOME_AFTER = 100;
    private static final float MENDS = 0.02F;

    /** Its art now, by its place in {@link #arts}, from 1; 0 for none; and the world's time it began. */
    private static final EntityDataAccessor<Byte> DATA_ART = SynchedEntityData.defineId(Sternritter.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> DATA_ART_AT = SynchedEntityData.defineId(Sternritter.class, EntityDataSerializers.LONG);

    private final BossBar bar = new BossBar(this, nameKey(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    protected long artAt;
    /** Whom its medallion reaches for, its own health as it began, and whose Bankai it found it cannot hold. */
    @Nullable
    private ServerPlayer robbing;
    private float robbingFrom;
    private final Set<UUID> poisonous = new HashSet<>();
    private long medallionAt, stolenAt;
    /** The Bankai in its medallion, or null; and where it is about to be let loose. */
    @Nullable
    private Held held;
    private Vec3 marked = Vec3.ZERO;
    private int idle;
    /** Its chamber in Silbern, if this is its body at home there. Server side. */
    @Nullable
    private SternritterKeeper home;
    /** The way its art goes: a unit vector from its chest to its foe's middle, as it last aimed. */
    protected Vec3 way = new Vec3(0.0, 0.0, 1.0);

    protected Sternritter(EntityType<? extends Sternritter> type, Level level) {
        super(type, level);
        xpReward = EXPERIENCE;
    }

    // ---- What each is ----

    /** Its health and its blow before the config, its reiryoku. */
    protected abstract double health();

    protected abstract double blow();

    protected abstract float reiryoku();

    /** All its arts, {@link #RELEASE} first; the same list always. */
    public abstract List<Art> arts();

    /** Its next art for this foe so far away in sight, or null for none now. */
    @Nullable
    protected abstract Art choose(LivingEntity foe, double far);

    /** This art strikes, for the {@code beat}th time from 0. */
    protected abstract void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe);

    /** Each tick an art is told, for what is seen of it. */
    protected void tell(ServerLevel level, Art art, int age) {
    }

    /** The distances it likes to fight between. */
    protected abstract double near();

    protected abstract double far();

    /** What rises off it in its Vollständig. */
    protected abstract ParticleOptions aura();

    /** The share of its health at which its Vollständig comes over it. */
    protected float releaseAt() {
        return RELEASE_AT;
    }

    /** The ticks before this art's first strike in which it aims no more. */
    protected int lock(Art art) {
        return LOCK_TICKS;
    }

    /** Whether it knows where this foe is and may strike at it from here. */
    protected boolean finds(LivingEntity foe) {
        return hasLineOfSight(foe);
    }

    /** Whether at home it never leaves its room, whoever it fights. */
    protected boolean staysIn() {
        return false;
    }

    /** Whether it carries a medallion for the Bankai of others. */
    protected boolean robs() {
        return true;
    }

    /** Whether its bar is kept from everyone, as no fight is to be had with it now. */
    protected boolean barred() {
        return false;
    }

    /** Whether this is its body at home, in the room that is its own. Server side. */
    protected final boolean atHome() {
        return home != null;
    }

    /** Whether it may stand here: anywhere, or at home in its room. */
    protected final boolean mayStand(Vec3 place) {
        return home == null || home.home().holds(place);
    }

    private String nameKey() {
        return getType().getDescriptionId();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.SAFE_FALL_DISTANCE, 60.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ART, (byte) 0);
        builder.define(DATA_ART_AT, 0L);
    }

    @Override
    protected void setUp() {
        ensoul(TIER, reiryoku());
        weigh();
        setHealth(getMaxHealth());
        equip(EquipmentSlot.CHEST, new ItemStack(ModItems.WANDENREICH_COAT.get()));
        equip(EquipmentSlot.LEGS, new ItemStack(ModItems.WANDENREICH_TROUSERS.get()));
        equip(EquipmentSlot.FEET, new ItemStack(ModItems.WANDENREICH_BOOTS.get()));
    }

    private void weigh() {
        setBase(Attributes.MAX_HEALTH, health() * BleachConfig.get(BleachConfig.STERNRITTER_HEALTH));
        setBase(Attributes.ATTACK_DAMAGE, blow() * BleachConfig.get(BleachConfig.STERNRITTER_DAMAGE));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group) {
        setUp();
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    // ---- At home ----

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        home = level().isClientSide() ? null : SternritterKeeper.keeping(this);
        if (home != null) {
            restrictTo(BlockPos.containing(home.post()), STROLLS);
        }
    }

    @Override
    public boolean hunts(LivingEntity target) {
        return super.hunts(target) && (home == null || home.home().holds(target.position()) || isFoe(target) && withinLeash(target));
    }

    private boolean withinLeash(LivingEntity foe) {
        return foe.level() == level() && foe.position().closerThan(home.post(), LEASH);
    }

    /** Out of its chamber it goes with its chunk, unwritten, so that no other is met by an old one of its own there. */
    @Override
    public boolean saveAsPassenger(CompoundTag tag) {
        return (home == null || home.home().holds(position())) && super.saveAsPassenger(tag);
    }

    /** Whether it is too far from its seat for what it does; it then steps back there out of the shadows. */
    private boolean goesHome(ServerLevel server) {
        double far = position().distanceTo(home.post());
        boolean strayed = staysIn() && !home.home().holds(position());
        if (!strayed && far <= LEASH && (idle < HOME_AFTER || far <= STROLLS * 2.0)) {
            return false;
        }
        shadow(server);
        Art now = art();
        if (now == null || !unbroken(now)) {
            begin(null);
        }
        if (!strayed) {
            setTarget(null);
        }
        teleportTo(home.post().x, home.post().y, home.post().z);
        shadow(server);
        return true;
    }

    private void shadow(ServerLevel server) {
        puff(server, ParticleTypes.SQUID_INK, position().add(0.0, 0.8, 0.0), 24, 0.35, 0.02);
        playSound(ModSounds.WANDENREICH_SHADOW.get(), 1.0F, 1.0F);
    }

    /** From its chamber it steps through no gate. */
    @Override
    public boolean canUsePortal(boolean riding) {
        return home == null && super.canUsePortal(riding);
    }

    // ---- Its arts ----

    /** Its art now, or null. Both sides. */
    @Nullable
    public Art art() {
        int index = entityData.get(DATA_ART) - 1;
        if (index < -1) {
            return SHARED.get(Math.min(-index, SHARED.size() + 1) - 2);
        }
        return index >= 0 && index < arts().size() ? arts().get(index) : null;
    }

    /** Ticks since it began. Both sides. */
    public long artAge() {
        return level().getGameTime() - entityData.get(DATA_ART_AT);
    }

    /** Begins this art now, whatever it did, aimed at its foe; null for none. Server side. */
    public void begin(@Nullable Art art) {
        entityData.set(DATA_ART, (byte) (art == null ? 0 : SHARED.contains(art) ? -1 - SHARED.indexOf(art) : arts().indexOf(art) + 1));
        entityData.set(DATA_ART_AT, level().getGameTime());
        getNavigation().stop();
        if (art != null) {
            aim(getTarget());
            playSound(art == RELEASE ? ModSounds.STERNRITTER_RELEASE.get() : art == MEDALLION ? ModSounds.MEDALLION_REACHES.get()
                    : ModSounds.STERNRITTER_WINDS.get(), 2.0F, 1.0F);
        }
    }

    /** Whether it has put on its Vollständig. Both sides. */
    public boolean released() {
        return flag(FLAG_RELEASED);
    }

    /** Puts it on, or takes it off, at once. Server side. */
    public void setReleased(boolean released) {
        setFlag(FLAG_RELEASED, released);
        bar.restyle(released ? nameKey() + ".vollstandig" : nameKey(),
                released ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    }

    /** How far from where this foe is it aims: at the foe itself, but for those who see where it will be. */
    protected Vec3 foresees(LivingEntity foe) {
        return Vec3.ZERO;
    }

    /** How far this one will have gone in so many ticks if it goes on as it goes, no farther than this. */
    protected static Vec3 ahead(LivingEntity one, double ticks, double most) {
        Vec3 goes = one.getKnownMovement().multiply(ticks, 0.0, ticks);
        return goes.lengthSqr() > most * most ? goes.normalize().scale(most) : goes;
    }

    protected final void aim(@Nullable LivingEntity foe) {
        if (foe != null) {
            Vec3 to = foe.getBoundingBox().getCenter().add(foresees(foe)).subtract(chest());
            if (to.lengthSqr() > 1.0E-4) {
                way = to.normalize();
            }
        }
    }

    protected final Vec3 chest() {
        return position().add(0.0, getBbHeight() * 0.72, 0.0);
    }

    /** Its hand held out the way it aims. */
    protected final Vec3 hand() {
        return chest().add(way.scale(0.8));
    }

    /** This much of its blow, as this art deals it now. */
    protected final float harm(double share) {
        return (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * share * (released() ? RELEASED_BLOW : 1.0));
    }

    protected final DamageSource source(ResourceKey<DamageType> type) {
        return new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), this);
    }

    /** The world's time its next art may come, an art done, as its rest asks. */
    private long rested(Art art) {
        return level().getGameTime() + Math.round(art.rest * (released() ? RELEASED_REST : 1.0));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            if (bar.hidden() != barred()) {
                bar.setHidden(barred());
            }
            bar.tick();
        } else if (released() && isAlive() && random.nextInt(3) == 0) {
            level().addParticle(aura(), getRandomX(0.8), getRandomY(), getRandomZ(0.8), 0.0, 0.05, 0.0);
            level().addParticle(PowerTint.REISHI.wisp(0.3F, 12), getRandomX(0.7), getRandomY(), getRandomZ(0.7), 0.0, 0.08, 0.0);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (home != null && tickCount % 10 == 0) {
            // One it was set on when struck is given up by no goal of its own.
            if (getTarget() != null && !canAttack(getTarget())) {
                setTarget(null);
            }
            if (goesHome(server)) {
                return;
            }
        }
        LivingEntity foe = getTarget() != null && getTarget().isAlive() ? getTarget() : null;
        Art art = art();
        if (art != null) {
            carryOn(server, art, (int) artAge(), foe);
            return;
        }
        if (held != null && tickCount % 20 == 0 && !stillHolds(server)) {
            losesBankai(false);
        }
        if (!released() && held == null && getHealth() <= getMaxHealth() * releaseAt()) {
            begin(RELEASE);
            return;
        }
        if (foe == null) {
            if (++idle >= MENDS_AFTER && idle % 20 == 0) {
                heal(getMaxHealth() * MENDS);
                if (released() && getHealth() >= getMaxHealth()) {
                    setReleased(false);
                }
            }
            return;
        }
        idle = 0;
        double far = distanceTo(foe);
        if (!finds(foe) || BakudoEffect.bound(this)) {
            return;
        }
        if (server.getGameTime() >= artAt) {
            Art next = shared(server, foe, far);
            if (next == null) {
                next = choose(foe, far);
            }
            if (next != null) {
                begin(next);
                return;
            }
        }
        stepAbout(foe);
    }

    /** Whether a bind on it does not break off this art. */
    protected boolean unbroken(Art art) {
        return art == RELEASE;
    }

    private void carryOn(ServerLevel server, Art art, int age, @Nullable LivingEntity foe) {
        if (!unbroken(art) && age < art.tell && BakudoEffect.bound(this)) {
            begin(null);
            artAt = rested(art);
            return;
        }
        int struck = age - art.tell;
        // Aimed until shortly before its first strike, and again between strikes far enough apart to step out of; as it strikes,
        // only once it has.
        boolean between = struck >= 0 && art.every > lock(art) && struck % art.every < art.every - lock(art), strikes = struck % art.every == 0;
        if (struck < -lock(art) || between && !strikes) {
            aim(foe);
        }
        face();
        if (struck < 0) {
            if (art == MEDALLION) {
                reach(server, age);
            } else if (art == STOLEN) {
                gather(server, struck, foe);
            } else {
                tell(server, art, age);
            }
        } else if (struck % art.every == 0 && struck / art.every < art.times) {
            if (art == RELEASE) {
                release(server);
            } else if (art == MEDALLION) {
                rob();
            } else if (art == STOLEN) {
                loose(server);
            } else {
                strike(server, art, struck / art.every, foe);
            }
            if (between && art() == art) {
                aim(foe);
            }
        }
        if (age >= art.ticks() && art() == art) {
            begin(null);
            artAt = rested(art);
        }
    }

    /** Its Vollständig is on: a pillar of light, and whoever stands close is thrown back. */
    private void release(ServerLevel server) {
        setReleased(true);
        BluePillar.flare(server, position(), this, false);
        PowerLooks.release(this, PowerTint.REISHI, PowerLooks.BANKAI);
        for (LivingEntity near : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0),
                near -> near != this && canAttack(near))) {
            near.knockback(1.4, getX() - near.getX(), getZ() - near.getZ());
            near.hurtMarked = true;
        }
    }

    // ---- Its medallion ----

    /** A stolen Bankai: whose it is, its colour, and its spirit's art, by which it looks. */
    private record Held(UUID from, int colour, String of) {
        /** What is seen of it. */
        private ParticleOptions looks() {
            return switch (of) {
                case "two_clouds" -> ParticleTypes.CHERRY_LEAVES;
                case "great_cold", "white_out" -> ParticleTypes.SNOWFLAKE;
                case "remnant_flame" -> ParticleTypes.FLAME;
                default -> dust(colour);
            };
        }
    }

    private static ParticleOptions dust(int colour) {
        return new DustParticleOptions(Vec3.fromRGB24(colour).toVector3f(), 1.6F);
    }

    /** Whether its medallion holds somebody's Bankai. Server side. */
    public boolean holdsBankai() {
        return held != null;
    }

    /** Whether that is this soul's. */
    public boolean holdsBankaiOf(ServerPlayer soul) {
        return held != null && held.from.equals(soul.getUUID());
    }

    /** What its medallion has it do now: take a Bankai out near it, or let loose the one it holds; or null. */
    @Nullable
    private Art shared(ServerLevel level, LivingEntity foe, double far) {
        long now = level.getGameTime();
        if (held != null) {
            return now >= stolenAt && far < MEDALLION_REACH ? STOLEN : null;
        }
        if (released() || !robs() || now < medallionAt || !Medallion.enabled()) {
            return null;
        }
        robbing = level.getPlayers(each -> !poisonous.contains(each.getUUID()) && inReach(each)).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (robbing == null) {
            return null;
        }
        setTarget(robbing);
        robbingFrom = getHealth();
        return MEDALLION;
    }

    /** Whether its medallion could take what this soul has out, from where both stand. */
    private boolean inReach(ServerPlayer soul) {
        return Medallion.tempts(soul) && soul.level() == level() && distanceTo(soul) <= MEDALLION_REACH && canAttack(soul)
                && hasLineOfSight(soul);
    }

    /** The Bankai's power is drawn towards the medallion, till it is taken or the soul shakes it off. */
    private void reach(ServerLevel level, int age) {
        if (robbing == null || !inReach(robbing) || getHealth() < robbingFrom - getMaxHealth() * SHAKEN) {
            if (robbing != null) {
                robbing.displayClientMessage(Component.translatable("message.bleach.medallion.broken").withStyle(ChatFormatting.AQUA), true);
            }
            begin(null);
            medallionAt = level.getGameTime() + MEDALLION_WAIT;
            artAt = rested(MEDALLION);
            return;
        }
        if (age % 10 == 1) {
            robbing.displayClientMessage(Component.translatable("message.bleach.medallion.reaches",
                    Component.keybind("key.bleach.zanpakuto_seal")).withStyle(ChatFormatting.AQUA), true);
        }
        // From a step before the soul, not in its own eyes.
        Vec3 from = robbing.position().add(0.0, 0.8, 0.0).subtract(way.scale(1.8));
        ParticleOptions looks = dust(ZanpakutoItem.blade(robbing.getMainHandItem()).colour());
        if (age % 2 == 0) {
            // It comes the whole way as the telling ends.
            line(level, looks, from, from.lerp(hand(), Math.min(1.0, age / (double) (MEDALLION.tell - LOCK_TICKS))), 0.5);
        }
        puff(level, spark(), hand(), 1, 0.1, 0.0);
    }

    private void rob() {
        ServerPlayer soul = robbing;
        robbing = null;
        if (soul == null || !inReach(soul)) {
            return;
        }
        if (Medallion.poisoned(soul)) {
            poisonous.add(soul.getUUID());
            soul.displayClientMessage(Component.translatable("message.bleach.medallion.poisoned").withStyle(ChatFormatting.AQUA), true);
            playSound(ModSounds.STERNRITTER_HURT.get(), 1.5F, 0.8F);
            return;
        }
        Held taken = new Held(soul.getUUID(), ZanpakutoItem.blade(soul.getMainHandItem()).colour(),
                BankaiForms.held(soul, SoulLogic.get(soul)).map(BankaiAbility::getSerializedName).orElse(""));
        if (Medallion.take(this, soul)) {
            held = taken;
            stolenAt = level().getGameTime() + STOLEN_WAIT / 2;
        }
    }

    /** Whether the soul it robbed has not got its Bankai back; one that is away has not. */
    private boolean stillHolds(ServerLevel level) {
        ServerPlayer soul = level.getServer().getPlayerList().getPlayer(held.from);
        return Medallion.enabled() && (soul == null || SoulLogic.get(soul).zanpakuto().bankai().theft().by(getUUID()));
    }

    /** What its medallion held is gone from it, with Hollow power in it that harms it or without. */
    public void losesBankai(boolean poisoned) {
        held = null;
        medallionAt = level().getGameTime() + MEDALLION_WAIT;
        if (art() == STOLEN) {
            begin(null);
        }
        if (poisoned && level() instanceof ServerLevel server) {
            puff(server, ParticleTypes.SQUID_INK, hand(), 20, 0.3, 0.05);
            invulnerableTime = 0;
            hurt(damageSources().magic(), getMaxHealth() * POISON);
        }
    }

    /** A ring in its look about where the stolen Bankai will strike, which follows its foe until the last moment. */
    private void gather(ServerLevel level, int struck, @Nullable LivingEntity foe) {
        if (foe != null && struck < -2 * LOCK_TICKS) {
            marked = foe.position();
        }
        if (held == null) {
            return;
        }
        for (int i = 0; i < 12; i++) {
            Vec3 out = new Vec3(STOLEN_REACH, 0.2, 0.0).yRot((float) (Math.PI * (i / 6.0 + struck / 24.0)));
            puff(level, held.looks(), marked.add(out), 1, 0.05, 0.0);
        }
        puff(level, dust(held.colour), hand(), 3, 0.2, 0.0);
    }

    private void loose(ServerLevel level) {
        stolenAt = level.getGameTime() + STOLEN_WAIT;
        if (held == null) {
            return;
        }
        level.playSound(null, marked.x, marked.y, marked.z, ModSounds.STOLEN_BANKAI.get(), getSoundSource(), 2.0F, 1.0F);
        for (int high = 0; high < 5; high++) {
            puff(level, held.looks(), marked.add(0.0, 0.4 + high * 0.8, 0.0), 40, STOLEN_REACH * 0.45, 0.05);
            puff(level, dust(held.colour), marked.add(0.0, 0.4 + high * 0.8, 0.0), 10, STOLEN_REACH * 0.45, 0.0);
        }
        for (LivingEntity struck : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(marked, marked).inflate(STOLEN_REACH, 1.0, STOLEN_REACH).expandTowards(0.0, 3.0, 0.0),
                one -> SpiritProjectiles.mayStrike(this, one)
                        && one.position().subtract(marked).horizontalDistance() <= STOLEN_REACH + one.getBbWidth() * 0.5)) {
            struck.hurt(source(STOLEN_BANKAI), harm(STOLEN_BLOW));
        }
    }

    private void face() {
        float yaw = Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 20.0F);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        setXRot((float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** A step of Hirenkyaku up to a foe far off, or away from one too close. Returns whether it stepped. */
    private boolean stepAbout(LivingEntity foe) {
        Vec3 to = foe.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        double far = to.length();
        if (far > Math.max(STEP_FAR, far())) {
            return step(to, Math.min(STEP_MOST, far - far() + 1.0), STEP_LEAST, STEP_REST);
        }
        // Aside as much as away, to either hand, so that a wall behind it is no trap.
        return far < near() && step(to.scale(-1.0).yRot((random.nextBoolean() ? 1.0F : -1.0F) * (0.5F + random.nextFloat())),
                near() + 4.0, STEP_LEAST, STEP_REST);
    }

    // ---- How it carries itself ----

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Keep());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, WandenreichQuincy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Hollow.class, true));
    }

    /** Between the distances it likes, circling; still while an art lasts. */
    private final class Keep extends Goal {
        private int turn = 1, look;

        private Keep() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity foe = getTarget();
            if (foe == null || art() != null || BakudoEffect.bound(Sternritter.this)) {
                return;
            }
            getLookControl().setLookAt(foe, 30.0F, 30.0F);
            double far = distanceTo(foe);
            if (far > far() || !hasLineOfSight(foe)) {
                if (--look <= 0 || getNavigation().isDone()) {
                    look = 10;
                    getNavigation().moveTo(foe, 1.1);
                }
                return;
            }
            getNavigation().stop();
            if (--look <= 0) {
                look = 30 + random.nextInt(30);
                turn = -turn;
            }
            getMoveControl().strafe(far < near() ? -0.6F : 0.0F, 0.45F * turn);
        }
    }

    // ---- What strikes it ----

    /**
     * Nothing harms it while its Vollständig comes over it, and at home nothing from a foe further off than it would go
     * after, but what harms anything.
     */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (art() == RELEASE || home != null && source.getEntity() instanceof LivingEntity foe && !withinLeash(foe));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead) {
            entityData.set(DATA_ART, (byte) 0);
            if (held != null) {
                Medallion.fell(this, held.from);
                held = null;
            }
            if (home != null) {
                Medallion.fellAtHome(this);
            }
        }
    }

    /** It takes what its medallion holds with it, also if its chunk went from under it before. */
    @Override
    public void withdraw() {
        if (held != null) {
            Medallion.gone(this, held.from);
            held = null;
        }
        super.withdraw();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.forget(player);
    }

    // ---- Its bow, which it leaves to its soldiers ----

    @Override
    public int shotInterval() {
        return 20;
    }

    @Override
    public float minRange() {
        return (float) near();
    }

    @Override
    public float maxRange() {
        return (float) far();
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        QuincyArcher.loose(this, target, harm(0.5), 1.0F);
    }

    // ---- Saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Released", released());
        if (held != null) {
            tag.putUUID("HeldFrom", held.from);
            tag.putInt("HeldColour", held.colour);
            tag.putString("HeldOf", held.of);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        float share = getHealth() / getMaxHealth();
        weigh();
        setHealth(share * getMaxHealth());
        if (tag.getBoolean("Released")) {
            setReleased(true);
        }
        held = tag.hasUUID("HeldFrom") ? new Held(tag.getUUID("HeldFrom"), tag.getInt("HeldColour"), tag.getString("HeldOf")) : null;
    }

    // ---- What is heard ----

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.STERNRITTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.STERNRITTER_DEATH.get();
    }

    protected final void puff(ServerLevel level, ParticleOptions what, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(what, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    /** A line of this from one place to the next, one each {@code gap} blocks. */
    protected final void line(ServerLevel level, ParticleOptions what, Vec3 from, Vec3 to, double gap) {
        double length = from.distanceTo(to);
        for (double at = 0.0; at < length; at += gap) {
            Vec3 spot = from.lerp(to, at / length);
            level.sendParticles(what, spot.x, spot.y, spot.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    /** The ground under this place, at most so far down, or null for none. */
    @Nullable
    protected final Vec3 ground(ServerLevel level, Vec3 over, double down) {
        HitResult hit = SpiritClip.clip(level, new ClipContext(over, over.subtract(0.0, down, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).block();
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    /** Whoever it may strike within this far of a place, with neither a wall nor a Dankū between. */
    protected final List<LivingEntity> openTo(ServerLevel level, Vec3 at, double reach) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(reach), one -> SpiritProjectiles.mayStrike(this, one)
                && one.getBoundingBox().distanceToSqr(at) <= reach * reach && CeroBeam.inTheOpen(level, at, one.getBoundingBox())
                && !DankuWall.shelters(level, at, one.getBoundingBox().getCenter(), this, DankuWall.Art.BALA));
    }

    protected final ParticleOptions spark() {
        return ParticleTypes.END_ROD;
    }
}
