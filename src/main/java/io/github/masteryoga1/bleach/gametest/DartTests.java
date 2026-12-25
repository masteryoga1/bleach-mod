package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Dart;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the kinds of dart: what each names and is drawn from. No body here is added to a level. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DartTests {
    private DartTests() {
    }

    /**
     * Test D1. Each kind's damage type is a projectile's, its death lines and name are in the lang, its sheet the mod's
     * RGBA PNG of its size, its face an opaque patch on it with a size, and a dart aimed as it carries it, its owner
     * and damage and its name. The lang names the type, and Garra's dart Garra de la Pantera; Garra's face is the old
     * renderer's to the bit; a bare dart is Garra's, and it and a Garra dart send the old dart's one value, its lack of
     * gravity. {@code Kind.of} gives each place's kind and Garra's past them; a kind not itself in {@code ALL}, even
     * one equal to Garra's, and a face off its sheet are refused. Kills: a type unregistered or no projectile's, a line
     * missing, blank or its key, the sheet missing, not the mod's, of another size or clear, Garra's face or name
     * moved, the owner, damage or name not carried, another default, Garra sent as more data, {@code of} wrong past
     * {@code ALL}, either guard dropped. A second kind's place, its being carried and its sync are first pinned by 9e3a.
     * The ice dragon's type is no projectile's, and his sheet can be seen through.
     */
    @GameTest(template = "empty")
    public static void eachKindNamesItsDamageAndFace(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        JsonObject lang = JsonParser.parseString(new String(BankaiFormTests.asset(helper, "lang/en_us.json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        Dart.Kind garra = Dart.Kind.GARRA;
        Zombie owner = EntityType.ZOMBIE.create(level);
        Dart bare = ModEntities.DART.get().create(level);
        helper.assertTrue(owner != null && bare != null && bare.kind() == garra && sent(bare) == 1,
                "no dart could be made, or one made bare is not Garra de la Pantera's or sends more than its gravity");
        helper.assertTrue(lang.has("entity.bleach.dart") && line(lang, garra.name()).equals("Garra de la Pantera"),
                "the lang does not name the dart, or names Garra's other than Garra de la Pantera");
        helper.assertTrue(garra.u0() == 53.0F / 64.0F && garra.u1() == 55.0F / 64.0F && garra.v0() == 13.0F / 64.0F
                && garra.v1() == 20.0F / 64.0F && garra.halfLength() == 3.5F / 16.0F && garra.halfWidth() == 1.0F / 16.0F,
                "Garra de la Pantera's face is not the old renderer's corners and size");
        for (int i = -1; i <= Dart.Kind.ALL.size(); i++) {
            Dart.Kind kind = i >= 0 && i < Dart.Kind.ALL.size() ? Dart.Kind.ALL.get(i) : garra;
            helper.assertTrue(Dart.Kind.of(i) == kind, "Dart.Kind.of(" + i + ") is not " + kind.name());
        }
        Dart.Kind copy = new Dart.Kind(garra.damage(), garra.texture(), 64, 53, 13, 2, 7);
        for (Dart.Kind stray : List.of(copy, new Dart.Kind(garra.damage(), garra.texture(), 64, 0, 0, 1, 1))) {
            helper.assertTrue(NamedEspadaTests.throwsIae(() -> Dart.aimed(level, stray, owner, Vec3.ZERO, Vec3.ZERO, 3.0F)),
                    "a dart was aimed as " + stray + ", not itself in Dart.Kind.ALL");
        }
        for (int[] off : List.of(new int[] {63, 13, 2, 7}, new int[] {53, 58, 2, 7}, new int[] {53, 13, 0, 7})) {
            helper.assertTrue(NamedEspadaTests.throwsIae(() -> new Dart.Kind(garra.damage(), garra.texture(), 64, off[0],
                    off[1], off[2], off[3])), "a dart's face " + off[2] + " by " + off[3] + " at " + off[0] + ", " + off[1]
                    + " was taken");
        }
        for (Dart.Kind kind : Dart.Kind.ALL) {
            Optional<Holder.Reference<DamageType>> type = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolder(kind.damage());
            boolean dragon = kind == Dart.Kind.ICE_DRAGON;
            helper.assertTrue(type.isPresent() && type.get().is(DamageTypeTags.IS_PROJECTILE) != dragon,
                    kind.damage().location() + " did not load, or is no projectile, or the dragon's is one");
            String death = "death.attack." + type.get().value().msgId();
            for (String key : List.of(death, death + ".item", kind.name())) {
                helper.assertTrue(!line(lang, key).isBlank() && !line(lang, key).equals(key),
                        "the lang's line " + key + " is missing, blank or its key");
            }
            helper.assertTrue(0.0F <= kind.u0() && kind.u0() < kind.u1() && kind.u1() <= 1.0F && 0.0F <= kind.v0()
                    && kind.v0() < kind.v1() && kind.v1() <= 1.0F && kind.halfLength() > 0.0F && kind.halfWidth() > 0.0F,
                    kind.name() + "'s face lies off its sheet or has no size");
            helper.assertTrue(kind.texture().getNamespace().equals(BleachMod.MODID), kind.texture() + " is not the mod's");
            int[][] sheet = GrimmjowLookTests.texels(helper, kind.texture().getPath(), kind.sheet(), kind.sheet());
            for (int y = kind.v(); y < kind.v() + kind.along(); y++) {
                for (int x = kind.u(); x < kind.u() + kind.across(); x++) {
                    helper.assertTrue(sheet[y][x] >>> 24 == (dragon ? 176 : 0xFF),
                            kind.texture() + "'s texel " + x + ", " + y + ", of a dart's face, is not opaque");
                }
            }
            Dart dart = Dart.aimed(level, kind, owner, Vec3.ZERO, new Vec3(0.0, 0.0, 1.0), 3.0F);
            helper.assertTrue(dart.kind() == kind && dart.getOwner() == owner && dart.damage() == 3.0F
                            && dart.getName().getContents() instanceof TranslatableContents name
                            && name.getKey().equals(kind.name()) && (kind != garra || sent(dart) == 1),
                    "a dart aimed as " + kind.name() + " is " + dart.kind().name() + ", for " + dart.damage() + ", named "
                            + dart.getName().getContents() + ", sending " + sent(dart) + " values");
        }
        helper.succeed();
    }

    /** How many of this dart's values are not their defaults: those a client is sent as it starts to track it. */
    private static int sent(Dart dart) {
        List<SynchedEntityData.DataValue<?>> values = dart.getEntityData().getNonDefaultValues();
        return values == null ? 0 : values.size();
    }

    /** The lang's line for this key, or nothing if it has none. */
    private static String line(JsonObject lang, String key) {
        return lang.has(key) ? lang.get(key).getAsString() : "";
    }
}
