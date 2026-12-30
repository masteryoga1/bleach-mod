package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * Lille Barro, Sternritter "X", The X-Axis: all that stands on the line his rifle Diagramm points along is pierced, walls,
 * shields and armour no less than bodies, and nothing hides from him. He shoots with his left eye shut. Hurt enough he
 * opens it, twice for a moment; at half his health he keeps it open, in his Vollständig, Jilliel. While it is open
 * everything passes through him as his shots pass through everything, but for the moment he shoots in
 * ({@link #passes}). His own light alone does not: who meets it with a shield raised, or a blade swung, at the very last
 * moment throws it back at him, and he stands there dazed.
 */
public class LilleBarro extends Schutzstaffel {
    public static final Art X_AXIS = new Art("x_axis", Pose.POINT, 34, 14, 24), THRICE = new Art("x_axis_thrice", Pose.POINT, 28, 3, 14, 14, 26),
            HIP_SHOT = new Art("hip_shot", Pose.POINT, 14, 12, 20), WINGS = new Art("eight_wings", Pose.SPREAD, 30, 8, 5, 16, 40),
            TROMPETE = new Art("trompete", Pose.POINT, 50, 24, 50),
            /** His own light thrown back at him: he stands there, and does nothing. */
            DAZED = new Art("dazed", Pose.GROUND, 60, 1, 10);
    private static final List<Art> ARTS = List.of(RELEASE, X_AXIS, THRICE, HIP_SHOT, WINGS, TROMPETE, DAZED);
    /** His light, which neither armour nor a shield is any use against. */
    public static final ResourceKey<DamageType> LIGHT = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_x_axis"));
    private static final int PALE = 0x9FE0FF, WHITE = 0xFFFFFF;
    /** What each deals of his blow: an aimed shot, one of three, one from the hip, one of a wing's, the Trompete. */
    private static final double AIMED = 0.8, QUICK = 0.55, SNAPPED = 0.45, WING = 0.3, TRUMPET = 1.1;
    /** How far his line runs, and how far aside of it he strikes: with a shot, and with the Trompete. */
    public static final double RANGE = 64.0, SHOT_WIDTH = 0.25, TROMPETE_WIDTH = 2.5;
    private static final double NEAR = 5.0;
    /** The ticks before a shot in which he aims no more, and before the Trompete. */
    private static final int LOCK = 10, QUICK_LOCK = 8, TROMPETE_LOCK = 14;
    /** The ticks before a first strike from which on he can be struck, whatever his eye. */
    private static final int SHOWS = 14;
    /** The shares of his health at which his left eye opens for a moment, and for how long. */
    private static final float[] OPENS_AT = {5.0F / 6.0F, 4.0F / 6.0F};
    private static final int OPEN_TICKS = 90;
    private static final int FLAG_EYE = 4, FLAG_BOUND = 8;
    /** The ticks before his light comes in which a shield must be raised or a blade swung, and the rest a blade needs before. */
    public static final int MIRROR_TICKS = 10;
    private static final int BLADE_RESTS = 16;
    /** What his own light does to him, of his health. */
    private static final float THROWN_BACK = 0.06F;
    /** How long before each of a wing's shots its line is fixed. */
    private static final int WING_LEAD = 10;
    private static final int WINGS_WAIT = 200, TROMPETE_WAIT = 320;

    /** How often his eye has opened for a moment, and until when it does now. */
    private int opened;
    private long eyeUntil, wingsAt, trompeteAt, passedAt;
    /** Where each of his wings' shots goes, as they are aimed. */
    private final List<Vec3> marks = new ArrayList<>();
    /** How those about him swing their blades. */
    private final Map<LivingEntity, Swings> swings = new WeakHashMap<>();

    public LilleBarro(EntityType<? extends LilleBarro> type, Level level) {
        super(type, level);
    }

    /** In green trousers and boots of his own. */
    @Override
    protected void setUp() {
        super.setUp();
        equip(EquipmentSlot.LEGS, ItemStack.EMPTY);
        equip(EquipmentSlot.FEET, ItemStack.EMPTY);
    }

    @Override
    protected double health() {
        return 450.0;
    }

    @Override
    protected double blow() {
        return 15.0;
    }

    @Override
    protected float reiryoku() {
        return 5200.0F;
    }

    @Override
    public String milestone() {
        return Milestones.LILLE_BARRO;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected double near() {
        return 7.0;
    }

    @Override
    protected double far() {
        return 34.0;
    }

    @Override
    protected ParticleOptions aura() {
        return ParticleTypes.END_ROD;
    }

    /** No wall hides anyone from him. */
    @Override
    protected boolean finds(LivingEntity foe) {
        return distanceTo(foe) < RANGE;
    }

    @Override
    protected int lock(Art art) {
        return art == TROMPETE ? TROMPETE_LOCK : art == X_AXIS ? LOCK : art == THRICE ? QUICK_LOCK : super.lock(art);
    }

    @Override
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (released()) {
            if (now >= trompeteAt && far > NEAR) {
                return TROMPETE;
            }
            if (now >= wingsAt) {
                return WINGS;
            }
        }
        return far < NEAR ? HIP_SHOT : released() ? THRICE : X_AXIS;
    }

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == WINGS) {
            wingsAt = level.getGameTime() + WINGS_WAIT;
            if (beat < marks.size()) {
                Vec3 hole = hole(beat);
                pierce(level, hole, marks.get(beat).subtract(hole).normalize(), WING, SHOT_WIDTH);
            }
        } else if (art == TROMPETE) {
            trompeteAt = level.getGameTime() + TROMPETE_WAIT;
            playSound(ModSounds.X_AXIS_TROMPETE.get(), 4.0F, 1.0F);
            pierce(level, hand(), way, TRUMPET, TROMPETE_WIDTH);
        } else if (art != DAZED) {
            pierce(level, hand(), way, art == X_AXIS ? AIMED : art == THRICE ? QUICK : SNAPPED, SHOT_WIDTH);
        }
    }

    // ---- The line he shoots along ----

    /**
     * All on this line, as far as it runs and so far aside of it, are struck, through whatever stands between; but one who
     * mirrors his light throws it back, and shelters those behind. Returns whom it struck.
     */
    public List<LivingEntity> pierce(ServerLevel level, Vec3 from, Vec3 along, double share, double width) {
        Vec3 to = from.add(along.scale(RANGE));
        List<LivingEntity> met = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(width),
                one -> SpiritProjectiles.mayStrike(this, one) && on(one.getBoundingBox().inflate(width), from, to)));
        met.sort(Comparator.comparingDouble(one -> one.distanceToSqr(from)));
        List<LivingEntity> struck = new ArrayList<>();
        LivingEntity mirror = null;
        for (LivingEntity one : met) {
            if (mirrors(level, one, along)) {
                mirror = one;
                break;
            }
            one.hurt(source(LIGHT), harm(share));
            struck.add(one);
        }
        Vec3 end = mirror == null ? to : mirror.getBoundingBox().getCenter();
        beam(level, from, end, width < 1.0 ? 0.14F : (float) width, WHITE, width < 1.0 ? 8 : 16);
        if (width < 1.0) {
            playSound(ModSounds.X_AXIS_SHOT.get(), 3.0F, 1.0F);
        }
        if (mirror != null) {
            thrownBack(level, mirror);
        }
        return struck;
    }

    private static boolean on(AABB body, Vec3 from, Vec3 to) {
        return body.contains(from) || body.clip(from, to).isPresent();
    }

    /** What is seen of a line of his, and no more. */
    private void beam(ServerLevel level, Vec3 from, Vec3 to, float radius, int colour, int life) {
        CeroBeam.trace(level, this, new CeroBeam.Shot(from, to, false, false, List.of(), 0), radius, colour, life);
    }

    /** Whether this one, facing his light, has only just raised a shield to it, or swung a rested blade at it. */
    private boolean mirrors(ServerLevel level, LivingEntity one, Vec3 along) {
        if (one.getLookAngle().dot(along) > -0.5) {
            return false;
        }
        long now = level.getGameTime();
        return one.isUsingItem() && one.getUseItem().canPerformAction(ItemAbilities.SHIELD_BLOCK) && one.getTicksUsingItem() <= MIRROR_TICKS
                || one.getMainHandItem().getItem() instanceof SwordItem && swings.get(one) instanceof Swings of
                && now - of.at <= MIRROR_TICKS && of.at - of.before >= BLADE_RESTS;
    }

    /** His light comes back at him off this one: his eye shuts, and he is dazed. */
    private void thrownBack(ServerLevel level, LivingEntity by) {
        beam(level, by.getBoundingBox().getCenter(), chest(), 0.3F, PALE, 12);
        level.playSound(null, by.getX(), by.getY(), by.getZ(), ModSounds.X_AXIS_THROWN_BACK.get(), by.getSoundSource(), 2.0F, 1.0F);
        invulnerableTime = 0;
        // It is his own light: a small soul that throws it back does him as much.
        hurt(new DamageSource(source(LIGHT).typeHolder(), by), getMaxHealth() * THROWN_BACK / SoulLogic.reiatsuDamageMultiplier(
                SoulLogic.reiatsu(by) * QuincyLogic.reiatsuFactor(by), SoulLogic.reiatsu(this)));
        if (!isAlive()) {
            return;
        }
        setFlag(FLAG_EYE, false);
        begin(DAZED);
        tells("message.bleach.x_axis.thrown_back", by.getDisplayName());
    }

    /** When one last swung its blade and when before that, and how that swing stood as he last looked. */
    private record Swings(int stands, long at, long before) {
    }

    /** Notes when his foe, or any soul within his range, swings: a swing begun anew stands lower than it did. */
    private void watch(ServerLevel level) {
        if (getTarget() != null) {
            watch(getTarget(), level.getGameTime());
        }
        for (ServerPlayer soul : level.players()) {
            if (soul != getTarget() && distanceToSqr(soul) < RANGE * RANGE) {
                watch(soul, level.getGameTime());
            }
        }
    }

    private void watch(LivingEntity one, long now) {
        int stands = one.swinging ? one.swingTime : Integer.MAX_VALUE;
        Swings was = swings.getOrDefault(one, new Swings(Integer.MAX_VALUE, 0L, 0L));
        swings.put(one, stands < was.stands ? new Swings(stands, now, was.at) : new Swings(stands, was.at, was.before));
    }

    /** The hole in the wing this shot comes out of, to either hand of him by turns, higher each time. */
    private Vec3 hole(int wing) {
        Vec3 aside = new Vec3(-way.z, 0.0, way.x).normalize().scale((wing % 2 == 0 ? 1.0 : -1.0) * (1.0 + 0.3 * (wing / 2)));
        return chest().add(aside).add(0.0, 0.4 * (wing / 2) - 0.2, 0.0);
    }

    // ---- His left eye ----

    /**
     * Whether everything passes through him now: his left eye is open, and he neither shoots nor is bound. Both sides: a client
     * hears of a bind by his flag.
     */
    public boolean passes() {
        if (!isAlive() || !eyeOpen() || flag(FLAG_BOUND) || BakudoEffect.bound(this)) {
            return false;
        }
        Art art = art();
        return art == null || art == RELEASE || art != DAZED && artAge() < art.tell() - SHOWS;
    }

    /** Whether his left eye is open. Both sides. */
    public boolean eyeOpen() {
        return released() || flag(FLAG_EYE);
    }

    /** Opens it for a moment. Server side. */
    public void openEye() {
        setFlag(FLAG_EYE, true);
        eyeUntil = level().getGameTime() + OPEN_TICKS;
        playSound(ModSounds.X_AXIS_EYE.get(), 2.0F, 1.0F);
        tells("message.bleach.x_axis.eye");
    }

    private void tells(String key, Object... of) {
        if (level() instanceof ServerLevel server) {
            for (ServerPlayer near : BossBar.viewers(server, position())) {
                near.displayClientMessage(Component.translatable(key, of).withStyle(ChatFormatting.AQUA), true);
            }
        }
    }

    @Override
    public void setReleased(boolean released) {
        // Not as he is read from a save.
        if (released && art() == RELEASE) {
            tells("message.bleach.x_axis.both");
        }
        super.setReleased(released);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || passes() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** What passes through him leaves only a glimmer. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (passes() && level() instanceof ServerLevel server && source.getEntity() instanceof LivingEntity
                && server.getGameTime() >= passedAt) {
            passedAt = server.getGameTime() + 8;
            puff(server, spark(), chest(), 6, 0.3, 0.05);
            playSound(ModSounds.X_AXIS_PASSES.get(), 1.0F, 1.0F);
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean canBeHitByProjectile() {
        return !passes() && super.canBeHitByProjectile();
    }

    // ---- As he fights ----

    /** No bind helps him out of his daze. */
    @Override
    protected boolean unbroken(Art art) {
        return art == DAZED || super.unbroken(art);
    }

    @Override
    protected void customServerAiStep() {
        if (level() instanceof ServerLevel server) {
            watch(server);
        }
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        long now = server.getGameTime();
        setFlag(FLAG_BOUND, BakudoEffect.bound(this));
        if (flag(FLAG_EYE) && (released() || now >= eyeUntil)) {
            setFlag(FLAG_EYE, false);
        }
        if (!released()) {
            int due = 0;
            while (due < OPENS_AT.length && getHealth() <= getMaxHealth() * OPENS_AT[due]) {
                due++;
            }
            if (due > opened) {
                openEye();
            }
            // Mended, he shuts it again.
            opened = getHealth() >= getMaxHealth() ? 0 : Math.max(opened, due);
        }
        Art art = art();
        if (art != null) {
            shown(server, art, (int) artAge());
        }
    }

    /** What is seen of an art before each of its strikes: the line it will go along, white once it is fixed. */
    private void shown(ServerLevel level, Art art, int age) {
        int last = art.tell() + (art.times() - 1) * art.every();
        if (age >= last) {
            return;
        }
        if (art == WINGS) {
            int since = age - (art.tell() - WING_LEAD);
            if (age <= 1) {
                marks.clear();
            }
            if (since >= 0 && since % art.every() == 0 && marks.size() < art.times()) {
                LivingEntity foe = getTarget();
                Vec3 spot = foe != null ? foe.getBoundingBox().getCenter() : chest().add(way.scale(8.0)), hole = hole(marks.size());
                marks.add(spot);
                beam(level, hole, hole.add(spot.subtract(hole).normalize().scale(RANGE)), 0.05F, PALE, WING_LEAD);
            }
        } else if (art == DAZED) {
            if (age % 6 == 0) {
                puff(level, ParticleTypes.CRIT, getEyePosition().add(0.0, 0.5, 0.0), 6, 0.3, 0.1);
            }
        } else if (art != RELEASE) {
            // To the next of its strikes.
            int left = art.tell() - age;
            while (left <= 0) {
                left += art.every();
            }
            boolean fixed = left <= lock(art);
            if (left == lock(art)) {
                playSound(ModSounds.X_AXIS_LOCKS.get(), 2.0F, 1.0F);
            }
            if (art == TROMPETE) {
                trumpet(level, age, fixed);
            } else if (age % 2 == 0) {
                beam(level, hand(), hand().add(way.scale(RANGE)), fixed ? 0.09F : 0.05F, fixed ? WHITE : PALE, 3);
            }
        }
    }

    /** The Trompete gathers: light comes in to its mouth, and four lines show how wide it will be. */
    private void trumpet(ServerLevel level, int age, boolean fixed) {
        if (age % 4 == 0) {
            Vec3 aside = new Vec3(-way.z, 0.0, way.x).normalize(), up = aside.cross(way);
            for (int i = 0; i < 4; i++) {
                Vec3 edge = hand().add(aside.scale((i % 2 == 0 ? 1.0 : -1.0) * TROMPETE_WIDTH * 0.7))
                        .add(up.scale((i < 2 ? 1.0 : -1.0) * TROMPETE_WIDTH * 0.7));
                beam(level, edge, edge.add(way.scale(RANGE)), fixed ? 0.09F : 0.05F, fixed ? WHITE : PALE, 5);
            }
        }
        puff(level, spark(), hand().add(way.scale(0.6)), 3, 0.15 + age * 0.01, 0.02);
    }

    // ---- Saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Opened", opened);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        opened = tag.getInt("Opened");
    }
}
