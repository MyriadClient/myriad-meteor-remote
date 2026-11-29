# Myriad Meteor Remote

Every [Meteor Client](https://meteorclient.com/) module in [Myriad](https://myriadclient.dev/)'s menu: Meteor's own
and every Meteor addon's. Turn them on and off, change their settings and keybinds, and keep your friends list in one
place, with Meteor still doing the work underneath.

Install it beside Myriad 2.15.0 or newer and Meteor Client (Minecraft 26.3, Fabric). Without Meteor it does nothing.

## What you get

- **A window per Meteor category** (Combat, Player, Movement, Render, World, Misc, and any a Meteor addon adds),
  on their own workspaces.
- **The same state in both clients.** A module turned on in Myriad is on in Meteor, and the other way round; the
  same goes for settings, keybinds and "toggle on release". Meteor keeps owning and saving all of it, so its
  profiles, config files and key handling work as they always have.
- **Settings in Myriad's own controls**: switches, sliders, modes, text, colours and keybinds, and Myriad's
  searchable picker for blocks, items, entity types, effects, particles, sounds, containers and storage blocks (only
  what Meteor allows for that setting). The few Myriad has no control for (enchantments, packets, colour and module
  lists) show a button that opens Meteor's own settings screen for that module.
- **Meteor addons too**: their modules come across like Meteor's own, and an addon's own categories get windows of
  their own.
- **One friends list.** Friends added or removed in either client are added or removed in the other.
- **Meteor, from Myriad**: the Meteor module in the Misc window opens Meteor's own menu and loads or saves Meteor
  profiles.
- **Both clients' chat commands.** Meteor and Myriad both use `.` by default; a typed command goes to the client that
  has it. Where both have one (`.toggle`, `.help`), Myriad's runs, and `.meteor <command>` runs Meteor's
  (`.meteor toggle kill-aura`).

Where a Myriad module has the same name (Essentials' Kill Aura), the launcher says which is which: "Combat · Meteor ·
off" beside "Combat · Essentials · off".

## Signed releases

Every release is signed with the key whose fingerprint is **`920be7fcbcf9e56a`**, and Myriad only takes updates signed
with it. Adding the addon by its link shows the fingerprint, so you can compare it with this one.

## Building

`./gradlew build` writes the jar to `build/libs/`; `./gradlew runClient` starts the game with Myriad, Essentials,
Meteor and this addon. Meteor is compiled against at an exact snapshot (`meteor_version` in `gradle.properties`)
from Meteor's own maven, so every build uses the same Meteor. To move to a newer Meteor, set a newer snapshot there.

## Licence

GPL-3.0-only, as it builds on Meteor Client (GPL-3.0). See [LICENSE](LICENSE).
