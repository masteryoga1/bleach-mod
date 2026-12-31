package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.friends.Friends;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * Who a soul's own projectiles may strike: the rules the Getsuga Tenshō and the Heilig Pfeil share,
 * so a crescent and an arrow from the same soul spare the same creatures; and the creatures in a box,
 * giants by their parts too, which every beam and crescent asks for.
 */
public final class SpiritProjectiles {
    private SpiritProjectiles() {
    }

    /**
     * Whether a projectile fired by {@code owner} may strike this creature: never its owner, anything
     * riding with them, their tamed animals or their own Utsusemi image, never a Plus, a Shinigami or Kisuke Urahara, nor a player in creative
     * or spectator mode or one the owner may not harm (a teammate, with friendly fire off), nor a friend, a friend's
     * companion or a friend's image ({@link Friends#spares}). The one exception is a
     * {@link SparringShinigami}, whom the soul he fights may strike. A living
     * Quincy of the Human World is never struck, and their own arrows strike only the Hollows they
     * hunt ({@link QuincyNpc#isQuarry}), so a miss passes through everyone else; so do the Wandenreich's through whoever
     * they are not at war with ({@link WandenreichQuincy#hunts}). A practice Hollow is
     * struck by its own student's alone. A projectile whose owner is gone keeps only the rules that do
     * not need one. Nor is an Espada who is out of his body struck ({@link NamedEspada#bodiless}), nor Lille Barro
     * while everything passes through him ({@link LilleBarro#passes}), nor an {@link Invader} that guards a player. A
     * spirit drawn out strikes its wielder alone.
     */
    public static boolean mayStrike(@Nullable Entity owner, LivingEntity target) {
        if (!target.isAlive() || target instanceof NamedEspada espada && espada.bodiless()
                || target instanceof LilleBarro lille && lille.passes() || target instanceof Invader invader && invader.guards()) {
            return false;
        }
        if (owner != null) {
            if (target == owner || target.getRootVehicle() == owner.getRootVehicle()) {
                return false;
            }
            if (target instanceof OwnableEntity ownable) {
                UUID tamer = ownable.getOwnerUUID();
                if (tamer != null && tamer.equals(owner.getUUID())) {
                    return false;
                }
            }
        }
        if (target instanceof QuincyNpc || target instanceof UtsusemiImage image && (image.owner() == owner || Friends.spares(owner, image.owner()))) {
            return false;
        }
        if (Friends.spares(owner, target)) {
            return false;
        }
        if (target instanceof Hollow hollow && hollow.isPractice()
                && (owner == null || !owner.getUUID().equals(hollow.trialOf()))) {
            return false;
        }
        if (owner instanceof QuincyNpc) {
            return QuincyNpc.isQuarry(target);
        }
        if (target instanceof PlusSpirit || target instanceof KisukeUrahara || target instanceof ShinigamiNpc
                && !(target instanceof SparringShinigami sparring && sparring.fights(owner))) {
            return false;
        }
        if (owner instanceof WandenreichQuincy soldier && target != soldier.getTarget() && !soldier.hunts(target)) {
            return false;
        }
        if (target instanceof Player player) {
            if (player.isCreative() || player.isSpectator()) {
                return false;
            }
            if (owner instanceof Player attacker && !attacker.canHarmPlayer(player)) {
                return false;
            }
        }
        return !(owner instanceof MaterialisedSpirit spirit) || spirit.canAttack(target);
    }

    /**
     * The creatures in this box that pass the filter, each once, in no particular order, as a new list
     * the caller may sort. A creature counts when its own box or any of its parts' boxes meets this
     * one: a giant such as a Gillian stands in entity sections far below a box about its head, where
     * a plain lookup never looks, but its parts are always found, and each is taken for the body it
     * belongs to. The filter sees only bodies, never parts.
     */
    public static List<LivingEntity> creaturesIn(Level level, AABB box, Predicate<? super LivingEntity> filter) {
        List<LivingEntity> creatures = new ArrayList<>();
        IntOpenHashSet seen = new IntOpenHashSet();
        for (Entity entity : level.getEntities((Entity) null, box,
                entity -> entity instanceof LivingEntity || entity instanceof PartEntity<?>)) {
            LivingEntity body = bodyOf(entity);
            // A body met through its own box and through a part again, or through two parts, counts once.
            if (body != null && seen.add(body.getId()) && filter.test(body)) {
                creatures.add(body);
            }
        }
        return creatures;
    }

    /**
     * The creatures that pass the filter whom something this wide to each side meets on this line, in the open, the nearest
     * to its start first. A giant is met by its parts too.
     */
    public static List<LivingEntity> metBetween(Level level, Vec3 from, Vec3 to, double halfWidth, Predicate<? super LivingEntity> filter) {
        record Met(LivingEntity body, double far) {
        }
        List<Met> met = new ArrayList<>();
        for (LivingEntity each : creaturesIn(level, new AABB(from, to).inflate(halfWidth), filter)) {
            double nearest = Double.MAX_VALUE;
            PartEntity<?>[] parts = each.isMultipartEntity() ? each.getParts() : null;
            for (int i = -1; i < (parts == null ? 0 : parts.length); i++) {
                AABB body = i < 0 ? each.getBoundingBox() : parts[i].getBoundingBox(), box = body.inflate(halfWidth);
                Vec3 at = box.contains(from) ? from : box.clip(from, to).orElse(null);
                if (at != null && at.distanceTo(from) < nearest && CeroBeam.inTheOpen(level, at, body)) {
                    nearest = at.distanceTo(from);
                }
            }
            if (nearest < Double.MAX_VALUE) {
                met.add(new Met(each, nearest));
            }
        }
        met.sort(Comparator.comparingDouble(Met::far));
        return met.stream().map(Met::body).toList();
    }

    /**
     * The creature a hit on this entity strikes: the entity itself if it is living, the living body a
     * part belongs to (a Gillian's head, an Ender Dragon's wing), or none.
     */
    @Nullable
    public static LivingEntity bodyOf(@Nullable Entity entity) {
        if (entity instanceof LivingEntity living) {
            return living;
        }
        if (entity instanceof PartEntity<?> part && part.getParent() instanceof LivingEntity parent) {
            return parent;
        }
        return null;
    }
}
