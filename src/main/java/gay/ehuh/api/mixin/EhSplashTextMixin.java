package gay.ehuh.api.mixin;

import gay.ehuh.api.splash.SplashText;
import net.minecraft.client.gui.screen.SplashTextRenderer;
import net.minecraft.client.resource.SplashTextResourceSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SplashTextResourceSupplier.class)
public abstract class EhSplashTextMixin {
    @Inject(method = {"get", "getSplash"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void ehApi$replaceSplash(CallbackInfoReturnable<SplashTextRenderer> cir) {
        try {
            net.minecraft.text.Text pick = SplashText.pick();
            if (pick != null) {
                //? if >=1.21.11 {
                /*cir.setReturnValue(new SplashTextRenderer(pick));
                *///?} else {
                cir.setReturnValue(new SplashTextRenderer(pick.getString()));
                //?}
            }
        } catch (Throwable ignored) {
            // never break the title screen
        }
    }
}