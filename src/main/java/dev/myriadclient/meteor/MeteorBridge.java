package dev.myriadclient.meteor;

import dev.myriadclient.api.Myriad;
import dev.myriadclient.api.addon.AddonContext;
import dev.myriadclient.api.module.ModuleGroup;
import dev.myriadclient.api.module.Tag;
import dev.myriadclient.api.module.Tags;
import dev.myriadclient.api.registry.MyriadId;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.Systems;
import meteordevelopment.meteorclient.systems.friends.Friend;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The bridge itself, once Meteor is up: a Myriad window per Meteor category (in Meteor's order), a {@link MeteorModule}
 * per Meteor module (Meteor's own and every Meteor addon's), the friend lists kept the same, and the {@link MeteorPanel}
 * module. Meteor's changes are followed every tick (on/off, binds) or every second (settings, new modules, friends);
 * edits made in Myriad are saved to Meteor's config a couple of seconds after the last one.
 *
 * <p>Only loaded when Meteor is installed: it's the class that uses Meteor's systems.
 */
final class MeteorBridge {
	private static final int SECOND = 20;
	/** How long after the last edit Meteor's config is saved, in ticks. */
	private static final int SAVE_AFTER = 2 * SECOND;

	private final AddonContext ctx;
	private final Map<Module, MeteorModule> mirrors = new IdentityHashMap<>();
	private final Map<String, ModuleGroup> groups = new HashMap<>();
	private final Set<String> names = new HashSet<>();
	private final FriendSync friends = new FriendSync();
	private int ticks, saveIn = -1, known = -1;

	/** Whether Meteor has finished starting: its systems are there and its saved settings are loaded. */
	static boolean ready() {
		return MeteorClient.mc != null && Systems.get(Modules.class) != null;
	}

	MeteorBridge(AddonContext ctx) {
		this.ctx = ctx;
		ctx.registerModule(groupFor("Misc", Tags.MISC), new MeteorPanel(this::changed));
		addNewModules();
		syncFriends();
		ctx.logger().info("Bridged {} Meteor modules in {} categories", mirrors.size(), groups.size());
	}

	void tick() {
		ticks++;
		for (MeteorModule m : mirrors.values()) m.followState();
		if (ticks % SECOND == 0) {
			addNewModules();
			for (MeteorModule m : mirrors.values()) m.followSettings();
		}
		if (ticks % (2 * SECOND) == 0) syncFriends();
		if (saveIn > 0 && --saveIn == 0) {
			Systems.save();
			saveIn = -1;
		}
	}

	/** An edit reached Meteor: save its config soon (once, after the edits stop). */
	private void changed() {
		saveIn = SAVE_AFTER;
	}

	/** Mirrors every Meteor module not mirrored yet: all of them at first, then whatever Meteor addons add later. */
	private void addNewModules() {
		Modules modules = Modules.get();
		if (modules.getCount() == known) return;
		known = modules.getCount();
		List<Module> fresh = new ArrayList<>();
		for (Category c : Modules.loopCategories()) for (Module m : modules.getGroup(c)) if (!mirrors.containsKey(m)) fresh.add(m);
		for (Module m : fresh) {
			Tag tag = tagFor(m.category);
			String name = uniqueName(m);
			try {
				mirrors.put(m, ctx.registerModule(groupFor(m.category.name, tag), new MeteorModule(m, tag, name, this::changed)));
			} catch (RuntimeException e) {
				ctx.logger().warn("Couldn't bridge Meteor's {}: {}", m.name, e.getMessage());
			}
		}
	}

	/**
	 * The module's name in Myriad: Meteor's title, with where it's from added when the title is taken, by a Myriad module
	 * (Essentials has a Kill Aura too) or another Meteor addon's: "Kill Aura (Meteor)".
	 */
	private String uniqueName(Module m) {
		String name = m.title;
		if (!taken(name)) {
			names.add(name.toLowerCase(java.util.Locale.ROOT));
			return name;
		}
		String from = m.addon == null || m.addon == MeteorClient.ADDON ? "Meteor" : m.addon.name;
		String alt = name + " (" + from + ")";
		for (int n = 2; taken(alt); n++) alt = name + " (" + from + " " + n + ")";
		names.add(alt.toLowerCase(java.util.Locale.ROOT));
		return alt;
	}

	private boolean taken(String name) {
		return names.contains(name.toLowerCase(java.util.Locale.ROOT)) || Myriad.modules().byName(name).isPresent();
	}

	private ModuleGroup groupFor(String category, Tag tag) {
		return groups.computeIfAbsent(category, n -> Myriad.groups().get(ctx.id(MyriadId.toPath(n))).orElseGet(() -> ctx.registerGroup(n, tag.icon())));
	}

	/** Meteor's built-in categories take Myriad's shared tags; an addon's own category gets the Meteor tag. */
	static Tag tagFor(Category c) {
		return switch (c.name) {
			case "Combat" -> Tags.COMBAT;
			case "Player" -> Tags.PLAYER;
			case "Movement" -> Tags.MOVEMENT;
			case "Render" -> Tags.RENDER;
			case "World" -> Tags.WORLD;
			case "Misc" -> Tags.MISC;
			default -> MeteorRemoteAddon.fallbackTag();
		};
	}

	private void syncFriends() {
		List<String> meteorNow = new ArrayList<>();
		for (Friend f : Friends.get()) meteorNow.add(f.getName());
		friends.sync(meteorNow, List.copyOf(Myriad.friends().all()), new FriendSync.Sides(
			name -> Friends.get().add(new Friend(name)),
			name -> {
				Friend f = Friends.get().get(name);
				if (f != null) Friends.get().remove(f);
			},
			name -> Myriad.friends().add(name),
			name -> Myriad.friends().remove(name)));
	}

	// ---- keybinds: Meteor's Keybind as plain values ----------------------------------------------------------------

	private static final meteordevelopment.meteorclient.utils.misc.Keybind.Modifier[] MODS = {
		meteordevelopment.meteorclient.utils.misc.Keybind.Modifier.SHIFT, meteordevelopment.meteorclient.utils.misc.Keybind.Modifier.CONTROL,
		meteordevelopment.meteorclient.utils.misc.Keybind.Modifier.ALT, meteordevelopment.meteorclient.utils.misc.Keybind.Modifier.SUPER};

	/**
	 * A Meteor bind's values. Meteor keeps its modifiers to itself, but a bind with modifiers matches exactly those, so
	 * each combination of Shift, Ctrl, Alt and Super is tried (binds with Caps or Num Lock come out without modifiers).
	 */
	static Keys.MeteorKey read(meteordevelopment.meteorclient.utils.misc.Keybind k) {
		if (!k.isSet()) return Keys.MeteorKey.NONE;
		int mods = 0;
		if (k.hasMods()) {
			for (int combo = 1; combo < 1 << MODS.length; combo++) {
				int mask = 0;
				for (int i = 0; i < MODS.length; i++) if ((combo & 1 << i) != 0) mask |= MODS[i].mask;
				if (k.matches(k.isKey(), k.getValue(), mask)) {
					mods = mask;
					break;
				}
			}
		}
		return new Keys.MeteorKey(true, k.isKey(), k.getValue(), mods);
	}

	static void write(meteordevelopment.meteorclient.utils.misc.Keybind k, Keys.MeteorKey v) {
		if (!v.set()) k.reset();
		else k.set(v.isKey(), v.value(), v.modifiers());
	}
}
