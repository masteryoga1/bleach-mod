package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BurntDead;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.entity.SparringShinigami;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.quincy.Schrift;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import org.joml.Vector3f;

/**
 * "L", The Love: a heart of light flies where its bearer looks, and whom it meets falls in love with him. A creature in love
 * goes for his foes, stays near him when there are none, and can do him no harm; a player only the last. It gets over it with
 * time, as a Bakudō would wear off, and at once if he strikes it himself. In Vollständig the heart is wide, and takes all it meets.
 */
public final class TheLove implements SchriftArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_love"));
    static final SchriftArt ART = new TheLove();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** Under what name a creature is wary of a second time ({@link KidoLogic#wary}). */
    private static final String KEY = "the_love";
    private static final double REACH = 20.0, WIDE = 0.4, FULL_WIDE = 1.3;
    /** Ticks between two looks at what one in love does, and from one blow of it to the next. */
    private static final int EACH = 5, BLOW = 20;
    /** How far it sees a foe of his, how near it strikes it, from side to side, and how near him it waits. */
    private static final double SEES = 16.0, STRIKES = 1.0, WAITS = 4.0;
    /** The most a creature's own strength adds to a blow, in full arrows. */
    private static final double OWN = 1.0;

    private TheLove() {
    }

    /**
     * What turned one's heart: the letter, an eye of an Arrancar with the aspect of intoxication ({@link Intoxication}), or a
     * Fullbringer's share of the Book of the End, which makes no lover of it but a friend ({@link ShareArts}).
     */
    enum Spell {
        LOVE(KEY, KIND, ParticleTypes.HEART) {
            @Override
            boolean lasts(SoulData data) {
                return SchriftLogic.bears(data, Schrift.LOVE) && QuincyLogic.canUsePowers(data);
            }

            @Override
            double seconds(SoulData data) {
                return BleachConfig.get(BleachConfig.LOVE_SECONDS) * SchriftLogic.strength(data);
            }

            @Override
            float blow(Player bearer, SoulData data, double own) {
                return SchriftLogic.harm(data, BleachConfig.get(BleachConfig.LOVE_BLOW_SHARE))
                        + Math.min((float) own, SchriftLogic.harm(data, OWN));
            }
        },
        AMOR("amor", new CeroBeam.Kind(Intoxication.DAMAGE, true, 1), AspectEvents.dust(DeathAspect.INTOXICATION, 1.0F)) {
            @Override
            boolean lasts(SoulData data) {
                return ArrancarLogic.released(data) && AspectLogic.borne(data).orElse(null) == DeathAspect.INTOXICATION;
            }

            @Override
            double seconds(SoulData data) {
                return BleachConfig.get(BleachConfig.INTOXICATION_SECONDS) * AspectLogic.strength(data, DeathAspect.INTOXICATION);
            }

            @Override
            float blow(Player bearer, SoulData data, double own) {
                float his = AspectLogic.harm(data, DeathAspect.INTOXICATION, BleachConfig.get(BleachConfig.INTOXICATION_BLOW));
                return his + Math.min((float) own, his);
            }
        },
        FRIEND("old_friend", ShareArts.KIND, AspectEvents.dust(0x8FE0A8, 1.0F)) {
            /** What a blow of a friend's does, of the cut that made it one, and the most its own strength adds, of the same. */
            private static final float BLOW = 0.5F;

            @Override
            boolean lasts(SoulData data) {
                return FullbringLogic.canRelease(data) && ShareLogic.record(data).has(FullbringShare.BOOK_OF_THE_END);
            }

            @Override
            double seconds(SoulData data) {
                return BleachConfig.get(BleachConfig.SHARE_FRIEND_SECONDS) * (FullbringLogic.isComplete(data) ? 1.5 : 1.0);
            }

            @Override
            float blow(Player bearer, SoulData data, double own) {
                float cut = ShareLogic.harm(bearer, data, FullbringShare.BOOK_OF_THE_END, FullbringLogic.isComplete(data)) * BLOW;
                return cut + Math.min((float) own, cut);
            }
        };

        private final String key;
        private final CeroBeam.Kind kind;
        private final ParticleOptions sign;

        Spell(String key, CeroBeam.Kind kind, ParticleOptions sign) {
            this.key = key;
            this.kind = kind;
            this.sign = sign;
        }

        /** Whether its bearer still holds them by it. */
        abstract boolean lasts(SoulData data);

        /** How long it holds one, before that one's reiatsu is weighed. */
        abstract double seconds(SoulData data);

        /** What a blow of one under it does, with the creature's own strength. */
        abstract float blow(Player bearer, SoulData data, double own);
    }

    /** How one in love is: by what, until when, and when it may strike again. */
    static final class Smitten {
        private final Spell spell;
        private final long until;
        private long strikesAt;

        private Smitten(Spell spell, long until) {
            this.spell = spell;
            this.until = until;
        }
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        Vec3 from = bearer.getEyePosition().add(0.0, -0.2, 0.0), to = from.add(bearer.getLookAngle().scale(REACH));
        HitResult wall = SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bearer)).block();
        Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        List<LivingEntity> met = SpiritProjectiles.metBetween(level, from, end, full ? FULL_WIDE : WIDE, each -> CeroBeam.mayStrike(bearer, each)
                && !DankuWall.shelters(level, from, each.getBoundingBox().getCenter(), bearer, DankuWall.Art.GETSUGA));
        if (met.isEmpty()) {
            return Component.translatable("message.bleach.love.nobody");
        }
        List<LivingEntity> struck = full ? met : met.subList(0, 1);
        flies(level, from, full ? end : struck.getFirst().getBoundingBox().getCenter(), full ? 1.2 : 0.6);
        SpiritSenses.play(bearer, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, SoundSource.PLAYERS, 1.5F, 1.3F, false);
        SpiritSenses.play(bearer, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5F, 1.6F, false);
        for (LivingEntity each : struck) {
            BankaiArts.strikeBeside(level, bearer, each, KIND, from, SchriftLogic.harm(data, BleachConfig.get(BleachConfig.LOVE_SHARE)));
            falls(level, bearer, data, each, Spell.LOVE, BleachConfig.get(BleachConfig.LOVE_MOST) * (full ? 2 : 1), now);
        }
        return null;
    }

    /** Hearts of light, one behind the other, from here to there. */
    private static void flies(ServerLevel level, Vec3 from, Vec3 to, double size) {
        DustParticleOptions pink = new DustParticleOptions(new Vector3f(1.0F, 0.35F, 0.62F), size > 0.8 ? 0.9F : 0.6F);
        Vec3 way = to.subtract(from).normalize(), side = way.cross(new Vec3(0.0, 1.0, 0.0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
        Vec3 up = side.cross(way);
        double far = from.distanceTo(to);
        for (double at = Math.min(3.0, far); at <= far; at += 4.0) {
            Vec3 middle = from.add(way.scale(at));
            for (int i = 0; i < 28; i++) {
                double turned = i * Math.PI / 14.0, sine = Math.sin(turned);
                double over = sine * sine * sine;
                double high = (13.0 * Math.cos(turned) - 5.0 * Math.cos(2.0 * turned) - 2.0 * Math.cos(3.0 * turned) - Math.cos(4.0 * turned)) / 16.0;
                Vec3 dot = middle.add(side.scale(over * size)).add(up.scale(high * size));
                SpiritSenses.particles(level, pink, dot.x, dot.y, dot.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    // ---- In love ----

    /** Whom it met falls in love with him, if a Bakudō of his would hold it and it did not lately get over him. */
    static void falls(ServerLevel level, Player bearer, SoulData data, LivingEntity each, Spell spell, int most, long now) {
        int lasts = SpiritArts.lasts(bearer, each, spell.seconds(data));
        if (most < 1 || lasts < 1 || !each.isAlive() || !KidoLogic.mayBind(bearer, each) || KidoLogic.wary(each, spell.key, now)
                || !(each instanceof Mob || each instanceof Player) || each instanceof InnerHollow
                // One set against him in a bout has it to fight.
                || each instanceof SparringShinigami fighter && fighter.foe() == bearer) {
            return;
        }
        KidoLogic.markWary(each, spell.key, now, lasts);
        while (data.smitten.size() >= most) {
            // Who would get over him first, does now.
            data.smitten.entrySet().stream().min(Comparator.comparingLong(one -> one.getValue().until)).map(Map.Entry::getKey)
                    .ifPresent(first -> overs(level, bearer, data, first, now));
        }
        data.smitten.put(each, new Smitten(spell, now + lasts));
        if (each instanceof Mob mob) {
            LivingEntity after = mob.getTarget();
            if (after != null && after != bearer) {
                KidoSmoke.loseSight(mob, after, now);
            }
            KidoSmoke.loseSight(mob, bearer, now + lasts);
        }
    }

    /** It is over him. */
    private static void overs(ServerLevel level, Player bearer, SoulData data, LivingEntity each, long now) {
        if (data.smitten.remove(each) != null && each.isAlive() && !each.isRemoved()) {
            if (KidoSmoke.lost(each, bearer)) {
                KidoSmoke.markLost(each, bearer, now);
            }
            SpiritSenses.particles(level, ParticleTypes.ANGRY_VILLAGER, each.getX(), each.getY() + each.getBbHeight() + 0.2, each.getZ(), 2, 0.2, 0.1, 0.2, 0.0);
        }
    }

    /** Those who love him now. */
    public static List<LivingEntity> his(Player bearer) {
        return List.copyOf(SoulLogic.get(bearer).smitten.keySet());
    }

    /** One tick of a soul that some may love. */
    static void mind(ServerLevel level, Player bearer, SoulData data, long now) {
        if (data.smitten.isEmpty()) {
            return;
        }
        for (Map.Entry<LivingEntity, Smitten> one : List.copyOf(data.smitten.entrySet())) {
            LivingEntity each = one.getKey();
            if (!bearer.isAlive() || !one.getValue().spell.lasts(data) || !each.isAlive() || each.isRemoved() || each.level() != level || now >= one.getValue().until) {
                overs(level, bearer, data, each, now);
            } else if ((now + each.getId()) % EACH == 0L) {
                if ((now + each.getId()) % (EACH * 3) == 0L) {
                    SpiritSenses.particles(level, one.getValue().spell.sign, each.getX(), each.getY() + each.getBbHeight() + 0.3, each.getZ(), 1, 0.25, 0.1, 0.25, 0.0);
                }
                if (each instanceof Mob mob) {
                    goes(level, bearer, data, mob, one.getValue(), now);
                }
            }
        }
    }

    /** It goes for the foe of his that is nearest to it, or else stays by him. */
    private static void goes(ServerLevel level, Player bearer, SoulData data, Mob mob, Smitten love, long now) {
        LivingEntity foe = SpiritProjectiles.creaturesIn(level, mob.getBoundingBox().inflate(SEES), each -> each != mob && !data.smitten.containsKey(each)
                && BurntDead.isFoe(bearer, each)).stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
        LivingEntity to = foe == null ? bearer : foe;
        mob.getLookControl().setLookAt(to, 30.0F, 30.0F);
        if (foe != null && mob.getBoundingBox().inflate(STRIKES).intersects(foe.getBoundingBox())) {
            if (now >= love.strikesAt && CeroBeam.inTheOpen(level, mob.getBoundingBox().getCenter(), foe.getBoundingBox())) {
                love.strikesAt = now + BLOW;
                strikes(level, bearer, data, mob, love.spell, foe);
            }
        } else if (foe == null && mob.distanceToSqr(bearer) <= WAITS * WAITS) {
            mob.getNavigation().stop();
        } else if (!mob.isNoAi()) {
            mob.getNavigation().moveTo(to, 1.2);
        }
    }

    /** One blow for him, with its own strength and some of his. */
    private static void strikes(ServerLevel level, Player bearer, SoulData data, Mob mob, Spell spell, LivingEntity foe) {
        double own = mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? mob.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0.0;
        mob.swing(InteractionHand.MAIN_HAND, true);
        BankaiArts.strikeBeside(level, bearer, foe, spell.kind, mob.getBoundingBox().getCenter(), spell.blow(bearer, data, own));
        SpiritSenses.play(foe, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.8F, 1.1F, false);
    }

    /** Whether this one loves that one. */
    static boolean loves(@Nullable Entity each, @Nullable Entity whom) {
        return each instanceof LivingEntity one && whom instanceof ServerPlayer bearer && SoulLogic.hasSoul(bearer)
                && SoulLogic.get(bearer).smitten.containsKey(one);
    }

    /** One in love goes for nobody of its own will. */
    static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level
                && level.players().stream().anyMatch(each -> loves(mob, each))) {
            event.setCanceled(true);
        }
    }

    /** Whom he strikes at, so that the sweep of a blade is told from the blow. */
    static void onAttack(AttackEntityEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer bearer && SoulLogic.hasSoul(bearer)) {
            SoulLogic.get(bearer).strikesAt = SpiritProjectiles.bodyOf(event.getTarget());
        }
    }

    /** Nor does it harm him, and the sweep of a blow of his at another, beside whom it fights, passes it by. */
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity body = event.getEntity();
        Entity from = event.getSource().getEntity();
        if (loves(from, body) || BakudoEffect.ownBlow(event.getSource()) && loves(body, from)
                && SoulLogic.get((ServerPlayer) from).strikesAt != body) {
            event.setCanceled(true);
        }
    }

    /** But a blow of his own brings it to its senses. */
    static void onHarmed(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0.0F && !event.getSource().is(DAMAGE) && !event.getSource().is(Intoxication.DAMAGE)
                && event.getSource().getEntity() instanceof ServerPlayer bearer
                && loves(event.getEntity(), bearer)) {
            overs(bearer.serverLevel(), bearer, SoulLogic.get(bearer), event.getEntity(), bearer.level().getGameTime());
        }
    }
}
