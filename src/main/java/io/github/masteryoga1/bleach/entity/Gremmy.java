package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BrittleEffect;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Gremmy Thoumeaux, Sternritter "V", The Visionary: whatever he imagines is so. He imagines bones to be cookies
 * ({@link BrittleEffect}), guns out of nothing, a piece of outer space about his foe, the ground on end. He has no
 * Vollständig: at half his health he imagines himself a second time ({@link GremmyDouble}), and the two of them imagine a
 * meteor. It can be cut, by a full swing of a strong blow at it as it comes down; and with his other self felled he loses the
 * thread for a while.
 */
public class Gremmy extends Sternritter {
    public static final Art COOKIES = new Art("bones_to_cookies", Pose.POINT, 18, 10, 26),
            GUNS = new Art("imagined_guns", Pose.LIFT, 22, 12, 2, 10, 32),
            SPACE = new Art("imagined_space", Pose.LIFT, 28, 12, 34),
            STONE = new Art("imagined_stone", Pose.GROUND, 14, 10, 24),
            METEOR = new Art("imagined_meteor", Pose.LIFT, 64, 24, 50);
    private static final List<Art> ARTS = List.of(RELEASE, COOKIES, GUNS, SPACE, STONE, METEOR);
    private static final ResourceKey<DamageType> VISIONARY = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_visionary"));
    private static final CeroBeam.Kind CRUMBLING = new CeroBeam.Kind(VISIONARY, true, Integer.MAX_VALUE);
    private static final int COOKIE = 0xE0B070;
    private static final ParticleOptions GREY = new DustParticleOptions(new Vec3(0.2, 0.2, 0.24).toVector3f(), 0.8F),
            CRUMBS = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.COOKIE)),
            RUBBLE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
    /** What each deals of his blow: cookies, a bullet, each half second in space, the stones, the meteor's middle and its rim. */
    private static final double CRUMBLES = 0.4, BULLET = 0.17, NO_AIR = 0.2, THROWN = 0.9, FALLS = 2.2, RIM = 0.9;
    public static final double COOKIES_REACH = 24.0, SPACE_REACH = 5.0, STONE_REACH = 4.5, METEOR_REACH = 8.0;
    /** How many guns he imagines, in an arc behind him. */
    private static final int GUNS_MANY = 6;
    public static final int SPACE_TICKS = 100;
    private static final int SPACE_EACH = 10, SPACE_LOCK = 9;
    private static final int COOKIES_WAIT = 160, SPACE_WAIT = 240, METEOR_WAIT = 500;
    /** The ticks before it strikes in which the meteor can be cut, from how near its skin, how straight at it, and how hard a blow. */
    public static final int CUTTABLE = 16;
    private static final double CUT_REACH = 7.0, CUT_AIM = 0.75, CUT_BLOW = 4.0;
    private static final float CUT_SWING = 0.9F;
    /** Until his other self is back, felled; and how long he has lost the thread then, and how much more a blow does to him so. */
    public static final int DOUBLE_WAIT = 400, LOST = 90;
    private static final float LOST_HARM = 1.5F;

    @Nullable
    private GremmyDouble other;
    private long otherAt, lostUntil;
    private Vec3 marked = Vec3.ZERO;
    private long cookiesAt, spaceAt, meteorAt;
    /** The piece of outer space, where and until when, or null. */
    @Nullable
    private Vec3 space;
    private long spaceFrom, spaceUntil;
    @Nullable
    private Sphere spaceSeen, meteor;
    /** How ready each soul near the meteor was to strike as the last tick ended: the swing itself uses that up. */
    private final Map<UUID, Float> ready = new HashMap<>();

    public Gremmy(EntityType<? extends Gremmy> type, Level level) {
        super(type, level);
    }

    @Override
    protected double health() {
        return 320.0;
    }

    @Override
    protected double blow() {
        return 12.0;
    }

    @Override
    protected float reiryoku() {
        return 5000.0F;
    }

    @Override
    public String milestone() {
        return Milestones.GREMMY;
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
        return 17.0;
    }

    @Override
    protected ParticleOptions aura() {
        return ParticleTypes.ENCHANT;
    }

    @Override
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (lost()) {
            return null;
        }
        if (other != null && now >= meteorAt && far < 28.0) {
            return METEOR;
        }
        if (far < STONE_REACH - 0.5) {
            return STONE;
        }
        if (now >= spaceAt && far < 22.0) {
            return SPACE;
        }
        if (now >= cookiesAt && far < COOKIES_REACH - 4.0) {
            return COOKIES;
        }
        return far < 28.0 ? GUNS : null;
    }

    @Override
    protected void tell(ServerLevel level, Art art, int age) {
        LivingEntity foe = getTarget();
        if (art == COOKIES) {
            if (age % 3 == 0) {
                line(level, CRUMBS, hand(), hand().add(way.scale(COOKIES_REACH)), 1.2);
            }
        } else if (art == GUNS) {
            for (int gun = 0; gun < GUNS_MANY; gun++) {
                Vec3 at = gun(this, gun);
                line(level, GREY, at, at.add(way.scale(0.9)), 0.15);
                if (age == 1) {
                    puff(level, ParticleTypes.CLOUD, at, 4, 0.1, 0.02);
                }
            }
        } else if (art == SPACE) {
            if (age == 1 || foe != null && age < art.tell() - SPACE_LOCK) {
                marked = under(level, foe != null ? foe.position() : position().add(way.multiply(8.0, 0.0, 8.0)));
            }
            ring(level, age % 2 == 0 ? ParticleTypes.PORTAL : spark(), marked, SPACE_REACH, 18, age);
        } else if (art == STONE) {
            ring(level, RUBBLE, position(), STONE_REACH * age / art.tell(), 16, age);
        } else if (art == METEOR) {
            comes(level, foe, age);
        }
        if (age % 2 == 0) {
            puff(level, ParticleTypes.ENCHANT, getEyePosition().add(0.0, 0.6, 0.0), 4, 0.3, 0.2);
        }
    }

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == COOKIES) {
            crumble(level);
        } else if (art == GUNS) {
            shoot(level, this, beat, foe);
        } else if (art == SPACE) {
            space(level, marked);
        } else if (art == STONE) {
            stones(level);
        } else {
            meteor = null;
            impact(level, marked);
        }
    }

    private Vec3 under(ServerLevel level, Vec3 at) {
        Vec3 ground = ground(level, at.add(0.0, 0.5, 0.0), 6.0);
        return ground == null ? at : ground;
    }

    private void ring(ServerLevel level, ParticleOptions what, Vec3 at, double reach, int many, int turn) {
        for (int i = 0; i < many; i++) {
            double angle = Math.PI * 2.0 * i / many + turn * 0.06;
            puff(level, what, at.add(Math.cos(angle) * reach, 0.2, Math.sin(angle) * reach), 1, 0.0, 0.0);
        }
    }

    // ---- What he imagines ----

    /** Your bones are cookies: a thin line the way he aims, and for a while every blow does more to whom it meets. */
    public List<LivingEntity> crumble(ServerLevel level) {
        cookiesAt = level.getGameTime() + COOKIES_WAIT;
        playSound(ModSounds.VISIONARY_COOKIES.get(), 2.0F, 0.8F);
        CeroBeam.Shot shot = CeroBeam.fire(level, this, null, hand(), way,
                new CeroBeam.Spec(harm(CRUMBLES), COOKIES_REACH, 0.5F, 0.0F, 0.0F, 0, 0.0F, COOKIE, 1, 0, false), CRUMBLING);
        CeroBeam.trace(level, this, shot, 0.15F, COOKIE, 6);
        for (LivingEntity one : shot.struck()) {
            BrittleEffect.lay(one);
            puff(level, CRUMBS, one.position().add(0.0, one.getBbHeight() * 0.6, 0.0), 24, 0.3, 0.1);
        }
        return shot.struck();
    }

    /** Where one of the guns hangs, in an arc behind and over this one of him. */
    private static Vec3 gun(LivingEntity him, int gun) {
        double angle = Math.PI * (gun % GUNS_MANY + 0.5) / GUNS_MANY;
        Vec3 side = Vec3.directionFromRotation(0.0F, him.getYRot() + 90.0F), ahead = Vec3.directionFromRotation(0.0F, him.getYRot());
        return him.position().add(side.scale(Math.cos(angle) * 1.9)).add(0.0, 1.3 + Math.sin(angle) * 1.5, 0.0).subtract(ahead.scale(0.5));
    }

    /** One of the guns behind this one of him fires at where his foe is now. */
    @Nullable
    public Dart shoot(ServerLevel level, LivingEntity from, int beat, @Nullable LivingEntity foe) {
        Vec3 at = gun(from, beat * 5);
        Vec3 aim = foe == null ? way : foe.getBoundingBox().getCenter().subtract(at).normalize();
        aim = aim.add((random.nextDouble() - 0.5) * 0.06, (random.nextDouble() - 0.5) * 0.04, (random.nextDouble() - 0.5) * 0.06).normalize();
        puff(level, ParticleTypes.SMOKE, at.add(aim.scale(0.9)), 3, 0.05, 0.01);
        level.playSound(null, at.x, at.y, at.z, ModSounds.VISIONARY_GUN.get(), getSoundSource(), 1.2F, 0.9F + random.nextFloat() * 0.3F);
        return Dart.launch(level, Dart.Kind.IMAGINED_BULLET, this, at.add(aim.scale(0.6)), aim, harm(BULLET));
    }

    /** A piece of outer space about this place: no air, and colder than any winter, for whoever stays in it. */
    public void space(ServerLevel level, Vec3 about) {
        endSpace();
        long now = level.getGameTime();
        spaceAt = now + SPACE_WAIT;
        space = about.add(0.0, 1.0, 0.0);
        spaceFrom = now + Sphere.SWELLS;
        spaceUntil = now + SPACE_TICKS;
        spaceSeen = Sphere.show(level, this, Sphere.Look.SPACE, space, (float) SPACE_REACH, (float) SPACE_REACH, SPACE_TICKS);
        level.playSound(null, about.x, about.y, about.z, ModSounds.VISIONARY_SPACE.get(), getSoundSource(), 2.5F, 1.0F);
    }

    /** Whether a piece of outer space is there. */
    public boolean inSpace() {
        return space != null;
    }

    private void endSpace() {
        if (spaceSeen != null) {
            spaceSeen.end();
        }
        space = null;
        spaceSeen = null;
    }

    private void smother(ServerLevel level, Vec3 at) {
        for (LivingEntity one : openTo(level, at, SPACE_REACH - 0.3)) {
            one.hurt(source(VISIONARY), harm(NO_AIR));
            if (one.canFreeze()) {
                one.setTicksFrozen(Math.min(one.getTicksRequiredToFreeze() + 40, one.getTicksFrozen() + 35));
            }
        }
    }

    /** The ground stands up about him, and throws off whoever is near. */
    public List<LivingEntity> stones(ServerLevel level) {
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * i / 12.0;
            Vec3 at = position().add(Math.cos(angle) * STONE_REACH * 0.7, 0.2, Math.sin(angle) * STONE_REACH * 0.7);
            line(level, RUBBLE, at, at.add(0.0, 2.2, 0.0), 0.4);
        }
        playSound(ModSounds.VISIONARY_STONE.get(), 2.0F, 0.8F);
        List<LivingEntity> met = openTo(level, chest(), STONE_REACH);
        for (LivingEntity one : met) {
            one.hurt(source(VISIONARY), harm(THROWN));
            one.knockback(1.6, getX() - one.getX(), getZ() - one.getZ());
            one.setDeltaMovement(one.getDeltaMovement().add(0.0, 0.35, 0.0));
            one.hurtMarked = true;
        }
        return met;
    }

    // ---- The meteor ----

    /** It comes down on one marked place, for as long as it is told; a soul that strikes well at the last cuts it. */
    private void comes(ServerLevel level, @Nullable LivingEntity foe, int age) {
        if (age <= 1) {
            if (meteor != null) {
                meteor.discard();
            }
            marked = under(level, foe != null ? foe.position() : position().add(way.multiply(10.0, 0.0, 10.0)));
            meteor = Sphere.show(level, this, Sphere.Look.METEOR, marked, 4.5F, 4.5F, METEOR.tell() - age + 1);
            meteorAt = level.getGameTime() + METEOR_WAIT;
            ready.clear();
            level.playSound(null, marked.x, marked.y, marked.z, ModSounds.VISIONARY_METEOR.get(), getSoundSource(), 4.0F, 1.0F);
            tell(level, "message.bleach.visionary.meteor");
        }
        if (meteor == null) {
            return;
        }
        ring(level, age % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME, marked, METEOR_REACH, 36, age);
        Vec3 middle = marked.add(0.0, meteor.drop(0.0F), 0.0);
        puff(level, ParticleTypes.LARGE_SMOKE, middle.add(0.0, 4.0, 0.0), 6, 1.6, 0.02);
        if (METEOR.tell() - age > CUTTABLE) {
            return;
        }
        for (ServerPlayer soul : level.getPlayers(each -> SpiritProjectiles.mayStrike(this, each))) {
            Vec3 to = middle.subtract(soul.getEyePosition());
            Float was = ready.put(soul.getUUID(), soul.getAttackStrengthScale(0.5F));
            if (was != null && was >= CUT_SWING && soul.swinging && soul.swingTime < 0 && to.length() <= 4.5 + CUT_REACH
                    && soul.getLookAngle().dot(to.normalize()) >= CUT_AIM && soul.getAttributeValue(Attributes.ATTACK_DAMAGE) >= CUT_BLOW) {
                cut(level, soul, middle);
                return;
            }
        }
    }

    /** Whether his meteor is coming down. */
    public boolean meteorComes() {
        return meteor != null;
    }

    /** It is in two, and in dust; he had not imagined that. */
    private void cut(ServerLevel level, ServerPlayer by, Vec3 middle) {
        endMeteor(level, middle);
        by.sweepAttack();
        Vec3 side = Vec3.directionFromRotation(0.0F, by.getYRot() + 90.0F);
        for (int half = -1; half <= 1; half += 2) {
            puff(level, ParticleTypes.EXPLOSION, middle.add(side.scale(half * 3.0)), 6, 1.4, 0.0);
            puff(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MAGMA_BLOCK.defaultBlockState()), middle.add(side.scale(half * 3.0)), 60, 1.8, 0.1);
        }
        tell(level, "message.bleach.visionary.cut", by.getDisplayName());
        loses(level);
    }

    private void endMeteor(ServerLevel level, @Nullable Vec3 at) {
        if (meteor != null) {
            Vec3 where = at != null ? at : meteor.position().add(0.0, meteor.drop(0.0F), 0.0);
            level.playSound(null, where.x, where.y, where.z, ModSounds.VISIONARY_CUT.get(), getSoundSource(), 3.0F, 1.0F);
            puff(level, ParticleTypes.LARGE_SMOKE, where, 40, 2.0, 0.05);
            meteor.discard();
            meteor = null;
        }
    }

    /** It strikes here: hardest in its middle, on no block at all. Returns whom it struck. */
    public List<LivingEntity> impact(ServerLevel level, Vec3 at) {
        puff(level, ParticleTypes.EXPLOSION_EMITTER, at.add(0.0, 1.0, 0.0), 5, 2.5, 0.0);
        puff(level, ParticleTypes.LAVA, at.add(0.0, 0.5, 0.0), 50, 2.5, 0.0);
        puff(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, at.add(0.0, 0.5, 0.0), 40, 2.5, 0.04);
        level.playSound(null, at.x, at.y, at.z, ModSounds.VISIONARY_IMPACT.get(), getSoundSource(), 5.0F, 0.6F);
        List<LivingEntity> met = openTo(level, at.add(0.0, 1.0, 0.0), METEOR_REACH);
        for (LivingEntity one : met) {
            one.hurt(source(VISIONARY), harm(Mth.lerp(Math.min(1.0, one.position().distanceTo(at) / METEOR_REACH), FALLS, RIM)));
            one.igniteForSeconds(4.0F);
            one.knockback(1.5, at.x - one.getX(), at.z - one.getZ());
            one.setDeltaMovement(one.getDeltaMovement().add(0.0, 0.4, 0.0));
            one.hurtMarked = true;
        }
        return met;
    }

    // ---- His other self ----

    /** His other self, while it is here. */
    @Nullable
    public GremmyDouble other() {
        return other;
    }

    /** Whether he has lost the thread: he imagines nothing, and every blow does more to him. */
    public boolean lost() {
        return level().getGameTime() < lostUntil;
    }

    private void loses(ServerLevel level) {
        lostUntil = level.getGameTime() + LOST;
        begin(null);
        endSpace();
        playSound(ModSounds.VISIONARY_CUT.get(), 1.5F, 1.6F);
    }

    private void tell(ServerLevel level, String key, Object... with) {
        BossBar.viewers(level, position()).forEach(each -> each.displayClientMessage(
                Component.translatable(key, with).withStyle(ChatFormatting.GOLD), true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        long now = server.getGameTime();
        if (meteor != null && art() != METEOR) {
            // He was broken off in the middle of it.
            endMeteor(server, null);
        }
        if (space != null) {
            if (now >= spaceUntil) {
                endSpace();
            } else if (now >= spaceFrom && (now - spaceFrom) % SPACE_EACH == 0) {
                smother(server, space);
            }
        }
        if (lost() && now % 4 == 0) {
            puff(server, ParticleTypes.CRIT, getEyePosition().add(0.0, 0.5, 0.0), 3, 0.3, 0.1);
        }
        if (other != null && !other.isAlive()) {
            boolean felled = other.isDeadOrDying();
            other = null;
            otherAt = now + (felled ? DOUBLE_WAIT : 40);
            if (felled) {
                loses(server);
                tell(server, "message.bleach.visionary.lost");
            }
        } else if (other == null && released() && now >= otherAt) {
            GremmyDouble twin = ModEntities.GREMMY_DOUBLE.get().create(server);
            twin.follow(this);
            otherAt = now + 40;
            if (server.addFreshEntity(twin)) {
                other = twin;
                playSound(ModSounds.VISIONARY_TWICE.get(), 2.0F, 1.0F);
                tell(server, "message.bleach.visionary.twice");
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, lost() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount * LOST_HARM : amount);
    }

    /** What he imagined goes with him. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead && level() instanceof ServerLevel server) {
            endSpace();
            endMeteor(server, null);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (other != null && !level().isClientSide()) {
            other.withdraw();
        }
    }

    /** How long until his other self is back is kept. */
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("OtherIn", other != null ? 0 : (int) Mth.clamp(otherAt - level().getGameTime(), 0L, DOUBLE_WAIT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        otherAt = level().getGameTime() + tag.getInt("OtherIn");
    }
}
