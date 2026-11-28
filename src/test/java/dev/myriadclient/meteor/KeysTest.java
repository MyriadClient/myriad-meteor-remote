package dev.myriadclient.meteor;

import com.mojang.blaze3d.platform.InputConstants;
import dev.myriadclient.api.input.Keybind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Keybinds survive the trip between Meteor and Myriad: keys, mouse buttons, modifiers and "unbound". */
class KeysTest {
	@Test
	void keysAndButtonsGoBothWays() {
		Keybind ctrlG = new Keybind(InputConstants.KEY_G, false, InputConstants.MOD_CONTROL);
		assertEquals(ctrlG, Keys.toMyriad(Keys.toMeteor(ctrlG)));
		Keybind mouse4 = new Keybind(3, true, 0);
		Keys.MeteorKey m = Keys.toMeteor(mouse4);
		assertFalse(m.isKey(), "a mouse button stays a mouse button");
		assertEquals(mouse4, Keys.toMyriad(m));
	}

	@Test
	void unboundStaysUnbound() {
		assertEquals(Keys.MeteorKey.NONE, Keys.toMeteor(Keybind.NONE));
		assertEquals(Keybind.NONE, Keys.toMyriad(Keys.MeteorKey.NONE));
	}

	/** Meteor's Caps Lock and Num Lock modifiers aren't Myriad modifiers: dropped, the key kept. */
	@Test
	void lockModifiersAreDropped() {
		Keybind k = Keys.toMyriad(new Keys.MeteorKey(true, true, InputConstants.KEY_H, InputConstants.MOD_CAPS_LOCK | InputConstants.MOD_SHIFT));
		assertEquals(InputConstants.KEY_H, k.code());
		assertEquals(new Keybind(InputConstants.KEY_H, false, InputConstants.MOD_SHIFT).modifiers(), k.modifiers());
	}
}
