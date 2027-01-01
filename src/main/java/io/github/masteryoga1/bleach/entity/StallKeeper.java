package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.festival.FestivalStalls;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** Somebody of the town who keeps a stall of the festival, or beats its drum, in the coat of those who do. Gone with the festival. */
public final class StallKeeper extends Bystander implements TownLook.Wearer {
    private static final EntityDataAccessor<Byte> LOOK = SynchedEntityData.defineId(StallKeeper.class, EntityDataSerializers.BYTE);

    public StallKeeper(EntityType<? extends StallKeeper> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOOK, (byte) TownLook.HAPPI_MAN.ordinal());
    }

    @Override
    public TownLook look() {
        return TownLook.of(entityData.get(LOOK));
    }

    public void setLook(TownLook look) {
        entityData.set(LOOK, (byte) look.ordinal());
        getAttribute(Attributes.SCALE).setBaseValue(look.size());
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.bleach.karakura." + look().key());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 20 == 0 && level() instanceof ServerLevel here && !Festival.on(here)) {
            discard();
        }
    }

    /** A word with them is a hand on their stall. */
    @Override
    public void asked(ServerPlayer visitor) {
        level().getEntitiesOfClass(FestivalProp.class, getBoundingBox().inflate(1.5), prop -> prop.thing().solid()).stream().findFirst()
                .ifPresent(stall -> FestivalStalls.use(visitor, stall));
    }
}
