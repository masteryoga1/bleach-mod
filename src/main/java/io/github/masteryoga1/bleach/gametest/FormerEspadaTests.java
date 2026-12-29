package io.github.masteryoga1.bleach.gametest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Cirucci;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Ggio;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of all who held a seat once, whoever they are: what they share, each by its own class's row and arts. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FormerEspadaTests extends NamedEspadaSupport {
    private FormerEspadaTests() {
    }

    /** Not Orihime's wardens nor Wonderweiss, who never held one: {@link FraccionTests} has them. */
    static List<EspadaKeeper> formers() {
        return EspadaKeeper.kept().stream().filter(keeper -> !EspadaKeeper.all().contains(keeper)
                && !ModEntities.fraccion().contains(keeper.type())).toList();
    }

    /** One of its arts, as the goal its body runs. */
    static FormerEspada.ArtGoal goal(FormerEspada body, FormerEspada.Art art) {
        return body.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(goal -> goal instanceof FormerEspada.ArtGoal its && its.art() == art)
                .map(FormerEspada.ArtGoal.class::cast).findFirst().orElseThrow();
    }

    /**
     * Does this once the field ticks its creatures,: till then a creature set down in it is
     * in a hidden section, which no blow finds.
     */
    static void onShownField(GameTestHelper helper, Runnable test) {
        Vec3 middle = helper.absoluteVec(new Vec3(8.0, 2.0, 8.0));
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper,
                HollowBaitTests.allTicking(helper.getLevel(), middle, 7.0), "the field does not tick creatures"))
                .thenExecute(test);
    }

    /** Has it fight this foe, as what it hunts and what last struck it. */
    static void foe(FormerEspada body, LivingEntity foe) {
        body.setTarget(foe);
        body.setLastHurtByMob(foe);
    }

    /** One with its goals, still, in the form this art is of. */
    static FormerEspada ready(GameTestHelper helper, EntityType<? extends NamedEspada> type, FormerEspada.Art art) {
        FormerEspada body = (FormerEspada) espadaWithGoals(helper, type, 8, 2, 2);
        body.setOnGround(true); // Still, it never learns that it stands.
        if (!art.sealed()) {
            body.release(0);
        }
        if (art == Cirucci.GLADIADOR) {
            ((Cirucci) body).shed();
        }
        if (art == Ggio.MORDISCO) {
            body.setState(Ggio.SABLE);
        }
        return body;
    }

    /** Test F1. Each has all that is drawn, said and read of it, a table of arts it may strike with, and no row of a seat. */
    @GameTest(template = "field")
    public static void eachIsWholeAndHoldsNoSeat(GameTestHelper helper) {
        String lang = new String(BankaiFormTests.asset(helper, "lang/en_us.json"), StandardCharsets.UTF_8);
        String blades = new String(BankaiFormTests.asset(helper, "models/item/arrancar_blade.json"), StandardCharsets.UTF_8);
        for (EspadaKeeper keeper : formers()) {
            FormerEspada body = (FormerEspada) espada(helper, keeper.type(), 8, 2, 8);
            String id = keeper.id();
            helper.assertTrue(keeper.seat() == 0 && !body.isLeader() && body.rank().kind() != ArrancarRank.Kind.NUMERO
                            && NamedEspada.rows().stream().noneMatch(row -> row.look() == body.look()),
                    id + " holds " + body.rank() + ", leads, or has a row of the ten");
            for (String path : List.of(body.look().uniform().texture(false).getPath(),
                    body.look().releasedUniform().texture(true).getPath(), "textures/entity/" + id + ".png",
                    "textures/entity/" + id + "_look.png", "textures/item/" + body.look().blade() + ".png")) {
                BankaiFormTests.asset(helper, path);
            }
            helper.assertTrue(blades.contains("{\"custom_model_data\": " + body.look().bladeModel()
                    + "}, \"model\": \"bleach:item/" + body.look().blade() + "\""), id + "'s blade has no model");
            String blade = "arrancar_blade.bleach." + body.look().blade();
            for (String key : List.of("entity.bleach." + id, "bossbar.bleach." + id, "bossbar.bleach." + id + ".released",
                    body.line("challenge"), body.line("taunt"), body.line("fall"), blade, blade + ".command",
                    "advancements.bleach." + id + ".title", "advancements.bleach." + id + ".description")) {
                helper.assertTrue(lang.contains("\"" + key + "\": "), "the lang has no " + key);
            }
            for (FormerEspada.Art art : body.arts()) {
                helper.assertTrue((art.sealed() || art.released()) && art.tell() > FormerEspada.LOCK_TICKS && art.lasts() > 0
                        && art.near() < art.far(), id + "'s " + art + " can never strike, or is told too late to step from");
            }
            body.discard();
        }
        helper.succeed();
    }

    /**
     * Test F2. Each releases at half its health, falls at a tenth, is away the days its own key sets, and earns whoever
     * struck it its advancement; but the Arrancar of the line who felled it wins no seat.
     */
    @GameTest(template = "field", batch = "former_espada")
    public static void eachFallsAndGivesNoSeat(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        long now = BossLedger.now(server);
        List<UUID> souls = new ArrayList<>();
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            formers().forEach(keeper -> BossLedger.get(server).reset(keeper.id()));
            souls.forEach(ArrancarRoster.get(server)::remove);
            sweep(helper, made.toArray(new Entity[0]));
        });
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        striker.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR,
                ArrancarRank.espadaMinMaxReiryoku() + 100.0F));
        souls.add(striker.getUUID());
        for (EspadaKeeper keeper : formers()) {
            BossLedger.get(server).reset(keeper.id());
            NamedEspada body = keptBody(helper, made, keeper.type(), keeper.id(), 8, 8);
            helper.assertTrue(EspadaKeeper.keeping(body) == keeper && Math.abs(body.floor() - body.getMaxHealth() * 0.5F) < 0.01F,
                    keeper.id() + " is not the body kept, or releases at " + body.floor());
            helper.assertTrue(fell(body, striker.damageSources().playerAttack(striker)) && body.isBeaten()
                            && DangaiTests.earned(striker, keeper.id())
                            && BossLedger.get(server).waitLeft(keeper.id(), now) == keeper.returnDays() * BossLedger.TICKS_PER_DAY,
                    keeper.id() + " is not beaten, has given no advancement, or is away "
                            + BossLedger.get(server).waitLeft(keeper.id(), now) + " ticks");
            helper.assertTrue(ArrancarRoster.get(server).holder(body.rank().seat(), now) == null,
                    keeper.id() + "'s seat went to " + ArrancarRoster.get(server).holder(body.rank().seat(), now));
            body.discard();
        }
        helper.succeed();
    }

    /** Test F3. Each art, begun at a foe near by, harms it as it strikes and not while it is told, and is over then. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void eachArtIsToldThenStrikes(GameTestHelper helper) {
        onShownField(helper, () -> toldThenStrikes(helper, formers().stream().map(EspadaKeeper::type).toList()));
    }

    /** Test F3's, for each art of each of these. */
    static void toldThenStrikes(GameTestHelper helper, List<? extends EntityType<? extends NamedEspada>> types) {
        for (EntityType<? extends NamedEspada> type : types) {
            for (FormerEspada.Art art : ((FormerEspada) type.create(helper.getLevel())).arts()) {
                FormerEspada body = ready(helper, type, art);
                LivingEntity foe = MenosTests.husk(helper, 8, 4);
                HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, Math.max(art.near() + 0.1, 2.0));
                foe.setOnGround(true);
                foe(body, foe);
                FormerEspada.ArtGoal goal = goal(body, art);
                String its = EntityType.getKey(type).getPath() + "'s " + art.name();
                helper.assertTrue(goal.canUse(), its + " may not begin at a foe " + body.distanceTo(foe) + " off");
                goal.start();
                helper.assertTrue(body.art() == art && body.windingUp() && !body.striking(), its + " is not shown as told");
                for (int i = 1; i < art.tell(); i++) {
                    goal.tick();
                }
                helper.assertTrue(foe.getHealth() == foe.getMaxHealth() && goal.canContinueToUse(), its + " struck as it was told");
                int left = art.lasts();
                do {
                    goal.tick();
                } while (--left > 0);
                helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), its + " harms no foe that stands before it");
                goal.tick();
                helper.assertTrue(!goal.canContinueToUse() && body.art() == null, its + " is not over");
                foe.discard();
                body.discard();
            }
        }
        helper.succeed();
    }
}
