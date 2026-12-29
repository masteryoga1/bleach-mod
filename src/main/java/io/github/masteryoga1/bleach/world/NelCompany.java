package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Bawabawa;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.entity.MaterialisedSpirit;
import io.github.masteryoga1.bleach.entity.NelFriend;
import io.github.masteryoga1.bleach.entity.Nelliel;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.NelBond;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

/**
 * Little Nel out with her friend, a soul that has asked her along ({@link NelBond#along}): she runs after it, waits where she
 * is told to, drools on its wounds once a fight is over, and is beside it again wherever it goes. Her body is never saved and
 * is made anew whenever it is missing, too far off or in another world, so that she cannot be lost. In Hueco Mundo Pesche
 * and Dondochakka come too, and fight whoever fights her friend; and when a monster has all but beaten it, she grows up into
 * {@link Nelliel} for a while. On the dunes Dondochakka lets {@link Bawabawa} out, who carries them all.
 */
public final class NelCompany {
    /** Within this she stands still, beyond this she comes, and beyond this she is suddenly there, waiting or not. */
    private static final double CLOSE = 3.0, FOLLOW = 5.0, LOST = 28.0, LEFT = 64.0;
    /** How near she must be to drool on her friend, how often she does, and how long after the last blow. */
    private static final double BESIDE = 2.6;
    public static final int DROOL_TICKS = 40, PEACE_TICKS = 160;
    /** How long she cries once struck; once in how many ticks of running after her friend she falls on her face. */
    private static final int CRY_TICKS = 60, TRIPS = 500;
    /** She says that she drools no more often than this. */
    private static final int HUSH_TICKS = 1200;
    private static final int SECOND = 20, TRIES = 12;
    /** How far from a foe Nel likes to be; and how far off her friend's foes are fought. */
    private static final double AFRAID = 8.0, FIGHT = 24.0;
    /** Pesche's and Dondochakka's blows: what each does, and the ticks between two. Each fourth of Pesche's leaves a foe slick. */
    private static final float[] HARM = {3.0F, 6.0F};
    private static final int[] REST = {20, 36};
    private static final int SLICK_EACH = 4, SLICK_TICKS = 60;
    /** The Cero Sincrético: what it does, how long it is gathered, and how long until the next. */
    private static final float SINCRETICO = 22.0F;
    public static final int GATHER_TICKS = 30, SINCRETICO_TICKS = 600;
    private static final int SINCRETICO_COLOUR = 0xC79BF2;
    /** Below this share of its health her friend is in dire need. */
    private static final float DIRE = 0.3F;
    private static final Vector3f ROSE = new Vector3f(0.96F, 0.56F, 0.76F);
    /** How long Bawabawa waits for a rider, and from how near the others get on him. */
    public static final int EEL_TICKS = 600;
    private static final double GETS_ON = 14.0;

    private static final Map<UUID, NelCompany> ALL = new HashMap<>();

    @Nullable
    private NelFriend nel;
    /** Nel grown up, in her place, for so many ticks more; and whether she is to grow up in the next. */
    @Nullable
    private Nelliel grown;
    private int grownLeft;
    private boolean grows;
    private boolean waits;
    private int drools, cries, missing, hushed;
    /** Ticks until the last blow her friend gave or took is long enough ago for her, and whom it was given to or taken from. */
    private int fought;
    @Nullable
    private LivingEntity struck;
    /** Pesche, then Dondochakka, while they are here; ticks until each strikes again, and Pesche's blows. */
    private final NelFriend[] brothers = new NelFriend[2];
    private final int[] rests = new int[2];
    private int blows, absent, gathering, sincretico = PEACE_TICKS;
    private boolean called;
    /** Bawabawa, while he is out, and for how long nobody has ridden him. */
    @Nullable
    private Bawabawa eel;
    private int idle;

    private NelCompany() {
    }

