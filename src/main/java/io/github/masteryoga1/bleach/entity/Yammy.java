package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Vector3f;

/**
 * Yammy Llargo, the Diez Espada, the tallest of them sealed: tan, bald, bushy black hair at the sides of his head, the
 * lower jaw of his mask along his chin, the 10 on his left shoulder, and a white jacket open on the hole in his chest. He is
 * kept at his post on bare floor ({@code EspadaKeeper.YAMMY}), and an operator's summons may make another. He carries his
 * blade, Ira, but it is drawn sheathed at his hip ({@code YammyModel}). He strikes with his fist alone, and never untold
 * ({@link YammyFistGoal}), and takes no Sonído, which he is nowhere shown to use. A few blows while his fist sticks put him
 * on his back, and he gets up angry, for a time. A foe further off his breath draws to him ({@link GonzuiGoal}). The rest is
 * his kind's.
 *
 * <p>At half his health he draws it, once, to release it ({@link #release}): the sword is in his hand while his release holds
 * him, and as that ends it is gone and Ira's body comes ({@link #great}), 5 blocks by 8, with more health than he had
 * sealed. All he does and all that is done to him goes on so, at that size, but he walks his own way ({@link
 * YammyStrideGoal}), and neither pushes nor is pushed: a soul may stand under him, until he stamps ({@link StampGoal}). He
 * throws his Bala at a ring, as he tells his fist, and his Cero is wider and dark ({@link #ceroSpec}). The 1 is gone from his
 * number, though the seat is the tenth still ({@link #tattoo}). Felled, he is a man again.
 *
 * <p>But as Ira's bar runs dry it fills again, red, with a roar: his last rage ({@link #raging}), on two legs, faster, angry
 * to its end, with no stamp and three fists to a run ({@link ThreeFistsGoal}). It has no name.
 */
