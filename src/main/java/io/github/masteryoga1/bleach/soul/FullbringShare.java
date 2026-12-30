package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * The shares of Xcution's Fullbrings. A Fullbring can be handed on in shares, as Ginjō handed out Ichigo's to his gang: whoever beats one of them in Yukio's game has a share of that one's, to call on while its own Fullbring is
 * drawn out ({@link ShareEvents}).
 */
public enum FullbringShare implements StringRepresentable {
    /** Giriko's: a contract with time, on a foe. */
    TIME_TELLS_NO_LIES("time_tells_no_lies", Person.GIRIKO, "G", FullbringKind.KEEPSAKE, 0xD9A441, BleachConfig.SHARE_TIME),
    /** Riruka's: a foe as small as a doll. */
    DOLLHOUSE("dollhouse", Person.RIRUKA, "R", FullbringKind.KEEPSAKE, 0xFF7FB6, BleachConfig.SHARE_DOLLHOUSE),
    /** Jackie's: a leap, and a stomp. */
    DIRTY_BOOTS("dirty_boots", Person.JACKIE, "J", FullbringKind.FOOTWEAR, 0x9A6B3C, BleachConfig.SHARE_BOOTS),
    /** Yukio's: invaders that take blows for their player. */
    INVADERS_MUST_DIE("invaders_must_die", Person.YUKIO, "Y", FullbringKind.KEEPSAKE, 0x5CF29A, BleachConfig.SHARE_INVADERS),
    /** Moe's: a punch as good as three reels say. */
    JACKPOT_KNUCKLE("jackpot_knuckle", Person.MOE, "M", FullbringKind.WEAPON, 0xF2C14E, BleachConfig.SHARE_JACKPOT),
    /** Tsukishima's: a cut, and a foe that was a friend all along. */
    BOOK_OF_THE_END("book_of_the_end", Person.TSUKISHIMA, "T", FullbringKind.WEAPON, 0x8FE0A8, BleachConfig.SHARE_BOOK),
    /** Ginjō's: a great sword, for one swing, and the wave that goes on from it. */
    CROSS_OF_SCAFFOLD("cross_of_scaffold", Person.GINJO, "+", FullbringKind.WEAPON, 0xD8E27A, BleachConfig.SHARE_CROSS);

    private final String name, mark;
    private final Person person;
    private final FullbringKind kind;
    private final int colour;
    private final BleachConfig.AspectNumbers numbers;

    FullbringShare(String name, Person person, String mark, FullbringKind kind, int colour, BleachConfig.AspectNumbers numbers) {
        this.name = name;
        this.person = person;
        this.mark = mark;
        this.kind = kind;
        this.colour = colour;
        this.numbers = numbers;
    }

    /** The share this one of Xcution gives. */
    public static Optional<FullbringShare> of(Person person) {
        return Arrays.stream(values()).filter(share -> share.person == person).findFirst();
    }

    /** Whose it is. */
    public Person person() {
        return person;
    }

    /** What stands for it beside the gauge. */
    public String mark() {
        return mark;
    }

    /** The kind of object it goes best with: such as its owner's own. */
    public FullbringKind kind() {
        return kind;
    }

    public int colour() {
        return colour;
    }

    /** The share of maximum reiryoku a call costs. */
    public double cost() {
        return BleachConfig.get(numbers.cost());
    }

    /** How long it rests after that, in ticks, while it is still new to its bearer. */
    public int rest() {
        return BleachConfig.get(numbers.restSeconds()) * 20;
    }

    /** What it does, of its bearer's strength ({@link ShareLogic#harm}); in Complete Fullbring, if {@code full}. */
    public double share(boolean full) {
        return BleachConfig.get(full ? numbers.fullShare() : numbers.share());
    }

    /** Such as "Dirty Boots". */
    public Component displayName() {
        return Component.translatable("share.bleach." + name);
    }

    /** What it does, for one who is new to it. */
    public Component does() {
        return Component.translatable("share.bleach." + name + ".does");
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
