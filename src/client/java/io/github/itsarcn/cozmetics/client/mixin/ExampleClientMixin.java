package io.github.itsarcn.cozmetics.client.mixin;

//? if >=26.1 {
/*import net.minecraft.client.Minecraft;*/
//?} else {
import net.minecraft.client.MinecraftClient;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.1 {
/*@Mixin(Minecraft.class)*/
//?} else {
@Mixin(MinecraftClient.class)
//?}
public class ExampleClientMixin {
	@Inject(at = @At("HEAD"), method = "run")
	private void init(CallbackInfo info) {
		// This code is injected into the start of Minecraft.run()V / MinecraftClient.run()V
	}
}