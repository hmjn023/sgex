# SGEX

SGEX is the Silent Gear add-on project for Minecraft 1.21.1 and NeoForge.

## License and releases

The combined mod is [GPL-3.0-only](LICENSE). Original SGEX contributions
by hmjn023 are also available under [MIT](LICENSES/MIT.txt).
See [third-party notices](THIRD_PARTY_NOTICES.md) for the scope of each
license and [the source audit](docs/sgear_migration/source_audit.md) for provenance.

When releasing a JAR, build from a clean checkout with JDK 21 and publish
the complete matching source archive alongside it at no extra charge.
Include the Gradle wrapper, build scripts, resources and notices.

```sh
./gradlew build
git archive --format=zip --prefix=sgex/ -o build/libs/sgex-source.zip HEAD
```

## Client resources

Use resource IDs from installed mods or vanilla whenever possible. Keep
third-party shader programs, textures and their metadata out of the SGEX
source tree and release JAR. Provide a fallback for optional resources.

### Shader effects

SGEX reads Cosmic from Re:Avaritia (`avaritia:cosmic`) and Trace from
Draconic Evolution (`draconicevolution:tools/tool_trace`, with Brandon's
Core). Both use the active client resource packs. Each effect can load
independently and requires no TiCEX archive. SGEX adapts the shader
descriptors in memory and refreshes the star coordinates on atlas reload.

If an effect is unavailable, affected gear uses vanilla glint. Wings retain
their emissive texture when Cosmic is unavailable. Set `client.useShader`
to `false` in `config/sgex-client.toml` to disable the extra gear passes.

### Textures

SGEX works without TiCEX. SGEX includes original item icons, animated fluids,
alloy blocks and Fluid Transmuter textures. The RF furnaces and some trim
palettes use vanilla textures when no external archive is available. The
Fluid Transmuter can also use the Tinkers' Construct alloyer background.

To use the original artwork, point `config/sgex/ticex.jar` in the client game
directory at a trusted local TiCEX archive (tested with the 1.20.1 build
0.7.1). A symbolic link works. Keep this archive out of `mods/`. SGEX opens
it as a ZIP on resource load and reads only the listed images and animation
metadata. It never downloads or executes TiCEX. Missing or mismatched entries
fall back individually. Reload resources with F3+T after changing the link.
Ordinary resource packs overriding the SGEX paths take priority.

See the [texture mapping](docs/sgear_migration/texture_origins.csv) and
[source audit](docs/sgear_migration/source_audit.md) for provenance and limitations.

## Rebuilding weapons

### Reforged SlashBlade

Use the reusable Reforged SlashBlade blueprint with a Silent Gear sword
blueprint and two main materials to craft the blade. Use the same SGEX
blueprint with a rod blueprint and two rod materials for the sheath.
Combine the blade, sheath and a regular Silent Gear rod in any order.
You can choose a different material for each part.

For optional **Koshirae**, name and enchant the finished blade to make it
bewitched. Put it in the left anvil slot and a SlashBlade catalyst in the
right slot. This costs three levels. Each of the ProudSoul, kill and refine
counts keeps the higher value. Look up the Reforged SlashBlade in JEI and
select the crafting or anvil tab to see these steps.

Craft a Reforged SlashBlade with a Konpaku Core and a compatible enchanted
book to transfer the enchantments. For refinement, combine the blade with
a Proud Soul directly at an anvil.

### Catalysts and Blitz Guns

At a smithing table, place a Reconstruction Template, the original weapon
and a Reconstruction Core from left to right. Take the resulting catalyst.
This consumes a TaCZ gun. A SlashBlade stays in the base slot by default.
With `shouldConsumeSlashblade` enabled, smithing consumes the blade and
transfers its full state.

Craft a Blitz Gun with its reusable blueprint, the gun catalyst, a
Silent Gear shield plate and a rod. Use a configured TaCZ gun as the
source to carry over its gun ID and ammunition.

Use a shield plate, binding, reusable Revival Spellbook blueprint and spellbook
catalyst to reconstruct a spellbook. Overcasting is innate to the equipped
Revival Spellbook. It uses material attack damage to boost spell damage.
Legacy Overcasting add-ons are inactive and return their catalyst on salvage.

A Meka-Tool catalyst and a rod need a sword blade for MekaEdge or a paxel head
for the rebuilt Meka-Tool. Surround an Exhausted Glove with eight compatible
ingots to make a Resonance Gauntlet.

JEI shows upgrade examples under the uses of each core. Install Evolved cores
in order (Draconium, Wyvern, Draconic, Chaotic) and Dark Cluster before Red.
Install Psionizing Radiation before adding up to five Basic CAD Sockets.

## Removing upgrades and salvaging gear

In JEI, hover over the Gear Workbench and press U to see removal examples.
Each example shows the equipped item, the gear you keep and the recovered item.

Place gear in the Gear Workbench and select the core, module or optional
part to recover. Remove upgrades one at a time before using the Silent Gear
Salvager. Permanent SGEX upgrades can prevent salvage. Reconstructed gear
with only its innate traits and original catalyst can be salvaged directly.

## Mekanism and ProjectE armor cores

Install a matching MekaSuit catalyst as a Mekanic Core on a Silent Gear armor
piece to use its Mekanism modules. ProjectE Gem armor catalysts can be crafted
into the Abyssal, Infernal, Gravity, and Hurricane cores for helmets,
chestplates, leggings, and boots respectively. Install a matching Gem core on
the same armor piece to use both integrations together, in either order.

**Existing worlds:** SGEX no longer registers the old dedicated MekaPlate and
Singular Gem armor items or the Singular Gem blueprint. There is no automatic
migration for these removed item IDs; old items and their stored data can be
lost when a world is loaded. Back up the world before updating.

## Build

The project uses Java 21, Gradle 8.8, and ModDevGradle 2.0.149. The required
development dependencies are Silent Gear 1.21.1-4.2.2 and Silent Lib 10.6.0,
resolved from CurseMaven by their published file IDs.

```sh
./gradlew compileJava
./gradlew build
```

The build artifact is written to `build/libs/`.

## Known configuration limitation

The `modules.disabledModules` setting in `sgex-common.toml` is currently not
applied when optional modules register during startup. Do not rely on it to
disable an integration. Fixing this requires preserving registered items and
blocks in existing worlds while separately disabling the integration's recipes,
events, capabilities, and mixins.

## Optional compatibility GameTests

The GameTest server can load individual optional integrations without enabling
all compatibility mods. The profiles include the required runtime dependencies:

```sh
./gradlew runGameTestServer -PwithPsiRuntime
./gradlew runGameTestServer -PwithArsRuntime -PwithTaczRuntime
./gradlew runGameTestServer -PwithFantasyEndingRuntime -PfantasyEndingJar=/path/to/fantasy_ending.jar
./gradlew runGameTestServer -PwithMekaWeaponsRuntime
./gradlew runGameTestServer -PwithPmwRuntime
```

The standard build does not require Fantasy Ending. Its optional runtime test
uses the JAR specified above or a single `fantasy_ending-*.jar` in
`../fantasy_ending/build/libs/`. Tested with 2.7.20-neoforge.1.

`withPmwRuntime` requires `../mc-setup/my-server/mods/productivemetalworks-1.21.1-1.15.1.jar`;
the Psi profile also uses the local Patchouli JAR if present and otherwise
resolves it through Gradle. Profiles can be combined. A real-mod GameTest can skip its checks when the target mod is absent,
so verify the loaded mod list as well as the test results.
