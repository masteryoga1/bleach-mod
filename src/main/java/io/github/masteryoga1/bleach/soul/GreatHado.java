package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GreatKido;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The Hadō from the nineties on, and the last song of Bakudō #99, which are seen coming: the cast sets a {@link GreatKido} in the world, and that strikes when
 * its time has come, all it takes in at once. They break no block, and as canon's Dankū is proof only against what is below
 * the nineties, no Dankū stops one. The caster must live, and be there, for it to strike.
 */
public final class GreatHado {
    /** How far to each side of the look a creature is still aimed at, and how far below its end the ground is looked for. */
    private static final float AIM = 0.5F;
    private static final double DOWN = 12.0;
    /** How high the fire and the dragons reach, and how far under them they still take a body, in blocks. */
    public static final double TALL = 14.0;
    private static final double UNDER = 2.0;
    /** What Ittō Kasō takes of its caster's own health, as a share of all it can have; it never takes the last heart. */
    public static final float PYRE_PRICE = 0.4F;
    private static final float LAST_HEART = 2.0F;
    /** The coffin about one creature: its wall's distance from it, the most it is wide to a side, and tall. */
    private static final float COFFIN_ROOM = 0.6F, COFFIN_WIDEST = 6.0F, COFFIN_TALLEST = 16.0F;
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(KidoEvents.HADO, true, 1);

    /** A Hadō on its way: whose, which, how it was cast, at what share of its strength, and the damage that made. */
    public record Blow(Player caster, KidoSpell spell, KidoLogic.Form form, float share, float damage) {
    }

    private GreatHado() {
    }

    // ---- The casts ----

    /**
     * #90: the creature in the caster's sight, or the ground where it looks. A soul that could be bound is held in it till it
     * strikes; a far stronger one may walk out while the walls rise, as anyone may who is not the one aimed at. Said in full
     * it is twice as wide, and takes in all who stand there.
     */
    static void coffin(ServerLevel level, Player player, SoulData data, KidoSpell spell, KidoLogic.Form form, float share, long now) {
        KidoEvents.BindAim aim = aim(player, spell);
        if (undone(level, aim)) {
            return;
        }
        LivingEntity target = aim.target();
        float whole = spell.effect().radius(), half = form == KidoLogic.Form.CHANT ? whole : whole * 0.5F;
        float height = half * 2.4F;
        if (target != null) {
            half = Math.max(half, target.getBbWidth() * 0.5F + COFFIN_ROOM);
            height = Math.max(height, target.getBbHeight() + 1.0F);
            KidoEvents.bindOne(player, target, spell, share, now);
        }
        Vec3 at = target != null ? target.position() : ground(level, shortOf(player, aim));
        GreatKido.coffin(level, at, target, 0.0F, Math.min(half, COFFIN_WIDEST), Math.min(height, COFFIN_TALLEST), blow(player, data, spell, form, share));
        shown(level, player, spell, at);
    }

    /** #91: the lances gather behind the caster's shoulders, and burst about the creature aimed at, or where the look ends. */
    static void lances(ServerLevel level, Player player, SoulData data, KidoSpell spell, KidoLogic.Form form, float share) {
        KidoEvents.BindAim aim = aim(player, spell);
        if (undone(level, aim)) {
            return;
        }
        LivingEntity target = aim.target();
        Vec3 look = player.getLookAngle();
        // A little short of a wall, so that the burst is not inside it.
        Vec3 mark = target != null ? target.getBoundingBox().getCenter() : aim.end().subtract(look.scale(0.5));
        Vec3 from = player.getEyePosition();
        GreatKido.lances(level, from, mark, target, player.getYRot(), blow(player, data, spell, form, share));
        shown(level, player, spell, from);
    }

