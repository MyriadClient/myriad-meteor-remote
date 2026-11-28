package dev.myriadclient.meteor;

import dev.myriadclient.api.Myriad;
import dev.myriadclient.api.module.Module;
import dev.myriadclient.api.setting.Setting;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.systems.Systems;
import meteordevelopment.meteorclient.systems.profiles.Profile;
import meteordevelopment.meteorclient.systems.profiles.Profiles;

import java.util.List;

/**
 * Meteor itself, as one module (in the Misc window): turning it on opens Meteor's own menu (it doesn't stay on), and its
 * settings load and save Meteor profiles and save Meteor's settings now.
 */
final class MeteorPanel extends Module {
	private final Setting<String> profile;

	MeteorPanel(Runnable changed) {
		super(MeteorRemoteAddon.fallbackTag(), "Meteor", "Opens Meteor's own menu. Its settings load and save Meteor profiles.");
		chatFeedback.set(false);
		sgGeneral.action("Open Meteor's menu", MeteorPanel::openMenu).description("Meteor's own click menu, with every Meteor module and addon.").build();
		var profiles = settings.group("Profiles");
		profile = profiles.choice("Profile", MeteorPanel::profileNames).description("A Meteor profile (made in Meteor's Profiles tab).").build();
		profiles.action("Load profile", this::loadProfile).description("Loads the chosen profile into Meteor, as Meteor's Profiles tab does.").build();
		profiles.action("Save to profile", this::saveProfile).description("Saves Meteor's current settings into the chosen profile.").build();
		sgGeneral.action("Save Meteor's settings now", () -> {
			Systems.save();
			Myriad.notifications().success("Meteor", "Settings saved");
		}).description("Meteor also saves when you leave a world and when the game closes.").build();
	}

	@Override
	public boolean isMirror() {
		return true; // nothing of its own to save: it only opens Meteor's menu
	}

	@Override
	protected void onEnable() {
		openMenu();
		setEnabledSilently(false);
	}

	private static void openMenu() {
		if (MeteorClient.mc == null || Tabs.get().isEmpty()) return;
		MeteorClient.mc.execute(() -> Tabs.get().getFirst().openScreen(GuiThemes.get()));
	}

	private static List<String> profileNames() {
		return Profiles.get().getAll().stream().map(p -> p.name.get()).toList();
	}

	private void loadProfile() {
		Profile p = Profiles.get().get(profile.get());
		if (p == null) {
			Myriad.notifications().warn("Meteor", "Pick a profile first");
			return;
		}
		p.load();
		Myriad.notifications().success("Meteor", "Loaded profile " + p.name.get());
	}

	private void saveProfile() {
		Profile p = Profiles.get().get(profile.get());
		if (p == null) {
			Myriad.notifications().warn("Meteor", "Pick a profile first");
			return;
		}
		p.save();
		Myriad.notifications().success("Meteor", "Saved to profile " + p.name.get());
	}
}
