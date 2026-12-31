package pl.darkclient.mixin;

import pl.darkclient.DarkClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ReachMixin {
    @Inject(method = "getReachDistance", at = @At("HEAD"), cancellable = true)
    private void darkclient$extendReach(CallbackInfoReturnable<Float> cir) {
        if (DarkClient.reach) cir.setReturnValue((float) DarkClient.reachDistance);
    }
}
