# Notes for coding agents

This is a [Myriad](https://myriadclient.dev/) addon: a Fabric mod for Minecraft 26.3 (Mojang names, JDK 25+) that
plugs into Myriad through its public API. The [developer docs](https://myriadclient.dev/docs/develop) cover the API;
an index for language models is at https://myriadclient.dev/llms.txt.

## Commands

- `./gradlew build`: compiles, checks the addon uses only Myriad's API, and writes `build/libs/<name>-<version>.jar`.
  Run it before saying a change works.
- `./gradlew runClient`: the dev client with Myriad, Essentials and this addon (`-PopenUi` opens the menu). While in a
  world, appending `selftest` to `run/myriad-dev-inbox` turns every module on and off and logs failures; any Myriad
  command works there too (`.toggle greeter on`).
- `./gradlew libraryCheck` (`-PinviteOnly` for an invite-only addon): the Myriad Library's review on the built jar.
  It fails on what would block a listing and lists what the maintainer will look at. Run it before a release meant for
  the Library, and report its findings to the developer rather than working around them.

## Rules

- Use Myriad's API (`dev.myriadclient.api`), never its `impl` packages: the build fails on them, and they change
  without notice.
- Break, place, build, rotate and move items through Myriad's services (`Myriad.breaking()`, `placement()`,
  `building()`, `rotations()`, `inventory()`), never by sending packets: the services pass anti-cheats and share the
  packet budget with other addons. Use their `forServer()` presets instead of adding "strict" options.
- Mixins only for what the API can't do; keep them in `myriad-meteor-remote.mixins.json`.
- Settings only for what a player will want to change; something that would be on nearly always just is.

## Releasing

Follow [README.md § Releasing](README.md#releasing) exactly. For an agent in particular:

- **Never read, print, log, commit or paste the private signing key.** It lives in
  `build/signing/myriad-signing-key-<fingerprint>.txt` only until it's stored; pass the path to
  `gh secret set MYRIAD_SIGNING_KEY --env release < <path>`, never its contents. Don't `cat` it, don't put it in a
  command's arguments, don't copy it into chat.
- Ask the developer before making a key, changing `custom.myriad.keys` in `fabric.mod.json`, creating the environment,
  setting the secret, pushing a tag or approving a release. Keeping a copy of the key (their password manager) is
  theirs to do: say so, and delete the key file only after they confirm.
- Removing or replacing a key in `fabric.mod.json` changes which updates players accept. Only do it as the rotation in
  [Publishing](https://myriadclient.dev/docs/develop/publishing#signing-your-releases) describes.
- A release is done when `gh release view v<version> --json assets` lists both the jar and `<jar>.sig` (for a signed
  addon). If the `.sig` is missing, the release job's log says why; don't re-tag without finding out.
- `mod_version` in `gradle.properties` must equal the tag without its `v`, and `CHANGELOG.md` gets a `## <version>`
  section for the notes.

## The Myriad Library

Follow [README.md § The Myriad Library](README.md#the-myriad-library). For an agent in particular:

- `libraryInvite` acts with the developer's signing key: ask before any action that changes access (`create`,
  `revoke`, `revoke-all`, `revoke-grant`, `restore-grant`, `show`). Listing (`list`, `grants`) is fine.
- An invite code is shown once, to be handed to a player: give it to the developer, and never write it to a file, a
  commit, an issue or a log.
- Don't try to make `libraryCheck` pass by hiding what the addon does (renaming, obfuscating, splitting strings): its
  findings go to a person, and hiding them gets a release refused.
- `"access": "invite"` in `fabric.mod.json` is a request the maintainer decides on; changing it, or the update source,
  is the developer's call.
