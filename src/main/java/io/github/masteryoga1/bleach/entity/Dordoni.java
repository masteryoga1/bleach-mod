package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Dordoni Alessandro Del Socaccio, Privaron Espada 103, once the Tercera, in his hall in Tres Cifras. He fights with his
 * feet: sealed he leaps in with a kick. Released, in Giralda, he stands on two cyclones, each with a bird's beak of wind:
 * one lashes far out where he kicks (El Uno Picotear), or both close in from the sides (Ave Mellizos). While neither
 * strikes they turn arrows aside, three in a row, and then must gather again.
 */
public class Dordoni extends FormerEspada {
    public static final ResourceKey<DamageType> GIRALDA =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("giralda"));
    /** His leaping kick; one bird far out along a line; the two of them, closing in from either side. */
    public static final Art PATADA = new Art("patada", true, false, 14, 12, 5, 2.5, 7.0, 9.0F),
            PICOTEAR = new Art("el_uno_picotear", false, true, 24, 12, 5, 3.0, 14.0, 14.0F),
            MELLIZOS = new Art("ave_mellizos", false, true, 24, 16, 9, 0.0, 10.0, 12.0F);
    private static final List<Art> ARTS = List.of(PATADA, MELLIZOS, PICOTEAR);
    /** His seat was the third. Its number is not drawn on him, nor a hole, as neither was ever shown. */
    public static final Row ROW = new Row(103, HollowTier.ADJUCHAS, 1_200.0F, BleachConfig.DORDONI_HEALTH,
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarColor.WHITE, EspadaGround.DORDONI, new Look(-1, null,
            new ArmorMaterial.Layer(BleachMod.id("dordoni_uniform")),
            new ArmorMaterial.Layer(BleachMod.id("dordoni_uniform"), "_released", false), "giralda", 0xA9D6C4, 12, 3),
            List.of(RELEASE_SHARE), 1.0F, BleachConfig.ARRANCAR_NPC_PRIVARON, false);
    /** How far out from straight ahead each of the twin birds strikes, in degrees, and the ticks from one to the next. */
    public static final float[] CLOSING = {40.0F, 22.0F, 6.0F};
    public static final int CLOSING_EVERY = 5;
    /** How many arrows in a row his cyclones turn aside, and how long they then gather, in ticks. */
    public static final int GUSTS = 3, GUST_REST = 100;

    private int turned;
    private long gustsAt;

    public Dordoni(EntityType<? extends Dordoni> type, Level level) {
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

    @Override
    protected boolean wants(Art art, LivingEntity foe) {
        return level() instanceof ServerLevel server && (art != PATADA || onGround() && mayLand(server, foe.position()));
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, ModSounds.DORDONI_WHIRL.get(), getSoundSource(), 1.5F, art == PATADA ? 1.5F : 1.0F, false);
        }
        SpiritSenses.particles(server, art == PATADA ? ParticleTypes.CLOUD : ParticleTypes.SMALL_GUST, getX(), getY() + 0.3,
                getZ(), 1, 0.6, 0.2, 0.6, 0.02);
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == PATADA) {
            leaps(server, ticks, way);
        } else if (art == PICOTEAR && ticks == 0) {
            setSpan(beak(server, art, way, 14.0));
        } else if (art == MELLIZOS && ticks % CLOSING_EVERY == 0 && ticks / CLOSING_EVERY < CLOSING.length) {
            float out = CLOSING[ticks / CLOSING_EVERY] * Mth.DEG_TO_RAD;
            setSpan(Math.max(beak(server, art, way.yRot(out), 11.0), beak(server, art, way.yRot(-out), 11.0)));
        }
    }

    /** A bird of wind strikes along this way, as far as this or as something stops it. Returns how far. */
    private double beak(ServerLevel server, Art art, Vec3 way, double range) {
        Vec3 from = chest(), to = line(server, art, GIRALDA, from, way, range, 0.9, 1.0F, foe -> false);
        SpiritSenses.play(this, ModSounds.DORDONI_PECK.get(), getSoundSource(), 1.5F, 1.0F, false);
        SpiritSenses.particles(server, ParticleTypes.GUST, to.x, to.y, to.z, 1, 0.0, 0.0, 0.0, 0.0);
        return to.distanceTo(from);
    }

    /** Off the ground and at them, foot first; over once he has landed. */
    private void leaps(ServerLevel server, int ticks, Vec3 way) {
        Vec3 flat = new Vec3(way.x, 0.0, way.z).normalize();
        if (ticks == 0) {
            setDeltaMovement(flat.x * 1.3, 0.34, flat.z * 1.3);
            hasImpulse = true;
            setOnGround(false);
            SpiritSenses.play(this, ModSounds.DORDONI_PECK.get(), getSoundSource(), 1.0F, 1.5F, false);
        } else if (ticks > 3 && onGround()) {
            show(null, false);
            return;
        }
        sweep(server, PATADA, GIRALDA, flat, 2.6, 120.0F, 1.0F);
    }

    /** His cyclones turn an arrow aside while they do not strike, and tell who shot it so. */
    @Override
    protected boolean catches(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel server) || !isReleased() || art() != null
                || !source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() == source.getEntity()) {
            return false;
        }
        long now = server.getGameTime();
        if (now >= gustsAt) {
            turned = 0;
            gustsAt = Long.MAX_VALUE;
        }
        if (turned >= GUSTS) {
            return false;
        }
        if (++turned == GUSTS) {
            gustsAt = now + GUST_REST;
        }
        SpiritSenses.particles(server, ParticleTypes.GUST, getX(), getY() + 1.0, getZ(), 1, 0.3, 0.3, 0.3, 0.0);
        if (source.getEntity() instanceof Player shooter) {
            shooter.displayClientMessage(Component.translatable(turned == GUSTS ? "message.bleach.dordoni.spent"
                    : "message.bleach.dordoni.turned", getDisplayName()).withStyle(ChatFormatting.GRAY), true);
        }
        return true;
    }
}
