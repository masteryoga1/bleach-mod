package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Captain.Person;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The small thing a soul of any kind learns of each who leads a division by beating it in the training hall
 * ({@link CaptainGame}). It is no record of its own: whoever has beaten one knows it. They stand in the order of the
 * divisions, as {@link Person} does. {@code [gotei.lessons]} in the config says how much each does, and 0 is nothing.
 */
public enum CaptainLesson {
    /** Yamamoto's: fire does less to it. */
    FIRE(0.5, 1.0, "how much less harm fire and lava do, as a share of it"),
    /** Soi Fon's: it runs faster. */
    FEET(0.06, 2.0, "how much faster the soul moves, as a share of base speed"),
    /** Kira's: whom it strikes by hand walks slower for so many seconds. */
    WEIGHT(2.0, 60.0, "for how many seconds whom the soul strikes by hand or with a blade walks slower"),
    /** Unohana's: it heals more. */
    MENDING(0.2, 10.0, "how much more health the soul gains whenever it heals"),
    /** Hinamori's: its Kidō, its shots and its arts, whatever is no swing of its own, do more. */
    SHOTS(0.1, 10.0, "how much more harm the soul does by Kidō, shots and arts, and not by a swing"),
    /** Byakuya's: while next to nothing has touched it, it strikes harder. */
    CALM(0.1, 10.0, "how much more harm the soul does with nine tenths of its health or more"),
    /** Komamura's: a blow pushes it less. */
    STANCE(0.25, 1.0, "the share of a blow's push the soul withstands"),
    /** Kyōraku's: from behind it does more. */
    SHADOW(0.2, 10.0, "how much more harm the soul does from behind"),
    /** Hisagi's: nearly beaten, it is more careful. */
    FEAR(0.12, 1.0, "how much less harm is done to the soul with less than a third of its health"),
    /** Hitsugaya's: its reiryoku comes back faster. */
    BREATH(0.1, 10.0, "how much faster the soul's reiryoku comes back"),
    /** Zaraki's: the more it has lost, the harder it strikes. */
    JOY(0.2, 10.0, "how much more harm the soul does with next to no health left, and less the more it has"),
    /** Mayuri's: poison does less to it. */
    DOSES(0.4, 1.0, "how much less harm poison and withering do, as a share of it"),
    /** Ukitake's: what is shot at it does less. */
    WARDING(0.12, 1.0, "how much less harm what is shot at the soul does");

    private static final ResourceLocation MODIFIER = BleachMod.id("captain_lesson");
    /** What counts as whole for Byakuya's, and as nearly beaten for Hisagi's; and how far behind whom it strikes a soul must be. */
    private static final float WHOLE = 0.9F, BEATEN = 1.0F / 3.0F;
    private static final double BEHIND = -0.3;

    /** What the config has it do unless told otherwise, and at most, and how that says it. */
    public final double usual, most;
    public final String comment;

    CaptainLesson(double usual, double most, String comment) {
        this.usual = usual;
        this.most = most;
        this.comment = comment;
    }

    public static void register(IEventBus bus) {
        bus.addListener(CaptainLesson::onBlow);
        bus.addListener(CaptainLesson::onStruck);
        bus.addListener(CaptainLesson::onHeal);
    }

    /** What this one teaches. */
    public static CaptainLesson of(Person person) {
        return values()[person.ordinal()];
    }

    /** Whose it is. */
    public Person person() {
        return Person.values()[ordinal()];
    }

    /** What the config has it do. */
    public double gives() {
        return BleachConfig.get(BleachConfig.CAPTAIN_LESSONS.get(ordinal()));
    }

    /** How much of it this soul has: what the config says, or 0 if it has not beaten the one that teaches it. */
    public double of(SoulData soul) {
        return CaptainGame.hasBeaten(soul, person()) ? gives() : 0.0;
    }

