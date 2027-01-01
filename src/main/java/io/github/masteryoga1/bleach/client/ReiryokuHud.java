package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.quincy.BlutMode;
import io.github.masteryoga1.bleach.soul.HollowGift;
import io.github.masteryoga1.bleach.soul.HollowGifts;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowPowers;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.OwnGift;
import io.github.masteryoga1.bleach.soul.Pounce;
import io.github.masteryoga1.bleach.soul.QuincyArts;
import io.github.masteryoga1.bleach.soul.QuincyArtsLogic;
import io.github.masteryoga1.bleach.soul.QuincyForms;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.QuincyProgress;
import io.github.masteryoga1.bleach.soul.QuincyRansotengai;
import io.github.masteryoga1.bleach.soul.Regrowth;
import io.github.masteryoga1.bleach.soul.SanreiProgress;
import io.github.masteryoga1.bleach.soul.SchriftLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.ZanpakutoLogic;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.AspectLogic;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.ShareLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/**
 * The reiryoku bar: a thin vertical gauge just right of the hotbar, moved further out when the
 * offhand slot or the hotbar attack indicator is on that side. It gets a white outline while
 * reiatsu is released, and a wider one in the blade's colour while the player holds their own
 * released zanpakutō, with a small bar above it that fills while a technique gathers
 * (Senbonzakura's empties from full). A Hollow from
 * Gillian up, and a masked Visored, gets the same bar in a Menos's red while it gathers a Cero,
 * white once full, in the technique's place. A Plus gets a second gauge beside it for the Chain of
 * Fate, which turns red once Encroachment sets in, and is outlined red while the Plus gnaws at it
 * with the Devour key. A Hollow gets a soul hunger gauge in the chain's place: bone while fed,
 * amber while ravenous, and empty with a flashing red outline while starving, with a bar above it
 * that fills while the Devour key is held on prey. A Visored gets a
 * mask gauge there: white in a red outline, emptying while its Hollow mask is on; grey, filling while the
 * next cannot be called; and bone once it can. A Quincy gets a reishi gauge beside the reiryoku bar
 * instead (or beyond the chain, hunger or mask gauge), outlined blue
 * under Blut Vene and red under Blut Arterie, with Hollow poison filling it violet from the top
 * (flickering once the poison brings pangs) and a bar above it that fills as the Cross is drawn, over
 * the form's draw time. That bar turns orange when a Letzt Stil draw is charged for a Letzt Pfeil,
 * and pale gold while Licht Regen gathers. A thin bar beside the gauge follows the Quincy arts: the
 * day's training in the Sanrei Glove (gold once mastered), the time Letzt Stil has left, the wait
 * while the power is sealed (white once the power can return), Vollständig (dimmed once the halo
 * breaks) or its cooldown, and while Ransōtengai is woven, in pale blue, the reiryoku left to pay for
 * the threads. Beside it stands the letter a Quincy bears, grey while it rests; so does the number of an Arrancar's seat beside its gauge. While the power is sealed, the reishi gauge stands empty in a grey outline, and
 * holding the Cross through the rite fills the bar above it. Quincy blood not yet awakened shows only
 * the draw bar, in grey.
 */
public final class ReiryokuHud {
    public static final ResourceLocation ID = BleachMod.id("reiryoku");

