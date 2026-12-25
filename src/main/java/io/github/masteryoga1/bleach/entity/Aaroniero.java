package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Aaroniero Arruruerie, the Noveno Espada, the one of the ten risen from a Gillian. A tall white mask of eight holes
 * hides his head and a frilled collar his neck, over the Arrancar's white, and he holds his sealed blade, Glotonería. He
 * is kept at his post in the dark of his hall ({@code EspadaKeeper.AARONIERO}), and an operator's summons may make
 * another.
 *
 * <p>He shows one of three heads ({@link #head}), synced, never saved and turned in {@link #customServerAiStep},
 * which asks every {@link #ASK_EVERY} ticks whether the day falls on him ({@link #dayFalls}). {@link #MASK}, as he is made
 * and whenever he is whole and sealed with no foe: in the day it stays on, and the day does nothing to him.
 * {@link #FACE}, a dead lieutenant's, which he can hold only in the dark: once he has had a foe for {@link #DARK_TICKS}
 * ticks with no day on him. {@link #CAPSULE}, his own two small heads in glass: once the day falls on that face, until he
 * has had as many ticks with none. Released with the mask on, he shows the face, or the capsule in the day, and never the
 * mask again: his release turns it at once ({@link #release}). In the capsule every blow does
 * {@code aaroniero_bare_multiplier} times its harm, sealed or released ({@link #hurt}), and after {@link #BACK_AFTER}
 * ticks of the day he steps back towards his post ({@link #stepBack}). The day never burns him and never releases him.
 *
 * <p>With that face comes the dead man's blade. Sealed and wearing it, he throws the waves of Nejibana
 * ({@link NejibanaGoal}): at the first, Glotonería becomes a trident in his hand ({@link #wield}), and any other head
 * makes it Glotonería again and ends the wave he winds up to, unloosed ({@link #setHead}).
 *
 * <p>At half his health he releases Glotonería: he stands raised on a mass of tentacles, one box of {@link #GREAT_WIDTH}
 * by {@link #GREAT_HEIGHT}, and holds the trident whenever he shows that face. The waves are the sealed half's: released
 * he lashes all about him with his tentacles, his own whatever head he shows ({@link LashGoal}), and with that face on
 * thrusts the trident, which the day ends as it ends a wave ({@link ThrustGoal}). As he falls his capsule bursts
 * ({@link #falls}), and his last word is for the other Espada, by a power of his in canon: nothing comes of it.
 */
public class Aaroniero extends NamedEspada {
    /** His heads: the tall mask, the face under it, and the glass capsule the day leaves of that face. */
    public static final byte MASK = 0, FACE = 1, CAPSULE = 2;
    /**
     * His width, height and eyes released, in blocks at his size of 1. No higher: past 4 blocks the game finds a body that
     * grows by a wall no room beside it, and no Negación could lift him away.
     */
    public static final float GREAT_WIDTH = 2.4F, GREAT_HEIGHT = 4.0F, GREAT_EYES = 3.4F;
    private static final EntityDimensions GREAT =
            EntityDimensions.scalable(GREAT_WIDTH, GREAT_HEIGHT).withEyeHeight(GREAT_EYES);
    /** The ticks from one asking for the day to the next: each walks up every column he stands in. */
    private static final int ASK_EVERY = 10;
    /** The ticks with no day on him before he shows the face; of day before he steps back; and between his tries at that. */
    private static final int DARK_TICKS = 40, BACK_AFTER = 60, BACK_RETRY = 20;
    /** The damage type of his wave and his thrust, and of his lash. */
    public static final ResourceKey<DamageType>
            NEJIBANA_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("nejibana")),
            GLOTONERIA_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("glotoneria"));
    /** Nejibana in his hand: its name, the pale water blue that is in, and its model of the Arrancar blade's. */
    private static final String NEJIBANA_NAME = "nejibana";
    private static final int NEJIBANA_COLOUR = 0x6FC7CF, NEJIBANA_MODEL = 3;
    /** How high water wells over his raised hands. */
    private static final double HANDS_UP = 2.2;
    /** What he winds up to ({@link #winds}): nothing, or which of his arts. */
    public static final byte NOTHING = 0, WAVE = 1, LASH = 2, THRUST = 3;
    /** The head he shows, synced so a client may draw it; never saved, as he is not. */
    private static final EntityDataAccessor<Byte> DATA_HEAD =
            SynchedEntityData.defineId(Aaroniero.class, EntityDataSerializers.BYTE);
    /** What he winds up to, synced as his head is, so a client may pose him for it. */
    private static final EntityDataAccessor<Byte> DATA_WINDS =
            SynchedEntityData.defineId(Aaroniero.class, EntityDataSerializers.BYTE);
    /** The cut of his uniform, and the same released, with nothing on the legs he then has not. Declared before his row. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("aaroniero_uniform")),
            LEGLESS = new ArmorMaterial.Layer(BleachMod.id("aaroniero_uniform"), "_released", false);
    /**
     * The ninth seat, a Gillian's origin, and 1,600 maximum reiryoku: over the Espada's line of 1,500 and under
     * Grimmjow's. His health is {@code [bosses.espada] aaroniero_health}, his bar is purple, and his ground is his hall in
     * Las Noches. His clothes and mask hide his hole and his 9, so neither is drawn on him, and Glotonería's name is in a
     * pale purple, drawn in the Arrancar blade's model 2. His one release comes at half his health and heals him to as
     * much, and his bar is red from then on. His numbers are a Privaron Espada's, and he never fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(9, HollowTier.GILLIAN, 1_600.0F, BleachConfig.AARONIERO_HEALTH,
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.RED, EspadaGround.AARONIERO,
            new Look(-1, null, UNIFORM, LEGLESS, "glotoneria", 0xA57BC4, 2, 9), List.of(RELEASE_SHARE), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** The ticks since he first asked and found what he finds now, the day or the dark ({@link #lit}). Server side. */
    private int since = -ASK_EVERY;
    private boolean lit;
    /** Which lines for his heads, and whether his call for Nejibana, someone has heard in this fight. Server side. */
    private final Set<String> said = new HashSet<>();
    /** Whether Nejibana is in his hand, not Glotonería. Server side: clients have the stack. */
    private boolean wieldsNejibana;

    public Aaroniero(EntityType<? extends Aaroniero> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HEAD, MASK);
        builder.define(DATA_WINDS, NOTHING);
    }

    /** His arts' goals after his Cero's, at its priority, so that one wins a tie, and his lash one with his thrust. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new NejibanaGoal(this));
        goalSelector.addGoal(1, new LashGoal(this));
        goalSelector.addGoal(1, new ThrustGoal(this));
    }

    /** His great body's once released, his type's sealed. Both sides. */
    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isReleased() ? GREAT : super.getDefaultDimensions(pose);
    }

    /** Takes his form's box, on the server moved clear of a wall he stands by, if there is room about him. */
    @Override
    protected void formChanged() {
        refreshDimensions();
    }

    /**
     * Released, he never wears the mask: masked, as in the day, he turns his head now, before the hold his AI does not step
     * in. With the face on, the trident is in his hand from here, whether or not he has called it.
     */
    @Override
    public void release(int untouchableTicks) {
        super.release(untouchableTicks);
        if (isReleased() && level() instanceof ServerLevel server) {
            if (head() == MASK) {
                turnHead(server);
            } else {
                setHead(head());
            }
        }
    }

    /** Released, his Cero gathers in his raised top's free hand, and his Bala leaves it, as Grimmjow's do his. Both sides. */
    @Override
    public Vec3 ceroMuzzle(float partialTick) {
        return isReleased() ? shortOfWall(hand(getMainArm().getOpposite(), partialTick), partialTick)
                : super.ceroMuzzle(partialTick);
    }

    @Override
    protected InteractionHand firingHand() {
        return isReleased() ? InteractionHand.OFF_HAND : super.firingHand();
    }

    /** The head he shows now: {@link #MASK}, {@link #FACE} or {@link #CAPSULE}. Both sides. */
    public byte head() {
        return entityData.get(DATA_HEAD);
    }

    /**
     * Shows this head. Any but the face takes Nejibana from him, and the wave or the thrust he winds up to, but not his
     * lash; the face, once he is released, gives it back. Server side; public for the tests and the smoke test.
     */
    public void setHead(byte head) {
        entityData.set(DATA_HEAD, head);
        if (head != FACE) {
            if (winds() != LASH) {
                endWindUp();
            }
            wield(false);
        } else if (isReleased()) {
            wield(true);
        }
    }

    /** Puts Nejibana in his hand, or Glotonería back, its name with its model. Server side; public for the smoke test. */
    public void wield(boolean nejibana) {
        if (nejibana != wieldsNejibana) {
            wieldsNejibana = nejibana;
            HollowTier origin = row().origin();
            setItemSlot(EquipmentSlot.MAINHAND, nejibana ? ArrancarEvents.npcBlade(this, origin, NEJIBANA_NAME,
                    NEJIBANA_COLOUR, NEJIBANA_MODEL) : sealedBlade(origin));
        }
    }

    /** What he winds up to now: {@link #NOTHING}, {@link #WAVE}, {@link #LASH} or {@link #THRUST}. Both sides. */
    public byte winds() {
        return entityData.get(DATA_WINDS);
    }

    @Override
    public boolean windingUp() {
        return winds() != NOTHING;
    }

    @Override
    protected void endWindUp() {
        entityData.set(DATA_WINDS, NOTHING);
    }

    /** Both for a wave, the trident's alone, drawn back, for a thrust, and neither for a lash, as his tentacles rise. */
    @Override
    public boolean raisesArm(boolean main) {
        return winds() == WAVE || main && winds() == THRUST;
    }

    /** The capsule bursts at his top, whichever head he shows: it is his own, under that face and the mask. */
    @Override
    protected void falls(ServerLevel server) {
        SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_STAINED_GLASS
                .defaultBlockState()), getX(), getEyeY(), getZ(), 60, 0.25, 0.4, 0.25, 0.1);
        SpiritSenses.play(server, getX(), getEyeY(), getZ(), SoundEvents.GLASS_BREAK, getSoundSource(), 1.0F, 0.7F, false);
    }

    /**
     * In the capsule a blow comes {@code [bosses.espada] aaroniero_bare_multiplier} times as hard, asked once a blow and
     * before his floors, so it still stops at them; what passes them (/kill, the void) comes as it is.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean bare = head() == CAPSULE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        return super.hurt(source,
                bare ? (float) (amount * BleachConfig.get(BleachConfig.AARONIERO_BARE_MULTIPLIER)) : amount);
    }

    /** Turns his head as the class says: never without AI, or while his release holds him, as neither steps here. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % ASK_EVERY == 0 && level() instanceof ServerLevel server && isAlive() && !isBeaten()) {
            turnHead(server);
        }
    }

    private void turnHead(ServerLevel server) {
        boolean foe = getTarget() != null && getTarget().isAlive();
        if (!foe && !isReleased() && getHealth() >= getMaxHealth()) {
            setHead(MASK);
            since = -ASK_EVERY;
            said.clear();
            return;
        }
        boolean day = dayFalls(server, getBoundingBox(), server.isDay());
        boolean masked = head() == MASK;
        // The mask waits for a foe and for the dark, so the 40 ticks count from when he first has both.
        boolean waits = masked && !isReleased() && (day || !foe);
        since = waits ? -ASK_EVERY : day != lit ? 0 : since + ASK_EVERY;
        lit = day;
        if (day && !waits && head() != CAPSULE) {
            show(server, CAPSULE, "bared");
        } else if (day && since >= BACK_AFTER) {
            since -= BACK_RETRY;
            stepBack(server);
        } else if (!day && head() != FACE && (since >= DARK_TICKS || masked && isReleased())) {
            show(server, FACE, "unmask");
        }
    }

    /** Shows this head and says its line, once in a fight however often the day comes and goes, if anyone is there. */
    private void show(ServerLevel server, byte head, String line) {
        setHead(head);
        List<ServerPlayer> heard = hearers(server);
        if (!heard.isEmpty() && said.add(line)) {
            say(heard, line);
        }
    }

    /**
     * A Sonído towards his post, by that art's rules, if no day falls there: on his own ground, with no Cero gathering. The
     * box he then has must fit all the way: released, he stops short of a gap too narrow, and with under
     * {@link #SONIDO_MIN_STEP} blocks to go he stays in the day until a later try.
     */
    private void stepBack(ServerLevel server) {
        Vec3 way = row().ground().post().subtract(position());
        if (charging == null && standsOnGround(this)
                && !dayFalls(server, getBoundingBox().move(way), server.isDay())) {
            sonido(way, way.horizontalDistance(), SONIDO_MIN_STEP);
        }
    }

    /**
     * Whether the day falls on this box: up from its top, in any column it stands in, the first full opaque cube is Las
     * Noches' sky, or there is none and {@code isDay} ({@link Level#isDay}, never true under a fixed clock, as Hueco
     * Mundo's). Glass is no such cube. No light level is asked, so a torch is no day, nor is what a breach in a wall lets in.
     */
    public static boolean dayFalls(BlockGetter level, AABB box, boolean isDay) {
        // A hair in from its faces, so a box that only touches the next column does not stand in it.
        AABB in = box.deflate(1.0E-6);
        int top = Mth.floor(in.maxY), end = level.getMaxBuildHeight();
        for (BlockPos head : BlockPos.betweenClosed(Mth.floor(in.minX), top, Mth.floor(in.minZ), Mth.floor(in.maxX), top,
                Mth.floor(in.maxZ))) {
            BlockPos.MutableBlockPos at = head.mutable();
            while (at.getY() < end && !level.getBlockState(at).isSolidRender(level, at)) {
                at.move(Direction.UP);
            }
            if (at.getY() < end ? level.getBlockState(at).is(ModBlocks.LAS_NOCHES_SKY.get()) : isDay) {
                return true;
            }
        }
        return false;
    }

    /**
     * Nejibana's wave, now: water over the 140 degrees about this way, 6 blocks before him, that strikes each creature
     * there once ({@code aaroniero_nejibana_damage}) and flings it back and up. Server side, as the next two are; the three
     * are public for the tests, and return the creatures struck, nearest first.
     */
    public List<LivingEntity> wave(Vec3 way) {
        return AaronieroArts.wave(this, way, AaronieroArts.REACH * getScale(),
                (float) BleachConfig.get(BleachConfig.AARONIERO_NEJIBANA_DAMAGE), true);
    }

    /** His tentacles' lash, now: 6 blocks all about him, as his wave strikes and flings ({@code aaroniero_lash_damage}). */
    public List<LivingEntity> lash() {
        return AaronieroArts.lash(this);
    }

    /** Nejibana's thrust, now: 7 blocks along this way, at the first creature on it ({@code aaroniero_thrust_damage}). */
    public List<LivingEntity> thrust(Vec3 way) {
        return AaronieroArts.thrust(this, AaronieroArts.chest(this), new Vec3(way.x, 0.0, way.z),
                AaronieroArts.THRUST_REACH * getScale(), (float) BleachConfig.get(BleachConfig.AARONIERO_THRUST_DAMAGE));
    }

    /**
     * His wave's goal: sealed and with the dead lieutenant's face on, at a foe within 5 blocks whom an
     * art may meet ({@link #mayArt}), its wait over ({@code aaroniero_nejibana_seconds}), he turns to it, Nejibana raised
     * in his hands, rooted, for {@code aaroniero_nejibana_wind_up_ticks}, then throws the wave the way he then faced. He
     * calls the trident's release once in a fight, to those who hear him ({@link #hearers}). Public for the tests.
     */
    public static final class NejibanaGoal extends WindUpGoal {
        private final Aaroniero aaroniero;

        NejibanaGoal(Aaroniero aaroniero) {
            super(aaroniero, BleachConfig.AARONIERO_NEJIBANA_SECONDS, BleachConfig.AARONIERO_NEJIBANA_WIND_UP_TICKS);
            this.aaroniero = aaroniero;
        }

        @Override
        protected boolean mayBegin(LivingEntity target) {
            return aaroniero.head() == FACE && !aaroniero.isReleased()
                    && aaroniero.distanceTo(target) <= AaronieroArts.WITHIN * aaroniero.getScale();
        }

        @Override
        protected void begins() {
            aaroniero.entityData.set(DATA_WINDS, WAVE);
            aaroniero.wield(true);
            String name = "arrancar_blade.bleach." + NEJIBANA_NAME;
            List<ServerPlayer> heard = aaroniero.level() instanceof ServerLevel server ? aaroniero.hearers(server)
                    : List.of();
            if (!heard.isEmpty() && aaroniero.said.add(NEJIBANA_NAME)) {
                aaroniero.say(heard, Component.translatable("speech.bleach.release",
                        Component.translatable(name + ".command"), Component.translatable(name).withColor(NEJIBANA_COLOUR)));
            }
            SpiritSenses.play(aaroniero, ModSounds.AARONIERO_NEJIBANA.get(), aaroniero.getSoundSource(), 1.0F, 1.0F, false);
        }

        /** Water wells over his raised hands and falls about him. */
        @Override
        protected void winds(int ticks) {
            if (aaroniero.level() instanceof ServerLevel server) {
                SpiritSenses.particles(server, ParticleTypes.FALLING_WATER, aaroniero.getX(),
                        aaroniero.getY() + HANDS_UP * aaroniero.getScale(), aaroniero.getZ(), 4, 0.5, 0.1, 0.5, 0.0);
            }
        }

        @Override
        protected void loose(Vec3 way) {
            aaroniero.wave(way);
        }
    }

    /**
     * His lash's goal: released, whatever head he shows or comes to show, at a foe within 5 blocks, its wait over
     * ({@code aaroniero_lash_seconds}), he stands rooted, his tentacles raised and trembling, for
     * {@code aaroniero_lash_wind_up_ticks}, then lashes all about him. Public for the tests.
     */
    public static final class LashGoal extends WindUpGoal {
        private final Aaroniero aaroniero;

        LashGoal(Aaroniero aaroniero) {
            super(aaroniero, BleachConfig.AARONIERO_LASH_SECONDS, BleachConfig.AARONIERO_LASH_WIND_UP_TICKS);
            this.aaroniero = aaroniero;
        }

        @Override
        protected boolean mayBegin(LivingEntity target) {
            return aaroniero.isReleased() && aaroniero.distanceTo(target) <= AaronieroArts.WITHIN * aaroniero.getScale();
        }

        @Override
        protected void begins() {
            aaroniero.entityData.set(DATA_WINDS, LASH);
            SpiritSenses.play(aaroniero, ModSounds.AARONIERO_LASH.get(), aaroniero.getSoundSource(), 1.0F, 1.0F, false);
        }

        @Override
        protected void loose(Vec3 way) {
            aaroniero.lash();
        }
    }

    /**
     * His thrust's goal: released and with that face on, so with the trident in his hand, at a foe within 6 blocks and
     * about on his level, as his line is level, its wait over ({@code aaroniero_thrust_seconds}), he draws it back, rooted,
     * for {@code aaroniero_thrust_wind_up_ticks}, then thrusts it the way he then faced. Public for the tests.
     */
    public static final class ThrustGoal extends WindUpGoal {
        private final Aaroniero aaroniero;

        ThrustGoal(Aaroniero aaroniero) {
            super(aaroniero, BleachConfig.AARONIERO_THRUST_SECONDS, BleachConfig.AARONIERO_THRUST_WIND_UP_TICKS);
            this.aaroniero = aaroniero;
        }

        @Override
        protected boolean mayBegin(LivingEntity target) {
            return aaroniero.head() == FACE && aaroniero.isReleased()
                    && aaroniero.distanceTo(target) <= AaronieroArts.THRUST_WITHIN * aaroniero.getScale()
                    && Math.abs(target.getY() - aaroniero.getY()) <= 1.0;
        }

        @Override
        protected void begins() {
            aaroniero.entityData.set(DATA_WINDS, THRUST);
            SpiritSenses.play(aaroniero, ModSounds.AARONIERO_NEJIBANA.get(), aaroniero.getSoundSource(), 1.0F, 1.0F, false);
        }

        /** Water drips along the line he will thrust down, a block further out on each tick, over and over. */
        @Override
        protected void winds(int ticks) {
            if (aaroniero.level() instanceof ServerLevel server) {
                Vec3 at = AaronieroArts.chest(aaroniero).add(Vec3.directionFromRotation(0.0F, aaroniero.getYRot())
                        .scale((1.0 + ticks % AaronieroArts.THRUST_REACH) * aaroniero.getScale()));
                SpiritSenses.particles(server, ParticleTypes.FALLING_WATER, at.x, at.y, at.z, 4, 0.1, 0.1, 0.1, 0.0);
            }
        }

        @Override
        protected void loose(Vec3 way) {
            aaroniero.thrust(way);
        }
    }
}
