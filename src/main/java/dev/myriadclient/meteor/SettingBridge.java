package dev.myriadclient.meteor;

import dev.myriadclient.api.input.Keybind;
import dev.myriadclient.api.setting.RegistryListSetting;
import dev.myriadclient.api.setting.Setting;
import dev.myriadclient.api.setting.SettingColor;
import dev.myriadclient.api.setting.SettingGroup;
import dev.myriadclient.api.setting.Settings;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.settings.BlockListSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EntityTypeListSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.ParticleTypeListSetting;
import meteordevelopment.meteorclient.settings.ProvidedStringSetting;
import meteordevelopment.meteorclient.settings.ScreenHandlerListSetting;
import meteordevelopment.meteorclient.settings.SoundEventListSetting;
import meteordevelopment.meteorclient.settings.StatusEffectListSetting;
import meteordevelopment.meteorclient.settings.StorageBlockListSetting;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * One Meteor module's settings as Myriad settings, in the same groups and order. Booleans, numbers, modes, text, text
 * lists, colours, keybinds, single blocks and items, and lists of blocks, items, entity types, effects, particles, sounds,
 * containers and storage blocks (in Myriad's searchable picker) edit in place; the rest (enchantments, packets, colour
 * and module lists) get a button that opens Meteor's own settings screen for the module. Every setting shows only while Meteor would show it.
 *
 * <p>Meteor has no way to tell anyone its settings changed, so {@link #pull} reads them all back (the bridge does that
 * regularly); an edit here is written to Meteor at once.
 */
final class SettingBridge {
	/** Meteor allows unbounded numbers; Myriad's number settings want bounds. */
	private static final double FAR = 1e9;

	private final Module meteor;
	private final Runnable changed;
	private final List<Runnable> pulls = new ArrayList<>();
	/** Set while values are copied from Meteor, so the change listeners don't write them straight back. */
	private boolean pulling;

	/**
	 * @param changed called after any edit here reaches Meteor (to save Meteor's config soon)
	 */
	SettingBridge(Module meteor, Settings into, SettingGroup general, Runnable changed) {
		this.meteor = meteor;
		this.changed = changed;
		Set<String> names = new HashSet<>();
		for (meteordevelopment.meteorclient.settings.SettingGroup group : meteor.settings) {
			SettingGroup target = group.name.equalsIgnoreCase("general") || group.name.equalsIgnoreCase("default") ? general : into.group(group.name);
			for (meteordevelopment.meteorclient.settings.Setting<?> s : group) add(target, s, names);
		}
	}

	/** Copies Meteor's current values in. */
	void pull() {
		pulling = true;
		try {
			for (Runnable p : pulls) p.run();
		} finally {
			pulling = false;
		}
	}

	private void add(SettingGroup g, meteordevelopment.meteorclient.settings.Setting<?> s, Set<String> names) {
		String name = unique(s.title, names);
		String about = s.description;
		switch (s) {
			case BoolSetting b -> bind(g.bool(name).description(about).defaultValue(b.getDefaultValue()).visible(s::isVisible), b, v -> v, v -> v);
			case IntSetting i -> bind(g.integer(name).description(about).defaultValue(i.getDefaultValue())
				.range(i.min, i.max).sliderRange(Math.max(i.min, i.sliderMin), Math.min(i.max, i.sliderMax)).visible(s::isVisible), i, v -> v, v -> v);
			case DoubleSetting d -> bind(g.decimal(name).description(about).defaultValue(d.getDefaultValue())
				.range(bounded(d.min), bounded(d.max)).sliderRange(Math.max(bounded(d.min), d.sliderMin), Math.min(bounded(d.max), d.sliderMax))
				.decimals(Math.max(0, Math.min(6, d.decimalPlaces))).visible(s::isVisible), d, v -> v, v -> v);
			case EnumSetting<?> e -> mode(g, name, about, (EnumSetting) e);
			case ProvidedStringSetting p -> bind(g.choice(name, () -> p.supplier == null ? List.of() : Arrays.asList(p.supplier.get()))
				.description(about).defaultValue(p.getDefaultValue()).visible(s::isVisible), p, v -> v, v -> v);
			case StringSetting t -> bind(g.string(name).description(about).defaultValue(t.getDefaultValue()).visible(s::isVisible), t, v -> v, v -> v);
			case StringListSetting l -> bind(g.stringList(name).description(about).defaultValue(List.copyOf(l.getDefaultValue())).visible(s::isVisible), l,
				v -> List.copyOf(v), v -> new ArrayList<>(v));
			case ColorSetting c -> bind(g.color(name).description(about).defaultValue(SettingColor.of(argb(c.getDefaultValue()))).visible(s::isVisible), c,
				v -> SettingColor.of(argb(v)), v -> withRainbow(c.get(), v.argb()));
			case KeybindSetting k -> keybind(g, name, about, k);
			case BlockListSetting l -> list(g, name, about, l, BuiltInRegistries.BLOCK, l.filter, ArrayList::new);
			case ItemListSetting l -> list(g, name, about, l, BuiltInRegistries.ITEM, l.filter, ArrayList::new);
			case EntityTypeListSetting l -> list(g, name, about, l, BuiltInRegistries.ENTITY_TYPE, l.filter, HashSet::new);
			case StatusEffectListSetting l -> list(g, name, about, l, BuiltInRegistries.MOB_EFFECT, null, ArrayList::new);
			case ParticleTypeListSetting l -> list(g, name, about, l, BuiltInRegistries.PARTICLE_TYPE, null, ArrayList::new);
			case SoundEventListSetting l -> list(g, name, about, l, BuiltInRegistries.SOUND_EVENT, null, ArrayList::new);
			case ScreenHandlerListSetting l -> list(g, name, about, l, BuiltInRegistries.MENU, null, ArrayList::new);
			case StorageBlockListSetting l -> list(g, name, about, l, BuiltInRegistries.BLOCK_ENTITY_TYPE, null, ArrayList::new);
			case meteordevelopment.meteorclient.settings.BlockSetting b -> {
				var builder = g.block(name, b.getDefaultValue()).description(about).visible(s::isVisible);
				if (b.filter != null) builder.filter(b.filter);
				bind(builder, b, v -> v, v -> v);
			}
			case meteordevelopment.meteorclient.settings.ItemSetting i -> {
				var builder = g.item(name, i.getDefaultValue()).description(about).visible(s::isVisible);
				if (i.filter != null) builder.filter(i.filter);
				bind(builder, i, v -> v, v -> v);
			}
			default -> g.action(name + " (in Meteor)", this::openInMeteor).description(about + " Opens Meteor's own settings for this module.")
				.visible(s::isVisible).build();
		}
	}

