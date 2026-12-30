package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Captain.Person;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.soul.PowerLooks;
import io.github.masteryoga1.bleach.soul.Sogyo;
import io.github.masteryoga1.bleach.soul.WeightEffect;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What one of those who lead the divisions has going on in a fight besides its arts ({@link CaptainArt}): the butterfly Soi Fon
 * has left on her foe, how heavy Kira has made his, and what Ukitake has caught and not yet given back.
 *
 * <p>With half its health gone each calls on all it has: its Bankai, or, with none, whatever it kept back. It stands still for
 * that, and no blow does anything to it. From then on it is a little stronger and faster, has arts more, and its Bankai does
 * what it does: what touches Yamamoto burns, Kyōraku's wounds are his foe's too, and Komamura's giant and Mayuri's great
 * caterpillar stand by them.
 */
public final class CaptainStyle {
    /** How long the butterfly of the first sting stays, and Wabisuke's weight, in ticks, and how many weights there are at most. */
    public static final int BUTTERFLY = 300, WEIGHT = 120, MOST_WEIGHTS = 3;
    /** The share of a shot of reiryoku or fire that still reaches Ukitake. */
    public static final float PASSES = 0.4F;
    /** The share of its health at which it calls on all it has, and the ticks that takes. */
    public static final float RELEASES_AT = 0.5F;
    public static final int ROUSES = 36;
    /** How strong its reiatsu looks while it calls on that, as it comes, and as it burns on after, so many ticks at a time. */
    private static final float ROUSING = 1.6F, RELEASE = 2.4F, BURNING = 0.4F;
    private static final int BURNS_FOR = 10;
    /** What a blow does to it while it is off balance. */
    public static final float OPEN = 1.5F;
    /** What its Bankai adds to its blow and to its pace, and what fighting in earnest does, for one that has none. */
    private static final double STRONGER = 0.1, FASTER = 0.12, EARNEST = 0.25;
    /** How long who touches Yamamoto then burns, in ticks, and the share of Kyōraku's wounds that is his foe's too. */
    private static final int BURNS = 60;
    private static final float SHARED = 0.2F;
    /** What a second of its fire does to its foe: in a bout no other fire burns, so this names who lit it. */
    private static final float A_SECOND = 1.0F;
    private static final ResourceLocation RELEASED = BleachMod.id("captain_released");
    /** How long the caterpillar's breath goes on, in ticks. */
    private static final int BREATHES = 12;
    private static final DustParticleOptions CHAIN = new DustParticleOptions(Vec3.fromRGB24(0x50565C).toVector3f(), 0.9F);
    private static final DustParticleOptions BUTTERFLY_DUST = new DustParticleOptions(Vec3.fromRGB24(0x181018).toVector3f(), 1.0F);

    private final Captain captain;
    private long stungUntil;
    private boolean caught, weighed;
    /** When it will be in its Bankai, once it has begun to call on that, and until when it is off balance. */
    private long releasedAt, openUntil;
    /** Until when its foe burns. */
    private long burnsUntil;
    /** What of Kyōraku's wounds his foe has yet to feel. */
    private float shared;
    @Nullable
    private HallGiant giant;
    @Nullable
    private HallKonjiki konjiki;

    CaptainStyle(Captain captain) {
        this.captain = captain;
    }

