package dev.myriadclient.meteor;

import meteordevelopment.meteorclient.addons.GithubRepo;
import meteordevelopment.meteorclient.addons.MeteorAddon;

/**
 * Myriad Meteor Remote as a Meteor addon: it shows in Meteor's addon list (with its repository for updates), and its
 * package is registered with Meteor. It adds nothing to Meteor itself; the Myriad side does the work.
 */
public final class MeteorSide extends MeteorAddon {
	@Override
	public void onInitialize() {
		// Nothing to add to Meteor: the bridge is built from Myriad's side once Meteor has loaded its settings.
	}

	@Override
	public String getPackage() {
		return "dev.myriadclient.meteor";
	}

	@Override
	public GithubRepo getRepo() {
		return new GithubRepo("MyriadClient", "myriad-meteor-remote");
	}
}
