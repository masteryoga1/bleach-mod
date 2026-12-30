package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.EmperorsCupBlock;
import io.github.masteryoga1.bleach.quincy.Schrift;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SilbernPlan;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The cup of the emperor's blood, in Silbern's throne hall beside his empty throne. A Quincy whose full form has come looks
 * into it and sees a letter, and at each look the next; kneeling, it drinks, and the letter it saw is carved into its soul.
 * One who has a letter may come back for another once the first has settled.
 */
public final class EmperorsCup {
    /** How often a city built before there was a cup is looked at for one, in ticks. */
    private static final int LOOKS_EVERY = 100;

    private EmperorsCup() {
    }

    /** The cup is used, whatever the hand holds and though the soul kneels, and nothing in the hand is. */
    static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().getBlockState(event.getPos()).getBlock() instanceof EmperorsCupBlock) {
            event.setUseBlock(TriState.TRUE);
            event.setUseItem(TriState.FALSE);
        }
    }

    /** A soul looks into the cup, or, kneeling, drinks what it saw there. */
    public static void use(ServerPlayer soul) {
        if (!SoulLogic.hasSoul(soul) || !SoulLogic.seesSpirits(soul)) {
            return;
        }
        SoulData data = SoulLogic.get(soul);
        String refusal = SchriftLogic.cupRefusal(data);
        if (refusal != null) {
            SchriftEvents.tell(soul, Component.translatable(refusal));
        } else if (soul.isShiftKeyDown() && data.letterShown != null) {
            drink(soul, data, data.letterShown);
        } else {
            show(soul, data, SchriftLogic.after(data.letterShown));
        }
    }

    /** The blood shows it this letter. */
    private static void show(ServerPlayer soul, SoulData data, Schrift letter) {
        data.letterShown = letter;
        title(soul, letter, 40);
        soul.sendSystemMessage(name(letter).append(": ").append(letter.does().copy().withStyle(ChatFormatting.GRAY)));
        SchriftEvents.tell(soul, Component.translatable("message.bleach.emperors_cup.drink", Component.keybind("key.sneak"),
                Component.keybind("key.use")));
        soul.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** It drinks, unless it bears that letter already or the one it bears has not settled. */
    private static void drink(ServerPlayer soul, SoulData data, Schrift letter) {
        long now = soul.level().getGameTime(), settles = SchriftLogic.settles(data, now);
        if (SchriftLogic.bears(data, letter)) {
            SchriftEvents.tell(soul, Component.translatable("message.bleach.emperors_cup.borne", String.valueOf(letter.letter())));
            return;
        }
        if (settles > 0L) {
            SchriftEvents.tell(soul, Component.translatable("message.bleach.emperors_cup.settles", QuincyArtsLogic.formatTicks(settles)));
            return;
        }
        SchriftLogic.set(data, SchriftLogic.record(data).withDrankAt(now));
        carve(soul, data, letter);
    }

    /** The letter is this soul's from now on, by the cup or by command. */
    public static void carve(ServerPlayer soul, SoulData data, Schrift letter) {
        SchriftLogic.set(data, SchriftLogic.record(data).withLetter(Optional.of(letter)));
        title(soul, letter, 70);
        soul.sendSystemMessage(Component.translatable(SchriftLogic.needsCross(data)
                ? "message.bleach.emperors_cup.drunk.cross" : "message.bleach.emperors_cup.drunk", name(letter),
                Component.keybind(SchriftEvents.KEY).withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.AQUA));
        ServerLevel level = soul.serverLevel();
        level.playSound(null, soul.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0F, 0.8F);
        SpiritSenses.play(soul, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 0.7F, false);
        SchriftEvents.shine(level, soul, letter);
        SpiritSenses.particles(level, ParticleTypes.END_ROD, soul.getX(), soul.getY(0.6), soul.getZ(), 30, 0.4, 0.7, 0.4, 0.08);
        Milestones.grant(soul, Milestones.SCHRIFT);
        SchriftEvents.sync(soul, data);
    }

    /** A letter and what it stands for, in its own colour. */
    public static MutableComponent name(Schrift letter) {
        return Component.literal("“" + letter.letter() + "” ").append(letter.displayName()).withColor(letter.colour());
    }

    private static void title(ServerPlayer soul, Schrift letter, int stays) {
        soul.connection.send(new ClientboundSetTitlesAnimationPacket(5, stays, 15));
        soul.connection.send(new ClientboundSetSubtitleTextPacket(letter.displayName()));
        soul.connection.send(new ClientboundSetTitleTextPacket(Component.literal(String.valueOf(letter.letter())).withColor(letter.colour())));
    }

    // ---- The city ----

    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % LOOKS_EVERY == 0 && !(server instanceof GameTestServer)) {
            ServerLevel city = BleachWorlds.level(server, BleachWorlds.SCHATTEN_BEREICH);
            if (city != null) {
                stand(city);
            }
        }
    }

    /** Puts the cup on its stand in a city that was built without one, or lost it. Loads nothing. */
    public static void stand(ServerLevel city) {
        if (city.getChunkSource().getChunkNow(SilbernPlan.CUP.getX() >> 4, SilbernPlan.CUP.getZ() >> 4) != null
                && !(city.getBlockState(SilbernPlan.CUP).getBlock() instanceof EmperorsCupBlock)) {
            city.setBlockAndUpdate(SilbernPlan.CUP.below(), ModBlocks.SILBERN_PILLAR.get().defaultBlockState());
            city.setBlockAndUpdate(SilbernPlan.CUP, ModBlocks.EMPERORS_CUP.get().defaultBlockState());
        }
    }
}