    // ---- Whose company she is in ----

    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerPlayer soul : List.copyOf(event.getServer().getPlayerList().getPlayers())) {
            NelCompany company = ALL.get(soul.getUUID());
            if (company != null || NelBond.of(soul).along()) {
                (company == null ? with(soul) : company).tick(soul);
            }
        }
        if (event.getServer().getTickCount() % SECOND == 0) {
            ALL.entrySet().removeIf(entry -> {
                boolean gone = event.getServer().getPlayerList().getPlayer(entry.getKey()) == null;
                if (gone) {
                    entry.getValue().vanish();
                }
                return gone;
            });
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        ALL.clear();
    }

    /** A soul that leaves does so on foot, or the world would keep Bawabawa with it. */
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        NelCompany company = ALL.remove(event.getEntity().getUUID());
        if (company != null) {
            company.vanish();
        }
    }

    private static NelCompany with(ServerPlayer soul) {
        return ALL.computeIfAbsent(soul.getUUID(), id -> new NelCompany());
    }

    /** The company of this soul, if Nel is out with it. */
    @Nullable
    public static NelCompany of(ServerPlayer soul) {
        return ALL.get(soul.getUUID());
    }

    /** Nel comes along with this soul from now on; the body she had, if any, is the one that comes. */
    public static void join(ServerPlayer soul, @Nullable NelFriend body) {
        NelBond.set(soul, NelBond.of(soul).along(true));
        NelCompany company = with(soul);
        if (body != null) {
            company.vanish();
            company.nel = body;
        }
        company.waits = false;
    }

    /** Nel goes home, and plays on the dunes again. */
    public static void part(ServerPlayer soul) {
        NelBond.set(soul, NelBond.of(soul).along(false));
        NelCompany company = ALL.remove(soul.getUUID());
        if (company != null) {
            company.vanish();
        }
    }

    @Nullable
    public NelFriend nel() {
        return nel;
    }

    /** She who was the Tercera, while Nel is grown up. */
    @Nullable
    public Nelliel grown() {
        return grown;
    }

    public boolean waits() {
        return waits;
    }

    /** Pesche and Dondochakka, each null while he is not here. */
    public List<NelFriend> brothers() {
        return Arrays.asList(brothers);
    }

    /** Bawabawa, while Dondochakka has let him out. */
    @Nullable
    public Bawabawa eel() {
        return eel;
    }

    /** Has the two come in whatever world this is, their Cero ready to be gathered; the tests. */
    public void call() {
        called = true;
        sincretico = 0;
    }

    private void vanish() {
        nel = gone(nel);
        gone(grown);
        grown = null;
        grows = false;
        for (int i = 0; i < brothers.length; i++) {
            brothers[i] = gone(brothers[i]);
        }
        gathering = 0;
        swallowed();
    }

    /** Takes this one away in a puff of sand, if it is there. */
    @Nullable
    private static NelFriend gone(@Nullable LivingEntity one) {
        if (one != null && !one.isRemoved()) {
            if (one.level() instanceof ServerLevel level) {
                SpiritSenses.particles(level, ParticleTypes.CLOUD, one.getX(), one.getY(0.5), one.getZ(), 8, 0.2, 0.3, 0.2, 0.02);
            }
            one.discard();
        }
        return null;
    }

    /** A blow has done harm: whoever gave or took it is in a fight, and with whom. */
    public static void onHurt(LivingDamageEvent.Post event) {
        LivingEntity by = event.getSource().getEntity() instanceof LivingEntity living ? living : null;
        fights(event.getEntity(), by, false);
        fights(by, event.getEntity(), true);
    }

    /** Its company goes for whom the soul itself strikes, and for who strikes it only while it has no foe. */
    private static void fights(@Nullable LivingEntity one, @Nullable LivingEntity with, boolean strikes) {
        NelCompany company = one instanceof ServerPlayer his && one != with ? of(his) : null;
        if (company != null) {
            ServerPlayer soul = (ServerPlayer) one;
            company.fought = PEACE_TICKS;
            if ((strikes || company.struck == null) && fair(soul, with)) {
                company.struck = with;
            }
            if (!strikes && soul.getHealth() < soul.getMaxHealth() * DIRE && fair(soul, with) && company.mayGrow(soul)) {
                company.grows = true; // In her next tick, if this blow leaves it alive.
            }
        }
    }

    // ---- What a soul does ----

    /** A soul has used a hand on her: her friend has her wait or come, or, sneaking, sends her home. */
    static void asked(ServerPlayer soul, NelFriend one) {
        NelCompany company = of(soul);
        if (company != null && one.who() == NelFriend.Who.DONDOCHAKKA && company.brothers[1] == one) {
            company.letsOut(soul, one);
        } else if (one.who() != NelFriend.Who.NEL) {
            one.say(List.of(soul), "asked"); // Pesche, and Nelliel, do as they please.
        } else if (company == null || company.nel != one) {
            one.say(List.of(soul), "busy");
        } else if (soul.isShiftKeyDown()) {
            one.say(List.of(soul), "home");
            part(soul);
        } else {
            company.waits = !company.waits;
            one.say(List.of(soul), company.waits ? "waits" : "follows");
        }
    }

    /** A soul has struck her: she cries a while, and stays for all that. Grown up, it only tickles. */
    static void struck(ServerPlayer soul, NelFriend one) {
        for (NelCompany company : ALL.values()) {
            if (company.nel == one && company.cries <= 0) {
                company.cries = CRY_TICKS;
                one.mood(NelFriend.Mood.CRIES);
                one.getNavigation().stop();
                one.say(List.of(soul), "struck");
                one.cry(true);
            } else if (company.grown == one && company.hushed <= 0) {
                company.hushed = HUSH_TICKS;
                one.say(List.of(soul), "struck");
            }
        }
    }

    // ---- What she does ----

    /** One tick beside this soul; the tests too. */
    public void tick(ServerPlayer soul) {
        if (!NelBond.of(soul).along()) {
            part(soul);
            return;
        }
        if (soul.isSpectator() || !soul.isAlive() || !SoulLogic.seesSpirits(soul)) {
            vanish();
            return;
        }
        if (fought > 0) {
            fought--;
        }
        if (hushed > 0) {
            hushed--;
        }
        if (struck != null && (!fair(soul, struck) || fought <= 0 && !(struck instanceof Mob mob && mob.getTarget() == soul))) {
            struck = null;
        }
        LivingEntity foe = struck;
        if (grows) {
            grows = false;
            growUp(soul);
        }
        if (grown != null) {
            grown(soul, foe);
        } else {
            nel(soul, foe);
        }
        eel(soul);
        if (called || soul.level().dimension() == BleachWorlds.HUECO_MUNDO) {
            brothers(soul, foe);
        } else {
            for (int i = 0; i < brothers.length; i++) {
                brothers[i] = gone(brothers[i]);
            }
        }
    }

    /** Nel's own tick: beside her friend, on its wounds, or well away from its foe. */
    private void nel(ServerPlayer soul, @Nullable LivingEntity foe) {
        if (nel == null || nel.isRemoved() || nel.level() != soul.level()
                || nel.distanceTo(soul) > (waits ? LEFT : LOST)) {
            nel = gone(nel); // Whether or not there is a place for her beside it yet.
            if (missing-- <= 0) {
                missing = SECOND;
                catchUp(soul);
            }
            return;
        }
        missing = 0;
        if (cries > 0 && --cries == 0) {
            nel.mood(NelFriend.Mood.WELL);
        }
        if (nel.isPassenger()) {
            nel.getLookControl().setLookAt(foe == null ? soul : foe, 30.0F, 30.0F);
            return;
        }
        if (nel.mood() == NelFriend.Mood.CRIES || nel.mood() == NelFriend.Mood.TRIPPED) {
            return;
        }
        if (foe != null && !waits && nel.distanceTo(foe) < AFRAID && nel.distanceTo(soul) < 2.0 * AFRAID) {
            nel.getNavigation().stop();
            if (nel.mood() != NelFriend.Mood.WELL) {
                nel.mood(NelFriend.Mood.WELL);
            }
            nel.run(nel.position().subtract(foe.position()));
            return;
        }
        boolean wounded = hurt(soul);
        double off = nel.distanceTo(soul), near = wounded ? BESIDE : CLOSE;
        nel.getLookControl().setLookAt(foe == null ? soul : foe, 30.0F, 30.0F);
        if (wounded && off <= BESIDE + 0.6) {
            nel.getNavigation().stop();
            drool(soul);
            return;
        }
        drools = 0;
        if (nel.mood() != (waits && !wounded ? NelFriend.Mood.CAUGHT : NelFriend.Mood.WELL)) {
            nel.mood(waits && !wounded ? NelFriend.Mood.CAUGHT : NelFriend.Mood.WELL);
        }
        if (waits && !(wounded && off < LOST)) {
            nel.getNavigation().stop();
        } else {
            follow(nel, soul, near, wounded ? near : FOLLOW);
        }
    }

    /** This one comes after the soul once it is so far off, until it is this near, and falls on its face now and then. */
    private static void follow(NelFriend one, ServerPlayer soul, double near, double far) {
        double off = one.distanceTo(soul);
        if (off <= near) {
            one.getNavigation().stop();
        } else if (off > far || !one.getNavigation().isDone()) {
            if (soul.tickCount % 5 == 0) {
                one.getNavigation().moveTo(soul, off > 10.0 ? 1.3 : off > FOLLOW ? 1.0 : 0.75);
            }
            if (off > FOLLOW && one.onGround() && one.getRandom().nextInt(TRIPS) == 0) {
                one.getNavigation().stop();
                one.mood(NelFriend.Mood.TRIPPED);
            }
        }
    }

    // ---- Nelliel ----

    /** Whether she may grow up for this soul now by herself: near it, rested. */
    private boolean mayGrow(ServerPlayer soul) {
        return nel != null && !nel.isRemoved() && grown == null && nel.level() == soul.level() && nel.distanceTo(soul) <= LOST
                && soul.level().getGameTime() >= NelBond.of(soul).rested();
    }

    /** Has Nel, out with this soul and beside it, grow up now, rested or not. */
    public static boolean growUp(ServerPlayer soul) {
        NelCompany company = of(soul);
        int seconds = BleachConfig.get(BleachConfig.NELLIEL_SECONDS);
        if (company == null || company.nel == null || company.nel.isRemoved() || company.grown != null || seconds <= 0) {
            return false;
        }
        ServerLevel level = soul.serverLevel();
        NelFriend child = company.nel;
        Nelliel her = new Nelliel(ModEntities.NELLIEL.get(), level);
        Vec3 at = level.noCollision(ModEntities.NELLIEL.get().getSpawnAABB(child.getX(), child.getY(), child.getZ())) ? child.position()
                : beside(soul, ModEntities.NELLIEL.get());
        if (child.level() != level || at == null) {
            return false;
        }
        her.moveTo(at.x, at.y, at.z, child.getYRot(), 0.0F);
        her.setYHeadRot(child.getYRot());
        child.discard();
        company.nel = null;
        company.grown = her;
        level.addFreshEntity(her);
        Nelliel.cloud(level, her, ROSE, 70);
        her.say(List.of(soul), "grows");
        her.playSound(ModSounds.SONIDO.get(), 1.0F, 0.7F);
        company.waits = false;
        company.grownLeft = seconds * SECOND;
        company.fought = PEACE_TICKS;
        NelBond.set(soul, NelBond.of(soul).resting(level.getGameTime() + BleachConfig.get(BleachConfig.NELLIEL_MINUTES) * 60L * SECOND));
        soul.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 5 * SECOND, 2, false, false, true), her);
        Milestones.grant(soul, Milestones.NELLIEL);
        return true;
    }

    /** One tick of Nelliel: at the foe, or beside her friend; a child again once the fight or her time is over. */
    private void grown(ServerPlayer soul, @Nullable LivingEntity foe) {
        if (grown.isRemoved() || grown.level() != soul.level() || grown.distanceTo(soul) > LOST + FIGHT || --grownLeft <= 0
                || foe == null && fought <= 0) {
            Vec3 at = grown.isRemoved() || grown.level() != soul.level() ? null : grown.position();
            float turned = grown.getYRot();
            if (at != null) {
                Nelliel.cloud(soul.serverLevel(), grown, ROSE, 50);
            }
            grown.discard();
            grown = null;
            if (at != null) {
                nel = put(soul, ModEntities.NEL.get(), at);
                nel.setYHeadRot(turned);
                nel.say(List.of(soul), "shrinks");
            }
            return;
        }
        grown.goOn();
        if (grown.act() != Nelliel.Act.SWALLOWS) {
            grown.fight(foe, soul);
        }
        LivingEntity against = grown.foe();
        if (against != null && against.isAlive()) {
            grown.battle(against, soul, (float) BleachConfig.get(BleachConfig.NELLIEL_DAMAGE));
        } else {
            grown.getLookControl().setLookAt(soul, 30.0F, 30.0F);
            follow(grown, soul, CLOSE, FOLLOW);
        }
    }

    /**
     * Whether a grown Nelliel swallows the Cero of this harm which this one fires now: it is in a fight with her friend, and
     * she can.
     */
    public static boolean swallows(ServerLevel level, LivingEntity caster, float harm) {
        for (Map.Entry<UUID, NelCompany> entry : ALL.entrySet()) {
            Nelliel her = entry.getValue().grown;
            if (her != null && !her.isRemoved() && her.level() == level && caster != her
                    && level.getPlayerByUUID(entry.getKey()) instanceof ServerPlayer soul && fair(soul, caster)
                    && (caster == entry.getValue().struck || caster instanceof Mob mob && mob.getTarget() == soul)
                    && her.swallows(caster, harm, soul, (float) BleachConfig.get(BleachConfig.NELLIEL_DAMAGE))) {
                return true;
            }
        }
        return false;
    }

    // ---- What her brothers do ----

    /** Whether they may fight this one: a monster near by, but not one its power is tried by, nor its own creature. */
    public static boolean fair(ServerPlayer soul, @Nullable LivingEntity foe) {
        return foe instanceof Enemy && foe.level() == soul.level() && foe.distanceTo(soul) <= FIGHT
                && SpiritProjectiles.mayStrike(soul, foe) && !(foe instanceof InnerHollow) && !(foe instanceof MaterialisedSpirit)
                && !(foe instanceof Hollow hollow && hollow.isPractice());
    }

    private void brothers(ServerPlayer soul, @Nullable LivingEntity found) {
        float harm = (float) BleachConfig.get(BleachConfig.NEL_BROTHERS_DAMAGE);
        LivingEntity foe = harm > 0.0F ? found : null;
        boolean looks = absent-- <= 0;
        if (looks) {
            absent = SECOND;
        }
        for (int i = 0; i < brothers.length; i++) {
            NelFriend one = brothers[i];
            if (one == null || one.isRemoved() || one.level() != soul.level() || one.distanceTo(soul) > LOST) {
                brothers[i] = gone(one);
                EntityType<NelFriend> type = (i == 0 ? ModEntities.PESCHE : ModEntities.DONDOCHAKKA).get();
                Vec3 place = looks ? beside(soul, type) : null;
                if (place != null) {
                    brothers[i] = put(soul, type, place);
                }
                continue;
            }
            if (one.foe() == null && foe != null) {
                rests[i] = REST[i] / 2;
            }
            one.fight(foe, soul);
            if (one.mood() != NelFriend.Mood.WELL) {
                continue;
            }
            one.getLookControl().setLookAt(foe == null ? soul : foe, 30.0F, 30.0F);
            if (one.isPassenger()) {
                continue; // From Bawabawa's back they strike nobody, but fire.
            }
            if (foe == null) {
                follow(one, soul, CLOSE + 1.0 + i, FOLLOW + 1.0 + i);
            } else if (gathering > 0) {
                one.getNavigation().stop();
            } else {
                strike(one, i, foe, harm);
            }
        }
        if (gathering > 0) {
            gathering--;
        }
        if (sincretico > 0) {
            sincretico--;
        } else if (foe != null) {
            gather(soul, foe, harm);
        }
    }

    /** One of them goes for this foe, and strikes it once it is near enough. */
    private void strike(NelFriend one, int which, LivingEntity foe, float harm) {
        rests[which]--;
        if (one.distanceTo(foe) > (one.getBbWidth() + foe.getBbWidth()) * 0.5 + 1.6) {
            if (one.tickCount % 5 == 0) {
                one.getNavigation().moveTo(foe, 1.1);
            }
            return;
        }
        one.getNavigation().stop();
        if (rests[which] > 0) {
            return;
        }
        rests[which] = REST[which];
        one.swing(InteractionHand.MAIN_HAND);
        if (!foe.hurt(one.damageSources().mobAttack(one), HARM[which] * harm)) {
            return;
        }
        if (which == 1) {
            foe.knockback(0.7, one.getX() - foe.getX(), one.getZ() - foe.getZ());
        } else if (++blows % SLICK_EACH == 0) {
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLICK_TICKS, 2), one);
            SpiritSenses.particles((ServerLevel) one.level(), ParticleTypes.ITEM_SLIME, foe.getX(), foe.getY(0.3), foe.getZ(), 16, 0.4, 0.3, 0.4, 0.05);
        }
    }

    /** Both gather one Cero at this foe, if both see it: the two strike as one. */
    private void gather(ServerPlayer soul, LivingEntity foe, float harm) {
        ServerLevel level = soul.serverLevel();
        for (NelFriend one : brothers) {
            if (one == null || one.isRemoved() || one.mood() != NelFriend.Mood.WELL || one.foe() != foe
                    || one.distanceTo(foe) > FIGHT || !one.hasLineOfSight(foe)) {
                return;
            }
        }
        sincretico = SINCRETICO_TICKS;
        gathering = GATHER_TICKS + 4;
        brothers[0].say(List.of(soul), "sincretico");
        CeroBeam.Spec spec = new CeroBeam.Spec(SINCRETICO * harm, FIGHT + 6.0, 0.5F, 0.0F, 0.0F, 0, 0.6F, SINCRETICO_COLOUR,
                GATHER_TICKS, 6, false);
        for (NelFriend one : brothers) {
            CeroBeam.charge(level, one, spec);
        }
    }

    // ---- Bawabawa ----

    /** Whether Bawabawa can live here: on Hueco Mundo's open dunes. */
    private boolean sandy(LivingEntity one) {
        return called || one.level().dimension() == BleachWorlds.HUECO_MUNDO && EndlessTag.open(one.getBlockX(), one.getBlockZ())
                && one.getY() > HuecoMundoPlan.CAVERN_CEILING_Y; // Not in the Forest of Menos, under them.
    }

    /** Dondochakka, asked by Nel's friend, lets Bawabawa out of his stomach, or has him back in it. */
    private void letsOut(ServerPlayer soul, NelFriend dondochakka) {
        if (eel != null) {
            sendsBack(soul, eel);
            return;
        }
        Vec3 place = sandy(soul) ? beside(soul, ModEntities.BAWABAWA.get()) : null;
        if (place == null) {
            dondochakka.say(List.of(soul), sandy(soul) ? "no_room" : "no_sand");
            return;
        }
        eel = new Bawabawa(ModEntities.BAWABAWA.get(), soul.level());
        eel.moveTo(place.x, place.y, place.z, soul.getYRot(), 0.0F);
        eel.setYHeadRot(soul.getYRot());
        eel.setYBodyRot(soul.getYRot());
        soul.level().addFreshEntity(eel);
        idle = 0;
        SpiritSenses.particles(soul.serverLevel(), ParticleTypes.CLOUD, place.x, place.y + 0.8, place.z, 40, 1.2, 0.5, 1.2, 0.05);
        eel.calls(1.0F);
        dondochakka.say(List.of(soul), "lets_out");
    }

    /** Nel's friend sends Bawabawa back to where he lives. */
    public static void sendsBack(ServerPlayer soul, Bawabawa one) {
        NelCompany company = of(soul);
        if (company != null && company.eel == one) {
            if (company.brothers[1] != null) {
                company.brothers[1].say(List.of(soul), "takes_back");
            }
            company.swallowed();
        }
    }

    /** One tick of Bawabawa's: whom he carries, and whether he may stay. */
    private void eel(ServerPlayer soul) {
        if (eel == null) {
            return;
        }
        boolean ridden = soul.getVehicle() == eel;
        idle = ridden ? 0 : idle + 1;
        if (eel.isRemoved() || eel.level() != soul.level() || eel.distanceTo(soul) > LEFT || idle > EEL_TICKS) {
            swallowed();
            return;
        }
        if (!sandy(eel)) {
            if (brothers[1] != null) {
                brothers[1].say(List.of(soul), "no_sand");
            }
            swallowed();
            return;
        }
        for (NelFriend one : new NelFriend[] {nel, brothers[0], brothers[1]}) {
            if (one == null || one.isRemoved()) {
                continue;
            }
            boolean stays = one == nel && waits;
            if ((!ridden || stays) && one.getVehicle() == eel) {
                one.stopRiding();
            } else if (ridden && !stays && !one.isPassenger() && one.distanceTo(eel) < GETS_ON && one.mood() == NelFriend.Mood.WELL) {
                one.getNavigation().stop();
                one.startRiding(eel);
            }
        }
    }

    /** Bawabawa is back in Dondochakka's stomach, and whoever rode him on its feet. */
    private void swallowed() {
        if (eel != null && !eel.isRemoved()) {
            eel.ejectPassengers();
            eel.calls(0.8F);
            gone(eel);
        }
        eel = null;
    }

    /** Whether it has a wound to drool on: no blow has fallen, either way, for a while. */
    private boolean hurt(ServerPlayer soul) {
        return BleachConfig.get(BleachConfig.NEL_DROOL) > 0.0 && soul.getHealth() < soul.getMaxHealth() && fought <= 0;
    }

    private void drool(ServerPlayer soul) {
        if (nel.mood() != NelFriend.Mood.DROOLS) {
            nel.mood(NelFriend.Mood.DROOLS);
            if (hushed <= 0) {
                hushed = HUSH_TICKS;
                nel.say(List.of(soul), "drools");
            }
        }
        if (++drools % DROOL_TICKS == 0) {
            soul.heal((float) BleachConfig.get(BleachConfig.NEL_DROOL));
            SpiritSenses.particles((ServerLevel) nel.level(), ParticleTypes.HEART, soul.getX(), soul.getY(0.7), soul.getZ(), 2, 0.3, 0.3, 0.3, 0.0);
        }
    }

    /** She is beside her friend again, if there is a place for her: behind it rather than before it. */
    private void catchUp(ServerPlayer soul) {
        Vec3 place = beside(soul, ModEntities.NEL.get());
        if (place == null) {
            return;
        }
        nel = put(soul, ModEntities.NEL.get(), place);
        waits = false;
        cries = drools = 0;
    }

    /** A new one of this kind, here, looking as the soul does. */
    private static NelFriend put(ServerPlayer soul, EntityType<NelFriend> type, Vec3 place) {
        NelFriend one = new NelFriend(type, soul.level());
        one.moveTo(place.x, place.y, place.z, soul.getYRot(), 0.0F);
        one.setYHeadRot(soul.getYRot());
        soul.level().addFreshEntity(one);
        return one;
    }

    /** A place to stand for one of this kind within three blocks of this soul, or null. */
    @Nullable
    static Vec3 beside(ServerPlayer soul, EntityType<?> type) {
        ServerLevel level = soul.serverLevel();
        for (int i = 0; i < TRIES; i++) {
            float turn = soul.getYRot() + 180.0F + Mth.nextFloat(soul.getRandom(), -1.0F, 1.0F) * (30.0F + 12.0F * i);
            Vec3 at = soul.position().add(Vec3.directionFromRotation(0.0F, turn).scale(Mth.nextDouble(soul.getRandom(), 1.4, 3.0)));
            for (int up = 1; up >= -2; up--) {
                BlockPos feet = BlockPos.containing(at.x, soul.getY() + up, at.z);
                Vec3 place = Vec3.atBottomCenterOf(feet);
                if (level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                        && level.noCollision(type.getSpawnAABB(place.x, place.y, place.z)) && level.getFluidState(feet).isEmpty()) {
                    return place;
                }
            }
        }
        return null;
    }
}
