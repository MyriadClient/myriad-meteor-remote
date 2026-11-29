# Changelog

## 0.1.0

- First release: every Meteor Client module, Meteor's own and every Meteor addon's, in Myriad's menu, one window
  per Meteor category. On/off, settings, keybinds and "toggle on release" stay the same in both clients; Meteor
  keeps owning and saving them.
- Booleans, numbers, modes, text, text lists, colours and keybinds edit in Myriad, and so do blocks, items and
  lists of blocks, items, entity types, effects, particles, sounds, containers and storage blocks (in Myriad's
  searchable picker, limited to what Meteor allows). The rest (enchantments, packets, colour and module lists) open
  Meteor's own settings screen for that module.
- Meteor addons' modules come across too, each addon's own categories as windows of their own.
- Friends kept the same in both clients.
- A Meteor module in the Misc window opens Meteor's menu and loads or saves Meteor profiles.
- Chat commands: both clients use "." by default, so each typed command goes to the client that has it. Where
  both have one (`.toggle`, `.help`), Myriad's runs and `.meteor <command>` runs Meteor's.
- When a Myriad module has the same name (Essentials' Kill Aura), the launcher says which is which: "Combat ·
  Meteor · off". Needs Myriad 2.15.0.