public class Yammy extends NamedEspada {
    /** How large he is beside any Arrancar NPC: 0.77 by 2.3 blocks. His box, eyes, muzzle and drawing all follow it. */
    public static final float SIZE = 1.278F;
    /** How far his mouth is under his eyes, in blocks at a size of 1. */
    public static final double MOUTH_DROP = 0.1;
    /**
     * What he does, synced so a client may pose him for it: nothing, his fist going up, in the floor, on his back; his sword
     * drawn, while his release holds him, or felled, a man in both though he is released; as Ira rearing, or throwing.
     */
    public static final byte NOTHING = 0, FIST = 1, DRIVEN = 2, DOWN = 3, DRAWN = 4, FELLED = 5, STAMP = 6, THROWN = 7;
    /** And in his last rage bent, both his hands in the floor; or asleep at home, on his back as he is put there. */
    public static final byte BENT = 8, ASLEEP = 9;
    /** Or breathing in, for his Gonzui, sealed or as Ira. */
    public static final byte BREATH = 10;
    /** How many seconds of nobody to fight send him to sleep: time for one thrown off his floor to step back on it. */
    private static final int NAP_SECONDS = 10;
    /** His box on his back, 1.6 by 0.9 blocks once his size is on it, as on every box of his. Public for the smoke test. */
    public static final EntityDimensions LYING = EntityDimensions.scalable(1.6F / SIZE, 0.9F / SIZE);
    /** Ira's size, over a box of its own: 5 blocks by 8, his eyes at 7.2; and 5 by 5 once his legs give. */
    public static final float IRA_SIZE = 4.444F;
    public static final EntityDimensions IRA = EntityDimensions.scalable(1.125F, 1.8F).withEyeHeight(1.62F),
            IRA_DOWN = EntityDimensions.scalable(1.125F, 1.125F);
    /** His last rage's: 4 blocks by 10, his eyes at 9. He never grows past it. */
    public static final float LAST_SIZE = 5.555F;
    public static final EntityDimensions LAST = EntityDimensions.scalable(0.72F, 1.8F).withEyeHeight(1.62F);
    /** How far behind his middle Ira's tail may end, in blocks at a size of 1: 11.1 at his. The model hangs it by this. */
    public static final float TAIL_END = 2.5F;
    /** Ira's reiryoku, over the fourth seat's, where he had the least of the ten. */
    public static final float IRA_REIRYOKU = 2_500.0F;
    /** What Ira's body adds, by modifiers never saved: his size, no shove that moves him, and a step of 2 blocks. */
    private static final Map<Holder<Attribute>, Double> IRA_BODY = Map.of(Attributes.SCALE, (double) IRA_SIZE - SIZE,
            Attributes.KNOCKBACK_RESISTANCE, 1.0, Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0,
            Attributes.STEP_HEIGHT, 1.4);
    private static final ResourceLocation IRA_BODY_ID = BleachMod.id("yammy_ira_body");
    private static final EntityDataAccessor<Byte> DATA_ACT =
            SynchedEntityData.defineId(Yammy.class, EntityDataSerializers.BYTE);
    /** Where on the floor his blow falls, from his feet, or zero with none told; the arm drawn on every client reads it. */
    private static final EntityDataAccessor<Vector3f> DATA_RING =
            SynchedEntityData.defineId(Yammy.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> DATA_ANGRY =
            SynchedEntityData.defineId(Yammy.class, EntityDataSerializers.BOOLEAN);
    private static final ResourceLocation ANGRY_PACE_ID = BleachMod.id("yammy_angry_pace");
    public static final ResourceKey<DamageType> FIST_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("yammy_fist"));
    public static final ResourceKey<DamageType> STAMP_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("yammy_stamp"));
    /** The cut of his uniform, and what Ira's body leaves of it: nothing. Declared before his row, which reads them. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("yammy_uniform")),
            BARE = new ArmorMaterial.Layer(BleachMod.id("yammy_uniform"), "_released", false);
    /**
     * The tenth seat, 1,500 maximum reiryoku, as little as a seat asks by default, and 360 health, both under Aaroniero's.
     * An Adjuchas's origin only because a row needs one: what Hollow he was is told nowhere. His first release comes at half
     * his health and gives him half as much again as he had, as the config may set it ({@link #healthShare}), the only one
     * of theirs to give more. A Privaron Espada's numbers, no Gran Rey Cero, and his Cero is the frame's own red.
     */
    public static final Row ROW = new Row(10, HollowTier.ADJUCHAS, 1_500.0F, BleachConfig.YAMMY_HEALTH,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.PURPLE, EspadaGround.YAMMY,
            new Look(1, ArrancarRank.Spot.SHOULDER_LEFT, UNIFORM, BARE, "ira", 0xC1442E, 0, 0),
            List.of(RELEASE_SHARE, 0.4F), 1.5F, BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /**
     * Ira's fist while it sticks in the floor, past his box, so that it may be struck there: whatever strikes it strikes him.
     * All else of him his box holds, and this too the rest of the time, shut to nothing at his middle ({@link #placeFist}).
     */
    private final GiantPart<?>[] parts;
    /** The game time his fist, by its goal, is free of the floor, he gets up, Ira comes or, felled, the barks do; or 0. */
    long freeAt;
    /** The game time his anger ends. Server side; never saved. */
    private long calmAt;
    /** The blows that count towards his next fall, whoever struck them; and where he stood at his last. Server side. */
    private int count;
    private Vec3 stood = Vec3.ZERO;
    /** For how many seconds he has been where he may sleep, with nobody he fights on his floor. Server side. */
    private int alone;
    /** How far over on his back he is, 0 to 1, a tick ago and now: a client draws him between them. */
    private float wasTipped, tipped;
    /** For how many ticks Ira has reared up, and how far, 0 to 1: down again on the tick he stamps. */
    private int rearing;
    private float wasReared, reared;

    /** His size stands from the first, as {@link Nnoitra}'s does; and his fist, for a world asks for parts but once. */
    public Yammy(EntityType<? extends Yammy> type, Level level) {
        super(type, level);
        parts = new GiantPart<?>[] {new GiantPart<Yammy>(this, 1.8F, 1.8F) {
            /** Shut, no blast finds it: it would harm him by that one point, whatever cover the rest of him has. */
            @Override
            public boolean ignoreExplosion(Explosion explosion) {
                return getBbWidth() == 0.0F;
            }
        }};
        // An id for himself and one for his fist, as the giants take them.
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        refreshDimensions();
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        // Null while he is being made; the constructor sets the ids again once his fist exists.
        if (parts != null) {
            parts[0].setId(id + 1);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    /** His fist in the floor in the middle of the ring, or shut inside him. On both sides, from what is synced. */
    private void placeFist() {
        Vec3 ring = great() && (act() == DRIVEN || act() == BENT) ? ring() : null;
        Vec3 at = ring != null ? ring : new Vec3(getX(), getY(0.5), getZ());
        parts[0].resize(ring == null ? 0.0F : raging() ? LAST_SIZE / IRA_SIZE : 1.0F);
        parts[0].placeAt(at.x, at.y, at.z);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        placeFist();
    }

    /** An Arrancar NPC's, at his size. */
    public static AttributeSupplier.Builder createAttributes() {
        return ArrancarNpc.createAttributes().add(Attributes.SCALE, SIZE);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, NOTHING);
        builder.define(DATA_RING, new Vector3f());
        builder.define(DATA_ANGRY, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ACT.equals(key)) {
            takeBody();
        }
    }

    /**
     * Takes the body his form and his act give him, Ira's or a man's, and its box, on both sides, whichever of the two a
     * client is told first. The server sets a small box about his middle, so as he lies down he is let down after; one over
     * 4 blocks it leaves where he stands, his feet on the same floor, whatever he then grows into.
     */
    private void takeBody() {
        IRA_BODY.forEach((attribute, more) -> {
            AttributeInstance his = getAttribute(attribute);
            if (his != null && great()) {
                double adds = raging() && attribute.equals(Attributes.SCALE) ? (double) LAST_SIZE - SIZE : more;
                his.addOrUpdateTransientModifier(
                        new AttributeModifier(IRA_BODY_ID, adds, AttributeModifier.Operation.ADD_VALUE));
            } else if (his != null) {
                his.removeModifier(IRA_BODY_ID);
            }
        });
        double floor = getY();
        refreshDimensions();
        if (getY() > floor) {
            move(MoverType.SELF, new Vec3(0.0, floor - getY(), 0.0));
        }
    }

    /** Whether his body is Ira's now: released, but for his release's hold and his fall. Both sides. */
    public boolean great() {
        return isReleased() && act() != DRAWN && act() != FELLED;
    }

    /** Whether it is his last rage's: from the blow that empties Ira's bar until he falls. Both sides. */
    public boolean raging() {
        return great() && form() == SECOND;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return raging() ? LAST : great() ? act() == DOWN ? IRA_DOWN : IRA : act() == DOWN || act() == ASLEEP ? LYING
                : super.getDefaultDimensions(pose);
    }

    /** By his body, not his form: in the hold, and felled, he is dressed. */
    @Override
    public ArmorMaterial.Layer uniform() {
        return great() ? BARE : UNIFORM;
    }

    /** By his body too: the 10 until Ira's has come, and again as he falls. */
    @Override
    public int tattooNumber() {
        return great() ? super.tattooNumber() : ROW.seat();
    }

    /** Ira's 0 is a numeral, the one nought drawn on anybody; his rank is the tenth seat still. */
    @Override
    public String tattoo() {
        return great() ? "0" : super.tattoo();
    }

    /** As Ira wide enough for his tail and his fist, whichever way he faces, and high enough for an arm put up. */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        double past = raging() ? YammyFistGoal.IRA_WITHIN : TAIL_END * IRA_SIZE + 1.0 - 0.5 * getBbWidth();
        return great() ? box.inflate(past, 4.0, past) : box;
    }

    /** Of two at one priority the first wins a tie: his Cero, stamp, fist and breath; and Ira's walk, over the blade's. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new YammyStrideGoal(this));
        super.registerGoals();
        goalSelector.addGoal(1, new StampGoal(this));
        goalSelector.addGoal(1, new YammyFistGoal(this));
        goalSelector.addGoal(1, new ThreeFistsGoal(this));
        goalSelector.addGoal(1, new GonzuiGoal(this));
    }

    /** As Ira he pushes nobody: he walks over a soul, and it between his legs. */
    @Override
    protected void doPush(Entity entity) {
        if (!great()) {
            super.doPush(entity);
        }
    }

    /** Nor does any body push him then, or count him in the press about it. */
    @Override
    public boolean isPushable() {
        return !great() && super.isPushable();
    }

    /**
     * Frees his fist, gets him up, brings Ira's body and calms him as each is due: here, for none of his goals runs while he
     * lies there or his release holds him.
     */
    @Override
    public void tick() {
        super.tick();
        placeFist();
        wasTipped = tipped;
        tipped = Mth.approach(tipped, act() == DOWN || act() == ASLEEP ? 1.0F : 0.0F, 0.2F);
        int stamps = BleachConfig.get(BleachConfig.YAMMY_STAMP_WIND_UP_TICKS);
        rearing = act() == STAMP ? rearing + 1 : 0;
        wasReared = reared;
        reared = rearing == 0 ? Mth.approach(reared, 0.0F, 0.25F)
                : Math.min(1.0F, Math.min(1.5F * rearing / stamps, 0.25F * Math.max(0, stamps - rearing)));
        if (!(level() instanceof ServerLevel server) || !isAlive()) {
            return;
        }
        long now = server.getGameTime(), since = now - freeAt;
        if (isBeaten()) {
            // The light has him by now: three small barks where he fell, and nothing to be seen there.
            if (since >= 0L && since <= 16L && since % 8L == 0L) {
                SpiritSenses.play(server, stood.x, stood.y, stood.z, ModSounds.YAMMY_BARK.get(), getSoundSource(), 1.0F, 1.0F,
                        false);
            }
            return;
        }
        if (freeAt != 0L && now >= freeAt) {
            switch (act()) {
                case DOWN -> getUp(server);
                case DRAWN -> grow(server);
                default -> endWindUp();
            }
        }
        if (angry() && now >= calmAt) {
            angryUntil(0L);
        } else if (angry() && tickCount % 4 == 0) {
            SpiritSenses.particles(server, ParticleTypes.CLOUD, getX(), getY(0.8), getZ(), 3, 0.4, 0.3, 0.4, 0.03);
        }
        // Whole again and with no foe, his next fight is a fresh one.
        if (getTarget() == null && getHealth() >= getMaxHealth()) {
            count = 0;
        }
    }

    /**
     * With nobody to fight for {@link #NAP_SECONDS} he lies down and sleeps, snoring now and then, until that ends: before
     * the frame challenges whoever has come, so that they hear his grumble and then his challenge.
     */
    @Override
    public void everySecond(List<? extends Player> souls) {
        if (tickCount % 20 == 0) {
            List<? extends Player> foes = souls.stream().filter(this::hunts).toList();
            alone = foes.isEmpty() && mayNap() ? alone + 1 : 0;
            if (act() == ASLEEP && alone == 0) {
                wakes(foes);
            } else if (act() == ASLEEP && alone % 4 == 0) {
                SpiritSenses.play(this, ModSounds.YAMMY_SNORE.get(), getSoundSource(), 1.0F, 1.0F, false);
            } else if (act() == NOTHING && alone >= NAP_SECONDS) {
                stopAll();
                setAct(ASLEEP, null);
            }
        }
        super.everySecond(souls);
    }

    /** Whether he may sleep: at home, on his own floor, sealed, whole and calm, held by nothing and with no foe. */
    private boolean mayNap() {
        return atHome() && standsOnGround(this) && !isReleased() && getHealth() >= getMaxHealth() && !angry()
                && getTarget() == null && !super.isImmobile() && !BakudoEffect.held(this) && !BakudoEffect.bound(this);
    }

    /** Whether he is angry, for a time after each fall. Both sides. */
    public boolean angry() {
        return entityData.get(DATA_ANGRY);
    }

    private boolean offBalance() {
        return (act() == DRIVEN || act() == STAMP) && !angry();
    }

    /**
     * On his back, or bent, a blow does him more harm, as Aaroniero bared, and still none past his floor. One counts towards
     * his fall if a creature struck it while he was off his balance, past the last one's half second (so an arrow and a
     * blade in one breath, or a whole volley, are one), and it took health and neither released nor beat him.
     * Any harm that takes health ends his Gonzui.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean counts = offBalance() && invulnerableTime <= Grimmjow.IMMUNE_ABOVE
                && source.getEntity() instanceof LivingEntity;
        boolean open = (act() == DOWN || act() == BENT) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        float before = getHealth();
        boolean landed = super.hurt(source,
                open ? (float) (amount * BleachConfig.get(BleachConfig.YAMMY_DOWN_MULTIPLIER)) : amount);
        if (landed && act() == ASLEEP && isAlive() && level() instanceof ServerLevel server) {
            wakes(hearers(server));
        }
        if (act() == BREATH && getHealth() < before) {
            endWindUp();
        }
        int needed = BleachConfig.get(BleachConfig.YAMMY_TOPPLE_BLOWS);
        if (counts && offBalance() && getHealth() < before && needed > 0 && level() instanceof ServerLevel server) {
            // Higher each time: all that tells a soul they are counted.
            float pitch = 0.6F + 0.6F * ++count / needed;
            SpiritSenses.play(this, ModSounds.YAMMY_GRUNT.get(), getSoundSource(), 1.5F, pitch, false);
            if (count >= needed) {
                goDown(server);
            }
        }
        return landed;
    }

    /** Puts him on his back. His goals stop first, for one that stops drops what he does. */
    private void goDown(ServerLevel server) {
        stopAll();
        count = 0;
        stood = position();
        setAct(DOWN, null);
        freeAt = server.getGameTime() + BleachConfig.get(BleachConfig.YAMMY_DOWN_TICKS);
        SpiritSenses.play(this, SoundEvents.GENERIC_BIG_FALL, getSoundSource(), 2.0F, 0.4F, false);
    }

    /** Wakes him where he lies, with a grumble to these souls. It is no fall: the blow that does it is as any other. */
    private void wakes(List<? extends Player> souls) {
        setAct(NOTHING, null);
        alone = 0;
        say(souls, "awake");
    }

    /** Gets him up, angry, with a shout: where he lies, or where he stood if a blow has sent him under something low. */
    private void getUp(ServerLevel server) {
        settle(NOTHING);
        if (!server.noCollision(this, getBoundingBox().deflate(1.0E-5))) {
            setPos(stood);
        }
        int seconds = BleachConfig.get(BleachConfig.YAMMY_ANGRY_SECONDS);
        if (seconds > 0) {
            angryUntil(server.getGameTime() + seconds * 20L);
            SpiritSenses.play(this, ModSounds.YAMMY_SHOUT.get(), getSoundSource(), 2.0F, 1.0F, false);
            say(hearers(server), "angry");
        }
    }

    /** Angry until this game time, or for 0 calm, his bar and his pace with it: one anger never adds to another. */
    private void angryUntil(long time) {
        calmAt = time;
        entityData.set(DATA_ANGRY, time != 0L);
        AttributeInstance pace = getAttribute(Attributes.MOVEMENT_SPEED);
        if (pace != null && time != 0L) {
            pace.addOrUpdateTransientModifier(
                    new AttributeModifier(ANGRY_PACE_ID, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (pace != null) {
            pace.removeModifier(ANGRY_PACE_ID);
        }
        restyleBar();
    }

    /** Ends whatever he does for this, his ring, the count and his anger: a release and his defeat find him up and calm. */
    private void settle(byte act) {
        setAct(act, null);
        freeAt = 0L;
        count = 0;
        angryUntil(0L);
    }

    /** Released, he is a man yet, his sword drawn ({@link #release}); released again, great at once, and angry to the end. */
    @Override
    protected void formChanged() {
        if (!level().isClientSide) {
            settle(form() == SECOND ? NOTHING : DRAWN);
            angryUntil(form() == SECOND ? Long.MAX_VALUE : 0L);
        }
        takeBody();
    }

    /** His last rage has no command: he roars, and says what he thinks of it. */
    @Override
    protected void call(ServerLevel server) {
        if (form() == SECOND) {
            SpiritSenses.play(this, ModSounds.YAMMY_SHOUT.get(), getSoundSource(), 4.0F, 0.4F, false);
            say(audience(server), Component.translatable("speech.bleach.yammy.last"));
        } else {
            super.call(server);
        }
    }

    /**
     * The frame's, but that he has Ira's reiryoku from then on, so a harder skin and more for who fells him; and Ira's body
     * only as its hold ends, or at once with none.
     */
    @Override
    public void release(int untouchableTicks) {
        byte before = form();
        super.release(untouchableTicks);
        if (form() == before || form() == SECOND || !(level() instanceof ServerLevel server)) {
            return;
        }
        soul().setMaxReiryoku(IRA_REIRYOKU);
        freeAt = server.getGameTime() + untouchableTicks;
        if (untouchableTicks <= 0) {
            grow(server);
        }
    }

    /**
     * His sword goes in motes and he is Ira, where he stood, with a shout deeper than any of his before; and he finds no
     * path from then on, whoever asks for one, so that nothing but {@link YammyStrideGoal} walks him, home or anywhere.
     */
    private void grow(ServerLevel server) {
        Vec3 sword = hand(getMainArm(), 1.0F);
        SpiritSenses.particles(server, ResurreccionEvents.dust(ROW.look().bladeColour()), sword.x, sword.y, sword.z, 40,
                0.3, 0.5, 0.3, 0.05);
        freeAt = 0L;
        navigation = new Gillian.Navigation(this, level());
        setAct(NOTHING, null);
        SpiritSenses.play(this, ModSounds.YAMMY_SHOUT.get(), getSoundSource(), 3.0F, 0.5F, false);
    }

    /** His released share is the config's, {@code yammy_released_health_share}, read as he releases. */
    @Override
    protected float healthShare(byte form) {
        return form == SEALED ? super.healthShare(form) : (float) BleachConfig.get(form == SECOND
                ? BleachConfig.YAMMY_LAST_HEALTH_SHARE : BleachConfig.YAMMY_RELEASED_HEALTH_SHARE);
    }

    /** Released, he taunts with a line of its own; and one blow may bring a sleeper to his taunt, who wakes first. */
    @Override
    protected void say(List<? extends Player> souls, String line) {
        if (act() == ASLEEP) {
            wakes(souls);
        }
        super.say(souls, isReleased() && line.equals("taunt") ? "taunt_released" : line);
    }

    /** He is the man again before a Negación comes for him, for it takes nobody over 4 blocks tall or 3 wide. */
    @Override
    protected void falls(ServerLevel server) {
        settle(FELLED);
        stood = position();
        freeAt = server.getGameTime() + 12L;
    }

    @Override
    protected BossEvent.BossBarColor barColour() {
        return angry() ? BossEvent.BossBarColor.RED : super.barColour();
    }

    /** Nor with his sword drawn, so that nothing of his begins in the tick his release's hold is over and he grows. */
    @Override
    public boolean isImmobile() {
        return super.isImmobile() || act() == DOWN || act() == DRAWN || act() == ASLEEP;
    }

    public float tipped(float partialTick) {
        return Mth.lerp(partialTick, wasTipped, tipped);
    }

    public float reared(float partialTick) {
        return Mth.lerp(partialTick, wasReared, reared);
    }

    public byte act() {
        return entityData.get(DATA_ACT);
    }

    /** The middle of the ring his blow falls in, or null with none told. Both sides. */
    @Nullable
    public Vec3 ring() {
        Vec3 off = new Vec3(entityData.get(DATA_RING));
        return off.equals(Vec3.ZERO) ? null : position().add(off);
    }

    /** Sets him to this, his blow told to fall here or, for null, nowhere; no clock ends it. Public for the smoke test. */
    public void setAct(byte act, @Nullable Vec3 ring) {
        entityData.set(DATA_ACT, act);
        entityData.set(DATA_RING, (ring == null ? Vec3.ZERO : ring.subtract(position())).toVector3f());
    }

    /** Not on his back, which would end as an art does while he cannot move. */
    @Override
    public boolean windingUp() {
        return act() == FIST || act() == DRIVEN || act() == STAMP || act() == THROWN || act() == BENT
                || act() == BREATH;
    }

    @Override
    protected void endWindUp() {
        if (windingUp()) {
            setAct(NOTHING, null);
            freeAt = 0L;
        }
    }

    @Override
    public boolean raisesArm(boolean main) {
        return main && act() == FIST;
    }

    @Override
    protected boolean strikesByHand() {
        return false;
    }

    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return false;
    }

    /** Not as Ira: it is measured from a fist 7 blocks up, and would find every soul at his feet. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return !great() && super.fireBala(target);
    }

    /** From his fist, where his Cero is from his mouth. */
    @Override
    protected Vec3 balaMuzzle() {
        return shortOfWall(hand(getMainArm(), 1.0F), 1.0F);
    }

    /** As Ira half as wide again, and dark with a red edge; its harm, its burst, its gather and its wait stay his kind's. */
    @Override
    public CeroBeam.Spec ceroSpec() {
        CeroBeam.Spec spec = super.ceroSpec();
        return !great() ? spec : new CeroBeam.Spec(spec.damage(), spec.range(), 1.5F * spec.radius(), spec.blastRadius(),
                spec.blastShare(), spec.maxBlocks(), spec.knockback(), CeroBeam.IRA_EDGE, spec.chargeTicks(),
                spec.aimLockTicks(), spec.breaksBlocks());
    }

    /** Before his mouth, where another's gathers before its eyes, and short of a wall as theirs. Both sides. */
    @Override
    public Vec3 ceroMuzzle(float partialTick) {
        return shortOfWall(getEyePosition(partialTick).add(0.0, -MOUTH_DROP * getScale(), 0.0)
                .add(getViewVector(partialTick).scale(MUZZLE_AHEAD * getScale())), partialTick);
    }
}
