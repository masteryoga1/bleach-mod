package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SoulEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Grimmjow Jaegerjaquez, the Sexta Espada, risen from an Adjuchas, in a look of his own: blue hair, a jaw of bone along
 * his right cheek, the hole through his belly under an open jacket, the 6 low on his back and his sealed blade, Pantera,
 * in his right hand. He is kept at his post in his palace ({@code EspadaKeeper.GRIMMJOW}), and an operator's summons
 * may make another.
 *
 * <p>Struck by a full swing of a blade from in front, now and then he catches it bare-handed ({@link #catches}); his
 * Cero and his Gran Rey Cero gather in his free hand, the left, the blood for the second spilt there, and his Bala
 * leaves it ({@link #hand}).
 */
public class Grimmjow extends NamedEspada {
    /**
     * The sixth seat, an Adjuchas's origin, and 2,000 maximum reiryoku: over the Espada's line of 1,500 and under a
     * Vasto Lorde's 2,500. His health is {@code [bosses.espada] grimmjow_health}, his bar is blue, as his hair, and white
     * once released, and his ground is the Sexta's palace in Las Noches. His hole is through his belly and his 6 on the
     * right of his lower back, his uniform his own cut, once released plates of bone and a white hakama, and Pantera's
     * name is in his hair's blue, drawn in the Arrancar blade's model 1.
     */
    public static final Row ROW = new Row(6, HollowTier.ADJUCHAS, 2_000.0F, BleachConfig.GRIMMJOW_HEALTH,
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.WHITE, EspadaGround.SEXTA, new Look(2,
            ArrancarRank.Spot.LOWER_BACK_RIGHT, new ArmorMaterial.Layer(BleachMod.id("grimmjow_uniform")),
            new ArmorMaterial.Layer(BleachMod.id("grimmjow_uniform"), "_released", false), "pantera", 0x549CD6, 1));
    /** How long his hand takes to be ready again after a catch, in ticks: 3 seconds. */
    public static final int CATCH_WAIT_TICKS = 60;
    /** How hard a caught blade's soul is thrown back: twice a plain blow's knockback. */
    public static final float CATCH_THROW = 0.8F;
    /**
     * How full a swing he catches must be: a server player's charge at least this, as NeoForge keeps it until the blow
     * has landed, and the blow at least this share of its soul's attack damage, which also turns away most sweeps' side
     * blows and a weak blow said to be a soul's. A half swung blade, sharpened or not, he never catches.
     */
    public static final float CATCH_FULL_SWING = 0.9F;
    /** Told to a soul whose blade he caught. */
    public static final String CAUGHT = "message.bleach.grimmjow.caught";
    /** Where a hand of his is from his eyes, in blocks at his size of 1: ahead, aside and down. */
    public static final double HAND_AHEAD = 0.5, HAND_SIDE = 0.35, HAND_DROP = 0.45;
    /** Above this many ticks of his immunity after a blow, the game refuses the next or lets through only its excess. */
    private static final int IMMUNE_ABOVE = 10;
    private static final int CATCH_SPARKS = 8;
    private static final double CATCH_SPARK_SPREAD = 0.1;

    /** The game time his hand is ready to catch again. Server side; never saved, as he is not. */
    private long catchReadyAt;

    public Grimmjow(EntityType<? extends Grimmjow> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    /**
     * His catch: a soul's own full swing of a blade (a sword or a zanpakutō), struck from within 60 degrees of where he
     * looks, he seizes bare-handed now and then ({@code [bosses.espada] grimmjow_catch_chance}), once in
     * {@link #CATCH_WAIT_TICKS}: it does nothing, and its soul is thrown back, away from him, and told so. Never once
     * released, as it is his sealed fight's, nor inside his immunity after a blow, with his arms bound, a Cero gathering
     * in his hand, or a soul of more reiryoku than his striking. Server side, anywhere.
     */
    @Override
    protected boolean catches(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel server) || !(source.getEntity() instanceof Player striker)
                || source.getDirectEntity() != striker || !source.is(DamageTypes.PLAYER_ATTACK)
                || amount < CATCH_FULL_SWING * striker.getAttributeValue(Attributes.ATTACK_DAMAGE)
                || striker instanceof ServerPlayer served && served.getAttackStrengthScale(0.5F) < CATCH_FULL_SWING
                || !SoulEvents.isZanjutsuWeapon(striker.getMainHandItem()) || isReleased() || !isAlive()
                || invulnerableTime > IMMUNE_ABOVE && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)
                || BakudoEffect.bound(this) || charging != null || server.getGameTime() < catchReadyAt
                || !CajaNegacion.sees(this, striker)
                || SoulLogic.hasSoul(striker) && SoulLogic.get(striker).maxReiryoku() > soul().maxReiryoku()
                || random.nextDouble() >= BleachConfig.get(BleachConfig.GRIMMJOW_CATCH_CHANCE)) {
            return false;
        }
        catchReadyAt = server.getGameTime() + CATCH_WAIT_TICKS;
        striker.knockback(CATCH_THROW, getX() - striker.getX(), getZ() - striker.getZ());
        striker.hurtMarked = true;
        swing(InteractionHand.OFF_HAND);
        Vec3 hand = hand(getMainArm().getOpposite(), 1.0F);
        SpiritSenses.particles(server, ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, CATCH_SPARKS,
                CATCH_SPARK_SPREAD, CATCH_SPARK_SPREAD, CATCH_SPARK_SPREAD, 0.0);
        SpiritSenses.play(this, ModSounds.HIERRO.get(), getSoundSource(), 0.7F, 0.8F, false);
        striker.displayClientMessage(Component.translatable(CAUGHT, getDisplayName()).withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    /**
     * Where this hand of his is, as near as an art needs: a little ahead of his chest along his gaze, to that side of the
     * way his head turns, and down from his eyes, all as far as his size makes it. Both sides, so a client draws a Cero
     * gathering where the server fires it.
     */
    public Vec3 hand(HumanoidArm arm, float partialTick) {
        Vec3 side = Vec3.directionFromRotation(0.0F, getViewYRot(partialTick) + (arm == HumanoidArm.RIGHT ? 90.0F : -90.0F));
        double size = getScale();
        return getEyePosition(partialTick).add(getViewVector(partialTick).scale(HAND_AHEAD * size))
                .add(side.scale(HAND_SIDE * size)).subtract(0.0, HAND_DROP * size, 0.0);
    }

    /** His Cero gathers in his free hand, short of a wall between it and his eyes. Both sides. */
    @Override
    public Vec3 ceroMuzzle(float partialTick) {
        return shortOfWall(hand(getMainArm().getOpposite(), partialTick), partialTick);
    }

    /** His Bala leaves his free hand, as his Cero does. */
    @Override
    protected InteractionHand firingHand() {
        return InteractionHand.OFF_HAND;
    }
}
