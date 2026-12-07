package gay.ehuh.api.mixin;

import gay.ehuh.api.crash.CrashLines;
import net.minecraft.util.crash.CrashReport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrashReport.class)
public abstract class EhCrashLoreMixin {
    @Inject(method = "generateWittyComment", at = @At("HEAD"), cancellable = true, require = 0)
    private static void ehApi$replaceWittyComment(CallbackInfoReturnable<String> cir) {
        try {
            String pick = CrashLines.pick();
            if (pick != null && !pick.isBlank()) {
                cir.setReturnValue(pick);
            }
        } catch (Throwable ignored) {
            // never make crash reporting worse
        }
    }
}