    private static final int WIDTH = 6;
    private static final int HEIGHT = 22;
    private static final int BACKGROUND = 0x90000000;
    private static final int FILL = 0xFF8FD8FF;
    private static final int FILL_LOW = 0xFF4F7FA8;
    private static final int RELEASED_OUTLINE = 0xFFFFFFFF;
    private static final int CHAIN_FILL = 0xFFC8C8D0;
    private static final int CHAIN_FILL_ENCROACHING = 0xFFB03030;
    /** The Shikai outline is this thick, just outside the white one. */
    private static final int SHIKAI_OUTLINE = 2;
    private static final int GATHER_HEIGHT = 12;
    /** The gather bar sits this far above the gauge, clear of both outlines. */
    private static final int GATHER_GAP = 5;
    private static final int GATHER_FULL = 0xFFFFFFFF;
    private static final int CERO_FILL = 0xFF000000 | CeroBeam.MENOS_RED;
    private static final int REISHI_FILL = 0xFFBFE6FF;
    private static final int REISHI_FILL_LOW = 0xFF6F9CC0;
    private static final int POISON_FILL = 0xC08040C0;
    private static final int VENE_OUTLINE = 0xFF3FA8FF;
    private static final int ARTERIE_OUTLINE = 0xFFE0403A;
    /** The Blut outline while a press is still waiting on the server. */
    private static final int BLUT_SETTLING_OUTLINE = 0xFF808080;
    private static final int LATENT_DRAW = 0xFF8090A0;
    /** The draw bar once a Letzt Stil draw is charged, while Licht Regen gathers, and through the rite. */
    private static final int LETZT_CHARGED_DRAW = 0xFFFFB060;
    private static final int LICHT_GATHER_DRAW = 0xFFFFE8A0;
    private static final int RITE_DRAW = 0xFFE8F4FF;
    private static final int SEALED_OUTLINE = 0xFF7A7A7A;
    /** The art bar, just right of the reishi gauge's outline. */
    private static final int ART_WIDTH = 2;
    private static final int ART_GAP = 2;
    /** How high a letter stands, and its colour while it rests. */
    private static final int LETTER_HEIGHT = 8;
    private static final int LETTER_RESTS = 0xFF6A6A72;
    private static final int ART_GLOVE = 0xFFFFFFFF;
    private static final int ART_GLOVE_MASTERED = 0xFFE0B040;
    private static final int ART_LETZT = 0xFFFFC890;
    private static final int ART_SEALED = 0xFF8A8A8A;
    private static final int ART_RITE_OPEN = 0xFFFFFFFF;
    private static final int ART_VOLL = 0xFFFFD86A;
    private static final int ART_VOLL_HALO_BROKEN = 0xFFA89A6A;
    private static final int ART_VOLL_COOLDOWN = 0xFF9A9A9A;
    private static final int ART_RANSOTENGAI = 0xFFBFE6FF;
    /** Past the pang threshold the poison overlay is shown for this many ticks, then hidden as long. */
    private static final int POISON_FLICKER_TICKS = 10;
    /** Soul hunger: bone while fed, amber while ravenous, and a red outline around the empty gauge while starving. */
    private static final int HUNGER_FED = 0xFFE8E4D6;
    private static final int HUNGER_RAVENOUS = 0xFFD08A30;
    private static final int HUNGER_STARVING = 0xFFB03030;
    /** The thin bar beside the hunger, of an Adjuchas or a Vasto Lorde: whether its flesh may grow back ({@link Regrowth}), or how far it has rested. */
    private static final int REGROWTH_READY = 0xFFB9F07A;
    private static final int REGROWTH_RESTS = 0xFF7A7A7A;
    /** The starving outline is shown for this many ticks, then hidden as long. */
    private static final int HUNGER_FLASH_TICKS = 10;
    private static final int DEVOUR_FILL = 0xFFE8E4D6;
    /** Around the chain gauge while a Plus gnaws at its own chain. */
    private static final int GNAW_OUTLINE = 0xFFB03030;
    /** A Visored's mask: white in a red outline while worn, grey while the next waits, bone (as when fed) once ready. */
    private static final int MASK_WORN = 0xFFF4F2EC;
    private static final int MASK_WORN_OUTLINE = 0xFFB0201C;
    private static final int MASK_WAITING = 0xFF8A8A8A;
    private static final int MASK_READY = 0xFFE8E4D6;

    private ReiryokuHud() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        SoulData data = player.getData(SoulAttachments.SOUL);
        if (!data.isInitialized() || !SoulLogic.isAware(data)) {
            return;
        }

        // Vanilla draws the offhand slot on the right for left-handed players, and otherwise puts the
        // hotbar attack indicator (when that option is on) on the right.
        int offset = 6;
        if (player.getMainArm() == HumanoidArm.LEFT) {
            offset += 30;
        } else if (minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
            offset += 20;
        }
        int x = graphics.guiWidth() / 2 + 91 + offset;
        int y = graphics.guiHeight() - HEIGHT;

