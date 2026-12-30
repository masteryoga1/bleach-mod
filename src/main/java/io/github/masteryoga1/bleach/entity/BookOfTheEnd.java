package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Shūkurō Tsukishima's Book of the End. Whoever his bookmark cuts has known him for years, and its blows do nothing to so old a
 * friend until it has struck often enough to know better. He has been everywhere before: cuts he made in the ground long ago
 * still lie there. And a blow he has met too often in a row he has met all his life; only another kind surprises him.
 */
public final class BookOfTheEnd extends XcutionStyle {
    /** How long a soul takes him for a friend, how many blows it takes to know better, and how long he then leaves it be. */
    public static final int FRIEND_TICKS = 140, DOUBTS = 3;
    private static final int REST = 220, SURPRISED = 60;
    /** The blows of one kind in a row by which he knows it, and what it does to him from then on. */
    public static final int KNOWS_AFTER = 4;
    private static final float KNOWN = 0.4F;
    /** How many cuts lie in the ground at most, how near a soul comes to one, and what it does, of a plain blow of his. */
    private static final int MOST = 9;
    private static final double NEAR = 1.1, HARM = 0.7;
    /** The ticks after which one is there. */
    private static final int LIES_AFTER = 15;
    static final DustParticleOptions GREEN = new DustParticleOptions(Vec3.fromRGB24(0x8FE0A8).toVector3f(), 1.0F);

    /** A cut in the ground, and since when it is there. */
    private record Past(Vec3 at, long since) {
    }

    private final List<Past> pasts = new ArrayList<>();
    private long befriendsAt;
    private int doubts, inARow;
    /** The kind of the blow that meets him now, of the last that did, and of the one he knows; none is "". */
    private String blow = "", last = "", known = "";

    BookOfTheEnd(XcutionMember tsukishima) {
        super(tsukishima);
    }

    // ---- An old friend ----

    /** Whether his foe takes him for a friend now. */
    public boolean friend() {
        return member.foe() instanceof Player foe && foe.hasEffect(ModEffects.OLD_FRIEND);
    }

    /** Whether his bookmark goes for a soul now. */
    boolean befriends() {
        return !friend() && now() >= befriendsAt;
    }

    /** From now on this soul has known him for years. */
    void befriend(LivingEntity foe) {
        doubts = 0;
        befriendsAt = now() + FRIEND_TICKS + REST;
        foe.addEffect(new MobEffectInstance(ModEffects.OLD_FRIEND, FRIEND_TICKS), member);
        say("friend");
        show(word("friend.title").copy().withStyle(ChatFormatting.GREEN), word("friend.under", DOUBTS), 50);
    }

