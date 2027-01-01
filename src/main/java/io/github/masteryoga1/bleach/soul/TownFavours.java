package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.entity.TownFolk.Person;
import io.github.masteryoga1.bleach.fish.FishLand;
import io.github.masteryoga1.bleach.fish.FishPage;
import io.github.masteryoga1.bleach.fish.Fishing;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.world.KarakuraFolk;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * What the people of Karakura Town do for a visitor: Isshin mends them, Yuzu feeds them, Tatsuki and Ryūken train them and
 * their teacher teaches them, and Zennosuke lends them his watch, each once a day; Karin tells them of the dead about, and who of them needs help ({@link TownStories}), Ikumi pays them to carry parcels, and Grandpa Nagi has
 * a rod for whoever wants to fish.
 */
public final class TownFavours {
    /** How far Karin feels a Hollow or a Plus, in blocks. */
    private static final double FEELS = 160.0;
    /** How many lines of gossip there are: {@code screen.bleach.dialogue.karakura.gossip.N}. */
    public static final int GOSSIP = 9;
    /** How often one has to have kept the town safe for Ikumi to pay it double. */
    static final int HERO = 3;
    private static final String SAYS = "message.bleach.karakura.";

    private TownFavours() {
    }

    private static long today(ServerPlayer visitor) {
        return KidoLogic.lessonDay(visitor.level().getGameTime(), visitor.level().getDayTime());
    }

    public static TownRecord record(ServerPlayer visitor) {
        return visitor.getData(SoulAttachments.TOWN);
    }

    /** The name a favour's day is kept by, for one that is had once a day, or null. */
    @Nullable
    private static String daily(Person person, NpcAction action) {
        return switch (action) {
            case TOWN_TREAT, TOWN_MEAL, TOWN_TRAIN, TOWN_CLASS, TOWN_WATCH, TOWN_ROD -> person.key();
            default -> null;
        };
    }

    /** What of this one's favours that visitor has had today, or may not ask for while it carries a parcel. */
    public static List<NpcAction> unready(ServerPlayer visitor, Person person) {
        TownRecord record = record(visitor);
        long day = today(visitor);
        List<NpcAction> unready = new ArrayList<>();
        for (NpcAction action : NpcAction.offeredIn(person.viewFor(SoulLogic.get(visitor)))) {
            String daily = daily(person, action);
            boolean family = action == NpcAction.TOWN_TREAT && TownStories.next(record) == null;
            if (daily != null && !family && record.had(daily, day)
                    || action == NpcAction.TOWN_WATCH && (TownTrouble.active() != null || TownStories.playing(visitor) != null)
                    || action == NpcAction.TOWN_STORY && !TownStories.ready(visitor)
                    || action == NpcAction.TOWN_ERRAND && (!record.parcel().isEmpty() || !errandsLeft(record, day))) {
                unready.add(action);
            }
        }
        return unready;
    }

    private static boolean errandsLeft(TownRecord record, long day) {
        return record.errandsOn(day) < BleachConfig.get(BleachConfig.TOWN_ERRANDS);
    }

    /** What stands under this one's words: a parcel on its way, that there is no more today, or what the town talks about. */
    public static List<Component> notes(ServerPlayer visitor, Person person) {
        List<Component> notes = new ArrayList<>();
        TownRecord record = record(visitor);
        long day = today(visitor);
        String said = "screen.bleach.dialogue.karakura.";
        Person to = parcelFor(record);
        if (person == Person.IKUMI && to != null) {
            notes.add(whither(visitor, to).withStyle(ChatFormatting.AQUA));
        } else if (person == Person.IKUMI && !errandsLeft(record, day)) {
            notes.add(Component.translatable(said + "no_errands").withStyle(ChatFormatting.GRAY));
        } else if (person.viewFor(SoulLogic.get(visitor)) != DialogueView.TOWN && record.had(person.key(), day)
                && !(person == Person.ISSHIN && TownStories.next(record) == null)) {
            notes.add(Component.translatable(said + "tomorrow").withStyle(ChatFormatting.GRAY));
        }
        if (person == Person.IKUMI && record.guarded() >= HERO) {
            notes.add(Component.translatable(said + "hero").withStyle(ChatFormatting.GREEN));
        } else if (person == Person.ZENNOSUKE && record.guarded() > 0) {
            notes.add(Component.translatable(said + "guarded", record.guarded(), record.saved()).withStyle(ChatFormatting.GREEN));
        }
        if (person.viewFor(SoulLogic.get(visitor)) == DialogueView.TOWN_HELPER) {
            Component now = TownStories.line(visitor);
            notes.add(now != null ? now.copy().withStyle(ChatFormatting.AQUA) : TownStories.next(record) == null
                    ? Component.translatable(said + "all_told").withStyle(ChatFormatting.GREEN)
                    : Component.translatable(said + "needed").withStyle(ChatFormatting.YELLOW));
        }
        if (person == Person.NAGI) {
            notes.add(hint(visitor));
        }
        if (person == Person.KEIGO || person == Person.MIZUIRO) {
            notes.add(Component.translatable(said + "gossip." + (1 + visitor.getRandom().nextInt(GOSSIP))));
        }
        return notes;
    }