        float fraction = data.reiryokuFraction();
        drawGauge(graphics, x, y, fraction, fraction < 0.2F ? FILL_LOW : FILL);
        if (data.isReiatsuReleased()) {
            graphics.renderOutline(x - 1, y - 1, WIDTH + 2, HEIGHT + 2, RELEASED_OUTLINE);
        }
        ItemStack held = player.getMainHandItem();
        ZanpakutoBlade blade = ZanpakutoItem.blade(held);
        boolean shikaiRings = blade.released() && ZanpakutoLogic.isOwnBlade(held, player);
        // The gather bar's one place holds a Cero (a Hollow's, an Arrancar's or a masked Visored's) or a Getsuga
        // Tenshō. The server gathers one at a time, but the Getsuga's bar is this client's guess from the key, so a
        // Cero's, which only the server's own beam starts, hides it.
        float cero = HollowKeys.ceroProgress(deltaTracker.getGameTimeDeltaPartialTick(false));
        if (shikaiRings) {
            int colour = 0xFF000000 | blade.colour();
            for (int ring = 2; ring < 2 + SHIKAI_OUTLINE; ring++) {
                graphics.renderOutline(x - ring, y - ring, WIDTH + 2 * ring, HEIGHT + 2 * ring, colour);
            }
            float gather = cero > 0.0F ? 0.0F
                    : ZanpakutoKeys.gatherProgress(held, deltaTracker.getGameTimeDeltaPartialTick(false));
            if (gather > 0.0F) {
                drawGather(graphics, x, y - GATHER_GAP - GATHER_HEIGHT, gather, gather >= 1.0F ? GATHER_FULL : colour);
            }
        }
        if (cero > 0.0F) {
            drawGather(graphics, x, y - GATHER_GAP - GATHER_HEIGHT, cero, cero >= 1.0F ? GATHER_FULL : CERO_FILL);
        }

        boolean chainShown = data.state() == SoulState.PLUS && data.chainMaxTicks() > 0;
        boolean hungerShown = data.state() == SoulState.HOLLOW && data.hollow().hungerStarted();
        // A Visored is never a Plus or a Hollow, so the slot is free for its mask.
        boolean maskShown = !chainShown && !hungerShown && VisoredLogic.isVisored(data) && VisoredLogic.enabled();
        // A Visored often holds its blade released, so its mask gauge steps out past the Shikai rings.
        int shift = maskShown && shikaiRings ? SHIKAI_OUTLINE : 0;
        int sx = x + WIDTH + 2 + shift;
        if (chainShown) {
            drawGauge(graphics, sx, y, data.chainFraction(),
                    SoulLogic.isEncroaching(data) ? CHAIN_FILL_ENCROACHING : CHAIN_FILL);
            if (HollowKeys.gnawing()) {
                graphics.renderOutline(sx - 1, y - 1, WIDTH + 2, HEIGHT + 2, GNAW_OUTLINE);
            }
        } else if (hungerShown) {
            renderHunger(graphics, player, data, sx, y, deltaTracker.getGameTimeDeltaPartialTick(false));
            if (Pounce.knows(data)) {
                HollowPowers powers = data.hollow().powers();
                long left = powers.regrowReadyAt() - player.level().getGameTime();
                drawThinBar(graphics, sx + WIDTH + ART_GAP, y, left <= 0L ? 1.0F : 1.0F - share(left, powers.regrowRest()),
                        left <= 0L ? REGROWTH_READY : REGROWTH_RESTS);
                HollowGift gift = HollowGifts.borne(data);
                if (OwnGift.taken(data)) {
                    drawOwn(graphics, player, data, true, sx + WIDTH + ART_GAP + ART_WIDTH + 3, y);
                } else if (gift != null) {
                    drawLetter(graphics, gift.mark(), gift.colour(), powers.giftReadyAt() - player.level().getGameTime(), powers.giftRest(),
                            sx + WIDTH + ART_GAP + ART_WIDTH + 3, y + HEIGHT - LETTER_HEIGHT);
                }
            }
        } else if (maskShown) {
            renderVisoredMask(graphics, data, sx, y, player.level().getGameTime());
            if (VisoredLogic.isMasked(data) && data.hollow().design().isPresent() && !QuincyLogic.canUsePowers(data)) {
                drawOwn(graphics, player, data, true, sx + WIDTH + 4, y);
            }
        }

        // An Arrancar has none of those three. Its power answers only in Resurrección, so till then its number is grey.
        boolean released = (ClientSouls.appearance(player).hollowLook() & HollowPlayerLogic.LOOK_RESURRECCION) != 0;
        if (ArrancarLogic.isArrancar(data) && OwnGift.taken(data)) {
            drawOwn(graphics, player, data, released, x + WIDTH + 4, y);
        } else AspectLogic.borne(data).ifPresent(aspect -> drawLetter(graphics, String.valueOf(aspect.seat()), aspect.colour(),
                !released ? Integer.MAX_VALUE
                        : AspectLogic.record(data).readyAt() - player.level().getGameTime(),
                AspectLogic.record(data).rests(), x + WIDTH + 4, y + HEIGHT - LETTER_HEIGHT));

