package gay.ehuh.api.mixin;

import gay.ehuh.api.window.GameTitle;
import gay.ehuh.api.window.GameWindow;
import net.minecraft.client.util.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public class EhWindowMixin {
    @Inject(method = "setTitle", at = @At("HEAD"), cancellable = true)
    private void eh$keepTitle(String title, CallbackInfo ci) {
        GameWindow.applyPending();
        String wanted = GameTitle.getCurrent();
        if (wanted != null && !wanted.isEmpty()) {
            if (!wanted.equals(title)) {
                GameWindow.applyTitle(wanted);
            }
            ci.cancel();
        }
    }
}