    /** It knows better: he did not see that coming. */
    private void remembered() {
        member.foe().removeEffect(ModEffects.OLD_FRIEND);
        befriendsAt = now() + REST;
        open(SURPRISED, false);
        say("remembered");
        show(word("remember").copy().withStyle(ChatFormatting.AQUA), word("remember.under"), 40);
        member.playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 1.5F, 0.8F);
    }

    // ---- A blow he knows ----

    /** How a soul strikes him: by hand it makes a difference whether it runs, falls on him or stands. What its armour does is no blow, "". */
    private static String kind(DamageSource source) {
        if (source.is(DamageTypes.THORNS)) {
            return "";
        }
        String type = source.getMsgId();
        return !(source.getDirectEntity() instanceof Player foe) || foe != source.getEntity() ? type
                : type + (foe.fallDistance > 0.0F && !foe.onGround() ? "/falls" : foe.isSprinting() ? "/runs" : "");
    }

    @Override
    float taken(DamageSource source, float harm) {
        blow = kind(source);
        return friend() ? 0.0F : super.taken(source, harm) * (knows() && blow.equals(known) ? KNOWN : 1.0F);
    }

    @Override
    void struck() {
        if (blow.isEmpty()) {
            return;
        }
        if (friend()) {
            if (++doubts >= DOUBTS) {
                remembered();
            } else {
                show(word("doubt").copy().withStyle(ChatFormatting.GREEN), word("doubt.under", DOUBTS - doubts), 30);
            }
            return;
        }
        if (blow.equals(known)) {
            member.playSound(SoundEvents.BOOK_PAGE_TURN, 1.5F, 1.2F);
            return;
        }
        known = "";
        inARow = blow.equals(last) ? inARow + 1 : 1;
        last = blow;
        if (inARow >= KNOWS_AFTER) {
            known = blow;
            say("known");
            show(word("knows").copy().withStyle(ChatFormatting.YELLOW), word("knows.under"), 50);
        }
    }

    /** Whether he knows the blow his foe strikes. */
    public boolean knows() {
        return !known.isEmpty();
    }

    @Override
    MutableComponent named(Component name) {
        return knows() ? Component.translatable("bossbar.bleach.xcution.tsukishima", name) : super.named(name);
    }

    // ---- Cuts of long ago ----

    /** Four cuts lie about this spot, each where a soul may step as it gets away from there. */
    void lay(Vec3 about) {
        // On the floor, whatever the soul was up to there.
        about = member.stage() == null ? about : new Vec3(about.x, member.stage().middle().getY() + 1.0, about.z);
        double turned = member.getRandom().nextDouble() * Math.PI / 2.0;
        for (int i = 0; i < 4; i++) {
            Vec3 at = about.add(Math.sin(turned + i * Math.PI / 2.0) * 2.8, 0.0, Math.cos(turned + i * Math.PI / 2.0) * 2.8);
            if (member.stage() == null || member.stage().room().contains(at.add(0.0, 0.5, 0.0))) {
                pasts.add(new Past(at, now() + LIES_AFTER));
            }
        }
        while (pasts.size() > MOST) {
            pasts.removeFirst();
        }
    }

    /** Where cuts lie in the ground. */
    public List<Vec3> cuts() {
        return pasts.stream().map(Past::at).toList();
    }

    @Override
    void tick(ServerLevel level, Player foe) {
        if (friend() && member.tickCount % 10 == 0) {
            level.sendParticles(GREEN, member.getX(), member.getY() + 1.2, member.getZ(), 6, 0.4, 0.7, 0.4, 0.0);
        }
        for (Iterator<Past> each = pasts.iterator(); each.hasNext(); ) {
            Past past = each.next();
            if (now() < past.since) {
                continue;
            }
            Vec3 off = foe.position().subtract(past.at);
            if (Math.abs(off.y) < 1.0 && off.horizontalDistance() < NEAR + foe.getBbWidth() / 2.0) {
                each.remove();
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, past.at.x, past.at.y + 0.8, past.at.z, 4, 0.5, 0.5, 0.5, 0.0);
                level.sendParticles(GREEN, past.at.x, past.at.y + 0.8, past.at.z, 30, 0.5, 0.8, 0.5, 0.0);
                level.playSound(null, past.at.x, past.at.y, past.at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.7F);
                foe.hurt(BoutArts.source(member), (float) (member.getAttributeValue(Attributes.ATTACK_DAMAGE) * HARM));
                if (!member.fights(foe)) {
                    // That was the last blow of the game, which has ended with it.
                    return;
                }
            } else if (member.tickCount % 5 == 0) {
                // A slit of light, and the edge of what it reaches.
                for (int i = -2; i <= 2; i++) {
                    level.sendParticles(GREEN, past.at.x + i * 0.22, past.at.y + 0.12, past.at.z + i * 0.22, 1, 0.0, 0.0, 0.0, 0.0);
                }
                double turn = member.tickCount * 0.35;
                level.sendParticles(GREEN, past.at.x + Math.sin(turn) * NEAR, past.at.y + 0.12, past.at.z + Math.cos(turn) * NEAR, 1, 0.0, 0.0, 0.0, 0.0);
                level.sendParticles(GREEN, past.at.x - Math.sin(turn) * NEAR, past.at.y + 0.12, past.at.z - Math.cos(turn) * NEAR, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    void end() {
        pasts.clear();
    }
}
