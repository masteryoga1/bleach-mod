package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Tune;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * The music dancers dance to ({@link Tune}), which each client plays for itself, bar by bar as the clock of all dances goes round: so it is the same for all who
 * hear it, and goes with their feet. It is that of the nearest dancer, heard from where that one is; until a bar begins, a clack counts the beats. It makes way
 * for any other music that plays near in the world, a jukebox's or the festival's, whose beat is the same. Its loudness is that of jukeboxes.
 */
final class DanceMusic {
    /** How far off it is heard, and how far off other music counts, in blocks. */
    private static final double HEARD = 20.0, OTHERS = 40.0;
    private static final float ALONE = 0.55F, TOGETHER = 0.85F, FADE = 0.08F;

    /** The bar that plays, and the records and bands that play too. */
    @Nullable
    private static Bar bar;
    private static final List<SoundInstance> RECORDS = new ArrayList<>();

    private DanceMusic() {
    }

    /** One bar of a tune, which dies away as soon as its dance is over. */
    private static final class Bar extends AbstractTickableSoundInstance {
        private final Tune tune;
        private boolean wanted = true;

        private Bar(Tune tune, int which, AbstractClientPlayer dancer, float loud, float fast) {
            super(tune.sound(which), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.tune = tune;
            volume = loud;
            pitch = fast;
            x = dancer.getX();
            y = dancer.getY() + 1.0;
            z = dancer.getZ();
        }

        @Override
        public void tick() {
            if (!wanted) {
                volume -= FADE;
                if (volume <= 0.0F) {
                    stop();
                }
            }
        }
    }

    /** What else is played where the player is: the sounds of records and bands that are not ours. */
    static void onPlay(PlaySoundEvent event) {
        if (event.getSound() instanceof SoundInstance sound && sound.getSource() == SoundSource.RECORDS && !sound.getLocation().getPath().startsWith("dance.") && !sound.getLocation().getPath().startsWith("block.note_block")) {
            RECORDS.add(sound);
        }
    }

    static void tick(Minecraft minecraft, LocalPlayer player, double before, double now) {
        AbstractClientPlayer dancer = others(minecraft, player) || !BleachClientConfig.danceMusic() ? null : DanceParty.dancers().stream().filter(each -> each.distanceToSqr(player) <= HEARD * HEARD)
                .min(Comparator.comparingDouble(each -> each == player ? 0.0 : each.distanceToSqr(player))).orElse(null);
        Tune tune = dancer != null && ClientEmotes.of(dancer) instanceof Emote emote ? emote.tune() : null;
        if (bar != null && bar.tune != tune) {
            bar.wanted = false;
            bar = null;
        }
        if (tune == null || Mth.floor(now / Emote.BEAT) == Mth.floor(before / Emote.BEAT)) {
            return;
        }
        int at = Mth.floor(now / Tune.BAR);
        float loud = DanceParty.together(dancer) ? TOGETHER : ALONE;
        if (at != Mth.floor(before / Tune.BAR)) {
            bar = new Bar(tune, Math.floorMod(at, Tune.BARS), dancer, loud, Mth.clamp(player.level().tickRateManager().tickrate() / 20.0F, 0.5F, 2.0F));
            minecraft.getSoundManager().play(bar);
            if (dancer == player) {
                minecraft.getMusicManager().stopPlaying();
            }
        } else if (bar == null) {
            minecraft.getSoundManager().play(new SimpleSoundInstance(ModSounds.DANCE_COUNT.get(), SoundSource.RECORDS, 0.7F * loud, 1.1F, RandomSource.create(at), dancer.getX(), dancer.getY() + 1.0, dancer.getZ()));
        }
    }

    private static boolean others(Minecraft minecraft, LocalPlayer player) {
        RECORDS.removeIf(each -> !minecraft.getSoundManager().isActive(each));
        return RECORDS.stream().anyMatch(each -> player.distanceToSqr(each.getX(), each.getY(), each.getZ()) <= OTHERS * OTHERS);
    }

    static void clear() {
        bar = null;
        RECORDS.clear();
    }
}
