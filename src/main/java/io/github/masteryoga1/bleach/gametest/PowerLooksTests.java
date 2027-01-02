package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModParticles;
import io.github.masteryoga1.bleach.registry.PowerParticle;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.PowerLooks;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Whirl;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** What power looks like: the mod's own particles, how they are written and sent, and who is shown them. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class PowerLooksTests {
    private PowerLooksTests() {
    }

    @GameTest(template = "empty")
    public static void aPowerIsWrittenAndSentWhole(GameTestHelper helper) {
        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, helper.getLevel().registryAccess());
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(),
                ConnectionType.NEOFORGE);
        for (PowerTint tint : List.of(PowerTint.BLACK, PowerTint.of(0xBFEFFF))) {
            PowerParticle ring = tint.ring(2.5F, 14);
            Tag written = ParticleTypes.CODEC.encodeStart(ops, ring).getOrThrow();
            ParticleOptions read = ParticleTypes.CODEC.parse(ops, written).getOrThrow();
            ParticleTypes.STREAM_CODEC.encode(buffer, ring);
            ParticleOptions sent = ParticleTypes.STREAM_CODEC.decode(buffer);
            helper.assertTrue(read.equals(ring) && sent.equals(ring), ring + " was written as " + written + ", read as " + read
                    + " and sent as " + sent);
        }
        helper.assertTrue(PowerTint.BLACK.glow(1.0F, 5).dark() && !PowerTint.of(0xBFEFFF).glow(1.0F, 5).dark()
                && !PowerTint.of(0xFFFFFF).glow(1.0F, 5).dark(), "black reiatsu is not dark, or a pale blue or white one is");
        int rim = PowerTint.of(0xBFEFFF).colour();
        helper.assertTrue((rim & 0xFF) == 0xFF && (rim >> 16 & 0xFF) < 0x80, "a pale blue's rim is " + Integer.toHexString(rim)
                + ", too pale to tell from its core");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aReleaseIsShownToWhoSeesSpirits(GameTestHelper helper) {
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        ServerPlayer blind = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(2.5, 2.0, 2.5));
        SoulLogic.changeState(SoulLogic.get(soul), SoulState.SHINIGAMI);
        SoulLogic.get(blind).setMaxReiryoku(5.0F);
        helper.assertTrue(SoulLogic.seesSpirits(soul) && !SoulLogic.seesSpirits(blind), "the two do not see as this test needs");
        TestPlayers.watchEffects(soul);
        TestPlayers.watchEffects(blind);
        PowerLooks.release(soul, PowerTint.BLACK, PowerLooks.BANKAI);
        List<Packet<?>> seen = TestPlayers.takeEffects(soul), unseen = TestPlayers.takeEffects(blind);
        helper.assertTrue(seen.size() == 1 && seen.getFirst() instanceof ClientboundLevelParticlesPacket one && one.getCount() == 0
                        && one.isOverrideLimiter() && one.getParticle() instanceof PowerParticle burst
                        && burst.kind() == ModParticles.RELEASE.get() && burst.size() == PowerLooks.BANKAI
                        && Math.round(one.getXDist() * one.getMaxSpeed()) == soul.getId(),
                "the release was shown to its own soul as " + seen);
        helper.assertTrue(unseen.isEmpty(), "one who sees no spirits was shown " + unseen);
        // A flash step is seen by whoever sees the one who steps.
        FlashStep.effects(helper.getLevel(), blind, soul.position(), Vec3.ZERO);
        helper.assertTrue(TestPlayers.takeEffects(blind).size() == 1, "the step of one in the body was hidden from the unaware");
        TestPlayers.takeEffects(soul);
        FlashStep.effects(helper.getLevel(), helper.spawnWithNoFreeWill(ModEntities.PLUS.get(), 3, 2, 3), soul.position(), Vec3.ZERO);
        helper.assertTrue(TestPlayers.takeEffects(soul).size() == 1 && TestPlayers.takeEffects(blind).isEmpty(),
                "a spirit's step was hidden from its like, or shown to the unaware");
        helper.succeed();
    }

    /** An art of a sword's spirit bursts from the blade in its colour as it goes out, once, and not when it does not. */
    @GameTest(template = "field")
    public static void anArtBurstsFromTheBlade(GameTestHelper helper) {
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 3.5));
        SoulLogic.changeState(SoulLogic.get(soul), SoulState.SHINIGAMI);
        Player gin = WhirlTests.wielder(helper, ZanpakutoSpirits.SHINSO, 1.5);
        SoulLogic.get(gin).setReiryoku(SoulLogic.get(gin).maxReiryoku());
        TestPlayers.watchEffects(soul);
        List<Object> log = new ArrayList<>();
        for (int press = 0; press < 2; press++) {
            log.add(ShikaiEvents.gather(gin));
            ShikaiEvents.fire(gin);
            log.add(bursts(soul, gin));
        }
        // Water that is gathered first bursts as it goes out, and not when it is let go too soon.
        Player early = WhirlTests.wielder(helper, ZanpakutoSpirits.NEJIBANA, 6.5), late = WhirlTests.wielder(helper, ZanpakutoSpirits.NEJIBANA, 6.5);
        TestPlayers.takeEffects(soul);
        for (Player kaien : List.of(early, late)) {
            SoulLogic.get(kaien).setReiryoku(SoulLogic.get(kaien).maxReiryoku());
            log.add(ShikaiEvents.gather(kaien));
        }
        ShikaiEvents.fire(early);
        log.add(bursts(soul, early));
        helper.startSequence().thenExecuteAfter(Whirl.WAVE_TICKS, () -> {
            TestPlayers.takeEffects(soul);
            ShikaiEvents.fire(late);
            log.add(bursts(soul, late));
            var yes = ShikaiEvents.GatherResult.GATHERING;
            helper.assertTrue(log.equals(List.of(yes, 1L, ShikaiEvents.GatherResult.COOLDOWN, 0L, yes, yes, 0L, 1L)),
                    "the presses gave " + log);
        }).thenSucceed();
    }

    /** How many bursts in the colour of this one's blade the soul was shown since it was last asked. */
    private static long bursts(ServerPlayer soul, Player wielder) {
        int colour = PowerTint.blade(wielder.getMainHandItem()).colour();
        return TestPlayers.takeEffects(soul).stream().filter(packet -> packet instanceof ClientboundLevelParticlesPacket one
                && one.getParticle() instanceof PowerParticle burst && burst.kind() == ModParticles.BLAST.get()
                && burst.colour() == colour).count();
    }

    /** The game tests' server has the client's files too, but never reads them: a picture that is not there would show pink. */
    @GameTest(template = "empty")
    public static void everyPictureOfAPowerIsThere(GameTestHelper helper) {
        for (var kind : List.of(ModParticles.WISP, ModParticles.GLOW, ModParticles.SPARK, ModParticles.RING, ModParticles.SLASH,
                ModParticles.BOLT, ModParticles.SPIKE, ModParticles.FIST, ModParticles.STAR)) {
            String file = "/assets/bleach/particles/" + kind.getId().getPath() + ".json";
            try (InputStream in = BleachMod.class.getResourceAsStream(file)) {
                helper.assertTrue(in != null, file + " is not there");
                var pictures = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("textures");
                helper.assertTrue(pictures.size() % 2 == 0, file + " has not as many cores as outer pictures");
                for (JsonElement picture : pictures) {
                    String path = "/assets/bleach/textures/particle/" + picture.getAsString().substring("bleach:".length()) + ".png";
                    helper.assertTrue(BleachMod.class.getResource(path) != null, file + " names " + path + ", which is not there");
                }
            } catch (IOException failed) {
                helper.fail(file + " cannot be read: " + failed);
            }
        }
        helper.succeed();
    }
}
