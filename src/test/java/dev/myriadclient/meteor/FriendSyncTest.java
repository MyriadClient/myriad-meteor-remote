package dev.myriadclient.meteor;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Friends kept the same in Meteor and Myriad, both ways, without ever losing one at the first look. */
class FriendSyncTest {
	private final List<String> meteor = new ArrayList<>(), myriad = new ArrayList<>();
	private final FriendSync sync = new FriendSync();

	private void run() {
		sync.sync(List.copyOf(meteor), List.copyOf(myriad), new FriendSync.Sides(meteor::add, meteor::remove, myriad::add, myriad::remove));
	}

	/** The first look only adds: each side gets the other's friends. */
	@Test
	void theFirstLookMergesBothLists() {
		meteor.addAll(List.of("Alice", "Bob"));
		myriad.addAll(List.of("bob", "Carol"));
		run();
		assertEquals(List.of("Alice", "Bob", "Carol"), meteor);
		assertEquals(List.of("bob", "Carol", "Alice"), myriad);
	}

	/** Added or removed on either side afterwards: the other side follows. */
	@Test
	void laterChangesFollowEitherWay() {
		meteor.add("Alice");
		run();
		myriad.add("Dave");
		run();
		assertTrue(meteor.contains("Dave"));
		meteor.remove("Alice");
		run();
		assertFalse(myriad.contains("Alice"), "removed in Meteor, removed in Myriad");
		myriad.remove("Dave");
		run();
		assertFalse(meteor.contains("Dave"), "removed in Myriad, removed in Meteor");
		run();
		assertEquals(List.of(), meteor);
		assertEquals(List.of(), myriad);
	}

	/** A name differing only in case is the same friend. */
	@Test
	void namesIgnoreCase() {
		meteor.add("Steve");
		myriad.add("STEVE");
		run();
		assertEquals(List.of("Steve"), meteor);
		assertEquals(List.of("STEVE"), myriad);
	}
}
