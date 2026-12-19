package io.github.itsarcn.cozmetics.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public class ExampleMixin {
	//? if >=26.1 {
	/*@Inject(at = @At("HEAD"), method = "loadLevel")*/
	//?} else {
	@Inject(at = @At("HEAD"), method = "loadWorld")
	//?}
	private void init(CallbackInfo info) {
		// This code is injected into the start of MinecraftServer.loadWorld()V / loadLevel()V
	}
}