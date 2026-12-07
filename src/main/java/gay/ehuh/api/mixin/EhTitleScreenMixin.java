package gay.ehuh.api.mixin;

import gay.ehuh.api.cubemap.CubemapApi;
import gay.ehuh.api.panorama.PanoramaApi;
import gay.ehuh.api.panorama.PanoramaContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public class EhTitleScreenMixin {
    @Inject(method = "init", at = @At("HEAD"))
    private void eh$ensurePanoramaFaces(CallbackInfo ci) {
        Identifier panoramaId = PanoramaApi.resolve(new PanoramaContext());
        if (panoramaId == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        for (Identifier face : CubemapApi.faceIds(panoramaId)) {
            client.getTextureManager().getTexture(face);
        }
    }
}