package io.github.masteryoga1.bleach.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Luppi Antenor, who was given the Sexta's seat when Grimmjow lost it: small, sweet of face and cruel of tongue. He stands
 * at Grimmjow's post while Grimmjow is away and no soul has won his seat ({@link EspadaKeeper#standsFor}), and is gone the
 * moment Grimmjow is back. Released, Trepadora is eight tentacles on a plate on his back: three spear in turn at where his
 * foe has just been (Lanza Tentáculo), all eight close about one spot and hold who stands in it (Jaula Tentáculo) and grow
 * spikes at the last (Hierro Virgen), or all whirl about him, and turn what is shot at him (La Hélice).
 */
public class Luppi extends FormerEspada {
    /** His tentacles' blows, which a shield stops, and the spikes that end the cage, which it does not. */
    public static final ResourceKey<DamageType> TREPADORA =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("trepadora")),
            VIRGEN = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("hierro_virgen"));
    public static final Art TAJO = new Art("tajo", true, false, 12, 3, 3, 0.0, 3.5, 8.0F),
            LANZA = new Art("lanza_tentaculo", false, true, 20, 32, 5, 2.0, 13.0, 9.0F),
            JAULA = new Art("jaula_tentaculo", false, true, 28, 44, 14, 2.0, 11.0, 4.0F),
            HELICE = new Art("la_helice", false, true, 16, 45, 11, 0.0, 5.0, 8.0F);
    private static final List<Art> ARTS = List.of(TAJO, HELICE, JAULA, LANZA);
    /** The Sexta's number, on his right hip; his hole is not drawn, as its place is not told of. */
    public static final Row ROW = new Row(6, HollowTier.ADJUCHAS, 1_500.0F, BleachConfig.LUPPI_HEALTH,
            BossEvent.BossBarColor.PINK, BossEvent.BossBarColor.PURPLE, EspadaGround.SEXTA, new Look(-1, ArrancarRank.Spot.HIP_RIGHT,
            new ArmorMaterial.Layer(BleachMod.id("luppi_uniform")),
            new ArmorMaterial.Layer(BleachMod.id("luppi_uniform"), "_released", false), "trepadora", 0xD7A6D0, 15, 6),
            List.of(RELEASE_SHARE), 1.0F, BleachConfig.ARRANCAR_NPC_PRIVARON, false);
    /** Beside any Arrancar NPC. */
    public static final double SIZE = 0.92;
    /** The ticks from one blow of his to the next: as long as one who was struck cannot be again. */
    public static final int EVERY = 11;
    /** How many of his tentacles spear, one after another. */
    public static final int SPEARS = 3;
    /** How far from its middle the cage holds, and what harm done him in that time opens it. */
    public static final double CAGE = 1.8;
    public static final float LOOSES_AT = 10.0F;
    /** The tick of the cage's last squeeze, with the spikes. */
    public static final int SPIKES = 3 * EVERY;
    private static final DustParticleOptions MARK = new DustParticleOptions(new Vector3f(0.84F, 0.5F, 0.78F), 1.2F);

    /** Where his spear struck last, or his cage stands, from his feet. */
    private static final EntityDataAccessor<Vector3f> DATA_SPOT =
            SynchedEntityData.defineId(Luppi.class, EntityDataSerializers.VECTOR3);

    /** Where his foe's middle was on each of the last ticks, the oldest first. Server side. */
    private final Deque<Vec3> trail = new ArrayDeque<>();
    /** Who is in his cage, and the health he had as it closed. Server side. */
    private final List<LivingEntity> caged = new ArrayList<>();
    private float closedAt;
    /** Where his cage stands, or will: the same place wherever he is pushed. Server side. */
    private Vec3 middle = Vec3.ZERO;

    public Luppi(EntityType<? extends Luppi> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ArrancarNpc.createAttributes().add(Attributes.SCALE, SIZE);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SPOT, new Vector3f());
    }

    /** Where his spear struck last, or his cage stands, from his feet. Both sides. */
    public Vector3f spot() {
        return entityData.get(DATA_SPOT);
    }

    /** Sets that. Server side; public for pictures. */
    public void spot(Vec3 at) {
        entityData.set(DATA_SPOT, at.subtract(position()).toVector3f());
    }

    /** Which of his tentacles spears on this tick of the art. */
    public static int spear(int ticks) {
        return Mth.clamp(ticks / EVERY, 0, SPEARS - 1);
    }

    /** Whom his cage holds. For the tests. */
    public List<LivingEntity> caged() {
        return caged;
    }

    /** Public for the tests. */
    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 10 == 0 && level() instanceof ServerLevel server) {
            EspadaKeeper mine = EspadaKeeper.keeping(this);
            if (mine != null && mine.standsFor() != null && mine.standsFor().present(server.getServer()) > 0) {
                ousted(server);
            }
        }
    }

    /** Grimmjow is back, and he is gone, as if he had never sat there. Nobody has beaten him. */
    private void ousted(ServerLevel server) {
        say(audience(server), "ousted");
        SpiritSenses.particles(server, ParticleTypes.SONIC_BOOM, getX(), getY() + 1.0, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        SpiritSenses.particles(server, ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.0, getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        discard();
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            trail.clear();
            caged.clear();
            SpiritSenses.play(this, ModSounds.LUPPI_WRITHE.get(), getSoundSource(), 1.3F, art.sealed() ? 1.5F : 1.0F, false);
        }
        follow();
        if (art == JAULA) {
            if (ticks < art.tell() - LOCK_TICKS && getTarget() != null) {
                middle = getTarget().position();
            }
            if (ticks % 2 == 0) {
                for (int i = 0; i < 8; i++) {
                    float round = (i + ticks * 0.05F) * Mth.TWO_PI / 8.0F;
                    SpiritSenses.particles(server, MARK, middle.x + Mth.cos(round) * CAGE, middle.y + 0.15,
                            middle.z + Mth.sin(round) * CAGE, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    /** Notes where his foe's middle is, and forgets where it was longer ago than an aim of his is locked. */
    private void follow() {
        if (getTarget() != null) {
            trail.addLast(getTarget().getBoundingBox().getCenter());
            while (trail.size() > LOCK_TICKS) {
                trail.removeFirst();
            }
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        Vec3 flat = new Vec3(way.x, 0.0, way.z).normalize();
        if (art == TAJO && ticks == 0) {
            lash(1.5F);
            sweep(server, art, TREPADORA, flat, 3.8, 100.0F, 0.4F);
        } else if (art == LANZA) {
            if (ticks % EVERY == 0 && ticks / EVERY < SPEARS && !trail.isEmpty()) {
                harmed().clear();
                lash(1.0F);
                Vec3 from = chest();
                spot(line(server, art, TREPADORA, from, trail.getFirst().subtract(from), 14.0, 0.45, 0.3F, foe -> false));
            }
            follow();
        } else if (art == JAULA) {
            cage(server, ticks);
        } else if (art == HELICE) {
            if (ticks % EVERY == 0) {
                harmed().clear();
                lash(0.8F);
                sweep(server, art, TREPADORA, flat, 5.2, 360.0F, 1.0F);
            }
            LivingEntity foe = getTarget();
            if (foe != null && distanceTo(foe) > 2.0F) {
                Vec3 to = foe.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize().scale(0.14);
                setDeltaMovement(to.x, getDeltaMovement().y, to.z);
            }
        }
    }

    private void lash(float pitch) {
        SpiritSenses.play(this, ModSounds.LUPPI_LASH.get(), getSoundSource(), 1.3F, pitch, false);
    }

    /** All eight about one spot: who stands in it is held and squeezed, and struck by the spikes at last, unless he is hurt. */
    private void cage(ServerLevel server, int ticks) {
        spot(middle);
        if (ticks == 0) {
            closedAt = getHealth();
            SpiritSenses.play(server, middle.x, middle.y, middle.z, ModSounds.LUPPI_CRUSH.get(), getSoundSource(), 1.5F, 1.0F, false);
            AABB within = AABB.ofSize(middle.add(0.0, 1.0, 0.0), 2.0 * CAGE, 3.0, 2.0 * CAGE);
            for (LivingEntity foe : SpiritProjectiles.creaturesIn(server, within, foe -> CeroBeam.mayStrike(this, foe))) {
                if (foe.position().subtract(middle).horizontalDistance() < CAGE + foe.getBbWidth() * 0.5) {
                    caged.add(foe);
                    tell(foe, "caged");
                }
            }
        }
        caged.removeIf(foe -> !foe.isAlive() || foe.level() != level() || foe.position().distanceTo(middle) > CAGE + 2.0);
        if (closedAt - getHealth() >= LOOSES_AT) {
            caged.forEach(foe -> tell(foe, "loosed"));
            caged.clear();
        }
        if (caged.isEmpty()) {
            if (ticks > 8) {
                show(null, false); // It holds nobody, or no longer.
            }
            return;
        }
        if (ticks > SPIKES) {
            return;
        }
        boolean spikes = ticks == SPIKES, squeezes = ticks > 0 && ticks % EVERY == 0;
        DamageSource source = CeroBeam.sourceOf(server, this, this,
                new CeroBeam.Kind(spikes ? VIRGEN : TREPADORA, true, Integer.MAX_VALUE));
        for (LivingEntity foe : caged) {
            // Held a little longer each time, so that nothing is left on it once he lets go.
            foe.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 4, 0, false, false, false), this);
            if (squeezes) {
                foe.hurt(source, harm(JAULA) * (spikes ? 3.0F : 1.0F));
            }
        }
        if (squeezes) {
            SpiritSenses.play(server, middle.x, middle.y, middle.z, ModSounds.LUPPI_CRUSH.get(), getSoundSource(), 1.2F,
                    spikes ? 0.6F : 1.3F, false);
        }
    }

    private void tell(LivingEntity foe, String line) {
        if (foe instanceof Player soul) {
            soul.displayClientMessage(Component.translatable("message.bleach.luppi." + line, getDisplayName())
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    /** While they whirl about him his tentacles turn aside what is shot at him. */
    @Override
    protected boolean catches(DamageSource source, float amount) {
        return art() == HELICE && striking() && source.is(DamageTypeTags.IS_PROJECTILE)
                && source.getDirectEntity() != source.getEntity();
    }
}
