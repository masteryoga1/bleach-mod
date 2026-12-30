package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Ulquiorra's Lanza del Relámpago, in his Segunda Etapa alone, at a foe far off: a spear of light grows between his raised
 * hands over a ring laid once where that foe stands, and falls there. The ways out are to leave the ring, to have stone or a
 * Dankū that holds it between, and, for that foe and no other, to come close to him, when he lets it go. Nothing else but
 * what ends every wind-up does: with that foe dead or gone it falls where it was told; shoved, or set back at his post, he
 * throws it there from where he then is. It breaks no block, whatever the server allows. Public for the tests.
 */
public final class LanzaGoal extends WindUpGoal {
    /** Tagged to pass a shield, or no soul who has one need ever leave the ring; and for no knockback: it throws nobody. */
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("lanza_del_relampago"));
    private static final CeroBeam.Kind BLOW = new CeroBeam.Kind(DAMAGE, true, Integer.MAX_VALUE);
    /** How near and how far his foe may be as he begins; and how near it then has him let go. */
    private static final double NEAREST = 8.0, FARTHEST = 30.0, CLOSE = 7.0;
    /** The ring's motes, a fourth of them on each tick, but all on the first. */
    private static final int MOTES = 40;
    /** His hands, over his feet and before him; how high over a floor it bursts, how far down one is sought; its pillar. */
    private static final double HANDS = 1.95, AHEAD = 0.3, OVER = 0.5, DOWN = 4.0, PILLAR = 64.0;
    /** Half a man's width, by which the burst falls short of the ring: so it is a man's middle that the ring is asked of. */
    private static final double HALF_MAN = 0.3;
    /** How loud all of it is: heard for 16 blocks times this, twice as far as it is thrown. */
    private static final float VOLUME = 4.0F;

    private final Ulquiorra his;
    /** Whom he marked; and where it will fall, or null once he has let it go. */
    @Nullable
    private LivingEntity marked;
    @Nullable
    private Vec3 place;

    LanzaGoal(Ulquiorra his) {
        super(his, BleachConfig.ULQUIORRA_LANZA_SECONDS, BleachConfig.ULQUIORRA_LANZA_WIND_UP_TICKS);
        this.his = his;
    }

    /** With a clear way to its place too: or it would burst on a rail beside him, on whom no ring had told. */
    @Override
    protected boolean mayBegin(LivingEntity target) {
        Vec3 off = target.position().subtract(his.position());
        return BleachConfig.get(BleachConfig.ULQUIORRA_LANZA_SECONDS) > 0 && his.form() == NamedEspada.SECOND
                && his.onGround() && off.length() >= NEAREST && off.length() <= FARTHEST
                && clip(his.level(), hands(off), floor(his.level(), target.position(), OVER).add(0.0, OVER, 0.0)).block().getType()
                == HitResult.Type.MISS;
    }

    /** What ends a straight way from here to there first, or a miss, there. */
    private static SpiritClip.Hit clip(Level level, Vec3 from, Vec3 to) {
        return SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                CollisionContext.empty()));
    }

    /** Between his hands, as he faces this way with both up. */
    private Vec3 hands(Vec3 toward) {
        return his.shortOfWall(his.position().add(new Vec3(toward.x, 0.0, toward.z).normalize().scale(AHEAD))
                .add(0.0, HANDS, 0.0), 1.0F);
    }

    /** The floor at this spot, looked for from so far over it; or the spot, in the air, with none close under it. */
    public static Vec3 floor(Level level, Vec3 spot, double over) {
        SpiritClip.Hit down = clip(level, spot.add(0.0, over, 0.0), spot.subtract(0.0, DOWN, 0.0));
        return down.block().getType() == HitResult.Type.MISS ? spot : down.block().getLocation();
    }

    @Override
    protected void begins() {
        marked = his.getTarget();
        place = floor(his.level(), (marked != null ? marked : his).position(), OVER);
        his.setWinds(Ulquiorra.LANCE);
    }

    /** Lets it go once the foe he marked is close; else shows the ring, and sounds three notes, a quarter of it apart. */
    @Override
    protected void winds(int ticks) {
        ServerLevel server = (ServerLevel) his.level();
        if (marked != null && marked.isAlive() && marked.level() == server && his.distanceTo(marked) < CLOSE) {
            place = null;
            his.setWinds(Ulquiorra.NOTHING);
            SpiritSenses.particles(server, ParticleTypes.END_ROD, his.getX(), his.getY() + HANDS, his.getZ(), 30, 0.8, 0.1,
                    0.8, 0.05);
            sounds(ModSounds.ULQUIORRA_LANZA_LET_GO.get(), his.position(), 1.0F);
            return;
        }
        rings(server, place, BleachConfig.get(BleachConfig.ULQUIORRA_LANZA_RADIUS), ticks);
        int quarter = Math.max(1, BleachConfig.get(BleachConfig.ULQUIORRA_LANZA_WIND_UP_TICKS) / 4);
        if (ticks % quarter == 0 && ticks / quarter < 3) {
            sounds(ModSounds.ULQUIORRA_LANZA.get(), his.position(), 0.8F + 0.25F * (ticks / quarter));
        }
    }

    /** The ring about where it will fall, on this tick of it. */
    public static void rings(ServerLevel server, Vec3 place, double radius, int ticks) {
        for (int mote = ticks % 4; mote < MOTES; mote += ticks == 0 ? 1 : 4) {
            // Each on its own floor, up a stair or down it; past his terrace's edge, in the air, level with the middle.
            Vec3 at = floor(server, place.add(Vec3.directionFromRotation(0.0F, mote * 360.0F / MOTES).scale(radius)), 2.0);
            SpiritSenses.particles(server, ResurreccionEvents.dust(Ulquiorra.CERO_GREEN), at.x, at.y + 0.1, at.z, 1, 0.0,
                    0.0, 0.0, 0.0);
        }
    }

    private void sounds(SoundEvent sound, Vec3 at, float pitch) {
        SpiritSenses.play((ServerLevel) his.level(), at.x, at.y, at.z, sound, his.getSoundSource(), VOLUME, pitch, false);
    }

    /**
     * A line of light from his hands to its place, or to the first stone or Dankū put in its way since. A Dankū weighs it as
     * a Gran Rey Cero: one it outweighs shatters, and one that holds takes all of it, as a block that undoes reiryoku does.
     * Else it bursts there, under a pillar of light, for its whole harm to each whom his Cero would strike in the open from
     * there.
     */
    @Override
    protected void loose(Vec3 way) {
        if (place == null) {
            return;
        }
        his.swing(InteractionHand.MAIN_HAND);
        falls((ServerLevel) his.level(), his, hands(way), place, BleachConfig.get(BleachConfig.ULQUIORRA_LANZA_RADIUS),
                (float) BleachConfig.get(BleachConfig.ULQUIORRA_LANZA_DAMAGE), VOLUME);
    }

    /** The lance's flight from these hands to a place on the floor, for this harm: an Arrancar soul throws one too. */
    public static void falls(ServerLevel server, LivingEntity his, Vec3 hands, Vec3 place, double radius, float damage,
                             float volume) {
        SpiritClip.Hit first = clip(server, hands, place.add(0.0, OVER, 0.0));
        Vec3 at = first.block().getLocation();
        DankuWall.Meeting held = DankuWall.meet(server, hands, at, his, DankuWall.artOf(BLOW));
        if (held != null) {
            at = held.at();
        } else if (first.block().getType() != HitResult.Type.MISS) {
            at = at.add(hands.subtract(at).normalize().scale(0.1)); // Clear of the stone, or that would shelter all.
        }
        light(server, his, hands, at, 0.2F, 12);
        if (held != null) {
            return;
        }
        if (first.negated()) {
            SpiritClip.fizzle(server, at, his.getSoundSource());
            return;
        }
        light(server, null, at, clip(server, at, at.add(0.0, PILLAR, 0.0)).block().getLocation(), 1.5F, 30);
        SpiritSenses.particles(server, ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        SpiritSenses.play(server, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, his.getSoundSource(), volume, 0.6F, false);
        CeroBeam.blastAt(server, his, AaronieroArts.standIn(server, at), at,
                (float) (radius - HALF_MAN), damage, BLOW);
    }

    /** A beam in his green, white at heart, that only shows. */
    private static void light(ServerLevel server, @Nullable LivingEntity owner, Vec3 from, Vec3 to, float radius, int life) {
        CeroBeam.trace(server, owner, new CeroBeam.Shot(from, to, false, false, List.of(), 0), radius, Ulquiorra.CERO_GREEN,
                life);
    }
}