	/**
	 * A Myriad setting kept equal to a Meteor one: Myriad's edits go to Meteor ({@code toMeteor}), {@link #pull} brings
	 * Meteor's in ({@code toMyriad}).
	 */
	private <M, Y> void bind(Setting.Builder<?, Y, ? extends Setting<Y>> builder, meteordevelopment.meteorclient.settings.Setting<M> meteorSetting,
		java.util.function.Function<M, Y> toMyriad, java.util.function.Function<Y, M> toMeteor) {
		Setting<Y> mine = builder.build();
		mine.onChanged(v -> {
			if (pulling) return;
			if (!meteorSetting.set(toMeteor.apply(v))) pullOne(mine, meteorSetting, toMyriad); // out of Meteor's range: show Meteor's value
			else changed.run();
		});
		pulls.add(() -> pullOne(mine, meteorSetting, toMyriad));
		pullOne(mine, meteorSetting, toMyriad);
	}

	private <M, Y> void pullOne(Setting<Y> mine, meteordevelopment.meteorclient.settings.Setting<M> meteorSetting, java.util.function.Function<M, Y> toMyriad) {
		Y v = toMyriad.apply(meteorSetting.get());
		if (Objects.equals(v, mine.get())) return;
		boolean was = pulling;
		pulling = true;
		try {
			mine.set(v);
		} finally {
			pulling = was;
		}
	}

	/**
	 * A Meteor list of registry entries (blocks, items, entity types, …) as Myriad's searchable picker, with Meteor's
	 * filter (only the entries Meteor would let you pick). Meteor keeps its own collection type ({@code toMeteor}).
	 */
	private <T, C extends Collection<T>> void list(SettingGroup g, String name, String about, meteordevelopment.meteorclient.settings.Setting<C> s,
		Registry<T> registry, @Nullable Predicate<T> filter, Function<Set<T>, C> toMeteor) {
		RegistryListSetting.Builder<T> builder = g.registryList(name, registry).description(about).visible(s::isVisible);
		builder.defaultValue(new LinkedHashSet<>(s.getDefaultValue()));
		if (filter != null) builder.filter(filter);
		bind(builder, s, v -> new LinkedHashSet<>(v), toMeteor);
	}

	/** A Meteor mode: its constants, shown as Meteor shows them. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	private <E extends Enum<E>> void mode(SettingGroup g, String name, String about, EnumSetting<E> e) {
		E[] values = e.getDefaultValue().getDeclaringClass().getEnumConstants();
		List<String> shown = Arrays.stream(values).map(Object::toString).toList();
		bind(g.choice(name, () -> shown).description(about).defaultValue(e.getDefaultValue().toString()).visible(e::isVisible), e,
			v -> v.toString(), v -> values[Math.max(0, shown.indexOf(v))]);
	}

	private void keybind(SettingGroup g, String name, String about, KeybindSetting k) {
		Setting<Keybind> mine = g.keybind(name).description(about).visible(k::isVisible).build();
		mine.onChanged(v -> {
			if (pulling) return;
			MeteorBridge.write(k.get(), Keys.toMeteor(v));
			k.onChanged();
			changed.run();
		});
		Runnable pull = () -> {
			Keybind v = Keys.toMyriad(MeteorBridge.read(k.get()));
			if (v.equals(mine.get())) return;
			boolean was = pulling;
			pulling = true;
			try {
				mine.set(v);
			} finally {
				pulling = was;
			}
		};
		pulls.add(pull);
		pull.run();
	}

	private void openInMeteor() {
		if (MeteorClient.mc == null) return;
		MeteorClient.mc.execute(() -> MeteorClient.mc.gui.setScreen(GuiThemes.get().moduleScreen(meteor)));
	}

	private static String unique(String title, Set<String> names) {
		String name = title == null || title.isBlank() ? "Setting" : title;
		String out = name;
		for (int n = 2; !names.add(out.toLowerCase(java.util.Locale.ROOT)); n++) out = name + " " + n;
		return out;
	}

	private static double bounded(double v) {
		return Double.isFinite(v) ? Math.max(-FAR, Math.min(FAR, v)) : v > 0 ? FAR : -FAR;
	}

	static int argb(meteordevelopment.meteorclient.utils.render.color.SettingColor c) {
		return (c.a & 0xFF) << 24 | (c.r & 0xFF) << 16 | (c.g & 0xFF) << 8 | (c.b & 0xFF);
	}

	private static meteordevelopment.meteorclient.utils.render.color.SettingColor withRainbow(meteordevelopment.meteorclient.utils.render.color.SettingColor was, int argb) {
		return new meteordevelopment.meteorclient.utils.render.color.SettingColor(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24, was.rainbow);
	}
}
