package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.friends.TookPart;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.BankaiForms;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.WarDeeds;
import io.github.masteryoga1.bleach.world.SternritterKeeper;
import io.github.masteryoga1.bleach.world.WahrweltPlan;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Yhwach, Sternritter "A", The Almighty, emperor of the Wandenreich and father of the Quincy, on the throne over Wahrwelt.
 * He sleeps there, and nothing touches him, as long as Haschwalth stands in the hall below and bears his power
 * ({@link #asleep}). Awake he fights with a sword and a great bow of light, shuts his foes in or out with a ring of light,
 * has his blood run over the ground, and takes back what he gave every soul ({@link #AUSWAHLEN}).
 * <p>
 * At half his health he opens the eyes of The Almighty. He aims at where a foe will be, foresees blows that find him idle
 * ({@link #sawComing}), breaks a Bankai he sees, and drowns the floor in darkness; felled, he rewrites
 * it, twice ({@link #REWRITES}). Still silver ({@link #pierce}) shuts those eyes for a while: then he does none of this, and
 * felled then he is dead.
 */
public class Yhwach extends Schutzstaffel {
    public static final Art CUT = new Art("royal_cut", Pose.SWING, 16, 2, 14, 8, 14),
            SANKT_BOGEN = new Art("sankt_bogen", Pose.POINT, 26, 3, 14, 8, 22),
            SANKT_ZWINGER = new Art("sankt_zwinger", Pose.GROUND, 28, 10, 18),
            ANHABEN = new Art("blut_vene_anhaben", Pose.SPREAD, 24, 6, 10, 8, 20),
            AUSWAHLEN = new Art("auswahlen", Pose.LIFT, 44, 10, 24),
            BREAKS = new Art("breaks_what_comes", Pose.POINT, 40, 8, 20),
            DARKNESS = new Art("darkness", Pose.SPREAD, 36, 3, 28, 10, 24),
            REWRITES = new Art("rewrites", Pose.SPREAD, 40, 14, 10);
    private static final List<Art> ARTS = List.of(RELEASE, CUT, SANKT_BOGEN, SANKT_ZWINGER, ANHABEN, AUSWAHLEN, BREAKS, DARKNESS, REWRITES);
    public static final ResourceKey<DamageType> BOW = type("sankt_bogen"), RING = type("sankt_zwinger"), BLOOD = type("blut_vene_anhaben"),
            CHOSEN = type("auswahlen"), ALMIGHTY = type("the_almighty");
    private static final CeroBeam.Kind ARROW = new CeroBeam.Kind(BOW, true, Integer.MAX_VALUE);
    private static final ParticleOptions BLUE = dust(0x8CC8FF, 1.4F), DARK = dust(0x14060C, 2.2F), RED = dust(0x8C1020, 1.5F),
            SILVER = dust(0xDCE4EC, 1.2F);
    private static final int LIGHT = 0x9CD0FF;
    /** What each deals of his blow. */
    private static final double CUTS = 1.0, SHOOTS = 0.9, BURNS = 0.9, BLEEDS = 0.45, TAKES = 1.2, BROKEN = 0.6, DROWNS = 1.35;
    private static final double CUT_REACH = 5.0, BOW_REACH = 44.0;
    private static final float CUT_SWEEP = 150.0F;
    /** The ring of light: how wide, how long it stands, and until one it burned is burned again. */
    public static final double RING_WIDE = 9.0;
    private static final int RING_LASTS = 200, RING_AGAIN = 20, RING_PILLARS = 5;
    /** How far his blood runs at first, and how much farther each beat. */
    private static final double BLOOD_FROM = 3.0, BLOOD_MORE = 1.1;
    /** Auswählen: whom it reaches, how wide each pillar is, how long before it comes its place stands fast, what it draws off, and mends him by for each. */
    private static final double TAKES_REACH = 40.0, TAKES_WIDE = 2.4, DRAWS = 0.12;
    private static final int TAKES_FAST = 14;
    private static final float TAKES_MENDS = 0.04F;
    /** The darkness: how far it lies, in how many wedges, every other of them at a time, and how high it drowns. */
    public static final double DARK_REACH = 22.0;
    public static final int WEDGES = 8;
    private static final double DARK_HIGH = 3.0, DARK_DEEP = 4.0;
    private static final double BREAKS_REACH = 28.0;
    /** Until each comes again. */
    private static final int BOW_WAIT = 80, RING_WAIT = 560, BLOOD_WAIT = 260, TAKES_WAIT = 380, BREAKS_WAIT = 400, DARK_WAIT = 320, FIRST = 120;
    /** Between two blows he foresees, and the ticks ahead he aims, at most how far. */
    private static final int FORESEES_EVERY = 60;
    private static final double FORESEES_FAR = 5.0;
    /** How often he rewrites his death, and with how much of his health he then stands there. */
    public static final int REWRITTEN = 2;
    private static final float[] STANDS_WITH = {0.4F, 0.3F};
    /** How long still silver shuts his eyes, how much harder blows then strike, and how long he reels from it. */
    public static final int SILVER_TICKS = 160;
    private static final float SILVER_HARDER = 1.25F, SILVER_BLOW = 12.0F;
    private static final int REELS = 30;
    private static final int FLAG_ASLEEP = 4, FLAG_SILVER = 8;
    private static final double SCALE = 1.2, TOLD_WITHIN = 24.0;
    private static final int EXPERIENCE = 1000;

    /** Where Auswählen comes down for each he chose. */
    private final Map<UUID, Vec3> chosen = new HashMap<>();
    /** Who has harmed him in this fight. */
    private final Set<UUID> foes = new HashSet<>();
    /** The ring of light: its middle, or null for none; the world's time it goes; who stood in it a tick ago, and who was burned when. */
    @Nullable
    private Vec3 ring;
    private long ringEnds;
    private final Map<UUID, Boolean> within = new HashMap<>();
    private final Map<UUID, Long> burned = new HashMap<>();
    @Nullable
    private ServerPlayer breaking;
    private double turn;
    /** The wedges that are dark now, or null. */
    @Nullable
    private Sphere dark;
    private long bowAt, ringAt = -1L, bloodAt, takesAt, breaksAt, darkAt, foresawAt, silverEnds;
    private int rewritten;

    public Yhwach(EntityType<? extends Yhwach> type, Level level) {
        super(type, level);
        xpReward = EXPERIENCE;
    }

    private static ResourceKey<DamageType> type(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id(name));
    }

    private static ParticleOptions dust(int colour, float size) {
        return new DustParticleOptions(Vec3.fromRGB24(colour).toVector3f(), size);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Sternritter.createAttributes().add(Attributes.SCALE, SCALE).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected double health() {
        return 600.0;
    }

    @Override
    protected double blow() {
        return 17.0;
    }

    @Override
    protected float reiryoku() {
        return 8000.0F;
    }

    @Override
    public String milestone() {
        return Milestones.YHWACH;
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
        return CUT_REACH - 1.0;
    }

    @Override
    protected ParticleOptions aura() {
        return DARK;
    }

    // ---- His sleep ----

    /** Whether he sleeps on his throne: nothing wakes him but Haschwalth's fall, and nothing harms him. Both sides. */
    public boolean asleep() {
        return flag(FLAG_ASLEEP);
    }

    /** Lays him to sleep, whole again, or wakes him. Server side. */
    public void setAsleep(boolean asleep) {
        if (asleep == asleep()) {
            return;
        }
        setFlag(FLAG_ASLEEP, asleep);
        if (asleep) {
            begin(null);
            setTarget(null);
            setReleased(false);
            setFlag(FLAG_SILVER, false);
            setHealth(getMaxHealth());
            settle();
        } else if (level() instanceof ServerLevel server) {
            playSound(ModSounds.ALMIGHTY_WAKES.get(), 4.0F, 0.8F);
            puff(server, BLUE, chest(), 60, 0.6, 0.1);
            tells("message.bleach.almighty.wakes", ChatFormatting.AQUA);
        }
    }

    /** The fight is over, and he is whole: he has all of his lives again, and nothing of it is left standing. */
    private void settle() {
        rewritten = 0;
        ringAt = -1L;
        ring = null;
        foes.clear();
        TookPart.forget(this);
    }

    /**
     * At home he sleeps while his right hand may stand below, and wakes once that one is felled; not out of the middle of a
     * fight. Where that one is back as soon as it is felled, he never sleeps, or nobody could ever wake him.
     */
    private void sleepOrWake(ServerLevel level) {
        if (!atHome()) {
            return;
        }
        boolean borne = SternritterKeeper.stands(level.getServer(), "haschwalth") && BleachConfig.get(BleachConfig.STERNRITTER_RETURN_DAYS) > 0;
        if (borne && !asleep() && getTarget() == null) {
            setAsleep(true);
        } else if (!borne && asleep()) {
            setAsleep(false);
        }
        if (!asleep()) {
            return;
        }
        if (position().distanceToSqr(WahrweltPlan.SEAT) > 0.25) {
            moveTo(WahrweltPlan.SEAT.x, WahrweltPlan.SEAT.y, WahrweltPlan.SEAT.z, 0.0F, 0.0F);
        }
        if (tickCount % 100 == 0) {
            level.getPlayers(each -> each.distanceTo(this) < TOLD_WITHIN && SoulLogic.seesSpirits(each)).forEach(each ->
                    each.displayClientMessage(Component.translatable("message.bleach.almighty.sleeps").withStyle(ChatFormatting.AQUA), true));
        }
    }

    /** He is asleep from the first, before anyone in his hall can wake him. */
    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level() instanceof ServerLevel server) {
            sleepOrWake(server);
        }
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || asleep();
    }

    @Override
    public boolean hunts(LivingEntity target) {
        return !asleep() && super.hunts(target);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !asleep() && super.canAttack(target);
    }

    @Override
    protected boolean barred() {
        return asleep();
    }

    // ---- The Almighty ----

    /** Whether still silver is in him, and his eyes shut. Both sides. */
    public boolean silvered() {
        return flag(FLAG_SILVER);
    }

    /** Whether he sees what will be, and changes it. Both sides. */
    public boolean sees() {
        return released() && !silvered();
    }

    /** How often he has rewritten his death. Server side. */
    public int rewritten() {
        return rewritten;
    }

    @Override
    protected Vec3 foresees(LivingEntity foe) {
        return sees() ? ahead(foe, LOCK_TICKS, FORESEES_FAR) : Vec3.ZERO;
    }

    /**
     * Whether he has seen this blow before it was struck: one each {@link #FORESEES_EVERY} ticks, and only while he does
     * nothing else. He is no longer there then, but behind who struck, his sword up.
     */
    private boolean sawComing(LivingEntity by, float amount) {
        long now = level().getGameTime();
        if (!sees() || art() != null || amount < 1.0F || now < foresawAt || BakudoEffect.bound(this) || !(level() instanceof ServerLevel server)
                || distanceTo(by) > BREAKS_REACH || !SpiritProjectiles.mayStrike(this, by)) {
            return false;
        }
        foresawAt = now + FORESEES_EVERY;
        playSound(ModSounds.ALMIGHTY_FORESEES.get(), 2.0F, 1.0F);
        puff(server, DARK, chest(), 30, 0.5, 0.05);
        Vec3 behind = by.position().subtract(Vec3.directionFromRotation(0.0F, by.getYRot()).scale(2.4)), floor = ground(server, behind.add(0.0, 1.0, 0.0), 2.5);
        if (floor != null && mayStand(floor) && server.noCollision(this, getDimensions(getPose()).makeBoundingBox(floor))) {
            teleportTo(floor.x, floor.y, floor.z);
            puff(server, DARK, chest(), 30, 0.5, 0.05);
        }
        setTarget(by);
        begin(CUT);
        if (by instanceof ServerPlayer soul) {
            soul.displayClientMessage(Component.translatable("message.bleach.almighty.foresees").withStyle(ChatFormatting.DARK_RED), true);
        }
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide() || !(source.getEntity() instanceof LivingEntity by) || by == this || !isAlive() || isInvulnerableTo(source)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        // Still silver is a piece of what he took himself: he does not see it come.
        if (source.getDirectEntity() instanceof Dart dart && dart.kind() == Dart.Kind.STILL_SILVER) {
            return pierce(by);
        }
        if (sawComing(by, amount)) {
            return false;
        }
        foes.add(by.getUUID());
        return super.hurt(source, silvered() ? amount * SILVER_HARDER : amount);
    }

    /**
     * Still silver has struck him. It shuts the eyes of The Almighty, if they are open, whatever he was about; before that
     * there is nothing for it to shut. Returns whether it stays in him.
     */
    public boolean pierce(LivingEntity by) {
        if (!released() || isInvulnerableTo(damageSources().mobAttack(by)) || !(level() instanceof ServerLevel server)) {
            return false;
        }
        silverEnds = server.getGameTime() + SILVER_TICKS;
        setFlag(FLAG_SILVER, true);
        begin(null);
        artAt = server.getGameTime() + REELS;
        playSound(ModSounds.STILL_SILVER_PIERCES.get(), 3.0F, 1.0F);
        puff(server, SILVER, chest(), 50, 0.4, 0.2);
        tells("message.bleach.almighty.silver", ChatFormatting.WHITE);
        if (by instanceof ServerPlayer soul) {
            Milestones.grant(soul, Milestones.STILL_SILVER);
        }
        invulnerableTime = 0;
        hurt(damageSources().mobAttack(by), SILVER_BLOW);
        return true;
    }

    @Override
    @Nullable
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (ringAt < 0L) {
            ringAt = now + FIRST;
            takesAt = now + FIRST * 2;
        }
        if (sees()) {
            if (now >= breaksAt && toBreak() != null) {
                return BREAKS;
            }
            if (now >= darkAt && far < DARK_REACH - 6.0) {
                return DARKNESS;
            }
        }
        if (now >= takesAt && far < TAKES_REACH) {
            return AUSWAHLEN;
        }
        if (now >= ringAt && far < RING_WIDE - 2.0) {
            return SANKT_ZWINGER;
        }
        if (now >= bloodAt && far < BLOOD_FROM + 1.0) {
            return ANHABEN;
        }
        if (far < CUT_REACH - 0.5) {
            return CUT;
        }
        return now >= bowAt && far < BOW_REACH - 4.0 ? SANKT_BOGEN : null;
    }

    // ---- What is seen of an art ----

    @Override
    public void begin(@Nullable Art art) {
        super.begin(art);
        long now = level().getGameTime();
        if (dark != null) {
            dark.end();
            dark = null;
        }
        if (art == SANKT_BOGEN) {
            bowAt = now + BOW_WAIT;
        } else if (art == SANKT_ZWINGER) {
            ringAt = now + RING_WAIT;
        } else if (art == ANHABEN) {
            bloodAt = now + BLOOD_WAIT;
        } else if (art == AUSWAHLEN) {
            takesAt = now + TAKES_WAIT;
            chosen.clear();
            tells("message.bleach.almighty.chooses", ChatFormatting.AQUA);
        } else if (art == BREAKS) {
            breaksAt = now + BREAKS_WAIT;
            breaking = toBreak();
            if (breaking != null) {
                aim(breaking);
            }
        } else if (art == DARKNESS) {
            darkAt = now + DARK_WAIT;
            turn = random.nextDouble() * Math.PI * 2.0;
            playSound(ModSounds.ALMIGHTY_DARKENS.get(), 3.0F, 0.7F);
            darkens(0, art.tell());
        }
    }

    @Override
    protected void tell(ServerLevel level, Art art, int age) {
        if (art == CUT) {
            puff(level, BLUE, hand(), 2, 0.25, 0.0);
        } else if (art == SANKT_BOGEN) {
            bow(level, age);
        } else if (art == SANKT_ZWINGER) {
            circle(level, BLUE, position(), RING_WIDE, 20, age * 0.05);
        } else if (art == ANHABEN) {
            circle(level, RED, position(), BLOOD_FROM * age / art.tell(), 10, age * 0.1);
        } else if (art == AUSWAHLEN) {
            chooses(level, age);
        } else if (art == BREAKS) {
            looksAt(level, age);
        } else if (art == REWRITES && age % 2 == 0) {
            puff(level, DARK, position().add(0.0, 1.0, 0.0), 20, 1.2, 0.02);
            circle(level, RED, position(), 4.0 * (1.0 - age / (double) art.tell()), 12, age * 0.2);
        }
    }

    /** His great bow, a bend of light before him, and the line it is drawn along. */
    private void bow(ServerLevel level, int age) {
        Vec3 side = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize(), up = side.cross(way).normalize();
        for (int i = -6; i <= 6; i++) {
            double bend = i / 6.0;
            puff(level, BLUE, hand().add(up.scale(bend * 2.2)).subtract(way.scale(bend * bend * 0.9)), 1, 0.02, 0.0);
        }
        if (age % 2 == 0) {
            CeroBeam.trace(level, this, new CeroBeam.Shot(hand(), hand().add(way.scale(BOW_REACH)), false, false, List.of(), 0), 0.05F, LIGHT, 3);
        }
    }

    private void circle(ServerLevel level, ParticleOptions what, Vec3 middle, double wide, int marks, double from) {
        for (int i = 0; i < marks; i++) {
            double angle = from + Math.PI * 2.0 * i / marks;
            puff(level, what, middle.add(Math.cos(angle) * wide, 0.15, Math.sin(angle) * wide), 1, 0.03, 0.0);
        }
    }

    private void tells(String key, ChatFormatting colour) {
        if (level() instanceof ServerLevel server) {
            BossBar.viewers(server, position()).forEach(each -> each.displayClientMessage(Component.translatable(key).withStyle(colour), true));
        }
    }

    // ---- His arts ----

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == CUT) {
            cut(level, beat);
        } else if (art == SANKT_BOGEN) {
            shoot(level);
        } else if (art == SANKT_ZWINGER) {
            raise(level);
        } else if (art == ANHABEN) {
            bleed(level, beat);
        } else if (art == AUSWAHLEN) {
            take(level);
        } else if (art == BREAKS) {
            breakBankai(level);
        } else if (art == DARKNESS) {
            drown(level, beat);
        } else if (art == REWRITES) {
            rise(level);
        }
    }

    /** All before him, as far as his sword goes. A shield holds it off. */
    public List<LivingEntity> cut(ServerLevel level, int beat) {
        playSound(ModSounds.ALMIGHTY_CUTS.get(), 2.0F, beat == 0 ? 0.8F : 0.95F);
        Vec3 along = way.multiply(1.0, 0.0, 1.0).normalize(), from = position().add(0.0, 1.0, 0.0);
        for (int i = -4; i <= 4; i++) {
            puff(level, sees() ? DARK : BLUE, from.add(along.yRot((float) Math.toRadians(i * CUT_SWEEP / 9.0F)).scale(CUT_REACH - 1.0)), 4, 0.3, 0.0);
        }
        puff(level, ParticleTypes.SWEEP_ATTACK, from.add(along.scale(2.0)), 3, 0.6, 0.0);
        List<LivingEntity> struck = CeroBeam.inCone(level, this, from, along, CUT_REACH, CUT_SWEEP);
        struck.forEach(one -> one.hurt(level.damageSources().mobAttack(this), harm(CUTS)));
        return struck;
    }

    /** An arrow off his great bow, through all in its way. A shield turns it. */
    private void shoot(ServerLevel level) {
        playSound(ModSounds.ALMIGHTY_SHOOTS.get(), 2.5F, 0.7F);
        CeroBeam.Shot shot = CeroBeam.fire(level, this, null, hand(), way,
                new CeroBeam.Spec(harm(SHOOTS), BOW_REACH, 0.5F, 0.0F, 0.0F, 0, 0.6F, LIGHT, 1, 0, false), ARROW);
        CeroBeam.trace(level, this, shot, 0.5F, LIGHT, 9);
    }

    // ---- Sankt Zwinger ----

    /** The ring stands about where he is, five pillars of light on it: who crosses it, in or out, is burned. */
    public void raise(ServerLevel level) {
        ring = position();
        ringEnds = level.getGameTime() + RING_LASTS;
        within.clear();
        burned.clear();
        playSound(ModSounds.ALMIGHTY_RAISES.get(), 3.0F, 1.0F);
        for (int i = 0; i < RING_PILLARS; i++) {
            double angle = Math.PI * 2.0 * i / RING_PILLARS;
            Vec3 foot = ring.add(Math.cos(angle) * RING_WIDE, 0.0, Math.sin(angle) * RING_WIDE);
            CeroBeam.trace(level, null, new CeroBeam.Shot(foot, foot.add(0.0, 14.0, 0.0), false, false, List.of(), 0), 0.25F, LIGHT, RING_LASTS);
        }
    }

    /** Whether his ring of light stands. Server side. */
    public boolean ringed() {
        return ring != null;
    }

    private void keepRing(ServerLevel level) {
        if (ring == null) {
            return;
        }
        long now = level.getGameTime();
        if (now >= ringEnds) {
            ring = null;
            return;
        }
        circle(level, BLUE, ring, RING_WIDE, 24, now * 0.07);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, new AABB(ring, ring).inflate(RING_WIDE + 6.0, 0.0, RING_WIDE + 6.0)
                .expandTowards(0.0, 8.0, 0.0).expandTowards(0.0, -1.5, 0.0), one -> SpiritProjectiles.mayStrike(this, one))) {
            boolean in = one.position().subtract(ring).horizontalDistance() < RING_WIDE;
            Boolean was = within.put(one.getUUID(), in);
            if (was == null || was == in || now < burned.getOrDefault(one.getUUID(), 0L)) {
                continue;
            }
            burned.put(one.getUUID(), now + RING_AGAIN);
            one.hurt(source(RING), harm(BURNS));
            level.playSound(null, one.blockPosition(), ModSounds.ALMIGHTY_BURNS.get(), getSoundSource(), 1.5F, 1.2F);
            puff(level, BLUE, one.getBoundingBox().getCenter(), 20, 0.4, 0.05);
        }
    }

    // ---- Blut Vene Anhaben ----

    /** His blood runs out over the ground about him, farther each beat, and into whoever stands on it. */
    private void bleed(ServerLevel level, int beat) {
        double wide = BLOOD_FROM + BLOOD_MORE * beat;
        playSound(ModSounds.ALMIGHTY_BLEEDS.get(), 1.5F, 0.8F + 0.05F * beat);
        for (double at = 1.0; at <= wide; at += 1.0) {
            circle(level, RED, position(), at, (int) (at * 5.0), beat + at);
        }
        for (LivingEntity one : about(level, wide, 1.2)) {
            one.invulnerableTime = 0;
            one.hurt(source(BLOOD), harm(BLEEDS));
        }
    }

    /** Whoever he may strike within so far of him, whose feet are no higher than this over his. */
    private List<LivingEntity> about(ServerLevel level, double wide, double high) {
        return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(wide, DARK_DEEP, wide), one -> SpiritProjectiles.mayStrike(this, one)
                && one.position().subtract(position()).horizontalDistance() <= wide && one.getY() - getY() <= high && one.getY() - getY() > -DARK_DEEP);
    }

    // ---- Auswählen ----

    /** Over each he has chosen a light comes down, which follows until shortly before it falls. */
    private void chooses(ServerLevel level, int age) {
        if (age < AUSWAHLEN.tell() - TAKES_FAST) {
            for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(TAKES_REACH, 16.0, TAKES_REACH),
                    one -> SpiritProjectiles.mayStrike(this, one) && distanceTo(one) < TAKES_REACH)) {
                Vec3 floor = ground(level, one.position().add(sees() ? ahead(one, TAKES_FAST * 0.7, FORESEES_FAR) : Vec3.ZERO).add(0.0, 0.5, 0.0), 12.0);
                chosen.put(one.getUUID(), floor == null ? one.position() : floor);
            }
        }
        for (Vec3 at : chosen.values()) {
            circle(level, age < AUSWAHLEN.tell() - TAKES_FAST ? BLUE : spark(), at, TAKES_WIDE, 8, age * 0.15);
        }
    }

    /** The lights fall: what stands in one is harmed and loses reiryoku, and he is mended by each. Returns whom they met. */
    public Set<LivingEntity> take(ServerLevel level) {
        Set<LivingEntity> met = new HashSet<>();
        playSound(ModSounds.ALMIGHTY_TAKES.get(), 4.0F, 0.8F);
        for (Vec3 at : chosen.values()) {
            CeroBeam.trace(level, null, new CeroBeam.Shot(at, at.add(0.0, 26.0, 0.0), false, false, List.of(), 0), (float) TAKES_WIDE * 0.55F, LIGHT, 14);
            for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(TAKES_WIDE, 1.0, TAKES_WIDE).expandTowards(0.0, 6.0, 0.0),
                    one -> SpiritProjectiles.mayStrike(this, one) && one.position().subtract(at).horizontalDistance() <= TAKES_WIDE)) {
                if (met.add(one) && one.hurt(source(CHOSEN), harm(TAKES))) {
                    if (SoulLogic.hasSoul(one)) {
                        SoulLogic.drawOff(SoulLogic.get(one), DRAWS, level.getGameTime());
                    }
                    heal(getMaxHealth() * TAKES_MENDS);
                    line(level, BLUE, one.getBoundingBox().getCenter(), chest(), 0.5);
                }
            }
        }
        chosen.clear();
        return met;
    }

    // ---- What he breaks ----

    /** The nearest soul in his sight with a Bankai out, or null. */
    @Nullable
    private ServerPlayer toBreak() {
        return level() instanceof ServerLevel server ? server.getPlayers(this::breakable).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null) : null;
    }

    private boolean breakable(ServerPlayer soul) {
        return SoulLogic.hasSoul(soul) && BankaiForms.inBankai(soul, SoulLogic.get(soul)) && distanceTo(soul) <= BREAKS_REACH
                && SpiritProjectiles.mayStrike(this, soul) && hasLineOfSight(soul);
    }

    private void looksAt(ServerLevel level, int age) {
        if (breaking == null || !breakable(breaking)) {
            breaking = null;
            begin(null);
            return;
        }
        aim(breaking);
        if (age % 10 == 1) {
            breaking.displayClientMessage(Component.translatable("message.bleach.almighty.looks").withStyle(ChatFormatting.DARK_RED), true);
        }
        Vec3 blade = breaking.getBoundingBox().getCenter().add(breaking.getLookAngle().scale(0.8));
        puff(level, DARK, blade, 3, 0.3 * (1.0 - age / (double) BREAKS.tell()) + 0.05, 0.0);
    }

    /** The Bankai he saw broken is broken: it falls back to its Shikai. */
    private void breakBankai(ServerLevel level) {
        ServerPlayer soul = breaking;
        breaking = null;
        if (soul == null || !breakable(soul)) {
            return;
        }
        ShikaiEvents.endBankai(soul, SoulLogic.get(soul), "message.bleach.almighty.breaks");
        level.playSound(null, soul.blockPosition(), ModSounds.ALMIGHTY_BREAKS.get(), getSoundSource(), 3.0F, 0.6F);
        puff(level, ParticleTypes.CRIT, soul.getBoundingBox().getCenter(), 40, 0.4, 0.4);
        soul.hurt(source(ALMIGHTY), harm(BROKEN));
    }

    // ---- The darkness ----

    /** Whether this place lies in a wedge that drowns at this beat, seen from him. */
    public boolean drowns(Vec3 place, int beat) {
        Vec3 from = place.subtract(position());
        double angle = Mth.positiveModulo(Mth.atan2(from.z, from.x) - turn, Math.PI * 2.0);
        return from.horizontalDistance() <= DARK_REACH && (int) (angle / (Math.PI * 2.0) * WEDGES) % 2 == beat % 2;
    }

    /** The wedges that drown at this beat, so many ticks from now, go dark: on the floor his foe stands on, or his own. */
    private void darkens(int beat, int ticks) {
        if (level() instanceof ServerLevel server) {
            double floor = getTarget() != null && Math.abs(getTarget().getY() - getY()) < DARK_DEEP ? Math.min(getTarget().getY(), getY()) : getY();
            dark = Sphere.show(server, this, Sphere.Look.WEDGES, new Vec3(getX(), floor, getZ()), (float) DARK_REACH,
                    (float) (turn + beat % 2 * Math.PI * 2.0 / WEDGES), ticks);
        }
    }

    /** Every other wedge of the floor about him drowns, and whoever stands there with it. Returns whom it met. */
    public List<LivingEntity> drown(ServerLevel level, int beat) {
        playSound(ModSounds.ALMIGHTY_DROWNS.get(), 3.0F, 0.6F + 0.1F * beat);
        if (beat + 1 < DARKNESS.times()) {
            darkens(beat + 1, DARKNESS.every());
        }
        for (int i = 0; i < 160; i++) {
            double angle = turn + (i % (WEDGES / 2) * 2 + beat % 2 + random.nextDouble()) * Math.PI * 2.0 / WEDGES, out = 1.0 + Math.sqrt(random.nextDouble()) * (DARK_REACH - 1.0);
            puff(level, i % 2 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SQUID_INK, position().add(Math.cos(angle) * out, 0.3 + random.nextDouble() * 2.0, Math.sin(angle) * out), 1, 0.1, 0.02);
        }
        List<LivingEntity> struck = about(level, DARK_REACH, DARK_HIGH).stream().filter(one -> drowns(one.position(), beat)).toList();
        struck.forEach(one -> one.hurt(source(ALMIGHTY), harm(DROWNS)));
        return struck;
    }

    @Override
    public void tick() {
        super.tick();
        if (asleep()) {
            // On his throne he looks straight down the hall, however he stood as he came back to it.
            setYRot(0.0F);
            setYBodyRot(0.0F);
            setYHeadRot(0.0F);
        }
        if (level() instanceof ServerLevel server && isAlive()) {
            if (tickCount % 10 == 0) {
                sleepOrWake(server);
            }
            if (silvered() && server.getGameTime() >= silverEnds) {
                setFlag(FLAG_SILVER, false);
                tells("message.bleach.almighty.opens", ChatFormatting.DARK_RED);
            } else if (silvered() && tickCount % 4 == 0) {
                puff(server, SILVER, chest(), 2, 0.3, 0.02);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (level() instanceof ServerLevel server) {
            keepRing(server);
            if (getTarget() == null && getHealth() >= getMaxHealth()) {
                settle();
            }
        }
    }

    // ---- His end ----

    /** Felled, he has seen it, and makes it not so; but not with still silver in him, nor a third time. */
    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel server && !dead) {
            if (!silvered() && rewritten < REWRITTEN && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                setHealth(1.0F);
                if (!released()) {
                    setReleased(true);
                }
                begin(REWRITES);
                playSound(ModSounds.ALMIGHTY_REWRITES.get(), 4.0F, 0.7F);
                tells(++rewritten == REWRITTEN ? "message.bleach.almighty.rewrites_last" : "message.bleach.almighty.rewrites", ChatFormatting.DARK_RED);
                return;
            }
            ring = null;
            BluePillar.flare(server, position(), this, false);
            tells("message.bleach.almighty.ends", ChatFormatting.AQUA);
            TookPart.others(this, source.getEntity(), foes).forEach(helper -> foes.add(helper.getUUID()));
            foes.stream().map(id -> server.getEntity(id)).filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast)
                    .forEach(soul -> WarDeeds.onKingFelled(soul));
        }
        super.die(source);
    }

    private float standsWith() {
        return getMaxHealth() * STANDS_WITH[Mth.clamp(rewritten - 1, 0, STANDS_WITH.length - 1)];
    }

    private void rise(ServerLevel level) {
        setHealth(standsWith());
        puff(level, DARK, chest(), 80, 0.8, 0.2);
        for (LivingEntity near : about(level, 6.0, 3.0)) {
            near.knockback(1.4, getX() - near.getX(), getZ() - near.getZ());
            near.hurtMarked = true;
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || (asleep() || art() == REWRITES) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** No bind breaks off his rewriting. */
    @Override
    protected boolean unbroken(Art art) {
        return art == REWRITES || super.unbroken(art);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.STERNRITTER_HURT.get();
    }

    // ---- Still silver ----

    /** Looses an arrowhead of still silver: it falls to the ground where it meets no eyes to shut. */
    public static boolean loose(ServerPlayer soul) {
        Dart dart = Dart.launch(soul.level(), Dart.Kind.STILL_SILVER, soul, soul.getEyePosition().subtract(0.0, 0.1, 0.0), soul.getLookAngle(), SILVER_BLOW);
        if (dart == null) {
            return false;
        }
        dart.ended = (at, met, hurt) -> {
            if (!(met instanceof Yhwach && hurt) && !soul.hasInfiniteMaterials()) {
                ItemEntity left = new ItemEntity(soul.level(), at.x, at.y, at.z, ModItems.STILL_SILVER.toStack());
                left.setDefaultPickUpDelay();
                soul.level().addFreshEntity(left);
            }
        };
        return true;
    }

    // ---- Saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Asleep", asleep());
        tag.putInt("Rewritten", rewritten);
        tag.putBoolean("Rewriting", art() == REWRITES);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFlag(FLAG_ASLEEP, tag.getBoolean("Asleep"));
        rewritten = Mth.clamp(tag.getInt("Rewritten"), 0, REWRITTEN);
        // Put away as he was getting up again, he is up.
        if (tag.getBoolean("Rewriting")) {
            setHealth(standsWith());
        }
    }
}
