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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Gantenbainne Mosqueda, Privaron Espada 107, once of the seventh seat, in his hall in Tres Cifras: tall, courteous, and a
 * boxer. Sealed, Dragra is a dagger of two prongs over each wrist, and he strikes three times, a step on with each (Uno Dos
 * Cientos). Released, each arm is a dragon in armour: both breathe fire on what is near (Dios, Ruego Nos Perdone), roar one
 * great straight beam at what is far (Rugido del Dragón), or close before him, so that nothing harms him from the front
 * till he throws them open.
 */
public class Gantenbainne extends FormerEspada {
    public static final ResourceKey<DamageType> DRAGRA =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("dragra"));
    public static final Art CIENTOS = new Art("uno_dos_cientos", true, false, 14, 25, 5, 0.0, 4.5, 6.0F),
            DIOS = new Art("dios_ruego_nos_perdone", false, true, 24, 10, 6, 0.0, 7.0, 13.0F),
            RUGIDO = new Art("rugido_del_dragon", false, true, 40, 14, 14, 5.0, 22.0, 22.0F),
            CAPARAZON = new Art("caparazon", false, true, 12, 40, 14, 0.0, 7.0, 13.0F);
    private static final List<Art> ARTS = List.of(CIENTOS, CAPARAZON, RUGIDO, DIOS);
    /** His seat was the seventh. Neither its number nor a hole is drawn on him, as neither is told of. */
    public static final Row ROW = new Row(107, HollowTier.ADJUCHAS, 1_100.0F, BleachConfig.GANTENBAINNE_HEALTH,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.RED, EspadaGround.GANTENBAINNE, new Look(-1, null,
            new ArmorMaterial.Layer(BleachMod.id("gantenbainne_uniform")),
            new ArmorMaterial.Layer(BleachMod.id("gantenbainne_uniform"), "_released", false), "dragra", 0xF08A2E, 14, 7),
            List.of(RELEASE_SHARE), 1.0F, BleachConfig.ARRANCAR_NPC_PRIVARON, false);
    /** Beside any Arrancar NPC: two blocks tall. */
    public static final double SIZE = 1.11;
    /** The ticks from one of his three blows to the next: as long as one who was struck cannot be again. */
    public static final int CIENTOS_EVERY = 11;
    /** How long his plates stay shut, and how lately he must have been struck to shut them, in ticks. */
    public static final int SHUT = 30, STUNG = 60;

    /** Which way his plates are shut, or null while they are not. Server side. */
    private Vec3 shut;

    public Gantenbainne(EntityType<? extends Gantenbainne> type, Level level) {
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
    protected boolean wants(Art art, LivingEntity foe) {
        return art != CAPARAZON || getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < STUNG;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            shut = null;
            SpiritSenses.play(this, ModSounds.GANTENBAINNE_GATHER.get(), getSoundSource(), art == RUGIDO ? 2.0F : 1.2F,
                    art == RUGIDO ? 0.7F : 1.0F, false);
        }
        if (art == RUGIDO || art == DIOS) {
            Vec3 at = chest().add(getViewVector(1.0F).scale(1.2));
            SpiritSenses.particles(server, ParticleTypes.FLAME, at.x, at.y, at.z, 1 + ticks / 10, 0.35, 0.35, 0.35, 0.01);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        Vec3 flat = new Vec3(way.x, 0.0, way.z).normalize();
        if (art == CIENTOS && ticks % CIENTOS_EVERY == 0) {
            harmed().clear();
            dash(flat, 0.45, 0.0);
            blow(1.2F + 0.1F * ticks / CIENTOS_EVERY);
            sweep(server, art, Fraccion.BLOW, flat, 3.8, 70.0F, ticks < 2 * CIENTOS_EVERY ? 0.1F : 1.2F);
        } else if (art == DIOS && ticks < 4) {
            if (ticks == 0) {
                SpiritSenses.play(this, ModSounds.GANTENBAINNE_ROAR.get(), getSoundSource(), 1.5F, 1.3F, false);
            }
            sweep(server, art, DRAGRA, way, 8.0, 60.0F, 1.0F);
            for (int i = 1; i < 8; i++) {
                Vec3 at = chest().add(way.scale(i));
                SpiritSenses.particles(server, ParticleTypes.FLAME, at.x, at.y, at.z, 2 + i, 0.25 * i, 0.15 * i, 0.25 * i, 0.03);
            }
        } else if (art == RUGIDO && ticks == 0) {
            Vec3 from = chest(), to = line(server, art, DRAGRA, from, way, 24.0, 1.1, 1.5F, foe -> false);
            SpiritSenses.play(this, ModSounds.GANTENBAINNE_ROAR.get(), getSoundSource(), 3.0F, 0.8F, false);
            CeroBeam.trace(server, this, new CeroBeam.Shot(from, to, false, false, List.of(), 0), 1.0F, look().bladeColour(), 10);
            SpiritSenses.particles(server, ParticleTypes.EXPLOSION, to.x, to.y, to.z, 3, 0.6, 0.6, 0.6, 0.0);
        } else if (art == CAPARAZON) {
            closes(server, ticks, flat);
        }
    }

    private void blow(float pitch) {
        SpiritSenses.play(this, ModSounds.GANTENBAINNE_FIST.get(), getSoundSource(), 1.2F, pitch, false);
    }

    /** His plates shut before him, this way, whoever walks round him; and then both fists throw them open. */
    private void closes(ServerLevel server, int ticks, Vec3 flat) {
        if (ticks == 0) {
            shut = flat;
            blow(0.6F);
        } else if (ticks == SHUT) {
            shut = null;
            dash(flat, 0.8, 0.0);
            blow(0.9F);
            SpiritSenses.particles(server, ParticleTypes.FLAME, getX() + flat.x * 2.0, getY() + 1.2, getZ() + flat.z * 2.0,
                    20, 0.8, 0.5, 0.8, 0.08);
        }
        if (ticks >= SHUT && ticks < SHUT + 3) {
            sweep(server, CAPARAZON, Fraccion.BLOW, flat, 5.0, 110.0F, 1.5F);
        }
    }

    /** Whether his plates are shut and this point lies before them. Server side. */
    public boolean covers(Vec3 from) {
        Vec3 to = new Vec3(from.x - getX(), 0.0, from.z - getZ());
        return shut != null && art() == CAPARAZON && striking() && to.normalize().dot(shut) > 0.25;
    }

    /** No blow from before his plates gets through them while they are shut, and who struck it is told to go round. */
    @Override
    protected boolean catches(DamageSource source, float amount) {
        Vec3 from = source.getSourcePosition();
        if (from == null || !covers(from)) {
            return false;
        }
        SpiritSenses.play(this, SoundEvents.SHIELD_BLOCK, getSoundSource(), 1.0F, 0.6F, false);
        if (source.getEntity() instanceof Player foe) {
            foe.displayClientMessage(Component.translatable("message.bleach.gantenbainne.shut", getDisplayName())
                    .withStyle(ChatFormatting.GRAY), true);
        }
        return true;
    }
}
