package io.github.masteryoga1.bleach.entity;

import java.util.Comparator;
import java.util.List;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Ayon, the beast Harribel's Tres Bestias make of their three left arms, their Quimera Parca, as the first of them would
 * be beaten ({@link Bestia}): a giant with a lion's mane, a deer's skull and hooves and a snake for a tail. It has no words,
 * and serves their master as they do; while it stands they stand back.
 *
 * <p>It punches, brings both fists down on the ground, and leaps on who is far off. At half its health its arms swell, El
 * Martillo, and it pounds the ground three times over, turning after its foe between blows.
 */
public class Ayon extends Fraccion {
    public static final Art PUNO = new Art("puno", true, true, 16, 8, 3, 0.0, 5.0, 10.0F),
            MAZAZO = new Art("mazazo", true, false, 22, 8, 7, 0.0, 7.0, 11.0F),
            SALTO = new Art("salto", true, true, 18, 24, 9, 4.0, 18.0, 12.0F),
            MARTILLO = new Art("martillo", false, true, 24, 32, 9, 0.0, 8.0, 9.0F);
    private static final List<Art> ARTS = List.of(MARTILLO, SALTO, MAZAZO, PUNO);
    /** No Arrancar, it has no number of its own: the one here only gives it the strength of a Número. */
    public static final Row ROW = row("ayon", 57, 1500.0F, BleachConfig.AYON_HEALTH, BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarColor.RED, EspadaGround.HARRIBEL, "martillo", 0xE07A3C);
    /** How large it is beside an Arrancar. */
    public static final double SIZE = 2.4;
    /** Its state while it is still being made, unseen but for the dark it comes of; how long that takes, in ticks. */
    public static final int COMING = 1, COMES = 48;
    /** How long after one of the three the next gives her arm, in ticks. */
    public static final int IN_TURN = 12;
    /** How far before it its fists come down, and how far about there the ground breaks, in blocks. */
    public static final double BEFORE = 4.0, BREAKS = 4.5;
    /** From one blow of El Martillo to the next, and how long before each its aim is fixed, in ticks. */
    public static final int EVERY = 12, FIXED = 6;
    /** How long its leap may take, and how fast it goes up. */
    private static final int LEAP = 18;
    private static final double UP = 0.62;

    /** Those it is being made of, the lowest number first, and for how long it has been. Server side. */
    private List<Bestia> makers = List.of();
    private int coming;

    public Ayon(EntityType<? extends Ayon> type, Level level) {
        super(type, level);
    }

    /** An Arrancar NPC's, at its size. */
    public static AttributeSupplier.Builder createAttributes() {
        return ArrancarNpc.createAttributes().add(Attributes.SCALE, SIZE).add(Attributes.STEP_HEIGHT, 1.1);
    }

