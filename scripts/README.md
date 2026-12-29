# GameTest verification

Run from the SGEX directory:

```sh
python3 scripts/verify_gametest.py
python3 scripts/verify_gametest.py --require-mod mekanism --require-mod slashblade \
  --gradle-arg=-PwithCompatRuntime=true --reject-resource-errors-for sgex
```

The script runs `./gradlew runGameTestServer --console=plain`, retains the full
output in a new temporary log, and requires a zero Gradle exit status, server
start and completion markers, a nonzero all-required-tests-passed marker, and a discovered
mod list containing `sgex`, `silentgear`, `silentlib`, and each requested mod.
It rejects fatal log entries and reports of failed optional tests. A missing mod is a failure: several real-compat
GameTests otherwise succeed without running their mod-specific checks.

`--reject-recipe-errors-for NAMESPACE` additionally rejects RecipeManager parse
errors and malformed recipe JSON in the named namespace; repeat the option for
multiple namespaces. It is opt-in, so other namespaces and the default behavior
are unchanged. It detects logged load errors; it does not prove that a
condition-disabled or missing recipe was registered or can be crafted.

`--reject-resource-errors-for NAMESPACE` additionally rejects recognized
data-loading errors for recipes, loot tables, loot predicates, loot item
modifiers, advancements, tags, and malformed data JSON. It is also opt-in and
can be repeated for multiple namespaces. Only the namespace of the resource
being loaded is checked; an unrelated resource mentioning an SGEX item does not
count as an SGEX loading error. Unrecognized log formats are not guaranteed to
be detected.

Use `--task runOtherGameTestServer` to select a configured Gradle run task;
repeat `--gradle-arg=ARG` for options such as `--gradle-arg=--offline`, and
`--require-mod ID` for each additional runtime mod. `--timeout SECONDS` changes
the 900-second timeout. `--log PATH` writes a new log at that path and refuses
to overwrite an existing file. Exit status 0 means the checks passed; status 1
means the run or verification failed; status 2 means arguments or setup failed.

`-PwithCreateRuntime=true`, `-PwithBotaniaRuntime=true`,
`-PwithAvaritiaRuntime=true`, and `-PwithIronsRuntime=true` enable those
individual optional integrations. For a combined Create, Botania, Ars Nouveau,
and CC:Tweaked run, also add `-PwithModernCompatRuntime=true`; this selects
CC:Tweaked 1.120.2 and Ars Nouveau 5.13.1 from `mc-setup/my-server/mods`
instead of the older versions in the existing compat profiles. Those local
JARs must exist; the build reports their paths when missing.

Do not run other Gradle builds against this checkout while the server runs:
concurrent compilation can replace classes as the server loads them. An advisory
lock prevents two instances of this script from running for the same checkout;
it cannot lock independent Gradle invocations. The script does not delete or
reset any worlds. Use a disposable run directory when testing changes that can
modify a world.

To check an already-captured log without launching Gradle:

```sh
python3 scripts/verify_gametest.py --check-log /path/to/log --require-mod mekanism \
  --reject-resource-errors-for sgex
```

That mode checks markers and mods only; it cannot verify the original process
exit status or prove that every mod-specific gameplay path was tested.

Run the script's isolated parser and process checks without Minecraft or Gradle:

```sh
python3 -m unittest discover -s scripts -p test_verify_gametest.py
```
