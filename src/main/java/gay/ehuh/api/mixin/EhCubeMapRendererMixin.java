package gay.ehuh.api.mixin;

//? if <1.21.6 {
import gay.ehuh.api.cubemap.CubemapApi;
import gay.ehuh.api.panorama.PanoramaApi;
import gay.ehuh.api.panorama.PanoramaContext;
import net.minecraft.client.gui.CubeMapRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CubeMapRenderer.class)
public class EhCubeMapRendererMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void eh$replaceFaces(Identifier original, CallbackInfo ci) {
        Identifier base = PanoramaApi.resolve(new PanoramaContext());
        if (base == null) return;
        ((EhCubeMapRendererAccessor) ((Object) this)).eh$setFaces(CubemapApi.faceIds(base));
    }
}
//?} else {

/*import org.spongepowered.asm.mixin.Mixin;

@Mixin(net.minecraft.client.gui.CubeMapRenderer.class)
public class EhCubeMapRendererMixin {}*/
//?}