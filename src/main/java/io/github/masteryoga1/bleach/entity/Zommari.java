package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Zommari Rureaux, the Séptima Espada: dark-skinned, his head shaved, with a low row of short points over its crown,
 * eight short lines on his brow and a mark at each side of his jaw, small white earrings, a string of white beads, a
 * loose, high-collared white jacket and hakama, and his sealed blade, Brujería, in his hand. He is kept at his post among
 * his hall's pillars ({@code EspadaKeeper.ZOMMARI}), and an operator's summons may make another. He fights with what
 * every Arrancar NPC has, but his Sonído comes again sooner, a blow by hand may find only an image he left
 * ({@link #catches}), and he may stand in five places at once ({@link GemelosGoal}).
 *
 * <p>At half his health he lays his hands together, his head to one side, and releases Brujería ({@link #release}): a skull
 * of a hood, a white covering full of open eyes, and a great ribbed bulb where his legs were. From then on the swiftest of
 * them takes no step but a walk: he leaves no image and never stands in five places.
 */
public class Zommari extends NamedEspada {
    /** His width, height and eyes released, in blocks at his size of 1, and his pace then, as a share of his sealed. */
    public static final float RELEASED_WIDTH = 1.8F, RELEASED_HEIGHT = 3.5F, RELEASED_EYES = 3.1F, RELEASED_PACE = 0.4F;
    private static final EntityDimensions RELEASED_SIZE =
            EntityDimensions.scalable(RELEASED_WIDTH, RELEASED_HEIGHT).withEyeHeight(RELEASED_EYES);
    /**
     * The great eyes of his release. The middle of each is this far to his left, up from his feet and ahead of him, in
     * blocks at his size of 1, before what bears it and still as his body stands; it looks this far round from ahead to his
     * right, in radians, and is this wide, in blocks. His look draws each from here, a part by itself.
     */
    public enum Eye {
        THROAT(0.0F, 2.76F, 0.35F, 0.0F, 0.25F),
        RIGHT_SHOULDER(-0.42F, 2.94F, 0.26F, 0.2F, 0.25F), LEFT_SHOULDER(0.42F, 2.94F, 0.26F, -0.2F, 0.25F),
        RIGHT_CHEST(-0.16F, 2.5F, 0.23F, 0.0F, 0.25F), LEFT_CHEST(0.16F, 2.5F, 0.23F, 0.0F, 0.25F),
        RIGHT_BULB(-0.54F, 1.1F, 0.74F, Mth.TWO_PI / 10.0F, 0.48F), LEFT_BULB(0.54F, 1.1F, 0.74F, -Mth.TWO_PI / 10.0F, 0.48F);

        public final float left, up, ahead, turn, width;

        Eye(float left, float up, float ahead, float turn, float width) {
            this.left = left;
            this.up = up;
            this.ahead = ahead;
            this.turn = turn;
            this.width = width;
        }
    }

    /** The cut of his uniform, and his covering, with nothing on the legs he then has not. Declared before his row. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("zommari_uniform")),
            COVERING = new ArmorMaterial.Layer(BleachMod.id("zommari_uniform"), "_released", false);
    /**
     * The seventh seat and 1,800 maximum reiryoku, between Szayelaporro's and Grimmjow's, as his health is ({@code
     * [bosses.espada] zommari_health}). An Adjuchas's origin only because a row needs one: what Menos he was is stated
     * nowhere, nor claimed anywhere here. His number's place was found in no source, so no mark is drawn on him. His bar
     * is yellow, his ground his hall, and Brujería's name in the amber of his eyes, drawn in the Arrancar blade's model 5.
     * His one release comes at half his health and leaves him as much as he had; his bar is pink from then on. His numbers
     * are a Privaron Espada's in both forms, and he never fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(7, HollowTier.ADJUCHAS, 1_800.0F, BleachConfig.ZOMMARI_HEALTH,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.PINK, EspadaGround.ZOMMARI,
            new Look(-1, null, UNIFORM, COVERING, "brujeria", 0xE3B34F, 5, 7), List.of(RELEASE_SHARE), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);
    /** The damage type of the blades of his five. */
    public static final ResourceKey<DamageType> GEMELOS_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("gemelos"));
    /** Which art he winds up to, for the clients: none, or his five. Never saved. */
    static final byte NOTHING = 0, GEMELOS = 1;
    static final EntityDataAccessor<Byte> DATA_ART = SynchedEntityData.defineId(Zommari.class, EntityDataSerializers.BYTE);
    /** How long an image he leaves at a blow stands, in ticks. */
    private static final int IMAGE_TICKS = 20;
    /** The white motes that climb about him as he releases: in how many places, and how many turns they make. */
    private static final int SWIRL = 60, TURNS = 3;

    /** The age at which his hands part again, on a client: past from the first for one who did not see him release. */
    private int partsAt;

    public Zommari(EntityType<? extends Zommari> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ART, NOTHING);
    }

    /** His five's goal after his Cero's, at its priority, so that one wins a tie. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new GemelosGoal(this));
    }

    @Override
    public boolean windingUp() {
        return entityData.get(DATA_ART) != NOTHING;
    }

    @Override
    protected void endWindUp() {
        entityData.set(DATA_ART, NOTHING);
    }

    /** A blow that harms him while he winds up ends that, so the five of him at once, with nothing struck. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        boolean landed = super.hurt(source, amount);
        if (getHealth() < before) {
            endWindUp();
        }
        return landed;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isReleased() ? RELEASED_SIZE : super.getDefaultDimensions(pose);
    }

    /** Of an age already, he releases before their eyes; one a client first sees released comes to it so, unaged. */
    @Override
    protected void formChanged() {
        refreshDimensions();
        partsAt = tickCount > 0 ? tickCount + RELEASE_TICKS : 0;
    }

    /** Whether his hands are laid together and his head is to one side, as while his release holds him. Client side. */
    public boolean folded() {
        return isReleased() && tickCount < partsAt;
    }

    /**
     * White motes climb about him in a swirl as he calls it, he says a word more, and instead of the pace every other's
     * release gains, he keeps {@link #RELEASED_PACE} of his sealed.
     */
    @Override
    public void release(int untouchableTicks) {
        boolean sealed = !isReleased();
        super.release(untouchableTicks);
        if (!sealed || !isReleased() || !(level() instanceof ServerLevel server)) {
            return;
        }
        AttributeInstance pace = getAttribute(Attributes.MOVEMENT_SPEED);
        if (pace != null) {
            pace.addOrUpdateTransientModifier(new AttributeModifier(ArrancarLogic.SPEED_ID, RELEASED_PACE - 1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        for (int i = 0; i < SWIRL; i++) {
            float up = (i + 0.5F) / SWIRL, way = up * TURNS * Mth.TWO_PI;
            SpiritSenses.particles(server, ResurreccionEvents.dust(0xFFFFFF), getX() + Mth.sin(way) * RELEASED_WIDTH * 0.7,
                    getY() + up * RELEASED_HEIGHT, getZ() + Mth.cos(way) * RELEASED_WIDTH * 0.7, 1, 0.05, 0.05, 0.05, 0.0);
        }
        say(hearers(server), "still");
    }

    /** Released he takes none, for any cause. */
    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return !isReleased() && super.sonido(direction, distance, minDistance);
    }

    /** His own ({@code [bosses.espada] zommari_sonido_ticks}), not a Privaron Espada's. */
    @Override
    protected int sonidoWait() {
        return BleachConfig.get(BleachConfig.ZOMMARI_SONIDO_TICKS);
    }

    /**
     * Sealed, a creature's own blow by hand finds an image he left: he has stepped behind whoever struck, or aside, and
     * turned to them. It is never chance. It takes a Sonído, so the next blow lands until {@link #sonidoWait} is over since
     * any step of his, as does one where he can step nowhere, one struck while he is bound or held, gathers a Cero or winds
     * up, and one inside his immunity after a blow. An art always finds him. Server side, anywhere.
     */
    @Override
    protected boolean catches(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel) || !BakudoEffect.ownBlow(source)
                || !(source.getEntity() instanceof LivingEntity striker) || isReleased() || !sonidoReady()
                || invulnerableTime > Grimmjow.IMMUNE_ABOVE || charging != null || BakudoEffect.bound(this)
                || BakudoEffect.bound(striker) || SpiritEvents.cannotTouch(striker, this)) {
            return false;
        }
        Vec3 stood = position(), toward = striker.position().subtract(stood), aside = new Vec3(-toward.z, 0.0, toward.x);
        double across = toward.horizontalDistance();
        float faced = yBodyRot;
        // Two blocks past them, a block at least to end clear of them; or else three aside, to one hand or the other.
        if (!sonido(toward, across + 2.0, across + 1.0) && !sonido(aside, 3.0, SONIDO_MIN_STEP)
                && !sonido(aside.reverse(), 3.0, SONIDO_MIN_STEP)) {
            return false;
        }
        SonidoImage.leave(this, stood, faced, IMAGE_TICKS);
        turnTo(striker.position().subtract(position()));
        return true;
    }
}
