package skyburst.mixin;

import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skyburst.SkyBurst;

@Mixin(Hud.class)
abstract class ActionBar {
    @Inject(method="setOverlayMessage",at=@At("RETURN"))
    private void skyburst$observe(Component text,boolean animate,CallbackInfo info){
        SkyBurst.observe(text);
    }
}
