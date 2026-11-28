package dev.myriadclient.meteor;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Keeps Meteor's friends and Myriad's the same, both ways. The first time, each side gets the other's friends (nobody
 * is removed). After that, a friend added or removed on one side since the last look is added to or removed from the
 * other. Names are compared ignoring case, as both clients do.
 */
final class FriendSync {
	private Set<String> last;

	/** Ways to change each side. */
	record Sides(Consumer<String> addToMeteor, Consumer<String> removeFromMeteor, Consumer<String> addToMyriad, Consumer<String> removeFromMyriad) {
	}

	void sync(Collection<String> meteorNow, Collection<String> myriadNow, Sides sides) {
		Set<String> meteor = lower(meteorNow), myriad = lower(myriadNow);
		if (last == null) {
			for (String name : meteorNow) if (!myriad.contains(key(name))) sides.addToMyriad().accept(name);
			for (String name : myriadNow) if (!meteor.contains(key(name))) sides.addToMeteor().accept(name);
		} else {
			for (String name : meteorNow) if (!last.contains(key(name)) && !myriad.contains(key(name))) sides.addToMyriad().accept(name);
			for (String name : myriadNow) if (!last.contains(key(name)) && !meteor.contains(key(name))) sides.addToMeteor().accept(name);
			for (String gone : last) {
				if (!meteor.contains(gone) && myriad.contains(gone)) sides.removeFromMyriad().accept(original(myriadNow, gone));
				else if (!myriad.contains(gone) && meteor.contains(gone)) sides.removeFromMeteor().accept(original(meteorNow, gone));
			}
		}
		Set<String> now = new LinkedHashSet<>(meteor);
		now.addAll(myriad);
		// What's gone from either side is gone from both now, so it isn't in the new picture either.
		if (last != null) for (String gone : last) if (!meteor.contains(gone) || !myriad.contains(gone)) now.remove(gone);
		last = now;
	}

	private static String key(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	private static Set<String> lower(Collection<String> names) {
		Set<String> out = new LinkedHashSet<>();
		for (String n : names) out.add(key(n));
		return out;
	}

	private static String original(Collection<String> names, String lower) {
		for (String n : names) if (key(n).equals(lower)) return n;
		return lower;
	}
}