    /** #96: a blade of fire out of the ground under the creature aimed at, or where the look ends, paid for in the caster's blood. */
    static void pyre(ServerLevel level, Player player, SoulData data, KidoSpell spell, KidoLogic.Form form, float share) {
        if (erupting(level, player, data, spell, form, share, GreatKido.Kind.PYRE) && !player.isCreative()) {
            float health = player.getHealth();
            player.setHealth(Math.min(health, Math.max(LAST_HEART, health - PYRE_PRICE * player.getMaxHealth())));
        }
    }

    /** #99: five dragons out of the ground in a ring about the creature aimed at, or where the look ends. */
    static void dragons(ServerLevel level, Player player, SoulData data, KidoSpell spell, KidoLogic.Form form, float share) {
        erupting(level, player, data, spell, form, share, GreatKido.Kind.DRAGONS);
    }

    private static boolean erupting(ServerLevel level, Player player, SoulData data, KidoSpell spell, KidoLogic.Form form, float share,
                                    GreatKido.Kind kind) {
        KidoEvents.BindAim aim = aim(player, spell);
        if (undone(level, aim)) {
            return false;
        }
        // Out of the ground, also under one in the air.
        Vec3 at = ground(level, aim.target() != null ? aim.target().position().add(0.0, 0.1, 0.0) : shortOf(player, aim));
        GreatKido.erupting(level, kind, at, player.getYRot(), blow(player, data, spell, form, share));
        shown(level, player, spell, at);
        return true;
    }

    /** Bakudō #99's songs over a creature it has just bound. */
    static void seal(Player player, LivingEntity target, KidoSpell spell, float share) {
        // A bind asks no more of how it was cast than its share, and no task counts what this fells by that.
        GreatKido.seal(target, blow(player, SoulLogic.get(player), spell, KidoLogic.Form.NAME, share));
    }

    private static KidoEvents.BindAim aim(Player player, KidoSpell spell) {
        return KidoEvents.aim(player, spell, AIM, body -> CeroBeam.mayStrike(player, body) && !Negacion.held(body));
    }

    /** Whether it came undone at a block that undoes reiryoku, seen and heard to. */
    private static boolean undone(ServerLevel level, KidoEvents.BindAim aim) {
        if (aim.negated()) {
            SpiritClip.fizzle(level, aim.end(), SoundSource.PLAYERS);
        }
        return aim.negated();
    }

    private static Blow blow(Player player, SoulData data, KidoSpell spell, KidoLogic.Form form, float share) {
        return new Blow(player, spell, form, share, KidoLogic.power(spell, data, share));
    }

    private static void shown(ServerLevel level, Player player, KidoSpell spell, Vec3 at) {
        player.swing(InteractionHand.MAIN_HAND, true);
        KidoEvents.sound(level, spell, at);
    }

    /** Where the look ends, a little short of the block there: from a ceiling or a wall the ground is looked for in the open. */
    private static Vec3 shortOf(Player player, KidoEvents.BindAim aim) {
        return aim.end().subtract(player.getLookAngle().scale(0.2));
    }

