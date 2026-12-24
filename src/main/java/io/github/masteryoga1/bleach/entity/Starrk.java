package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Coyote Starrk, the Primera Espada: the last of the ten rows, so that no seat is left open. He keeps his post on a bed among
 * ribs of bone, outside the dome, whole in one phase to his fall.
 *
 * <p>He begins nothing. He hunts only those whose own blows took something of him ({@link #hunts}), and every art of his
 * strikes only whom he hunts, so nothing of his harms who stands by. One leaves them as it dies, goes or steps off his ground
 * and, he being sealed, once {@code starrk_let_be_seconds} pass with no blow of its own landed, whatever the rest of them do;
 * a creature, by the frame's rule, 5 seconds after its own, or once anybody else's lands. The harm it did stays the frame's
 * to count, so his fall credits one he let be. With a bed and nobody to fight he sleeps ({@link BedGoal}) and mends, till a
 * blow takes something of him. {@link Lilynette} is with him, and greets for him.
 */
public class Starrk extends NamedEspada {
    /** What he does, synced so a client may draw it: up, asleep, or asleep but for one eye. Any other reads as up. */
    public static final byte UP = 0, ASLEEP = 1, PEEKS = 2;
    /** In ticks: his Cero's lock, the sleep that mends all of him, and how long one eye is open; and how long Lilynette is
     * down before a Cero of his begins, and stays so past his last asking, which is every other tick. */
    private static final int LOCK_TICKS = 8, MEND_TICKS = 200, PEEK_TICKS = 30, DUCK_TICKS = 10, STAY_TICKS = 4;
    private static final EntityDataAccessor<Byte> DATA_ACT =
            SynchedEntityData.defineId(Starrk.class, EntityDataSerializers.BYTE);
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("starrk_uniform"));
    /**
     * His row: the first seat; an Adjuchas risen, as the row must name one, though no account says what Hollow he was; the
     * most reiryoku of the ten; neither hole nor number drawn; no release yet; and a Privaron Espada's numbers.
     */
    public static final Row ROW = new Row(1, HollowTier.ADJUCHAS, 3_000.0F, BleachConfig.STARRK_HEALTH,
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.BLUE, EspadaGround.STARRK,
            new Look(-1, null, UNIFORM, UNIFORM, "los_lobos", 0x3E7FD6, 11, 1), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** Whom alone he fights: those who struck him, and the game time each last did. Like his bed, never saved. */
    private final Map<LivingEntity, Long> struck = new HashMap<>();
    @Nullable
    private Vec3 bed;
    @Nullable
    private Lilynette lilynette;
    /** Whether she has said in this fight what her ducking means. */
    private boolean warned;
    /** The game time his open eye shuts again. */
    private long peeksTill;
    /** How far over on his back he is drawn, 0 to 1, a tick ago and now. */
    private float wasLaid, laid;

    public Starrk(EntityType<? extends Starrk> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, UP);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(4, new BedGoal(this));
    }

    public byte act() {
        return entityData.get(DATA_ACT);
    }

    void setAct(byte act) {
        entityData.set(DATA_ACT, act);
    }

    /** One eye open or none. */
    public boolean asleep() {
        return act() == ASLEEP || act() == PEEKS;
    }

    public float laid(float partialTick) {
        return Mth.lerp(partialTick, wasLaid, laid);
    }

    /** The frame's answer, and only one who struck him. */
    @Override
    public boolean hunts(LivingEntity target) {
        return struck.containsKey(target) && super.hunts(target);
    }

    /** Whoever comes, though he hunts none of them. */
    @Override
    protected boolean greets(Player soul) {
        return super.hunts(soul);
    }

    /** One of those too: vanilla notes whoever a blow came from, though it took nothing, as a snowball's. */
    @Override
    @Nullable
    public LivingEntity getLastHurtByMob() {
        LivingEntity last = super.getLastHurtByMob();
        return struck.containsKey(last) ? last : null;
    }

    /** Never asleep, then, nor at a target he was given in any other way. */
    @Override
    public boolean mayFight() {
        return struck.containsKey(getTarget()) && super.mayFight();
    }

    /** One he may not fight, as a soul in creative, wakes him too, and is no longer among them by his next tick. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        boolean landed = super.hurt(source, amount);
        if (level() instanceof ServerLevel server && getHealth() < before
                && source.getEntity() instanceof LivingEntity striker) {
            struck.put(striker, server.getGameTime());
            if (asleep()) {
                setAct(UP);
                if (hasHer() && !isBeaten()) {
                    lilynette.kick();
                }
                say(isBeaten() ? List.of() : hearers(server), "woken");
            }
        }
        return landed;
    }

    /** Asleep he steps aside from no blow: one that takes nothing would have him off his bed by it, and so up. */
    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return !asleep() && super.sonido(direction, distance, minDistance);
    }

    @Nullable
    public Vec3 bed() {
        return bed;
    }

    /** Where he sleeps, his middle over it, or none. At home and sealed he takes his post for one himself. */
    public void setBed(@Nullable Vec3 bed) {
        this.bed = bed;
    }

    /** Whether he has a bed to go to and nobody to fight. */
    boolean mayRest() {
        return bed != null && struck.isEmpty() && !isReleased() && !isBeaten();
    }

    private boolean hasHer() {
        return lilynette != null && !lilynette.isRemoved();
    }

    /** Whether she may be with him: sealed, unbeaten and in his body. */
    boolean mayHaveHer() {
        return isAlive() && !isReleased() && !isBeaten() && !bodiless();
    }

    /** Lilynette, made if she is not there: once a second while he has a bed. Public for the smoke. */
    public Lilynette bring() {
        if (!hasHer()) {
            lilynette = new Lilynette(this);
            level().addFreshEntity(lilynette);
        }
        return lilynette;
    }

    /** With a bed he greets whoever comes, wherever that is, as every one of them does at home. */
    @Override
    protected void customServerAiStep() {
        if (bed == null && !isReleased() && atHome()) {
            bed = row().ground().post();
        }
        long now = level().getGameTime(), quiet = BleachConfig.get(BleachConfig.STARRK_LET_BE_SECONDS) * 20L;
        struck.entrySet().removeIf(one -> !canAttack(one.getKey())
                || quiet > 0L && !isReleased() && now - one.getValue() >= quiet);
        warned &= !struck.isEmpty();
        super.customServerAiStep();
        if (bed != null && !isBeaten() && tickCount % 20 == 0) {
            challenge(level().players());
            if (mayHaveHer()) {
                bring();
            }
        }
        if (asleep()) {
            heal(getMaxHealth() / MEND_TICKS);
            if (now >= peeksTill) {
                setAct(ASLEEP);
            }
        }
    }

    /** The greeting is Lilynette's, and at it, in his sleep, he opens one eye. */
    @Override
    protected void say(List<? extends Player> souls, String line) {
        if (!line.equals("challenge")) {
            super.say(souls, line);
            return;
        }
        Lilynette.say(souls, "greet");
        if (asleep()) {
            peeksTill = level().getGameTime() + PEEK_TICKS;
            setAct(PEEKS);
        }
    }

    /** Asleep his body is turned the way he lies at once: vanilla would turn it after his head for a second. */
    @Override
    public void tick() {
        super.tick();
        wasLaid = laid;
        laid = Mth.approach(laid, asleep() ? 1.0F : 0.0F, 0.2F);
        if (asleep()) {
            setYBodyRot(getYHeadRot());
        }
    }

    /** No Bala, in any form: his arts go on to his Sonído as if its wait were not over. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return false;
    }

    /**
     * The frame's, at home or away, in his blade's blue, by the config. Its line, locked for its last 8 ticks, meets a body
     * whose middle is within 1.1 blocks of it, its own 0.8 and half that body, so 2 aside in those ticks is clear of it.
     */
    @Override
    public CeroBeam.Spec ceroSpec() {
        CeroBeam.Spec spec = super.ceroSpec();
        return new CeroBeam.Spec((float) (BleachConfig.get(BleachConfig.STARRK_CERO_DAMAGE)
                * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER)), spec.range(), spec.radius(),
                spec.blastRadius(), spec.blastShare(), spec.maxBlocks(), spec.knockback(), look().bladeColour(),
                BleachConfig.get(BleachConfig.STARRK_CERO_GATHER_TICKS), LOCK_TICKS, spec.breaksBlocks());
    }

    @Override
    protected int ceroWaitSeconds() {
        return BleachConfig.get(BleachConfig.STARRK_CERO_SECONDS);
    }

    /**
     * The frame's, but Lilynette gives it away: once it would begin he halts and she ducks, her kick first over, and it does
     * when she has been down for half a second, she staying so while it gathers. If it no longer would, as with his foe gone,
     * behind a wall or come too near, she is up a few ticks later, and next time ducks anew. Without her it begins at once.
     */
    @Override
    protected CeroGoal ceroGoal() {
        return new CeroGoal(this) {
            @Override
            public boolean canUse() {
                return super.canUse() && (!hasHer() || ducked());
            }
        };
    }

    private boolean ducked() {
        getNavigation().stop();
        if (lilynette.kicking()) {
            return false;
        }
        int down = lilynette.duck(STAY_TICKS);
        if (!warned && level() instanceof ServerLevel server) {
            warned = true;
            Lilynette.say(hearers(server), "ducks");
        }
        return down >= DUCK_TICKS && lilynette.duck(BleachConfig.get(BleachConfig.STARRK_CERO_GATHER_TICKS)) > 0;
    }

    /** Not while she is down: his Sonído would take him too near his foe for the Cero she has given away. */
    @Override
    protected boolean sonidoReady() {
        return super.sonidoReady() && !(hasHer() && lilynette.state() == Lilynette.DUCKS);
    }
}
