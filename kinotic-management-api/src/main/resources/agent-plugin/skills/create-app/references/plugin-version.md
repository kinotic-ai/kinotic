# Plugin version: update check, project upgrades and project stamp

Every Kinotic skill and command runs this check once per session, before its first other
step, and reads a project's stamp (step 3 and steps 5 and 6) again whenever it starts work in
another Kinotic project in the same session. It offers a project the upgrades it is missing,
and stamps the project's `.config/` with the plugin version it has been brought up to.

## Check for a newer plugin

1. **Installed version.** Read `version` from this plugin's own manifest. The plugin's root
   is two directories above this skill's directory (`skills/<skill>/`); its manifest is
   `.claude-plugin/plugin.json` in Claude Code and the Claude desktop app,
   `.codex-plugin/plugin.json` in Codex and `.grok-plugin/plugin.json` in Grok Build. All
   three carry the same version.
2. **Latest version.** Fetch
   `https://raw.githubusercontent.com/kinotic-ai/agent-plugin/main/.claude-plugin/plugin.json`
   and read its `version`.
3. **Project stamp.** When the working directory is a Kinotic project with a
   `.config/agent-plugin.json` (below), read its `version`.
4. **When the latest version is newer than the installed one**, ask the user, before doing
   anything else, whether they want to update the plugin, naming both versions. If they say
   yes, run their host's update commands yourself:
   - **Claude Code:** `claude plugin marketplace update kinotic`, then
     `claude plugin update kinotic@kinotic`. The new version loads after the user runs
     `/reload-plugins` or starts a new session; ask them to do that, then continue the task.
   - **Claude desktop app:** run the Claude Code commands above if the shell has the
     `claude` CLI. Otherwise ask the user to update the Kinotic plugin from the app's plugin
     settings and start a new conversation.
   - **Codex:** `codex plugin marketplace upgrade kinotic`, then
     `codex plugin add kinotic@kinotic`. The new version loads in a new session; ask the user
     to start one and continue the task there.
   - **Grok Build:** `grok plugin update kinotic`. The new version loads in a new session;
     ask the user to start one and continue the task there.

   If a command fails or the shell cannot run it, give the user the commands to run
   instead. If they decline the update, carry on with the installed version and do not ask
   again in this session.
5. **When the project stamp is newer than the version you will work with** (the installed
   one, unless an update from step 4 is now loaded), and the update step 4 offered, if any,
   would not have brought the stamp's version or was declined, tell the user that a newer
   plugin version (the stamp's) last changed this project than the one installed, and ask
   whether to go on with the installed version.
6. **When the project stamp is older than the version you will work with, or the project
   has no stamp**, look for upgrades the project is missing, as "Upgrade the project" below
   says.
7. **Otherwise**, including when the installed version cannot be read, carry on without
   mentioning the check.

Compare versions number by number (`0.7.9` is older than `0.7.10`).

Never edit the installed plugin's files; update it only through the host's commands above.

## Upgrade the project

A plugin version can change how a project is built: a package to import from instead of
code the project carries, a file that moved, a dependency that is gone. Each such change has
an entry in `references/upgrades.md` in the `create-app` skill, under the plugin version
that introduced it, saying how to tell that a project still needs it and the steps that
bring the project up to it.

1. **Collect the entries to consider**: those of a version newer than the project's stamp
   and no newer than the version you will work with, oldest first. A project with no stamp
   considers every entry.
2. **Run each entry's "Detect"** against the project's files. An entry whose check finds
   nothing does not apply: the project was created after it, or already has it.
3. **When no entry applies**, the project is up to date; carry on without mentioning the
   check.
4. **When one or more apply**, tell the user before doing anything else: name the stamp's
   version (or that the project has none) and the version you will work with, and for each
   entry that applies give its title and what it changes in the project. Ask whether to
   apply them now.
   - **Yes:** apply the entries in order, oldest first, each by its own steps, and run its
     "Verify". Stamp the project (below) and commit the upgrade by itself, before the work
     the user asked for, so that work is not mixed into it. If an entry's "Verify" fails
     and you cannot fix it, stop, show the user what failed, and leave the stamp as it was.
   - **No:** carry on with the task, do not ask again in this session, and leave the stamp
     as it is, so the upgrade is offered again next time.

An entry relies on the current `@kinotic-ai/*` packages. Bring the project's packages up to date
first, as `references/package-updates.md` says, and carry out the entry's steps in the same
change.

## Stamp the project

A Kinotic project records the plugin version it has been brought up to in
`.config/agent-plugin.json` at the repository root:

```json
{
    "version": "0.7.12"
}
```

Whenever you change a Kinotic project's files, write the installed plugin version
(step 1 above) to that file, creating it if it is missing. When the change is committed,
the stamp goes in the same commit. Two exceptions:

- **Never raise the stamp past an upgrade the project is missing.** While an entry of
  `references/upgrades.md` still applies to the project, because the user declined it or
  its "Verify" failed, leave the stamp as it is: raising it would hide the upgrade from
  every later session.
- **Never lower the stamp.** When it already holds a newer version than the installed
  plugin, leave it as it is (the check above has already told the user).
