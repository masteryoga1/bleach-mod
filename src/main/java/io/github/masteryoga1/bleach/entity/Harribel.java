package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Tier Harribel, the Tercera Espada: tanned, with green eyes, short, untidy fair hair and three thin braids, a piece of bone
 * along her jaw, in a white jacket shut from its very high collar to its black sash. She is kept at her post on the court
 * outside the dome ({@code EspadaKeeper.HARRIBEL}), and an operator's summons may make another.
 *
 * <p>She strikes one blow and steps back out ({@link #doHurtTarget}). The hollow of her blade fills with yellow light by a
 * clock ({@link #keepHollow}) and stays lit, foe or none, until she looses it ({@link OlaAzulGoal}) or bound arms spill it.
 *
 * <p>Tiburón, at half her health, shuts her in water while the frame's hold lasts. Then she stands in white armour, the great
 * blade over her right hand and forearm in the sword's place, with no hollow to fill: she stays by whom she strikes, and at
 * a foe further off fires a broad Cero from the blade's point, or throws water that lies where it ends ({@link LaGotaGoal});
 * and once enough lies about a soul she boils it ({@link HirviendoGoal}), or brings down a wall of it ({@link CascadaGoal}).
 *
 * <p>The first blow of hers that would fell a soul leaves it one heart, and she lets it go ({@link #spare}).
 */
public class Harribel extends NamedEspada {
    /** What her blade does, synced to pose her: nothing, lit, drawn, raised, spent, La Gota, Hirviendo, Cascada, a Cero. */
    public static final byte EMPTY = 0, LIT = 1, DRAWN = 2, RAISED = 3, SPENT = 4, GOTA = 5, POINT_DOWN = 6, OVERHEAD = 7,
            FALLING = 8, AIMED = 9;
    private static final EntityDataAccessor<Byte> DATA_ACT =
            SynchedEntityData.defineId(Harribel.class, EntityDataSerializers.BYTE);
    /** The model of her blade lit, and the yellow of its light. */
    static final int LIT_MODEL = 9, LIGHT = 0xFFE36B;
    /** The event that shuts her in water on a client, and how many ticks it takes to close. */
    private static final byte SHUT = 100;
    private static final int CLOSING = 8;
    /**
     * In blocks: how much further her great blade reaches than her hand; from her hand on to its point, as she holds it out;
     * and how far it and her shell of water are drawn past her box.
     */
    private static final double BLADE_REACH = 1.25, POINT = 0.9, DRAWN_PAST = 1.25;
    /** The health she leaves whom she spares: one heart. */
    private static final float LEFT = 2.0F;
    /** The cut of her uniform, and of her armour released. Declared before her row, which reads them. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("harribel_uniform")),
            ARMOUR = new ArmorMaterial.Layer(BleachMod.id("harribel_uniform"), "_released", false);
    /**
     * The third seat, 2,600 maximum reiryoku and 540 health, over Ulquiorra's. An Adjuchas's origin only because a row needs
     * one: what Hollow she was is told nowhere. Neither hole nor number is drawn on her. She releases once, at half, with a
     * Privaron Espada's numbers and no Gran Rey Cero; her share of health released is the config's ({@link #healthShare}).
     */
    public static final Row ROW = new Row(3, HollowTier.ADJUCHAS, 2_600.0F, BleachConfig.HARRIBEL_HEALTH,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.BLUE, EspadaGround.HARRIBEL,
            new Look(-1, null, UNIFORM, ARMOUR, "tiburon", 0x3F9FD8, 8, 3), List.of(RELEASE_SHARE), 0.7F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** The ticks her hollow has filled for since its light last went. Server side; never saved. */
    private int filled;
    /** Her {@link #tickCount} as she released, for {@link CascadaGoal}. Server side. */
    int releasedAt;
    /** Her {@link #tickCount} as her shell of water bursts, or -1 till she releases. Each side keeps its own. */
    private int burstsAt = -1;
    /** By id, the souls she lets be now, and all this body of hers has ever spared, which it does once. Server side. */
    private final Set<UUID> spared = new HashSet<>(), mercies = new HashSet<>();

    public Harribel(EntityType<? extends Harribel> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    /** Her Tres Bestias. */
    @Override
    protected List<EntityType<? extends Fraccion>> served() {
        return List.of(ModEntities.APACCI.get(), ModEntities.MILA_ROSE.get(), ModEntities.SUNG_SUN.get());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, EMPTY);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new OlaAzulGoal(this));
        goalSelector.addGoal(1, new LaGotaGoal(this));
        goalSelector.addGoal(1, new HirviendoGoal(this));
        goalSelector.addGoal(1, new CascadaGoal(this));
    }

    /** One of these, any other value read as {@link #EMPTY}. Both sides. */
    public byte act() {
        byte act = entityData.get(DATA_ACT);
        return act > EMPTY && act <= AIMED ? act : EMPTY;
    }

    /** Sets her to this, her blade swapped as its light comes or goes. Server side; public for the tests and the smoke. */
    public void setAct(byte act) {
        boolean lit = act >= LIT && act <= RAISED;
        if (lit != (act() >= LIT && act() <= RAISED)) {
            filled = 0;
            setItemSlot(EquipmentSlot.MAINHAND, lit ? ArrancarEvents.npcBlade(this, ROW.origin(), look().blade(),
                    look().bladeColour(), LIT_MODEL) : sealedBlade(ROW.origin()));
        }
        entityData.set(DATA_ACT, act);
    }

    /**
     * Sealed, her arms free, fills her hollow a tick more, and lights it once full; else spills it. Released, points her
     * blade while a Cero gathers. Public for the tests.
     */
    public void keepHollow() {
        if (charging != null || act() == AIMED) {
            setAct(charging != null ? AIMED : EMPTY);
        }
        if (isReleased() || BakudoEffect.bound(this)) {
            filled = 0;
            if (act() == LIT) {
                setAct(EMPTY);
            }
        } else if (++filled >= BleachConfig.get(BleachConfig.HARRIBEL_OLA_AZUL_SECONDS) * 20 && act() == EMPTY) {
            setAct(LIT);
            SpiritSenses.play(this, ModSounds.HARRIBEL_HOLLOW.get(), getSoundSource(), 1.0F, 1.0F, false);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        keepHollow();
    }

    @Override
    public boolean windingUp() {
        return act() >= DRAWN;
    }

    @Override
    protected void endWindUp() {
        setAct(EMPTY);
    }

    @Override
    public boolean raisesArm(boolean main) {
        return main && act() == RAISED;
    }

    /** A last ring of water spreads from her feet and dries. It is only seen. */
    @Override
    protected void falls(ServerLevel server) {
        setAct(EMPTY);
        for (int turn = 0; turn < 360; turn += 8) {
            Vec3 out = Vec3.directionFromRotation(0.0F, turn);
            // None at once, so each goes the way it is given; and level, or a splash takes a way of its own.
            SpiritSenses.particles(server, ParticleTypes.SPLASH, getX() + out.x, getY() + 0.2, getZ() + out.z, 0,
                    out.x, 0.0, out.z, 0.4);
        }
    }

    // ---- Her mercy ----

    /** Puts her listener on the game's event bus, last of all: a blow a soul's own Hollow has cut short needs no mercy. */
    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, Harribel::onDamagePre);
    }

    /**
     * Cuts a blow that names her, whatever dealt it, to leave a soul in survival its last heart where it would fell it, if
     * she has not spared that soul before. Its absorption goes first, and one with less than a heart keeps what it has.
     */
    private static void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof Harribel her) || !(event.getEntity() instanceof Player soul)
                || soul.level().isClientSide() || !HollowPlayerLogic.survivalRules(soul)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !BleachConfig.get(BleachConfig.HARRIBEL_MERCY)) {
            return;
        }
        float health = soul.getHealth(), absorption = soul.getAbsorptionAmount(), blow = event.getNewDamage();
        if (health - Math.max(0.0F, blow - absorption) <= 0.0F && her.mercies.add(soul.getUUID())) {
            event.setNewDamage(VisoredLogic.clampedBlow(blow, health, absorption, LEFT));
            her.spare(soul);
        }
    }

    /**
     * Whatever she is at ends, at whomever it was; she turns her back on this soul, says so, and lets it be. No art of hers
     * then meets it, not one begun: what is in the air or lies there passes it by ({@link CeroBeam#mayStrike}).
     */
    private void spare(Player soul) {
        spared.add(soul.getUUID());
        retinue.standing().forEach(one -> one.letBe(soul));
        stopAll();
        if (getTarget() == soul) {
            setTarget(null);
        }
        if (getLastHurtByMob() == soul) {
            setLastHurtByMob(null);
        }
        Vec3 away = position().subtract(soul.getX(), getY(), soul.getZ());
        turnTo(away);
        getLookControl().setLookAt(getEyePosition().add(away)); // Else her last look at it swings her head back.
        say(List.of(soul), "mercy");
    }

    /** A blow that a spared soul lands on her, or on one of hers, ends that for good; its armour's thorns, for the blow just cut, do nothing. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        Player soul = source.getEntity() instanceof Player player && spares(player) ? player : null;
        if (soul != null && source.is(DamageTypes.THORNS)) {
            return false;
        }
        boolean landed = super.hurt(source, amount);
        if (landed && soul != null && !isBeaten()) {
            provoked(soul);
        }
        return landed;
    }

    @Override
    protected void provoked(Player soul) {
        if (spared.remove(soul.getUUID())) {
            say(List.of(soul), "again");
        }
    }

    @Override
    protected boolean spares(Player soul) {
        return spared.contains(soul.getUUID());
    }

    @Override
    public boolean hunts(LivingEntity target) {
        return !spared.contains(target.getUUID()) && super.hunts(target);
    }

    /** Her target goals ask this and not {@link #hunts}, and would go back to whom they had. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !spared.contains(target.getUUID()) && super.canAttack(target);
    }

    /** At home, one she spared that has left her ground, or her world, she hunts as anyone once it is back. */
    @Override
    public void challenge(List<? extends Player> souls) {
        spared.removeIf(id -> souls.stream().noneMatch(soul -> soul.getUUID().equals(id)
                && barReaches(soul.level(), soul.blockPosition())));
        super.challenge(souls);
    }

    /** Sealed, a plain blow that lands takes her a Sonído, if one is ready, 5 blocks off whom it struck, or at least 3. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean landed = super.doHurtTarget(target);
        Vec3 away = position().subtract(target.position());
        for (int out = landed && !isReleased() ? 5 : 0; out >= 3 && !sonido(away, out, 3.0); out--) {
            // Shorter, where the whole of it has no footing or ends off her ground.
        }
        return landed;
    }

    /** Whatever her blade was at ends with her goals, its light too, which none of them holds. */
    @Override
    protected void stopAll() {
        setAct(EMPTY);
        super.stopAll();
    }

    /** Held as she releases, she is shut in water, which bursts as the hold ends. It is only seen: the hold turns blows. */
    @Override
    public void release(int untouchableTicks) {
        boolean sealed = !isReleased();
        super.release(untouchableTicks);
        releasedAt = sealed ? tickCount : releasedAt;
        if (sealed && isReleased() && untouchableTicks > 0 && level() instanceof ServerLevel server) {
            burstsAt = tickCount + untouchableTicks;
            server.broadcastEntityEvent(this, SHUT);
            splash(server);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount == burstsAt && level() instanceof ServerLevel server) {
            splash(server);
        }
    }

    private void splash(ServerLevel server) {
        SpiritSenses.particles(server, ParticleTypes.SPLASH, getX(), getY(0.5), getZ(), 120, 0.5, 0.7, 0.5, 0.1);
        SpiritSenses.play(this, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, getSoundSource(), 1.0F, 0.7F, false);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SHUT) {
            burstsAt = tickCount + RELEASE_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far up her the water has closed at this age, 0 to 1; 0 once it has burst. Client side. */
    public float shell(float age) {
        return age < burstsAt ? Mth.clamp((age - burstsAt + RELEASE_TICKS) / CLOSING, 0.0F, 1.0F) : 0.0F;
    }

    /** Her released share is the config's, {@code harribel_released_health_share}, read as she releases. */
    @Override
    protected float healthShare(byte form) {
        return form == SEALED ? super.healthShare(form)
                : (float) BleachConfig.get(BleachConfig.HARRIBEL_RELEASED_HEALTH_SHARE);
    }

    /** Released, her great blade reaches further than her hand, all round her. */
    @Override
    protected AABB getAttackBoundingBox() {
        AABB hand = super.getAttackBoundingBox();
        return isReleased() ? hand.inflate(BLADE_REACH, 0.0, BLADE_REACH) : hand;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        return isReleased() ? box.inflate(DRAWN_PAST) : box;
    }

    /** The great blade's point, held out along her gaze, short of a wall: a Cero is her release's alone. Both sides. */
    @Override
    public Vec3 ceroMuzzle(float partialTick) {
        return shortOfWall(hand(getMainArm(), partialTick).add(getViewVector(partialTick).scale(POINT * getScale())),
                partialTick);
    }

    /** The frame's, at home or away, but half as wide again, and in the yellow of her light. */
    @Override
    public CeroBeam.Spec ceroSpec() {
        CeroBeam.Spec spec = super.ceroSpec();
        return new CeroBeam.Spec(spec.damage(), spec.range(), spec.radius() * 1.5F, spec.blastRadius(), spec.blastShare(),
                spec.maxBlocks(), spec.knockback(), LIGHT, spec.chargeTicks(), spec.aimLockTicks(), spec.breaksBlocks());
    }

    /** No Cero sealed: every Cero's goal asks this before it begins one. */
    @Override
    public boolean keepsCharging() {
        return isReleased() && super.keepsCharging();
    }

    /** No Bala, in any form: her arts go on to her Sonído as if its wait were not over. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return false;
    }
}
