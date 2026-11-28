package dev.myriadclient.meteor.mixin;

import dev.myriadclient.meteor.MeteorRemoteAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Typed chat commands go to the client that has them. Meteor and Myriad both take "." by default, and Meteor's hook
 * would otherwise take every one of them, Myriad's commands included (see {@link MeteorRemoteAddon#routeChat}).
 */
@Mixin(ChatScreen.class)
abstract class ChatScreenMixin {
	@Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
	private void myriadMeteorRemote$route(String message, boolean addToRecentChat, CallbackInfo ci) {
		String typed = message.strip();
		if (!MeteorRemoteAddon.routeChat(typed)) return;
		if (addToRecentChat) Minecraft.getInstance().gui.hud.getChat().addRecentChat(typed);
		ci.cancel();
	}
}