    /** Whom the parcel is for, or null for none. */
    @Nullable
    private static Person parcelFor(TownRecord record) {
        return Arrays.stream(Person.values()).filter(person -> person.key().equals(record.parcel())).findFirst().orElse(null);
    }

    /** Where that parcel goes: to whom, and where they are now, or that they come back in the morning. */
    private static MutableComponent whither(ServerPlayer visitor, Person to) {
        KarakuraFolk.Post post = KarakuraFolk.post(to, visitor.serverLevel());
        return Component.translatable("screen.bleach.dialogue.karakura.parcel", to.title(),
                Component.translatable("place.bleach.karakura." + (post == null ? "away" : post.place())));
    }

    /** Does what this visitor has pressed, whose view has been looked at. What it has had today it does not get twice. */
    public static void ask(ServerPlayer visitor, Person person, NpcAction action) {
        if (unready(visitor, person).contains(action)) {
            return;
        }
        boolean had = switch (action) {
            case TOWN_TREAT -> treat(visitor);
            case TOWN_MEAL -> feed(visitor);
            case TOWN_TRAIN -> train(visitor, person == Person.RYUKEN ? Stat.REIATSU_CONTROL : Stat.HAKUDA);
            case TOWN_CLASS -> teach(visitor);
            case TOWN_NEWS -> news(visitor);
            case TOWN_ERRAND -> errand(visitor);
            case TOWN_WATCH -> watch(visitor);
            case TOWN_STORY -> story(visitor);
            case TOWN_ROD -> lend(visitor);
            case TOWN_FISH -> book(visitor);
            default -> false;
        };
        String daily = daily(person, action);
        if (had && daily != null) {
            visitor.setData(SoulAttachments.TOWN, record(visitor).withHad(daily, today(visitor)));
            say(visitor, person, "did");
        } else if (action == NpcAction.TOWN_TREAT) {
            say(visitor, person, "well");
        }
    }

    private static void say(ServerPlayer to, Person person, String line, Object... with) {
        to.sendSystemMessage(Component.translatable("chat.type.text", person.title(),
                Component.translatable(SAYS + person.key() + "." + line, with)));
    }

    /** All its health back and nothing bad left on it; not for one who has nothing. */
    private static boolean treat(ServerPlayer visitor) {
        List<MobEffectInstance> bad = visitor.getActiveEffects().stream()
                .filter(effect -> !effect.getEffect().value().isBeneficial()).toList();
        if (visitor.getHealth() >= visitor.getMaxHealth() && bad.isEmpty()) {
            return false;
        }
        bad.forEach(effect -> visitor.removeEffect(effect.getEffect()));
        visitor.setHealth(visitor.getMaxHealth());
        sound(visitor, SoundEvents.PLAYER_LEVELUP, 1.4F);
        return true;
    }

    private static boolean feed(ServerPlayer visitor) {
        visitor.getFoodData().eat(20, 1.0F);
        visitor.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
        sound(visitor, SoundEvents.GENERIC_EAT, 1.0F);
        return true;
    }

    private static boolean train(ServerPlayer visitor, Stat stat) {
        SoulData soul = SoulLogic.get(visitor);
        int xp = BleachConfig.get(BleachConfig.TOWN_LESSON_XP);
        sound(visitor, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F);
        visitor.sendSystemMessage(Component.translatable(SAYS + "trained", stat.displayName(), xp).withStyle(ChatFormatting.GREEN));
        SoulLogic.addStatXp(visitor, soul, stat, xp);
        return true;
    }

    private static boolean teach(ServerPlayer visitor) {
        visitor.giveExperiencePoints(BleachConfig.get(BleachConfig.TOWN_CLASS_XP));
        sound(visitor, SoundEvents.BOOK_PAGE_TURN, 1.0F);
        return true;
    }

    private static void sound(ServerPlayer visitor, SoundEvent sound, float pitch) {
        visitor.level().playSound(null, visitor.blockPosition(), sound, SoundSource.PLAYERS, 0.7F, pitch);
    }

    /** What Karin feels of the dead about: the nearest Hollow, or else the nearest Plus. */
    private static boolean news(ServerPlayer visitor) {
        LivingEntity hollow = nearest(visitor, Hollow.class), plus = hollow == null ? nearest(visitor, PlusSpirit.class) : null;
        LivingEntity felt = hollow != null ? hollow : plus;
        if (felt == null) {
            say(visitor, Person.KARIN, "quiet");
            return true;
        }
        double dx = felt.getX() - visitor.getX(), dz = felt.getZ() - visitor.getZ();
        say(visitor, Person.KARIN, hollow != null ? "hollow" : "plus", Component.translatable(ShinigamiLogic.compassKey(dx, dz)),
                ShinigamiLogic.roundedDistance(Math.sqrt(dx * dx + dz * dz), 10L));
        return true;
    }

