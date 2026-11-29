package dev.myriadclient.meteor;

import dev.myriadclient.api.input.Keybind;
import dev.myriadclient.api.module.Module;
import dev.myriadclient.api.module.Tag;

/**
 * A Myriad module standing in for one Meteor module. Turning it on or off turns the Meteor module on or off (with
 * Meteor's own chat line, as Meteor's keybinds do); its settings are the Meteor module's ({@link SettingBridge}); its
 * keybind and "toggle on release" are Meteor's. Meteor owns and saves all of it ({@link #isMirror}): Myriad doesn't
 * save these modules, and Meteor's own key handling fires the binds.
 */
final class MeteorModule extends Module {
	private final meteordevelopment.meteorclient.systems.modules.Module meteor;
	private final SettingBridge options;
	/** Set while copying Meteor's state in, so the change listeners don't write it straight back. */
	private boolean pulling;

	MeteorModule(meteordevelopment.meteorclient.systems.modules.Module meteor, Tag tag, String name, Runnable changed) {
		super(tag, name, oneLine(meteor.description));
		this.meteor = meteor;
		pulling = true;
		try {
			keybind.set(Keys.toMyriad(MeteorBridge.read(meteor.keybind)));
			holdMode.set(meteor.toggleOnBindRelease);
			// Meteor says "… on/off" itself (its own chat feedback setting); Myriad's line would only repeat it.
			chatFeedback.set(false);
		} finally {
			pulling = false;
		}
		keybind.onChanged(k -> {
			if (pulling) return;
			MeteorBridge.write(meteor.keybind, Keys.toMeteor(k));
			changed.run();
		});
		holdMode.onChanged(v -> {
			if (pulling) return;
			meteor.toggleOnBindRelease = v;
			changed.run();
		});
		options = new SettingBridge(meteor, settings, sgGeneral, changed);
	}

	meteordevelopment.meteorclient.systems.modules.Module meteor() {
		return meteor;
	}

	@Override
	public boolean isMirror() {
		return true;
	}

	/** "Meteor", or the Meteor addon the module is from: beside its window's name in the launcher and its settings. */
	@Override
	public String source() {
		return sourceOf(meteor);
	}

	static String sourceOf(meteordevelopment.meteorclient.systems.modules.Module m) {
		return m.addon == null || m.addon == meteordevelopment.meteorclient.MeteorClient.ADDON ? "Meteor" : m.addon.name;
	}

	@Override
	protected void onEnable() {
		if (!meteor.isActive()) {
			meteor.toggle();
			meteor.sendToggledMsg();
		}
	}

	@Override
	protected void onDisable() {
		if (meteor.isActive()) {
			meteor.toggle();
			meteor.sendToggledMsg();
		}
	}

	/** Follows Meteor's on/off state, keybind and release mode (cheap: every tick). */
	void followState() {
		if (meteor.isActive() != isEnabled()) setEnabledSilently(meteor.isActive());
		Keybind k = Keys.toMyriad(MeteorBridge.read(meteor.keybind));
		if (!k.equals(keybind.get()) || holdMode.get() != meteor.toggleOnBindRelease) {
			pulling = true;
			try {
				keybind.set(k);
				holdMode.set(meteor.toggleOnBindRelease);
			} finally {
				pulling = false;
			}
		}
	}

	/** Reads every setting back from Meteor (Meteor's own screen, commands or profiles may have changed them). */
	void followSettings() {
		options.pull();
	}

	private static String oneLine(String s) {
		if (s == null) return "";
		String line = s.strip().replaceAll("\\s+", " ");
		return line.length() > 200 ? line.substring(0, 199) + "…" : line;
	}
}
