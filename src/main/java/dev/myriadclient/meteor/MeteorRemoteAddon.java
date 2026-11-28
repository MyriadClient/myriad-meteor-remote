package dev.myriadclient.meteor;

import dev.myriadclient.api.addon.AddonContext;
import dev.myriadclient.api.addon.MyriadAddon;
import dev.myriadclient.api.event.events.TickEvent;
import dev.myriadclient.api.module.Tag;
import dev.myriadclient.api.setting.SettingColor;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Puts every Meteor Client module in Myriad's menu: Meteor's own and every Meteor addon's. Each becomes a Myriad module
 * with the same on/off state, its settings as Myriad settings, and its keybind; friends are kept the same in both.
 * Meteor stays the owner of all of it (its config, profiles and key handling): Myriad is a second front end for it.
 *
 * <p>Meteor finishes starting at the end of the game's own start (its saved settings are read last), and Meteor addons
 * add their modules on their own schedule, so the bridge waits for Meteor and then picks up modules as they appear.
 *
 * <p>This class is the only one that runs without Meteor installed: everything that touches Meteor's classes is in
 * {@link MeteorBridge}, loaded only once Meteor is known to be there and ready.
 */
public final class MeteorRemoteAddon implements MyriadAddon {
	/** How long to wait for Meteor to be ready before saying so, in ticks (a minute). */
	private static final int PATIENCE = 20 * 60;

	private static Tag fallback;
	private static boolean meteorThere;

	private AddonContext ctx;
	private MeteorBridge bridge;
	private int waited;

	/** The tag for Meteor modules in a category none of Myriad's shared tags fits (an addon's own category). */
	static Tag fallbackTag() {
		return fallback;
	}

	@Override
	public void registerTags(AddonContext ctx) {
		fallback = ctx.registerTag("Meteor", "", SettingColor.role(SettingColor.Mode.SECONDARY));
	}

	@Override
	public void initialize(AddonContext ctx) {
		this.ctx = ctx;
	}

	@Override
	public void postInitialize(AddonContext ctx) {
		if (!FabricLoader.getInstance().isModLoaded("meteor-client")) {
			ctx.logger().info("Meteor Client isn't installed: nothing to bridge");
			return;
		}
		meteorThere = true;
		ctx.registerCommand(new MeteorCommands.Meteor());
		ctx.events().listen(TickEvent.Pre.class, e -> tick());
	}

	/**
	 * For the chat screen: runs typed chat as a Myriad command when both clients would take it and it's Myriad's (or
	 * nobody's), returning true; false leaves it to go on as usual (Meteor's commands, plain chat).
	 */
	public static boolean routeChat(String typed) {
		return meteorThere && MeteorCommands.route(typed);
	}

	private void tick() {
		if (bridge == null) {
			if (!MeteorBridge.ready()) {
				if (++waited == PATIENCE) ctx.logger().warn("Meteor Client is installed but hasn't finished starting after a minute; still waiting");
				return;
			}
			bridge = new MeteorBridge(ctx);
		}
		bridge.tick();
	}
}
