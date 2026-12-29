package io.github.masteryoga1.bleach.entity;

import java.util.ArrayList;
import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Cirucci Sanderwicci, Privaron Espada 105, once the Quinta, in her hall in Tres Cifras. Sealed, Golondrina is a disc on
 * a thread: she throws it out and back, or whirls it about her. Released, she has two wings of five blades each that no
 * shield stops (Ala Cortadora), and can throw all ten out and call them back from where they fell (Dispersión): till then
 * she has none, and stands still. Late in the fight she sheds them for one blade on her tail, and is faster (Gladiador).
 */
public class Cirucci extends FormerEspada {
    /** Her disc's and her thrown blades' blows, which a shield stops, and her wings' and her tail's, which it does not. */
    public static final ResourceKey<DamageType> GOLONDRINA =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("golondrina")),
            ALA = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("ala_cortadora"));
    public static final Art DISCO = new Art("disco", true, false, 14, 19, 4, 2.0, 10.0, 7.0F),
            REMOLINO = new Art("remolino", true, false, 12, 10, 6, 0.0, 4.5, 7.0F),
            ALA_CORTADORA = new Art("ala_cortadora", false, true, 20, 10, 4, 0.0, 6.0, 13.0F),
            DISPERSION = new Art("dispersion", false, true, 26, 38, 13, 4.0, 14.0, 7.0F),
            GLADIADOR = new Art("gladiador", false, true, 12, 10, 3, 0.0, 9.0, 12.0F);
    private static final List<Art> ARTS = List.of(REMOLINO, DISCO, DISPERSION, ALA_CORTADORA, GLADIADOR);
    /** Her seat was the fifth. Neither its number nor a hole is drawn on her. */
    public static final Row ROW = new Row(105, HollowTier.ADJUCHAS, 1_150.0F, BleachConfig.CIRUCCI_HEALTH,
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.PINK, EspadaGround.CIRUCCI, new Look(-1, null,
            new ArmorMaterial.Layer(BleachMod.id("cirucci_uniform")),
            new ArmorMaterial.Layer(BleachMod.id("cirucci_uniform"), "_released", false), "golondrina", 0xB48AE0, 13, 5),
            List.of(RELEASE_SHARE), 1.0F, BleachConfig.ARRANCAR_NPC_PRIVARON, false);
    /** Her blades, how far aside of straight ahead the outer two fly, in degrees, and when she calls them back. */
    public static final int FEATHERS = 10, RECALL = 30;
    public static final float FAN = 52.0F;
    /** When her disc comes back: once a foe it struck on its way out can be harmed again. */
    public static final int RETURN = 11;
    /** Her body once she has shed her wings, and at what share of her health she does. */
    public static final byte SHED = 1;
    public static final float SHEDS_AT = 0.35F;
    private static final ResourceLocation LIGHTER = BleachMod.id("cirucci_shed");

    /** How far each of her thrown blades flew, in quarters of a block, 6 bits to each. */
    private static final EntityDataAccessor<Long> DATA_FLOWN = SynchedEntityData.defineId(Cirucci.class, EntityDataSerializers.LONG);

    /** Where her thrown blades fell. */
    private final List<Vec3> fallen = new ArrayList<>();

    public Cirucci(EntityType<? extends Cirucci> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    /** Whether this one of her blades' ways, 0 to 9 from one side to the other, lies so far aside, in degrees. */
    public static float aside(int feather) {
        return FAN * (2.0F * feather / (FEATHERS - 1) - 1.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FLOWN, 0L);
    }

    /** How far this one of her blades flew before something stopped it. Both sides. */
    public float flown(int feather) {
        return (entityData.get(DATA_FLOWN) >> 6 * feather & 63L) / 4.0F;
    }

    @Override
    protected boolean wants(Art art, LivingEntity foe) {
        return !art.released() || (state() == SHED) == (art == GLADIADOR);
    }

    /** Public for the tests. */
    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (isReleased() && state() != SHED && art() == null && !isBeaten() && getHealth() <= getMaxHealth() * SHEDS_AT) {
            shed();
        }
    }

    /** Her wings drop off her, and she is the lighter for it. Server side; public for the tests. */
    public void shed() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        setState(SHED);
        AttributeInstance pace = getAttribute(Attributes.MOVEMENT_SPEED);
        if (pace != null) {
            pace.addOrUpdateTransientModifier(new AttributeModifier(LIGHTER, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        say(audience(server), "shed");
        SpiritSenses.play(this, ModSounds.CIRUCCI_CUT.get(), getSoundSource(), 1.5F, 0.6F, false);
        SpiritSenses.particles(server, ParticleTypes.END_ROD, getX(), getY() + 1.2, getZ(), 30, 1.0, 0.5, 1.0, 0.05);
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, ModSounds.CIRUCCI_HUM.get(), getSoundSource(), 1.2F, art.sealed() ? 1.6F : 1.0F, false);
        }
    }

    /** Public for the tests. */
    @Override
    public void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (ticks == 0) {
            SpiritSenses.play(this, ModSounds.CIRUCCI_CUT.get(), getSoundSource(), 1.2F, art.sealed() ? 1.5F : 1.0F, false);
        }
        if (art == DISCO && (ticks == 0 || ticks == RETURN)) {
            harmed().clear();
            Vec3 from = chest();
            double range = ticks == 0 ? 10.5 : span();
            Vec3 to = line(server, art, GOLONDRINA, from, way, range, 0.7, 0.3F, foe -> false);
            setSpan(Math.max(1.0, to.distanceTo(from)));
        } else if (art == REMOLINO && ticks % 4 == 0) {
            sweep(server, art, GOLONDRINA, flat(way), 5.0, 360.0F, 0.8F);
        } else if (art == ALA_CORTADORA && ticks < 4) {
            sweep(server, art, ALA, flat(way), 7.0, 160.0F, 0.9F);
            SpiritSenses.particles(server, ParticleTypes.SWEEP_ATTACK, getX() + way.x * 3.0, getY() + 1.0, getZ() + way.z * 3.0,
                    2, 1.5, 0.2, 1.5, 0.0);
        } else if (art == DISPERSION) {
            scatter(server, ticks, flat(way));
        } else if (art == GLADIADOR) {
            if (ticks == 0) {
                dash(way, 1.5, 0.1);
            }
            sweep(server, art, ALA, flat(way), 3.4, 90.0F, 0.6F);
        }
    }

    private static Vec3 flat(Vec3 way) {
        return new Vec3(way.x, 0.0, way.z).normalize();
    }

    /** All her blades out at once, over the ground, each till something stops it; and then back the same way. */
    private void scatter(ServerLevel server, int ticks, Vec3 way) {
        Vec3 from = chest();
        if (ticks == 0) {
            fallen.clear();
            long flown = 0L;
            for (int i = 0; i < FEATHERS; i++) {
                Vec3 out = way.yRot(-aside(i) * Mth.DEG_TO_RAD);
                Vec3 at = line(server, DISPERSION, GOLONDRINA, from, out, 12.0, 0.35, 0.2F, foe -> false);
                fallen.add(at);
                flown |= (long) Mth.clamp(Math.round(at.distanceTo(from) * 4.0), 0, 63) << 6 * i;
            }
            entityData.set(DATA_FLOWN, flown);
        } else if (ticks < RECALL && ticks % 5 == 0) {
            fallen.forEach(at -> SpiritSenses.particles(server, ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.0, 0.3, 0.0, 0.01));
        } else if (ticks == RECALL) {
            harmed().clear();
            SpiritSenses.play(server, getX(), getY(), getZ(), SoundEvents.TRIDENT_RETURN, getSoundSource(), 1.5F, 0.8F, false);
            for (Vec3 at : fallen) {
                Vec3 home = from.subtract(at);
                if (home.lengthSqr() > 1.0) {
                    line(server, DISPERSION, GOLONDRINA, at.lerp(from, 0.03), home, home.length(), 0.35, 0.2F, foe -> false);
                }
            }
        }
    }
}
