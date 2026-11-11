package vazkii.psi.mixins;

import net.minecraft.network.NetHandlerPlayServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(NetHandlerPlayServer.class)
public interface NetHandlerPlayServerAccessor {

    @Accessor("floatingTickCount")
    int psi$getFloatingTickCount();

    @Accessor("floatingTickCount")
    void psi$setFloatingTickCount(int value);
}
