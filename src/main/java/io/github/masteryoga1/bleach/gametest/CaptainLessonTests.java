package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Captain.Person;
import io.github.masteryoga1.bleach.soul.CaptainGame;
import io.github.masteryoga1.bleach.soul.CaptainLesson;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.function.DoubleSupplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a soul learns of each who leads a division by beating it: each does what it says, by its own number, and only once it is learned. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class CaptainLessonTests {
    private CaptainLessonTests() {
    }

    /** A soul, with a golem to strike before it, that faces it or turns its back. */
    private record Field(GameTestHelper helper, Player soul, IronGolem golem) {
        static Field of(GameTestHelper helper) {
            Player soul = RoyalBoutTests.soul(helper, new Vec3(4.5, 2.0, 7.5));
            IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(7.5, 2.0, 7.5));
            golem.setYRot(90.0F);
            return new Field(helper, soul, golem);
        }

        DamageSources sources() {
            return helper.getLevel().damageSources();
        }

        /** A shot from this one. */
        DamageSource shot(LivingEntity from) {
            Marker shot = new Marker(EntityType.MARKER, helper.getLevel());
            shot.setPos(from.getEyePosition());
            return sources().source(DamageTypes.INDIRECT_MAGIC, shot, from);
        }

        /** What this takes of the golem. */
        double deals(DamageSource source) {
            return lost(golem, source, 10.0F);
        }

        /** What this takes of the soul, with this share of its health left. */
        double takes(DamageSource source, float health) {
            soul.setHealth(soul.getMaxHealth() * health);
            return lost(soul, source, 2.0F);
        }

        private static double lost(LivingEntity body, DamageSource source, float harm) {
            body.invulnerableTime = 0;
            float before = body.getHealth();
            body.hurt(source, harm);
            double lost = before - body.getHealth();
            body.setHealth(body.getMaxHealth());
            return lost;
        }

        /** Asserts that this does so many times what it did, once the soul has beaten this one, and what it did again after that is taken back. */
        void teaches(Person person, String what, double times, DoubleSupplier does) {
            SoulData data = SoulLogic.get(soul);
            double before = does.getAsDouble();
            learn(person, true);
            double learned = does.getAsDouble();
            learn(person, false);
            helper.assertTrue(before > 0.0 && Math.abs(learned / before - times) < 0.02, person + ": " + what + " does " + learned / before + " of what it did, not " + times);
            helper.assertTrue(Math.abs(does.getAsDouble() - before) < 1.0E-3 && data.shinigami().captains() == 0, person + ": it stays");
        }

        void learn(Person person, boolean now) {
            SoulData data = SoulLogic.get(soul);
            CaptainGame.setBeaten(data, person, now);
            SoulLogic.applyStatModifiers(soul, data);
        }
    }

    private static double gives(Person person) {
        return CaptainLesson.of(person).gives();
    }

    @GameTest(template = "field", timeoutTicks = 40)
    public static void whatASoulLearnsForItsBlows(GameTestHelper helper) {
        Field field = Field.of(helper);
        Player soul = field.soul();
        DamageSource swing = field.sources().playerAttack(soul), shot = field.shot(soul);
        soul.setHealth(soul.getMaxHealth() * 0.5F);
        field.teaches(Person.HINAMORI, "a shot", 1.0 + gives(Person.HINAMORI), () -> field.deals(shot));
        field.teaches(Person.HINAMORI, "a swing", 1.0, () -> field.deals(swing));
        field.teaches(Person.BYAKUYA, "a swing with half its health", 1.0, () -> field.deals(swing));
        field.teaches(Person.ZARAKI, "a swing with half its health", 1.0 + gives(Person.ZARAKI) * 0.5, () -> field.deals(swing));
        field.teaches(Person.KYORAKU, "a swing to the face", 1.0, () -> field.deals(swing));
        field.golem().setYRot(-90.0F);
        field.teaches(Person.KYORAKU, "a swing from behind", 1.0 + gives(Person.KYORAKU), () -> field.deals(swing));
        soul.setHealth(soul.getMaxHealth());
        field.teaches(Person.BYAKUYA, "a swing, unhurt", 1.0 + gives(Person.BYAKUYA), () -> field.deals(swing));
        field.teaches(Person.ZARAKI, "a swing, unhurt", 1.0, () -> field.deals(swing));
        helper.assertFalse(field.golem().hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "it is slow already");
        field.learn(Person.KIRA, true);
        field.deals(shot);
        helper.assertFalse(field.golem().hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "a shot weighs");
        field.golem().hurt(swing, 10.0F);
        field.golem().removeAllEffects();
        field.golem().hurt(swing, 5.0F);
        helper.assertFalse(field.golem().hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "a swing that came too soon weighs");
        field.deals(swing);
        helper.assertTrue(field.golem().hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "a swing does not weigh");
        field.golem().discard();
        helper.succeed();
    }

    @GameTest(template = "field", timeoutTicks = 40)
    public static void whatASoulLearnsForItself(GameTestHelper helper) {
        Field field = Field.of(helper);
        Player soul = field.soul();
        IronGolem golem = field.golem();
        DamageSource fist = field.sources().mobAttack(golem), shot = field.shot(golem);
        field.teaches(Person.YAMAMOTO, "fire", 1.0 - gives(Person.YAMAMOTO), () -> field.takes(field.sources().inFire(), 1.0F));
        field.teaches(Person.YAMAMOTO, "a fist", 1.0, () -> field.takes(fist, 1.0F));
        field.teaches(Person.MAYURI, "poison", 1.0 - gives(Person.MAYURI), () -> field.takes(field.sources().magic(), 1.0F));
        field.teaches(Person.MAYURI, "withering", 1.0 - gives(Person.MAYURI), () -> field.takes(field.sources().wither(), 1.0F));
        field.teaches(Person.UKITAKE, "a shot", 1.0 - gives(Person.UKITAKE), () -> field.takes(shot, 1.0F));
        field.teaches(Person.UKITAKE, "a fist", 1.0, () -> field.takes(fist, 1.0F));
        field.teaches(Person.HISAGI, "a fist, unhurt", 1.0, () -> field.takes(fist, 1.0F));
        field.teaches(Person.HISAGI, "a fist, nearly beaten", 1.0 - gives(Person.HISAGI), () -> field.takes(fist, 0.3F));
        field.teaches(Person.UNOHANA, "healing", 1.0 + gives(Person.UNOHANA), () -> {
            soul.setHealth(4.0F);
            soul.heal(4.0F);
            return soul.getHealth() - 4.0F;
        });
        field.teaches(Person.SOI_FON, "its pace", 1.0 + gives(Person.SOI_FON) * soul.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) / soul.getAttributeValue(Attributes.MOVEMENT_SPEED),
                () -> soul.getAttributeValue(Attributes.MOVEMENT_SPEED));
        field.teaches(Person.KOMAMURA, "its stance", 1.0 + gives(Person.KOMAMURA), () -> 1.0 + soul.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        field.teaches(Person.HITSUGAYA, "its reiryoku", 1.0 + gives(Person.HITSUGAYA), () -> SoulLogic.regenPerTick(SoulLogic.get(soul), false));
        golem.discard();
        helper.succeed();
    }
}
