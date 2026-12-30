package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import io.github.masteryoga1.bleach.quincy.BloodlineChoice;
import io.github.masteryoga1.bleach.registry.ModComponents;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The rules of Fullbring: who is born with it, and the bond with a cherished object that awakens it.
 * A Fullbringer is a living Human whose mother survived a Hollow before they were born, so they carry
 * traces of Hollow power; the trait is settled once, by the same question as Quincy blood. Its progress
 * is kept in {@link FullbringProgress}.
 */
public final class FullbringLogic {
    /** The tier of a Fullbringer whose Fullbring has awakened. */
    public static final int AWAKENED = 1;
    /** The tier of Complete Fullbring, the highest. */
    public static final int COMPLETE = 2;

    /** Where a cherished object can be, in the order they are looked at. */
    private static final List<EquipmentSlot> BOND_SLOTS =
            List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET);

    private FullbringLogic() {
    }

    /** Whether this soul was born with the Fullbring trait. A soul given Fullbring power by command counts too. */
    public static boolean isBorn(SoulData data) {
        return data.fullbring().born() || data.tier(PowerPath.FULLBRING) > 0;
    }

    /**
     * The soul's Fullbring tier: 0 before it awakens, {@link #AWAKENED} once a bond is whole, {@link #COMPLETE} once
     * mastered.
     */
    public static int tier(SoulData data) {
        return data.tier(PowerPath.FULLBRING);
    }

    /** Whether the soul's Fullbring has awakened. */
    public static boolean isAwakened(SoulData data) {
        return tier(data) > 0;
    }

    /** Whether the soul has reached Complete Fullbring. */
    public static boolean isComplete(SoulData data) {
        return tier(data) >= COMPLETE;
    }

    /** The mastery a Fullbringer needs for Complete Fullbring. */
    public static int completeMastery() {
        return BleachConfig.get(BleachConfig.FULLBRING_COMPLETE_MASTERY);
    }

    /** Whether this soul can bond with an object now: it was born a Fullbringer and lives in its own body. */
    public static boolean canBond(SoulData data) {
        return isBorn(data) && inOwnBody(data);
    }

    /** The bond on this stack, if it has one. */
    public static Optional<FullbringBond> bond(ItemStack stack) {
        return Optional.ofNullable(stack.get(ModComponents.FULLBRING_BOND.get()));
    }

    /** Whether this bond is with the object the soul cherishes now, the one whose bond was last made whole. */
    public static boolean isCherished(SoulData data, FullbringBond bond) {
        return data.fullbring().cherished().filter(bond.id()::equals).isPresent();
    }

    /** The minutes an object must be held or worn before its bond is whole. */
    public static int bondMinutes() {
        return BleachConfig.get(BleachConfig.FULLBRING_BOND_MINUTES);
    }

    /**
     * The minutes a bond the soul does not cherish counts as grown. Once the Fullbring has awakened, a whole one was
     * given up for another object, so it counts as none and must grow again from the start; before that, nothing has
     * been given up, and a bond kept whole (by a soul set back, or a shorter bond time) awakens it a minute later. After
     * it, a half-grown bond that a shorter bond time leaves whole counts as given up too.
     */
    public static int grown(SoulData data, FullbringBond bond) {
        return isAwakened(data) && bond.minutes() >= bondMinutes() ? 0 : bond.minutes();
    }

    /**
     * Whether a player may bond with this stack in this slot: one single object, of a kind that counts there, and
     * not bonded to someone else.
     */
    public static boolean canHold(ItemStack stack, EquipmentSlot slot, UUID player) {
        if (stack.isEmpty() || stack.getCount() != 1) {
            return false;
        }
        Optional<FullbringKind> kind = FullbringKind.of(stack);
        if (kind.isEmpty() || !kind.get().countsIn(slot)) {
            return false;
        }
        return bond(stack).map(bond -> bond.ownedBy(player)).orElse(true);
    }

    /**
     * The object whose bond grows this minute, of those held or worn: the cherished one if it is there, else the
     * one held longest (see {@link #grown}), the main hand first on a tie, then the off hand, then the feet.
     *
     * @return the stack, or {@link ItemStack#EMPTY} if nothing held or worn can bond
     */
    public static ItemStack pick(Player player, SoulData data) {
        ItemStack best = ItemStack.EMPTY;
        int bestMinutes = -1;
        for (EquipmentSlot slot : BOND_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!canHold(stack, slot, player.getUUID())) {
                continue;
            }
            Optional<FullbringBond> bond = bond(stack);
            if (bond.isPresent() && isCherished(data, bond.get())) {
                return stack;
            }
            int minutes = bond.map(held -> grown(data, held)).orElse(0);
            if (minutes > bestMinutes) {
                best = stack;
                bestMinutes = minutes;
            }
        }
        return best;
    }

    /** Whether the soul can release its Fullbring now: awakened and not taken from it, living in its own body, and not held by its Hollow. */
    public static boolean canRelease(SoulData data) {
        return isAwakened(data) && inOwnBody(data) && !VisoredLogic.takenOver(data) && !data.robbed;
    }

    /** Whether it has won its Complete Fullbring back from Ginjō, stronger than it was. */
    public static boolean isRegained(SoulData data) {
        return isComplete(data) && data.fullbring().regained();
    }

    /** Whether this is a living soul in the body it was born with: a Fullbring answers from nowhere else. */
    private static boolean inOwnBody(SoulData data) {
        return data.state() == SoulState.HUMAN && !data.isSpirit();
    }

    /**
     * The cherished object where it counts now, held or worn: the one a release draws out.
     *
     * @return the stack, or {@link ItemStack#EMPTY} if the cherished object is not held or worn where its kind counts
     */
    public static ItemStack atHand(Player player, SoulData data) {
        for (EquipmentSlot slot : BOND_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (canHold(stack, slot, player.getUUID())
                    && bond(stack).filter(bond -> isCherished(data, bond)).isPresent()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Whether this soul's Fullbring is drawn out now: it may release, and the cherished object at hand is released. */
    public static boolean isDrawnOut(Player player, SoulData data) {
        return canRelease(data) && isReleased(atHand(player, data));
    }

    /** Whether this stack's soul is drawn out now. */
    public static boolean isReleased(ItemStack stack) {
        return bond(stack).map(FullbringBond::released).orElse(false);
    }

    /**
     * The kind of object this player has drawn out in Complete Fullbring, which its look goes by; empty with none at
     * hand. The same on the server and on every client, as it reads only the stacks held and worn and the player's own
     * id: so the look needs no payload, and is gone with the gifts the moment the object is set aside.
     */
    public static Optional<FullbringKind> completeLook(Player player) {
        for (EquipmentSlot slot : BOND_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (bond(stack).map(FullbringBond::complete).orElse(false) && canHold(stack, slot, player.getUUID())) {
                return FullbringKind.of(stack);
            }
        }
        return Optional.empty();
    }

    /** Reiryoku a release costs up front: a share of the soul's maximum. */
    public static float releaseCost(SoulData data) {
        return (float) (data.maxReiryoku() * BleachConfig.get(BleachConfig.FULLBRING_RELEASE_COST));
    }

    /** Reiryoku a released Fullbring drains each tick: a share of the soul's maximum each second. */
    public static float releaseDrainPerTick(SoulData data) {
        return (float) (data.maxReiryoku() * BleachConfig.get(BleachConfig.FULLBRING_RELEASE_DRAIN) / 20.0
                * (isRegained(data) ? BleachConfig.get(BleachConfig.FULLBRING_REGAINED_DRAIN) : 1.0));
    }

    /** How much stronger a released object's gifts are for this soul: more in Complete Fullbring, and again in one won back. */
    public static double giftFactor(SoulData data) {
        return !isComplete(data) ? 1.0 : BleachConfig.get(BleachConfig.FULLBRING_COMPLETE_GIFT_FACTOR)
                * (isRegained(data) ? BleachConfig.get(BleachConfig.FULLBRING_REGAINED_GIFT_FACTOR) : 1.0);
    }

    /**
     * Whether an answer to the bloodline question brings the Fullbring trait: always for a survivor's child,
     * never for one who answered Human or Quincy, and now and then when fate decides, whatever blood it gave, as
     * Ichigo's mother was a Quincy who survived a Hollow.
     */
    public static boolean rollBorn(BloodlineChoice choice, RandomSource random) {
        return switch (choice) {
            case SURVIVOR -> true;
            case FATE -> random.nextDouble() < BleachConfig.get(BleachConfig.FULLBRING_BIRTH_CHANCE);
            case HUMAN, QUINCY -> false;
        };
    }

    /**
     * Settles a soul given a Fullbring tier by command before it was asked: it was born a Fullbringer, and
     * nobody asks it about its birth.
     *
     * @return true if it changed anything
     */
    public static boolean settleOldSave(SoulData data) {
        if (data.quincy().decided() || data.tier(PowerPath.FULLBRING) <= 0) {
            return false;
        }
        data.setFullbring(data.fullbring().withBorn(true));
        data.setQuincy(data.quincy().withDecided(true));
        return true;
    }
}