    /** The ground under this point, which is in the open, or the point itself where there is none near. */
    private static Vec3 ground(ServerLevel level, Vec3 at) {
        BlockHitResult under = SpiritClip.clip(level, new ClipContext(at, at.subtract(0.0, DOWN, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty())).block();
        return under.getType() == HitResult.Type.MISS ? at : under.getLocation();
    }

    // ---- The blows ----

    /** Strikes all it may that are in this box, from its middle, wherever they stand in it. */
    public static List<LivingEntity> strike(ServerLevel level, @Nullable Blow blow, Vec3 middle, AABB box) {
        return land(level, blow, middle, box, met -> true);
    }

    /** Strikes all it may within the spell's blast of this place, but for those behind a wall from there. */
    public static List<LivingEntity> burst(ServerLevel level, @Nullable Blow blow, Vec3 at) {
        double radius = blow == null ? 0.0 : blow.spell().effect().blastRadius();
        return land(level, blow, at, AABB.ofSize(at, 2.0 * radius, 2.0 * radius, 2.0 * radius),
                met -> met.distanceToSqr(at) <= radius * radius && CeroBeam.inTheOpen(level, at, met));
    }

    /** Strikes all it may about this place on the ground, up and down, sets them alight for a spell that burns, and throws them up. */
    public static List<LivingEntity> erupt(ServerLevel level, @Nullable Blow blow, Vec3 at, float up) {
        double radius = blow == null ? 0.0 : blow.spell().effect().blastRadius();
        List<LivingEntity> struck = land(level, blow, at, new AABB(at.x - radius, at.y - UNDER, at.z - radius, at.x + radius, at.y + TALL, at.z + radius),
                met -> Mth.square(Mth.clamp(at.x, met.minX, met.maxX) - at.x) + Mth.square(Mth.clamp(at.z, met.minZ, met.maxZ) - at.z)
                        <= radius * radius);
        for (LivingEntity body : struck) {
            DamageSource source = body.getLastDamageSource();
            float gap = source == null ? 1.0F : KidoLogic.gap(blow.caster(), body, source);
            int burn = Math.round(blow.spell().effect().burnSeconds() * 20.0F * blow.share() * gap);
            if (burn > 0) {
                body.igniteForTicks(burn);
            }
            double throwing = up * blow.share() * gap * (1.0 - body.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            if (throwing > 0.0) {
                body.setDeltaMovement(body.getDeltaMovement().add(0.0, throwing, 0.0));
                body.hurtMarked = true;
            }
        }
        return struck;
    }

    /** The great weight of Bankin's last song, on this creature alone. */
    public static void weigh(ServerLevel level, Blow blow, LivingEntity target) {
        if (casterThere(level, blow)) {
            // The bind has trained its caster already, as a strike does.
            hit(level, blow, target.position(), List.of(target), false);
        }
    }

    private static boolean casterThere(ServerLevel level, @Nullable Blow blow) {
        return blow != null && blow.caster().isAlive() && !blow.caster().isRemoved() && blow.caster().level() == level;
    }

    private static List<LivingEntity> land(ServerLevel level, @Nullable Blow blow, Vec3 from, AABB box, Predicate<AABB> takes) {
        if (!casterThere(level, blow)) {
            return List.of();
        }
        Set<LivingEntity> met = new LinkedHashSet<>();
        for (Entity entity : level.getEntities(blow.caster(), box, entity -> !entity.isSpectator() && takes.test(entity.getBoundingBox()))) {
            LivingEntity body = SpiritProjectiles.bodyOf(entity);
            if (body != null) {
                met.add(body);
            }
        }
        return hit(level, blow, from, met, true);
    }

    private static List<LivingEntity> hit(ServerLevel level, Blow blow, Vec3 from, Collection<LivingEntity> met, boolean trains) {
        Player caster = blow.caster();
        Marker bolt = new Marker(EntityType.MARKER, level);
        bolt.setPos(from);
        DamageSource source = CeroBeam.sourceOf(level, caster, bolt, KIND);
        SoulData data = SoulLogic.get(caster);
        List<LivingEntity> struck = new ArrayList<>();
        KidoLessons.casts(level, data, blow.spell(), blow.form());
        try {
            for (LivingEntity body : met) {
                if (KidoEvents.gustBlow(caster, body, source, blow.spell(), blow.share(), blow.damage())) {
                    struck.add(body);
                }
            }
        } finally {
            data.kidoCasting = null;
        }
        if (trains && !caster.isCreative()) {
            // The cast trained as one at the air, as nothing was struck yet: here is the rest.
            if (struck.stream().anyMatch(KidoEvents::trainsOn)) {
                SoulLogic.addStatXp(caster, data, Stat.KIDO, KidoLogic.xp(blow.spell(), blow.form(), true)
                        - KidoLogic.xp(blow.spell(), blow.form(), false));
            }
            if (struck.stream().anyMatch(body -> body instanceof Hollow)) {
                ZanpakutoEvents.lean(caster, data, ZanpakutoType.KIDO, 1, level.getGameTime());
            }
        }
        return struck;
    }
}