    /** Each tick while the two fight. */
    void tick(ServerLevel level) {
        Player foe = captain.foe();
        if (!captain.released()) {
            if (releasedAt == 0L && captain.getHealth() <= captain.getMaxHealth() * RELEASES_AT) {
                releases();
            } else if (releasedAt != 0L) {
                rouses(level);
            }
        } else {
            itsBankai(level, foe);
        }
        if (stung() && captain.tickCount % 4 == 0) {
            // It sits on the breast of whom she has stung.
            Vec3 at = foe.position().add(Vec3.directionFromRotation(0.0F, foe.yBodyRot).scale(0.35));
            level.sendParticles(BUTTERFLY_DUST, at.x, foe.getY() + 1.2, at.z, 3, 0.12, 0.08, 0.12, 0.0);
        }
        if (caught && captain.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, captain.getX(), captain.getY() + 1.2, captain.getZ(), 3, 0.5, 0.4, 0.5, 0.05);
        }
        long left = burnsUntil - now();
        if (left >= 0L && left % 20L == 0L && foe.isOnFire()) {
            // The last thing it does in a tick, as it may end the fight.
            foe.hurt(level.damageSources().source(DamageTypes.ON_FIRE, captain), A_SECOND);
        }
    }

    // ---- All it has ----

    /** It calls on that now, and says so. Within a blow, which must not find it changed yet. */
    public void releases() {
        if (releasedAt != 0L) {
            return;
        }
        releasedAt = now() + ROUSES;
        String words = "message.bleach.captain." + captain.person().key();
        XcutionStyle.show(captain.foe(), Component.translatable(captain.stageWords() + (captain.person() == Person.ZARAKI ? "patch"
                        : captain.person().hasBankai() ? "bankai" : "earnest")).withStyle(ChatFormatting.RED),
                Component.translatable(words + ".last"), ROUSES + 20);
        if (captain.foe() instanceof ServerPlayer soul) {
            soul.sendSystemMessage(Component.translatable("chat.type.text", captain.getDisplayName(), Component.translatable(words + ".calls")));
            soul.sendSystemMessage(Component.translatable(words + ".tip").withStyle(ChatFormatting.YELLOW));
        }
        captain.level().playSound(null, captain.blockPosition(), ModSounds.REIATSU_RELEASE.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
        PowerLooks.aura(captain, tint(), ROUSING, ROUSES);
    }

    /** Its reiatsu rises about it, and at the end of that it is in its Bankai. */
    private void rouses(ServerLevel level) {
        double left = (double) Math.max(0L, releasedAt - now()) / ROUSES, out = 0.6 + 2.4 * left;
        for (int i = 0; i < 5; i++) {
            double turn = captain.tickCount * 0.5 + i * Math.PI * 0.4;
            level.sendParticles(aura(), captain.getX() + Math.cos(turn) * out, captain.getY() + 0.2 + 2.4 * (1.0 - left), captain.getZ() + Math.sin(turn) * out, 2,
                    0.05, 0.2, 0.05, 0.01);
        }
        if (now() >= releasedAt) {
            release(level);
        }
    }

    /** It is in its Bankai, or fights in earnest, and begins with what belongs to that. */
    private void release(ServerLevel level) {
        Person person = captain.person();
        captain.setReleased(true);
        add(captain.getAttribute(Attributes.ATTACK_DAMAGE), person.hasBankai() ? STRONGER : EARNEST);
        add(captain.getAttribute(Attributes.MOVEMENT_SPEED), person.hasBankai() ? FASTER : EARNEST);
        level.sendParticles(aura(), captain.getX(), captain.getY() + 1.0, captain.getZ(), 60, 1.4, 1.0, 1.4, 0.15);
        PowerLooks.release(captain, tint(), RELEASE);
        level.playSound(null, captain.blockPosition(), (person.hasBankai() ? ModSounds.BANKAI_RELEASE : ModSounds.ZANPAKUTO_RELEASE).get(),
                SoundSource.PLAYERS, 1.0F, 1.0F);
        if (person == Person.KOMAMURA) {
            giant = HallGiant.of(level, captain, true);
        } else if (person == Person.MAYURI) {
            konjiki = HallKonjiki.of(level, captain);
        }
        CaptainArt.of(person).stream().filter(CaptainArt::released).findFirst().ifPresent(captain::begin);
    }

    private static void add(AttributeInstance to, double share) {
        to.addOrUpdateTransientModifier(new AttributeModifier(RELEASED, share, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** What is about it. */
    private ParticleOptions aura() {
        return switch (captain.person()) {
            case YAMAMOTO -> ParticleTypes.LARGE_SMOKE;
            case SOI_FON -> ParticleTypes.CLOUD;
            case KIRA, KOMAMURA, HISAGI -> ParticleTypes.SMOKE;
            case UNOHANA -> new DustParticleOptions(Vec3.fromRGB24(0x8A0A18).toVector3f(), 1.6F);
            case HINAMORI -> ParticleTypes.FLAME;
            case BYAKUYA -> ParticleTypes.CHERRY_LEAVES;
            case KYORAKU -> ParticleTypes.SQUID_INK;
            case HITSUGAYA -> ParticleTypes.SNOWFLAKE;
            case ZARAKI -> new DustParticleOptions(Vec3.fromRGB24(0xF6E04A).toVector3f(), 1.6F);
            case MAYURI -> ParticleTypes.WITCH;
            case UKITAKE -> ParticleTypes.BUBBLE_POP;
        };
    }

    /** What its reiatsu looks like. */
    private PowerTint tint() {
        return switch (captain.person()) {
            case YAMAMOTO -> PowerTint.of(0xFF8A2A);
            case SOI_FON -> PowerTint.of(0xE8C84A);
            case KIRA -> PowerTint.of(0x9AA8B8);
            case UNOHANA -> PowerTint.of(PowerTint.BLOOD);
            case HINAMORI -> PowerTint.of(0xFF9A5A);
            case BYAKUYA -> PowerTint.of(0xFFA6C9);
            case KOMAMURA -> PowerTint.of(0xC87A3A);
            case KYORAKU -> PowerTint.black(0x7A4AA8);
            case HISAGI -> PowerTint.black(0x8A92A0);
            case HITSUGAYA -> PowerTint.of(0x8FE0FF);
            case ZARAKI -> PowerTint.of(0xF6E04A);
            case MAYURI -> PowerTint.of(0x9A5AD0);
            case UKITAKE -> PowerTint.of(0x7AD0E8);
        };
    }

    /** What its Bankai does by itself, each tick. */
    private void itsBankai(ServerLevel level, Player foe) {
        if (captain.tickCount % BURNS_FOR == 0) {
            PowerLooks.aura(captain, tint(), BURNING, BURNS_FOR);
        }
        if (captain.tickCount % 3 == 0) {
            level.sendParticles(aura(), captain.getX(), captain.getY() + 1.0, captain.getZ(), 3, 0.5, 0.7, 0.5, 0.01);
        }
        switch (captain.person()) {
            case YAMAMOTO -> level.sendParticles(ParticleTypes.SMALL_FLAME, captain.getX(), captain.getY() + 1.2, captain.getZ(), 1, 0.4, 0.6, 0.4, 0.01);
            case UNOHANA -> level.sendParticles(aura(), captain.getX(), captain.getY() + 0.1, captain.getZ(), 4, 1.6, 0.0, 1.6, 0.0);
            case BYAKUYA -> {
                double turn = captain.tickCount * 0.22;
                level.sendParticles(ParticleTypes.CHERRY_LEAVES, captain.getX() + Math.cos(turn) * 2.2, captain.getY() + 1.4, captain.getZ() + Math.sin(turn) * 2.2, 3, 0.2, 0.8, 0.2, 0.0);
            }
            case HISAGI -> {
                // The chain from his neck to his foe's.
                if (captain.tickCount % 2 == 0) {
                    Vec3 from = captain.getEyePosition().subtract(0.0, 0.3, 0.0), to = foe.getEyePosition().subtract(0.0, 0.3, 0.0);
                    for (double far = 0.5; far < from.distanceTo(to); far += 0.8) {
                        Vec3 at = from.lerp(to, far / from.distanceTo(to));
                        level.sendParticles(CHAIN, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
                    }
                }
            }
            case KYORAKU -> {
                if (shared > 0.0F && foe.invulnerableTime <= 10) {
                    float harm = shared;
                    shared = 0.0F;
                    level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, foe.getX(), foe.getY() + 1.2, foe.getZ(), 4, 0.2, 0.3, 0.2, 0.1);
                    foe.hurt(BoutArts.source(captain), harm);
                }
            }
            default -> {
            }
        }
    }

    /** Whether it is calling on that now, and no blow does anything to it. */
    public boolean rousing() {
        return releasedAt != 0L && !captain.released();
    }

    /** Whether it is off balance, and every blow does more. */
    public boolean open() {
        return now() < openUntil;
    }

    /** Whether it stands there and does nothing. */
    boolean still() {
        return rousing() || open();
    }

    /** It is off balance for so many ticks, by its own doing. */
    void open(int ticks) {
        openUntil = now() + ticks;
        show("open", ChatFormatting.GREEN);
    }

    /** Its foe has struck it, and this much of its health is gone. */
    void struck(DamageSource source, float lost) {
        if (!captain.released() || captain.beaten()) {
            return;
        }
        if (captain.person() == Person.YAMAMOTO && source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() == source.getDirectEntity() && source.getEntity() != null) {
            burn(BURNS);
        } else if (captain.person() == Person.KYORAKU) {
            shared += lost * SHARED;
        }
    }

    /** Its foe burns for so many ticks. */
    void burn(int ticks) {
        if (captain.foe() != null) {
            burnsUntil = Math.max(burnsUntil, now() + ticks);
            captain.foe().igniteForTicks(ticks);
        }
    }

    /** Komamura's giant does as he does: the arm of it, in his Shikai, or all of it. */
    void giant(ServerLevel level, Myoo.Blow way, int left) {
        if (giant != null && !giant.isRemoved() && giant.form() != Myoo.Form.ARM) {
            if (left == giant.lands()) {
                giant.strikesWith(way);
            }
        } else if (left == Myoo.LANDS && !captain.released()) {
            giant = HallGiant.of(level, captain, false);
            giant.strikesWith(way);
        }
    }

    /** Mayuri's caterpillar breathes towards this spot. */
    void breathes(ServerLevel level, Vec3 mark, int left) {
        if (konjiki != null && !konjiki.isRemoved() && left < BREATHES) {
            konjiki.breathes(level, mark, left == BREATHES - 1);
        }
    }

    /** The fight is over, and nothing of this is left. */
    void end() {
        captain.setReleased(false);
        captain.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(RELEASED);
        captain.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(RELEASED);
    }

    /** What stands by its name over its health. */
    Component named(Component name) {
        String state = open() ? "open" : !captain.released() ? null : captain.person().hasBankai() ? "bankai" : "earnest";
        return state == null ? name : Component.translatable("bossbar.bleach.hall." + state, name);
    }

    // ---- Soi Fon ----

    /** Whether a butterfly of hers sits on her foe now. */
    public boolean stung() {
        return now() < stungUntil;
    }

    /** She has stung her foe: the first leaves the butterfly there, and the second takes it away. */
    void sting(ServerLevel level) {
        boolean second = stung();
        stungUntil = second ? 0L : now() + BUTTERFLY;
        Player foe = captain.foe();
        level.playSound(null, foe.blockPosition(), second ? SoundEvents.TOTEM_USE : SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, second ? 0.6F : 1.6F);
        show(second ? "second" : "stung", ChatFormatting.GOLD);
    }

    // ---- Kira ----

    /** His foe weighs twice what it did, and twice that, and twice that. */
    void weigh() {
        Player foe = captain.foe();
        int weights = Math.min(WeightEffect.of(foe) + 1, MOST_WEIGHTS);
        foe.forceAddEffect(new MobEffectInstance(ModEffects.WEIGHT, WEIGHT, weights - 1, false, false, true), captain);
        if (!weighed) {
            weighed = true;
            show("heavy", ChatFormatting.GRAY);
        }
    }

    // ---- Ukitake ----

    /** Whether he has something of his foe's to give back. */
    public boolean caught() {
        return caught;
    }

    void givesBack() {
        caught = false;
    }

    /** What a blow of its foe's that would do this much does to it. */
    float taken(ServerLevel level, DamageSource source, float harm) {
        if (open()) {
            return harm * OPEN;
        }
        if (captain.person() != Person.UKITAKE || !Sogyo.isShot(source)) {
            return harm;
        }
        if (!caught) {
            caught = true;
            show("caught", ChatFormatting.AQUA);
        }
        level.playSound(null, captain.blockPosition(), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.PLAYERS, 0.8F, 1.7F);
        return harm * PASSES;
    }

    // ---- Words ----

    private void show(String line, ChatFormatting colour) {
        XcutionStyle.show(captain.foe(), Component.translatable(captain.stageWords() + line).withStyle(colour),
                Component.translatable(captain.stageWords() + line + ".under"), 40);
    }

    private long now() {
        return captain.level().getGameTime();
    }
}