    /** What it does, in words, with its number. */
    public Component does() {
        return Component.translatable("message.bleach.hall.lesson." + person().key(), Math.round(gives() * (this == WEIGHT ? 1.0 : 100.0)));
    }

    // ---- What each does ----

    /** Those that are of its body, as {@link SoulLogic#applyStatModifiers} has them. */
    static void applyModifiers(LivingEntity entity, SoulData soul) {
        modify(entity.getAttribute(Attributes.MOVEMENT_SPEED), FEET.of(soul), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modify(entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE), STANCE.of(soul), AttributeModifier.Operation.ADD_VALUE);
    }

    private static void modify(AttributeInstance attribute, double amount, AttributeModifier.Operation operation) {
        if (attribute != null && amount > 0.0) {
            attribute.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, amount, operation));
        } else if (attribute != null) {
            attribute.removeModifier(MODIFIER);
        }
    }

    private static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            event.setAmount(event.getAmount() * (float) (1.0 + MENDING.of(SoulLogic.get(player))));
        }
    }

    private static void onBlow(LivingIncomingDamageEvent event) {
        LivingEntity struck = event.getEntity();
        DamageSource source = event.getSource();
        if (struck.level().isClientSide() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (source.getEntity() instanceof Player striker && striker != struck) {
            SoulData soul = SoulLogic.get(striker);
            if (soul.shinigami().captains() != 0) {
                event.setAmount(event.getAmount() * (float) dealt(striker, soul, struck, source));
            }
        }
        if (struck instanceof Player player) {
            SoulData soul = SoulLogic.get(player);
            if (soul.shinigami().captains() != 0) {
                event.setAmount(event.getAmount() * (float) taken(player, soul, source));
            }
        }
    }

    /** Only a blow that has done harm weighs: none that a shield or the hurt cooldown stopped. */
    private static void onStruck(LivingDamageEvent.Post event) {
        LivingEntity struck = event.getEntity();
        if (!struck.level().isClientSide() && event.getNewDamage() > 0.0F && byHand(event.getSource()) && event.getSource().getEntity() instanceof Player striker
                && striker != struck && WEIGHT.of(SoulLogic.get(striker)) > 0.0) {
            struck.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) (WEIGHT.gives() * 20.0), 0), striker);
        }
    }

    /** Whether this is a swing of a player's own, with a blade or without, and neither a shot nor an art. */
    private static boolean byHand(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.isDirect();
    }

    /** How many times the harm it does what this soul learned makes a blow of its. */
    private static double dealt(Player striker, SoulData soul, LivingEntity struck, DamageSource source) {
        float health = striker.getHealth() / striker.getMaxHealth();
        Vec3 to = striker.position().subtract(struck.position()).multiply(1.0, 0.0, 1.0).normalize();
        boolean behind = to.dot(Vec3.directionFromRotation(0.0F, struck.getYRot())) < BEHIND;
        return (1.0 + (health >= WHOLE ? CALM.of(soul) : 0.0)) * (1.0 + JOY.of(soul) * (1.0 - Math.min(1.0F, health)))
                * (1.0 + (behind ? SHADOW.of(soul) : 0.0)) * (1.0 + (byHand(source) ? 0.0 : SHOTS.of(soul)));
    }

    /** What share of a blow on this soul what it learned leaves. */
    private static double taken(Player struck, SoulData soul, DamageSource source) {
        boolean poison = source.is(DamageTypes.WITHER) || source.is(DamageTypes.MAGIC) && source.getEntity() == null;
        return (1.0 - (source.is(DamageTypeTags.IS_FIRE) ? FIRE.of(soul) : 0.0)) * (1.0 - (poison ? DOSES.of(soul) : 0.0))
                * (1.0 - (source.getEntity() != null && !source.isDirect() ? WARDING.of(soul) : 0.0))
                * (1.0 - (struck.getHealth() < struck.getMaxHealth() * BEATEN ? FEAR.of(soul) : 0.0));
    }
}
