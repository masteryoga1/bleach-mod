package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

/**
 * Any spirit of a person's shape drawn out, one type for all whose files name it: Senbonzakura's masked warrior in full
 * armour, and Sode no Shirayuki's woman of the snow in her white kimono. It holds its own zanpakutō sealed, a plain sword,
 * and its bar bears its own name. That of a sword of a player's own making is the player itself, all in its power's colour. Which
 * spirit it is, a client, which knows no spirits, reads from that sword, and draws it
 * in the skin of that name (see the client's renderer).
 */
public class PersonSpirit extends MaterialisedSpirit {
    public PersonSpirit(EntityType<? extends PersonSpirit> type, Level level) {
        super(type, level);
    }

    @Override
    public void setUp(Player wielder, ResourceLocation spiritId, ZanpakutoSpirit spirit) {
        super.setUp(wielder, spiritId, spirit);
        bar().rename(spirit.name());
    }

    /** Its zanpakutō as it is sealed, bound to no one, and adding nothing to its blow, which its wielder sets. */
    @Override
    protected ItemStack held(ZanpakutoSpirit spirit) {
        ItemStack blade = new ItemStack(ModItems.ASAUCHI.get());
        ZanpakutoItem.applyForm(blade, spirit.sealed());
        if (spirit.ability() == ZanpakutoSpirit.Ability.DESIGNED) {
            OwnSwords.design(level(), spiritId()).ifPresent(own -> ZanpakutoItem.look(blade, spirit, own.colours()));
        }
        blade.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        blade.set(ModComponents.ZANPAKUTO_BLADE.get(), new ZanpakutoBlade(Optional.empty(), "",
                Optional.ofNullable(spiritId()), ZanpakutoStage.SEALED, false, spirit.colour()));
        return blade;
    }

    /** The spirit it is, by the sword in its hand, on the server and on every client; none for one summoned bare. */
    public Optional<ResourceLocation> shown() {
        return ZanpakutoItem.blade(getMainHandItem()).spirit();
    }
}