    @Nullable
    private static <T extends LivingEntity> T nearest(ServerPlayer visitor, Class<T> kind) {
        return visitor.serverLevel().getEntitiesOfClass(kind, visitor.getBoundingBox().inflate(FEELS), LivingEntity::isAlive).stream()
                .min(Comparator.comparingDouble(visitor::distanceToSqr)).orElse(null);
    }

    /** Zennosuke goes for noodles, and the Hollows come as if they had waited for it. */
    private static boolean watch(ServerPlayer visitor) {
        Component refusal = TownTrouble.refusal(visitor);
        if (refusal != null || TownTrouble.begin(visitor, TownTrouble.FIRST_TICKS) == null) {
            if (refusal != null) {
                visitor.sendSystemMessage(refusal.copy().withStyle(ChatFormatting.GRAY));
            }
            return false;
        }
        return true;
    }

    /** Karin tells of the next who needs help, and the soul is in the middle of it. */
    private static boolean story(ServerPlayer visitor) {
        TownStories.Tale tale = TownStories.next(record(visitor));
        if (tale != null && TownStories.begin(visitor, tale)) {
            say(visitor, Person.KARIN, "story." + tale.key());
        }
        return true;
    }

    // ---- Grandpa Nagi's river ----

    private static boolean lend(ServerPlayer visitor) {
        ItemHandlerHelper.giveItemToPlayer(visitor, ModItems.SPIRIT_ROD.toStack());
        sound(visitor, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.0F);
        return true;
    }

    private static boolean book(ServerPlayer visitor) {
        FishPage.show(visitor, true);
        return true;
    }

    /** One of those it has not caught yet, a king only when all others are, and where and when that one bites; or that there is none left. */
    public static Component hint(ServerPlayer visitor) {
        List<SpiritFish> missing = Arrays.stream(SpiritFish.values()).filter(fish -> Fishing.record(visitor).count(fish) == 0).toList();
        List<SpiritFish> small = missing.stream().filter(fish -> !fish.isKing()).toList();
        if (missing.isEmpty()) {
            return Component.translatable("screen.bleach.dialogue.karakura.nagi.all").withStyle(ChatFormatting.GREEN);
        }
        // Those of his own river first.
        List<SpiritFish> here = small.stream().filter(fish -> fish.land() == FishLand.TOWN).toList();
        SpiritFish fish = Util.getRandom(!here.isEmpty() ? here : !small.isEmpty() ? small : missing, visitor.getRandom());
        return Component.translatable("screen.bleach.dialogue.karakura.nagi.hint", fish.title(), fish.land().title(), fish.when().title()).withStyle(ChatFormatting.AQUA);
    }

    // ---- Ikumi's parcels ----

    /** Gives this visitor a parcel for one of the others who is about now, and whom it can see. */
    private static boolean errand(ServerPlayer visitor) {
        boolean aware = SoulLogic.seesSpirits(visitor);
        List<Person> about = Arrays.stream(Person.values()).filter(person -> person != Person.IKUMI && (aware || !person.spirit())
                && KarakuraFolk.post(person, visitor.serverLevel()) != null).toList();
        if (about.isEmpty()) {
            return false;
        }
        Person to = Util.getRandom(about, visitor.getRandom());
        visitor.setData(SoulAttachments.TOWN, record(visitor).withParcel(to.key()));
        say(visitor, Person.IKUMI, "parcel");
        visitor.sendSystemMessage(whither(visitor, to).withStyle(ChatFormatting.AQUA));
        return true;
    }

    /** Hands over the parcel this visitor carries, if it is for this one, and pays for it. */
    public static void deliver(ServerPlayer visitor, Person person) {
        TownRecord record = record(visitor);
        if (!person.key().equals(record.parcel())) {
            return;
        }
        visitor.setData(SoulAttachments.TOWN, record.withBrought(today(visitor)));
        int pay = BleachConfig.get(BleachConfig.TOWN_ERRAND_PAY) * (record.guarded() >= HERO ? 2 : 1);
        pay(visitor, pay);
        visitor.sendSystemMessage(Component.translatable(SAYS + "brought", person.title(), pay).withStyle(ChatFormatting.GREEN));
        sound(visitor, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F);
    }

    /** Gives this visitor so many emeralds, in stacks that can be. */
    static void pay(ServerPlayer visitor, int emeralds) {
        for (int left = emeralds; left > 0; left -= 64) {
            ItemHandlerHelper.giveItemToPlayer(visitor, new ItemStack(Items.EMERALD, Math.min(left, 64)));
        }
    }

    /** Everything it had and did there, forgotten: for the command. False if there was nothing. */
    public static boolean forget(ServerPlayer visitor) {
        boolean known = !record(visitor).equals(TownRecord.NONE);
        TownStories.leave(visitor);
        visitor.setData(SoulAttachments.TOWN, TownRecord.NONE);
        return known;
    }
}
