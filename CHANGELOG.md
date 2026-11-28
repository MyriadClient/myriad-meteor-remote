# Changelog

## 0.1.0

- First release: every Meteor Client module, Meteor's own and every Meteor addon's, in Myriad's menu, one window
  per Meteor category. On/off, settings, keybinds and "toggle on release" stay the same in both clients; Meteor
  keeps owning and saving them.
- Booleans, numbers, modes, text, text lists, colours and keybinds edit in Myriad. Other setting types (block,
  item and entity lists and the like) open Meteor's own settings screen for that module.
- Friends kept the same in both clients.
- A Meteor module in the Misc window opens Meteor's menu and loads or saves Meteor profiles.
- Chat commands: both clients use "." by default, so each typed command goes to the client that has it. Where
  both have one (`.toggle`, `.help`), Myriad's runs and `.meteor <command>` runs Meteor's.
- A Meteor module whose name a Myriad module already has gets "(Meteor)" added (Essentials' Kill Aura and
  Meteor's both show).
