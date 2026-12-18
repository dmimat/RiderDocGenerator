# Rider documentation generator

An IntelliJ Platform plugin that exports reference data from a running IDE into the
Writerside sources of the [JetBrains Rider help](https://www.jetbrains.com/help/rider/).
It works in other IntelliJ-based IDEs as well, but it is mainly used with Rider.

Some help content is too large and changes too often to maintain by hand: shortcuts in every keymap,
the menu path of every action, and the list of inspections. The plugin reads this data from the IDE itself,
so the help stays in sync with the product.

## What it generates

After installation, the plugin adds a **Help Content Generator** menu to the main menu and to **Tools**.

| Action | Output (relative to the doc root) | Used for |
|---|---|---|
| **Export shortcuts for help** | `keymap.xml` | Every registered action with its display name and its primary shortcut in each keymap (Windows/Linux and macOS layouts). This file backs the `<shortcut key="ActionId"/>` elements in topics. |
| **Export main menu actions** | `topics/Generated/Menupath_by_ID.topic` | One `<snippet>` per action that holds its main menu path, for example `<ui-path>Code \| Reformat Code</ui-path>`. |
| | `topics/Generated/AccessIntro_by_ID.topic` | One `<tldr>` snippet per action with its menu path and shortcut, ready to include at the top of a topic. |
| **Export front-end code inspections** | `<Product>_inspections.tree` | A TOC fragment that lists all generated inspection topics. |
| | `topics/Generated/Inspections/Code_Inspections_in_<Language>.topic` | One page per language with a table of inspections (name, description, default severity), grouped into chapters by category. |
| | `topics/Generated/Inspections/InspectionTopics/<Language>_<Inspection>.topic` | One page per inspection. |

"Front-end inspections" are the IntelliJ Platform inspections (JavaScript, CSS, SQL, and so on).
This plugin doesn't cover Rider's ReSharper-based (back-end) inspections.

The generated inspection topics include chunks from `INSPECTIONS_STATIC_CHUNKS.xml`, which must exist in
the help sources: `inspections_lang_intro`, `inspection_header`, `inspection_footer`,
`severity_*`, and optional per-inspection chunks named after the inspection topic ID.

### Doc root

The doc root is currently hard-coded in `StardustUtil.getDocRoot()`:

* Rider: `C:\DocSource\help-sources-wrs\rider`
* Other IDEs: `C:\DocSource\help-sources-wrs\intellij-platform`

Please update them according to your local checkout of the help sources repository.

Existing files are overwritten, so review the result with `git diff` in the help sources repository.

## Building and running

Requirements: a local Rider installation and JDK 25 (Gradle finds it through its toolchain support).

The plugin compiles against your **locally installed Rider**, not a downloaded one.
Gradle looks for it in this order:

1. `-PideDir=C:\Path\To\Rider`
2. `IDE_DIR` or `RIDER_HOME` environment variable
3. `%LOCALAPPDATA%\Programs\Rider 2`, then `%LOCALAPPDATA%\Programs\Rider`

```shell
./gradlew runIde        # start Rider with the plugin in a sandbox, then use Help Content Generator menu
./gradlew buildPlugin   # build/distributions/RiderDocGenerator-1.0.zip
./gradlew verifyPlugin  # check for deprecated and internal API usages against the same Rider
```

`runIde` passes `-Dkeymap.current.os.only=false`, so the macOS keymaps are also available
when you generate the docs on Windows. Running in the sandbox also keeps your own custom keymaps
out of `keymap.xml`.

## Code overview

| File | Purpose |
|---|---|
| `DumpShortcutsForHelpAction` | Shortcuts → `keymap.xml` |
| `DumpMainMenuActionsAction` | Menu paths and tl;dr snippets |
| `DumpInspections` | Inspection topics and TOC |
| `DescriptionCleaner` | Converts inspection description HTML into Writerside markup |
| `StardustUtil` | Doc root, shortcut text normalization (`Back Slash` → `\`, macOS modifier symbols, …) |
| `StardustXmlUtil` | Helpers to create and save Writerside XML (topics, snippets, includes, links) |
