package dev.myriadclient.meteor;

import dev.myriadclient.api.input.Keybind;

/**
 * Keybinds between Meteor and Myriad. Both speak Minecraft's key codes and the same {@code InputConstants.MOD_*}
 * modifier bits; Meteor also knows Caps Lock and Num Lock as modifiers, which Myriad binds don't (they're dropped).
 */
final class Keys {
	private Keys() {
	}

	/** A Meteor bind, as plain values: whether it's set, a key (or a mouse button), its code and its modifier bits. */
	record MeteorKey(boolean set, boolean isKey, int value, int modifiers) {
		static final MeteorKey NONE = new MeteorKey(false, true, -1, 0);
	}

	static Keybind toMyriad(MeteorKey k) {
		if (!k.set()) return Keybind.NONE;
		return new Keybind(k.value(), !k.isKey(), k.modifiers() & Keybind.MODIFIERS);
	}

	static MeteorKey toMeteor(Keybind k) {
		if (k == null || !k.isSet()) return MeteorKey.NONE;
		return new MeteorKey(true, !k.mouse(), k.code(), k.modifiers() & Keybind.MODIFIERS);
	}
}
