package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.ArrayList;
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
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Jugram Haschwalth, Sternritter "B", The Balance, the emperor's right hand and grand master of the Sternritter: a sword in
 * one hand and the shield Freund Schild on the other arm. Whoever harms him has luck, and he keeps the count of it
 * ({@link #luck}). It draws misfortune, and at last he weighs it ({@link #BALANCE}) and gives all of it back as harm, unless
 * it is cast off on his shield before the scales come to rest. At half his health he takes no Vollständig, but the eyes the
 * emperor lends him while he sleeps, The Almighty: he sees where his foe will be, and strikes there.
 */
public class Haschwalth extends Schutzstaffel {
    public static final Art CUTS = new Art("two_cuts", Pose.SWING, 18, 2, 13, 8, 16),
            PASSING = new Art("passing_cut", Pose.POINT, 20, 8, 1, 8, 20),
            FLYING = new Art("flying_cut", Pose.SWING, 22, 3, 14, 8, 20),
            MISFORTUNE = new Art("misfortune", Pose.LIFT, 30, 5, 10, 8, 24),
            BALANCE = new Art("the_balance", Pose.SPREAD, 60, 16, 24);
    private static final List<Art> ARTS = List.of(RELEASE, CUTS, PASSING, FLYING, MISFORTUNE, BALANCE);
    /** What he weighs out, and what befalls the lucky: no shield is any use against either. */
    public static final ResourceKey<DamageType> WEIGHED = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_balance")),
            BEFALLS = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("misfortune"));
    /** His cut that flies: no shield stops that one either. */
    private static final CeroBeam.Kind LIGHT = new CeroBeam.Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("flying_cut")), true, Integer.MAX_VALUE);
    private static final ParticleOptions GOLD = new DustParticleOptions(Vec3.fromRGB24(0xF2D27A).toVector3f(), 1.4F);
    private static final int GOLDEN = 0xF6E2A4;
    /** What each deals of his blow: a cut, the one in passing, one that flies; what befalls one, with no luck and with all of it; and all luck weighed out. */
    private static final double CUT = 0.95, PASS = 1.1, FLIES = 0.8, FALLS = 0.6, FALLS_LUCKY = 1.4, ALL = 2.0;
    /** The share of his health struck off him that is all the luck one can have, and what one loses of it by a blow of his, and by one on his shield. */
    private static final float FULL_AT = 0.10F, LOSES = 0.15F, CASTS_OFF = 0.34F;
    /** Between two blows on his shield that each cast some off, and how hard one must be. */
    private static final int CAST_EVERY = 8;
    private static final float CAST_LEAST = 2.0F;
    /** What of his health all of one soul's luck gives him. */
    private static final float MENDS = 0.05F;
    /** How much luck there must be for him to weigh it. */
    private static final float WORTH = 0.4F;
    private static final double CUT_REACH = 4.0, PASS_STEP = 1.25, FLIES_REACH = 24.0, WEIGHS_REACH = 40.0, FALLS_REACH = 28.0;
    private static final float CUT_SWEEP = 130.0F;
    /** The ticks an icicle falls for, all the while its place is seen; and how far about that it strikes, with no luck, and more with all of it. */
    private static final int ICE_FALLS = 20;
    private static final double ICE_WIDE = 1.3, ICE_LUCKY = 1.2;
    private static final int PASS_WAIT = 90, FLIES_WAIT = 70, FALLS_WAIT = 220, WEIGHS_WAIT = 320, WEIGHS_FIRST = 160;
    /** How much of the way his foe will go in that time he aims ahead with The Almighty, and at most how far. */
    private static final double FORESEES = 1.0, FORESEES_MOST = 4.0;
    /** How many marks the count of luck is shown in. */
    private static final int MARKS = 10;

    /** An icicle on its way: where it comes down, how far about, and how hard. */
    private record Ice(Vec3 at, double wide, double share, long due) {
    }

    /** The luck of each who has harmed him, from 0 to 1, and the world's time each last cast some of it off. */
    private final Map<UUID, Float> luck = new HashMap<>();
    private final Map<UUID, Long> castAt = new HashMap<>();
    private final List<Ice> falling = new ArrayList<>();
    private final Set<UUID> met = new HashSet<>();
    private long passAt, fliesAt, fallsAt, weighsAt = -1L;

    public Haschwalth(EntityType<? extends Haschwalth> type, Level level) {
        super(type, level);
    }

    @Override
    protected double health() {
        return 800.0;
    }

    @Override
    protected double blow() {
        return 16.0;
    }

    @Override
    protected float reiryoku() {
        return 6000.0F;
    }

    @Override
    public String milestone() {
        return Milestones.HASCHWALTH;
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
        return GOLD;
    }

    /** While he fights with the emperor's eyes, he aims at where his foe will be. */
    @Override
    protected Vec3 foresees(LivingEntity foe) {
        return released() ? ahead(foe, LOCK_TICKS * FORESEES, FORESEES_MOST) : Vec3.ZERO;
    }

    @Override
    @Nullable
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (weighsAt < 0L) {
            weighsAt = now + WEIGHS_FIRST;
        }
        if (now >= weighsAt && far < FALLS_REACH && lucky()) {
            return BALANCE;
        }
        if (now >= fallsAt && far < FALLS_REACH) {
            return MISFORTUNE;
        }
        if (far < CUT_REACH - 0.3) {
            return CUTS;
        }
        if (now >= passAt && far < PASS_STEP * PASSING.times() + 1.0) {
            return PASSING;
        }
        return now >= fliesAt && far < FLIES_REACH - 2.0 ? FLYING : null;
    }

    // ---- The count ----

    /** How much luck this one has with him, from 0 to 1. Server side. */
    public float luck(LivingEntity soul) {
        return luck.getOrDefault(soul.getUUID(), 0.0F);
    }

    /** Whether his scales are out: what strikes him now meets his shield. Both sides. */
    public boolean weighing() {
        return art() == BALANCE && artAge() < BALANCE.tell();
    }

    /** Whether anyone he could give it back to has enough for it. */
    private boolean lucky() {
        return luck.entrySet().stream().anyMatch(each -> each.getValue() >= WORTH && holder(each.getKey()) != null);
    }

    /** Whose luck this is, if that one is about for him to give it back to, or null. */
    @Nullable
    private LivingEntity holder(UUID id) {
        return level() instanceof ServerLevel server && server.getEntity(id) instanceof LivingEntity one
                && SpiritProjectiles.mayStrike(this, one) && distanceTo(one) <= WEIGHS_REACH ? one : null;
    }

    private void count(LivingEntity soul, float more) {
        float had = luck(soul), has = Math.clamp(had + more, 0.0F, 1.0F);
        if (has <= 0.0F) {
            luck.remove(soul.getUUID());
        } else {
            luck.put(soul.getUUID(), has);
        }
        if (soul instanceof ServerPlayer player && had < 1.0F && has >= 1.0F) {
            tell(player, Component.translatable("message.bleach.balance.full"));
        }
    }

    /** What strikes him brings luck; while he weighs it falls on his shield, does him nothing, and casts some off. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide() || !(source.getEntity() instanceof LivingEntity by) || by == this || !isAlive()
                || isInvulnerableTo(source) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (weighing()) {
            meetsShield(by, amount);
            return false;
        }
        float had = getHealth();
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && had > getHealth()) {
            count(by, (had - getHealth()) / (getMaxHealth() * FULL_AT));
        }
        return hurt;
    }

    private void meetsShield(LivingEntity by, float amount) {
        long now = level().getGameTime();
        if (amount < CAST_LEAST || now < castAt.getOrDefault(by.getUUID(), 0L)) {
            return;
        }
        castAt.put(by.getUUID(), now + CAST_EVERY);
        count(by, -CASTS_OFF);
        playSound(ModSounds.BALANCE_SHIELDS.get(), 1.5F, 1.0F);
        if (level() instanceof ServerLevel server) {
            puff(server, GOLD, chest().add(way.scale(0.9)), 14, 0.35, 0.05);
        }
        if (by instanceof ServerPlayer player) {
            show(player);
        }
    }

    /** The scales as this soul sees them: how much luck lies in them, and what to do about it. */
    private void show(ServerPlayer soul) {
        int full = Math.round(luck(soul) * MARKS);
        tell(soul, Component.translatable(full == 0 ? "message.bleach.balance.even" : "message.bleach.balance.weighs",
                "▮".repeat(full) + "▯".repeat(MARKS - full)));
    }

    private static void tell(ServerPlayer soul, MutableComponent line) {
        soul.displayClientMessage(line.withStyle(ChatFormatting.GOLD), true);
    }

    /** What he does to one of his foes, and what it costs that one of its luck. */
    private boolean strikes(LivingEntity one, DamageSource source, double share) {
        if (!one.hurt(source, harm(share))) {
            return false;
        }
        count(one, -LOSES);
        return true;
    }

    // ---- What is seen of an art ----

    @Override
    public void begin(@Nullable Art art) {
        super.begin(art);
        if (art == BALANCE) {
            weighsAt = level().getGameTime() + WEIGHS_WAIT;
            playSound(ModSounds.BALANCE_WEIGHS.get(), 2.5F, 1.0F);
        } else if (art == MISFORTUNE) {
            fallsAt = level().getGameTime() + FALLS_WAIT;
        }
    }

    @Override
    protected void tell(ServerLevel level, Art art, int age) {
        if (art == PASSING && age % 2 == 0) {
            Vec3 from = position().add(0.0, 0.2, 0.0), along = way.multiply(1.0, 0.0, 1.0).normalize();
            line(level, GOLD, from, from.add(along.scale(PASS_STEP * PASSING.times())), 0.7);
        } else if (art == FLYING) {
            thread(level, age);
        } else if (art == BALANCE) {
            scales(level, age);
        } else if (art == CUTS) {
            puff(level, GOLD, hand(), 1, 0.2, 0.0);
        }
    }

    private void thread(ServerLevel level, int age) {
        if (age % 2 == 0) {
            CeroBeam.trace(level, this, new CeroBeam.Shot(hand(), hand().add(way.scale(FLIES_REACH)), false, false, List.of(), 0), 0.05F, GOLDEN, 3);
        }
    }

    /** Over him a beam with its two pans, which tips to the side of the lucky; and each of those is told. */
    private void scales(ServerLevel level, int age) {
        float most = luck.values().stream().max(Float::compare).orElse(0.0F);
        Vec3 over = position().add(0.0, getBbHeight() + 1.6, 0.0), side = way.multiply(1.0, 0.0, 1.0).normalize().yRot((float) (Math.PI / 2.0)).scale(1.8);
        Vec3 low = over.add(side).add(0.0, -0.7 * most, 0.0), high = over.subtract(side).add(0.0, 0.7 * most, 0.0);
        if (age % 2 == 0) {
            line(level, GOLD, low, high, 0.16);
            for (Vec3 pan : new Vec3[] {low, high}) {
                line(level, GOLD, pan, pan.add(0.0, -0.8, 0.0), 0.16);
                line(level, GOLD, pan.add(way.x * 0.4, -0.8, way.z * 0.4), pan.add(way.x * -0.4, -0.8, way.z * -0.4), 0.1);
            }
        }
        if (age % 10 == 1) {
            level.getPlayers(each -> luck.containsKey(each.getUUID()) && each.distanceTo(this) < WEIGHS_REACH).forEach(this::show);
        }
    }

    // ---- His arts ----

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == CUTS) {
            cut(level, beat);
        } else if (art == PASSING) {
            pass(level, beat);
        } else if (art == FLYING) {
            fly(level);
        } else if (art == MISFORTUNE) {
            befall(level);
        } else if (art == BALANCE) {
            weighOut(level);
        }
    }

    /** All before him, as far as his sword goes, from the one side and then the other. A shield holds it off. */
    public List<LivingEntity> cut(ServerLevel level, int beat) {
        playSound(ModSounds.BALANCE_CUTS.get(), 1.5F, beat == 0 ? 1.0F : 1.15F);
        Vec3 along = way.multiply(1.0, 0.0, 1.0).normalize(), from = position().add(0.0, 1.0, 0.0);
        for (int i = -3; i <= 3; i++) {
            puff(level, ParticleTypes.SWEEP_ATTACK, from.add(along.yRot((float) Math.toRadians(i * CUT_SWEEP / 7.0F)).scale(CUT_REACH - 1.0)), 1, 0.1, 0.0);
        }
        List<LivingEntity> struck = CeroBeam.inCone(level, this, from, along, CUT_REACH, CUT_SWEEP);
        struck.forEach(one -> strikes(one, level.damageSources().mobAttack(this), CUT));
        return struck;
    }

    /** Straight on, faster than one can turn: whoever stands on his way is cut, once. */
    private void pass(ServerLevel level, int beat) {
        if (beat == 0) {
            met.clear();
            passAt = level.getGameTime() + PASS_WAIT;
            playSound(ModSounds.BALANCE_PASSES.get(), 1.5F, 1.0F);
        }
        Vec3 along = way.multiply(1.0, 0.0, 1.0).normalize();
        setDeltaMovement((beat == PASSING.times() - 1 ? Vec3.ZERO : along.scale(PASS_STEP)).add(0.0, getDeltaMovement().y, 0.0));
        puff(level, GOLD, position().add(0.0, 1.0, 0.0), 5, 0.3, 0.0);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.9, 0.1, 0.9),
                one -> SpiritProjectiles.mayStrike(this, one) && !met.contains(one.getUUID()))) {
            met.add(one.getUUID());
            strikes(one, level.damageSources().mobAttack(this), PASS);
        }
    }

    /** A cut that leaves his sword and flies on till it meets a wall. */
    private void fly(ServerLevel level) {
        fliesAt = level.getGameTime() + FLIES_WAIT;
        playSound(ModSounds.BALANCE_CUTS.get(), 2.0F, 0.75F);
        CeroBeam.Shot shot = CeroBeam.fire(level, this, null, hand(), way,
                new CeroBeam.Spec(harm(FLIES), FLIES_REACH, 0.45F, 0.0F, 0.0F, 0, 0.5F, GOLDEN, 1, 0, false), LIGHT);
        shot.struck().forEach(one -> count(one, -LOSES));
        CeroBeam.trace(level, this, shot, 0.45F, GOLDEN, 8);
    }

    // ---- Misfortune ----

    /** Over each of his foes about him an icicle comes loose; the more luck one has, the greater. Returns how many. */
    public int befall(ServerLevel level) {
        int loose = 0;
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FALLS_REACH, 12.0, FALLS_REACH),
                one -> SpiritProjectiles.mayStrike(this, one) && canAttack(one))) {
            Vec3 there = one.position().add(released() ? ahead(one, ICE_FALLS * 0.7, FORESEES_MOST * 1.5) : Vec3.ZERO);
            Vec3 ground = ground(level, there.add(0.0, 0.5, 0.0), 10.0);
            if (ground == null) {
                continue;
            }
            double wide = ICE_WIDE + ICE_LUCKY * luck(one);
            falling.add(new Ice(ground, wide, FALLS + (FALLS_LUCKY - FALLS) * luck(one), level.getGameTime() + ICE_FALLS));
            Sphere.show(level, this, Sphere.Look.ICICLE, ground, (float) wide * 0.6F, (float) wide * 2.4F, ICE_FALLS);
            loose++;
        }
        if (loose > 0) {
            playSound(ModSounds.BALANCE_BEFALLS.get(), 2.0F, 1.3F);
        }
        return loose;
    }

    /** Each tick of what is on its way: its place is marked, and it comes down. */
    private void falls(ServerLevel level) {
        for (Ice ice : List.copyOf(falling)) {
            if (level.getGameTime() < ice.due) {
                for (int i = 0; i < 8; i++) {
                    double turn = Math.PI * 2.0 * i / 8 + tickCount * 0.1;
                    puff(level, ParticleTypes.SNOWFLAKE, ice.at.add(Math.cos(turn) * ice.wide, 0.1, Math.sin(turn) * ice.wide), 1, 0.02, 0.0);
                }
                continue;
            }
            falling.remove(ice);
            level.playSound(null, ice.at.x, ice.at.y, ice.at.z, ModSounds.BALANCE_BEFALLS.get(), getSoundSource(), 1.5F, 0.8F);
            puff(level, ParticleTypes.ITEM_SNOWBALL, ice.at.add(0.0, 0.4, 0.0), 24, ice.wide * 0.4, 0.1);
            openTo(level, ice.at.add(0.0, 0.6, 0.0), ice.wide).forEach(one -> strikes(one, source(BEFALLS), ice.share));
        }
    }

    // ---- The Balance ----

    /** The scales come to rest: whoever has luck left gets it back as harm, and he is mended by it. Returns how much there was. */
    public float weighOut(ServerLevel level) {
        float all = 0.0F;
        playSound(ModSounds.BALANCE_WEIGHS_OUT.get(), 2.5F, 1.0F);
        for (Map.Entry<UUID, Float> each : List.copyOf(luck.entrySet())) {
            LivingEntity one = holder(each.getKey());
            if (one == null) {
                continue;
            }
            luck.remove(each.getKey());
            all += each.getValue();
            line(level, GOLD, chest(), one.getBoundingBox().getCenter(), 0.6);
            puff(level, GOLD, one.getBoundingBox().getCenter(), 30, 0.5, 0.05);
            one.invulnerableTime = 0;
            one.hurt(source(WEIGHED), harm(ALL * each.getValue()));
        }
        heal(getMaxHealth() * MENDS * Math.min(all, 3.0F));
        return all;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (level() instanceof ServerLevel server) {
            falls(server);
            // Luck goes with its bearer: the dead have none, nor those who have left.
            if (tickCount % 20 == 0) {
                luck.keySet().removeIf(id -> !(server.getEntity(id) instanceof LivingEntity one) || !one.isAlive());
            }
            if (getTarget() == null && getHealth() >= getMaxHealth()) {
                luck.clear();
                weighsAt = -1L;
            }
        }
    }

    // ---- His end ----

    /** As the Auswählen takes back what the emperor gave him, all who fought him see it. */
    @Override
    public void die(DamageSource source) {
        boolean wasDead = dead;
        super.die(source);
        if (!wasDead && dead && level() instanceof ServerLevel server) {
            falling.clear();
            BluePillar.flare(server, position(), this, false);
            // At home he leaves the emperor awake, which is too much to go by in a line over one's hand.
            BossBar.viewers(server, position()).forEach(each -> each.displayClientMessage(Component.translatable(atHome()
                    ? "message.bleach.balance.ends_home" : "message.bleach.balance.ends").withStyle(ChatFormatting.GOLD), !atHome()));
        }
    }

    /** What strikes his shield as he weighs does not break off the weighing, nor does a bind: only the scales end it. */
    @Override
    protected boolean unbroken(Art art) {
        return art == BALANCE || super.unbroken(art);
    }
}