        // A Fullbringer's answers while its object is drawn out. Beside a Quincy's gauge there is room on the other side only.
        if (FullbringLogic.canRelease(data)) {
            boolean quincy = QuincyLogic.canUsePowers(data) || QuincyArtsLogic.isSealed(data);
            ShareLogic.borne(data).ifPresent(share -> drawLetter(graphics, share.mark(), share.colour(),
                    !FullbringLogic.isDrawnOut(player, data) ? Integer.MAX_VALUE : ShareLogic.record(data).readyAt() - player.level().getGameTime(),
                    ShareLogic.record(data).rests(), quincy ? x - 9 : x + WIDTH + 4, y + HEIGHT - LETTER_HEIGHT));
        }

        // The reishi gauge goes beyond the chain, hunger or mask one, should a soul ever have both.
        int rx = chainShown || hungerShown || maskShown ? x + 2 * WIDTH + 8 + shift : x + WIDTH + 6;
        if (QuincyLogic.canUsePowers(data)) {
            renderReishi(graphics, player, data, rx, y);
        } else if (QuincyArtsLogic.isSealed(data)) {
            renderSealed(graphics, player, data, rx, y);
        } else if (QuincyLogic.isLatent(data)) {
            float draw = QuincyClient.drawPower(player);
            if (draw > 0.0F) {
                drawGather(graphics, rx, y - GATHER_GAP - GATHER_HEIGHT, draw, LATENT_DRAW);
            }
        }
    }

    /**
     * A Hollow's soul hunger, filling with what it has left out of a hundred: bone while fed and amber
     * while ravenous; empty while starving, with a red outline that flashes. Above it, the bar of the
     * devour hold while the Devour key is held on prey, white once the prey should be swallowed.
     */
    private static void renderHunger(GuiGraphics graphics, LocalPlayer player, SoulData data, int x, int y,
                                     float partialTick) {
        float satiety = data.hollow().satiety();
        HollowPlayerLogic.Band band = HollowPlayerLogic.band(satiety);
        if (band == HollowPlayerLogic.Band.STARVING) {
            drawGauge(graphics, x, y, 0.0F, HUNGER_STARVING);
            if ((player.level().getGameTime() / HUNGER_FLASH_TICKS) % 2 == 0) {
                graphics.renderOutline(x - 1, y - 1, WIDTH + 2, HEIGHT + 2, HUNGER_STARVING);
            }
        } else {
            drawGauge(graphics, x, y, Mth.clamp(satiety / HollowProgress.MAX_SATIETY, 0.0F, 1.0F),
                    band == HollowPlayerLogic.Band.FED ? HUNGER_FED : HUNGER_RAVENOUS);
        }
        float hold = HollowKeys.holdProgress(partialTick);
        if (hold > 0.0F) {
            drawGather(graphics, x, y - GATHER_GAP - GATHER_HEIGHT, hold, hold >= 1.0F ? GATHER_FULL : DEVOUR_FILL);
        }
    }

    /**
     * A Visored's Hollow mask, read from its own synced record against this client's clock, so the gauge can be
     * a tick or two behind the server: while the mask is on, white and emptying as its time runs out, in a red
     * outline; while the next cannot be called, grey and filling as the wait runs; full and bone once it can.
     */
    private static void renderVisoredMask(GuiGraphics graphics, SoulData data, int x, int y, long now) {
        ShinigamiProgress.Visored record = VisoredLogic.record(data);
        if (record.masked()) {
            drawGauge(graphics, x, y, VisoredLogic.maskLeft(record, now), MASK_WORN);
            graphics.renderOutline(x - 1, y - 1, WIDTH + 2, HEIGHT + 2, MASK_WORN_OUTLINE);
        } else if (now < record.maskReadyAt()) {
            drawGauge(graphics, x, y, VisoredLogic.maskRecovered(record, now), MASK_WAITING);
        } else {
            drawGauge(graphics, x, y, 1.0F, MASK_READY);
        }
    }

    /**
     * A Quincy's reishi: the gauge, the Hollow poison over it, the Blut outline (grey while a press
     * waits on the server), the art bar beside it, and the draw bar above it while the Cross is drawn.
     */
    private static void renderReishi(GuiGraphics graphics, LocalPlayer player, SoulData data, int x, int y) {
        float max = QuincyLogic.maxReishi(data);
        float fraction = max > 0.0F ? Mth.clamp(QuincyLogic.reishi(data) / max, 0.0F, 1.0F) : 0.0F;
        drawGauge(graphics, x, y, fraction, fraction < 0.2F ? REISHI_FILL_LOW : REISHI_FILL);

        long gameTime = player.level().getGameTime();
        float poison = data.quincy().poison();
        boolean flickerOff = poison >= QuincyLogic.POISON_PANG && (gameTime / POISON_FLICKER_TICKS) % 2 != 0;
        int poisoned = Mth.ceil((HEIGHT - 2) * Mth.clamp(poison / QuincyProgress.MAX_POISON, 0.0F, 1.0F));
        if (poisoned > 0 && !flickerOff) {
            graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + 1 + poisoned, POISON_FILL);
        }

        BlutMode blut = QuincyLogic.activeBlut(data);
        if (QuincyClient.blutSettling(gameTime)) {
            graphics.renderOutline(x - 1, y - 1, WIDTH + 2, HEIGHT + 2, BLUT_SETTLING_OUTLINE);
        } else if (blut != BlutMode.OFF) {
            graphics.renderOutline(x - 1, y - 1, WIDTH + 2, HEIGHT + 2,
                    blut == BlutMode.VENE ? VENE_OUTLINE : ARTERIE_OUTLINE);
        }

        drawArtBar(graphics, data, x + WIDTH + ART_GAP, y, gameTime, player.level().getDayTime());

        SchriftLogic.letter(data).ifPresent(letter -> drawLetter(graphics, String.valueOf(letter.letter()), letter.colour(),
                SchriftLogic.record(data).readyAt() - gameTime, SchriftLogic.rest(data, letter),
                x + WIDTH + ART_GAP + ART_WIDTH + 3, y + HEIGHT - LETTER_HEIGHT));

        int drawY = y - GATHER_GAP - GATHER_HEIGHT;
        if (QuincyClient.lichtGathering(player)) {
            drawGather(graphics, x, drawY, QuincyClient.lichtGatherProgress(player), LICHT_GATHER_DRAW);
        } else if (QuincyClient.letztChargeReady(player)) {
            drawGather(graphics, x, drawY, 1.0F, LETZT_CHARGED_DRAW);
        } else {
            float draw = QuincyClient.drawPower(player);
            if (draw > 0.0F) {
                drawGather(graphics, x, drawY, draw, draw >= 1.0F ? GATHER_FULL : REISHI_FILL);
            }
        }
    }

    /**
     * A sealed Quincy: the reishi gauge stands empty in a grey outline, the art bar beside it counts
     * down the wait, and the bar above it fills while the Cross is held through the rite.
     */
    private static void renderSealed(GuiGraphics graphics, LocalPlayer player, SoulData data, int x, int y) {
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, BACKGROUND);
        graphics.renderOutline(x - 1, y - 1, WIDTH + 2, HEIGHT + 2, SEALED_OUTLINE);
        long gameTime = player.level().getGameTime();
        drawArtBar(graphics, data, x + WIDTH + ART_GAP, y, gameTime, player.level().getDayTime());
        int held = QuincyClient.useTicks(player);
        if (held > 0) {
            int riteTicks = Math.max(1, BleachConfig.get(BleachConfig.RESTORE_RITE_TICKS));
            drawGather(graphics, x, y - GATHER_GAP - GATHER_HEIGHT, Math.min(1.0F, held / (float) riteTicks), RITE_DRAW);
        }
    }

    /**
     * The thin bar beside the reishi gauge for the Quincy arts, filling upwards, in the one state that
     * applies: Ransōtengai's reiryoku while it is woven, since the threads draw on it every second and
     * snap when it runs dry; Vollständig or its cooldown; Letzt Stil's time left; the wait while
     * sealed; or the Sanrei Glove's day. Nothing for a Quincy who has none of these.
     */
    private static void drawArtBar(GuiGraphics graphics, SoulData data, int x, int y, long now, long dayTime) {
        QuincyArts arts = QuincyArtsLogic.arts(data);
        QuincyForms forms = arts.forms();
        SanreiProgress glove = arts.glove();
        float fraction;
        int colour;
        if (QuincyRansotengai.isWoven(data)) {
            fraction = Mth.clamp(data.reiryokuFraction(), 0.0F, 1.0F);
            colour = ART_RANSOTENGAI;
        } else if (QuincyArtsLogic.inVollstandig(data)) {
            fraction = 1.0F;
            colour = forms.haloBroken() ? ART_VOLL_HALO_BROKEN : ART_VOLL;
        } else if (QuincyArtsLogic.isRestored(data) && now < forms.vollReadyAt()) {
            fraction = 1.0F - share(forms.vollReadyAt() - now, BleachConfig.get(BleachConfig.VOLL_COOLDOWN_TICKS));
            colour = ART_VOLL_COOLDOWN;
        } else if (QuincyArtsLogic.inLetzt(data)) {
            fraction = share(arts.letztEndsAt() - now, BleachConfig.get(BleachConfig.LETZT_DURATION_TICKS));
            colour = ART_LETZT;
        } else if (QuincyArtsLogic.isSealed(data)) {
            fraction = share(now - arts.stageSince(), QuincyArtsLogic.sealedWaitTicks());
            colour = QuincyArtsLogic.sealedWaitOver(data, now) ? ART_RITE_OPEN : ART_SEALED;
        } else if (QuincyArtsLogic.gloveMastered(data)) {
            fraction = 1.0F;
            colour = ART_GLOVE_MASTERED;
        } else if (QuincyArtsLogic.handicapped(data)) {
            fraction = share(QuincyArtsLogic.gloveToday(glove, now, dayTime), BleachConfig.get(BleachConfig.SANREI_POINTS_PER_DAY));
            colour = ART_GLOVE;
        } else {
            return;
        }
        drawThinBar(graphics, x, y, fraction, colour);
    }

    /** A thin bar as high as a gauge, filled so far from its foot. */
    private static void drawThinBar(GuiGraphics graphics, int x, int y, float fraction, int colour) {
        graphics.fill(x, y, x + ART_WIDTH, y + HEIGHT, BACKGROUND);
        int filled = Mth.ceil((HEIGHT - 2) * fraction);
        if (filled > 0) {
            int bottom = y + HEIGHT - 1;
            graphics.fill(x, bottom - filled, x + ART_WIDTH, bottom, colour);
        }
    }

    /**
     * A Quincy's letter, that of a power a Hollow has eaten, the number of the seat whose power an Arrancar has taken up, or whose share a Fullbringer has, at a gauge's foot: grey while it rests,
     * its own colour rising in it, and whole once it answers again.
     */
    /** A star in its own colour, for the move of a Hollow one made up oneself. */
    private static void drawOwn(GuiGraphics graphics, LocalPlayer player, SoulData data, boolean awake, int x, int y) {
        drawLetter(graphics, "★", data.hollow().design().orElseThrow().look().power(), awake ? OwnGift.readyAt(data) - player.level().getGameTime() : Integer.MAX_VALUE,
                OwnGift.rest(data), x, y + HEIGHT - LETTER_HEIGHT);
    }

    private static void drawLetter(GuiGraphics graphics, String shown, int colour, long left, int rest, int x, int y) {
        Font font = Minecraft.getInstance().font;
        if (left <= 0L) {
            graphics.drawString(font, shown, x, y, colour | 0xFF000000);
            return;
        }
        graphics.drawString(font, shown, x, y, LETTER_RESTS);
        int risen = Mth.floor(LETTER_HEIGHT * (1.0F - share(left, rest)));
        graphics.enableScissor(x, y + LETTER_HEIGHT - risen, x + font.width(shown) + 1, y + LETTER_HEIGHT);
        graphics.drawString(font, shown, x, y, colour | 0xFF000000);
        graphics.disableScissor();
    }

    /** {@code part} of {@code whole}, from 0 to 1; all of it when the whole is nothing. */
    private static float share(long part, long whole) {
        return whole <= 0L ? 1.0F : Mth.clamp((float) part / (float) whole, 0.0F, 1.0F);
    }

    /** The gather bar: the same width as the gauge, filling upwards, and white once full. */
    private static void drawGather(GuiGraphics graphics, int x, int y, float fraction, int color) {
        PageLook.gauge(graphics, x, y, WIDTH, GATHER_HEIGHT, fraction, color);
    }

    private static void drawGauge(GuiGraphics graphics, int x, int y, float fraction, int color) {
        PageLook.gauge(graphics, x, y, WIDTH, HEIGHT, fraction, color);
    }
}