    /** These three make it, for their master, midway between them, or else where this one or she stands, where there is room. */
    static void make(ServerLevel server, NamedEspada hers, Bestia struck, List<Bestia> three) {
        Ayon made = ModEntities.AYON.get().create(server);
        if (made == null) {
            return;
        }
        Vec3 middle = Vec3.ZERO;
        for (Bestia one : three) {
            middle = middle.add(one.getX() / three.size(), 0.0, one.getZ() / three.size());
            one.gathers(COMES);
        }
        made.makers = three.stream().sorted(Comparator.comparingInt(one -> one.row().seat())).toList();
        made.setState(COMING);
        made.refreshDimensions();
        Vec3 at = null;
        for (Vec3 spot : List.of(new Vec3(middle.x, struck.getY(), middle.z), struck.position(), hers.position())) {
            made.setPos(spot.add(0.0, 0.1, 0.0));
            if (at == null && server.noCollision(made)) {
                at = made.position();
            }
        }
        hers.retinue.takes(made, server, at == null ? struck.position() : at);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected Vec3 place() {
        return Vec3.ZERO;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected String milestone() {
        return Milestones.AYON;
    }

    /** Too heavy for a blow to move, whatever its rank says. */
    @Override
    public void setUp(ArrancarRank rank, RandomSource random, long leaveAt) {
        super.setUp(rank, random, leaveAt);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
    }

    // ---- How it comes ----

    /** Still being made, it is nowhere yet. */
    @Override
    public boolean bodiless() {
        return state() == COMING || super.bodiless();
    }

    @Override
    public boolean isPickable() {
        return !bodiless() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !bodiless() && super.isPushable();
    }

    /** Nobody is told of it before it is there. */
    @Override
    public void everySecond(List<? extends Player> souls) {
        if (!bodiless()) {
            super.everySecond(souls);
        }
    }

    @Override
    protected boolean fights() {
        return state() != COMING;
    }

    @Override
    public void tick() {
        super.tick();
        if (state() == COMING && !isRemoved() && level() instanceof ServerLevel server) {
            comes(server, coming++);
        }
    }

    /** One after another each gives her arm; what they were runs together here, higher and higher; and it stands there. */
    private void comes(ServerLevel server, int ticks) {
        if (ticks % IN_TURN == 0 && ticks / IN_TURN < makers.size()) {
            makers.get(ticks / IN_TURN).givesArm(server);
        }
        if (ticks < COMES) {
            for (Bestia one : makers) {
                if (one.armless()) {
                    Vec3 from = one.position().add(0.0, 1.4, 0.0), by = position().add(0.0, 1.0, 0.0).subtract(from);
                    Vec3 at = from.add(by.scale(ticks % 8 / 8.0));
                    SpiritSenses.particles(server, ParticleTypes.SQUID_INK, at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0.0);
                }
            }
            double high = getBbHeight() * ticks / COMES;
            SpiritSenses.particles(server, ParticleTypes.LARGE_SMOKE, getX(), getY() + high * 0.5, getZ(), 4 + ticks / 4,
                    getBbWidth() * 0.4, high * 0.3, getBbWidth() * 0.4, 0.01);
            return;
        }
        setState(0);
        makers = List.of();
        SpiritSenses.particles(server, ParticleTypes.EXPLOSION, getX(), getY(0.5), getZ(), 8, 1.2, 1.5, 1.2, 0.0);
        roars(0.5F);
    }

    private void roars(float pitch) {
        SpiritSenses.play(this, SoundEvents.RAVAGER_ROAR, getSoundSource(), 3.0F, pitch, false);
    }

    // ---- What is told of it ----

    /** It has no words: what is seen of it is told in their place. */
    @Override
    protected void say(List<? extends Player> souls, String line) {
        Component told = Component.translatable(line(line), getDisplayName()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
        souls.forEach(soul -> soul.sendSystemMessage(told));
    }

    /** No blade's name is called: its arms swell. */
    @Override
    protected void call(ServerLevel server) {
        say(hearCall(server), "martillo");
        roars(0.4F);
    }

    // ---- Its arts ----

    /** As high as who stands before it, and not its own middle: its blows come down. */
    @Override
    protected Vec3 chest() {
        return position().add(0.0, 1.2, 0.0);
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, SoundEvents.RAVAGER_AMBIENT, getSoundSource(), 2.0F, art == PUNO ? 0.7F : 0.5F, false);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == PUNO && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 2.0F, 0.5F, false);
            sweep(server, art, BLOW, flat(way), 6.0, 80.0F, 2.0F);
        } else if (art == MAZAZO && ticks == 0) {
            pounds(server, art, position().add(flat(way).scale(BEFORE)), BREAKS);
        } else if (art == SALTO && leaps(art, ticks, LEAP, UP, 1.0)) {
            pounds(server, art, position(), BREAKS + 0.5);
        } else if (art == MARTILLO && ticks < 2 * EVERY + 1) {
            LivingEntity foe = getTarget();
            if (ticks % EVERY == EVERY - FIXED && foe != null) {
                reaim(foe.getBoundingBox().getCenter().subtract(chest()));
            } else if (ticks % EVERY == 0) {
                harmed().clear();
                pounds(server, art, position().add(flat(way).scale(BEFORE)), BREAKS);
            }
        }
    }

    /** The ground breaks here, and all this near are struck and thrown up. */
    private void pounds(ServerLevel server, Art art, Vec3 at, double about) {
        SpiritSenses.play(this, SoundEvents.MACE_SMASH_GROUND_HEAVY, getSoundSource(), 2.0F, 0.6F, false);
        SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.QUARTZ_BLOCK.defaultBlockState()),
                at.x, at.y + 0.1, at.z, 90, about * 0.4, 0.1, about * 0.4, 0.25);
        for (LivingEntity foe : sweep(server, art, BLOW, at.add(0.0, 0.6, 0.0), flat(getForward()), about, 360.0F, 0.6F)) {
            foe.setDeltaMovement(foe.getDeltaMovement().add(0.0, 0.45, 0.0));
            foe.hurtMarked = true;
        }
    }
}
