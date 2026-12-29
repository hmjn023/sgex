# SGEX licensing and attribution

Copyright (c) 2026 hmjn023. SGEX as a combined work is distributed under
GPL-3.0-only (LICENSE), without warranty. The original contributions by
hmjn023 are also available separately under the MIT license (LICENSES/MIT.txt).
This additional permission covers only those contributions. Third-party
material retains its own terms.

## TiCEX

Copyright (c) 2025, 2026 Moffy and TiCEX contributors.
[Upstream snapshot](https://github.com/mofumofumoffy/ticex/tree/3938ed6f197f90c7e7f00c80f7e253abb73f65a2).
SGEX adapts TiCEX functionality from Forge and Tinkers' Construct to
NeoForge and Silent Gear. Modified by hmjn023 through 2026-12-30.

- TicEXTaczModule (GPL-3.0-only). The TaCZ integration under
  `module/compat/tacz` and related recipes adapt gun registration, durability
  and hit handling to Silent Gear, including tracking the firing stack.
- TicEXArsModule (LGPL-3.0-only). The Ars integration under
  `module/compat/arsnouveau`, `mixin/arsnouveau` and related recipes adapts
  Reactive, Alterative, spell writing and armor handling to gear components.
  These adaptations are conveyed under GPLv3 without the additional LGPL
  permissions, as permitted by LGPLv3 section 2(b). See LICENSES/LGPL-3.0-only.txt.
- For other MIT-covered TiCEX material, see LICENSES/TiCEX-MIT.txt.
  The MIT grant does not apply to third-party art or shader programs.

## External dependencies and resources

Install dependencies separately. SGEX does not ship the following mods,
their textures, or their shader programs. Resource references do not
grant permission to redistribute the referenced files.

- [TaCZ NeoForge port](https://github.com/MUKSC/TACZ-1.21.1), Serene Wave
  Studio, Timeless Squad and port contributors. CurseForge file 9623169.
  Code GPLv3, assets CC BY-NC-ND 4.0.
- [Ars Nouveau](https://github.com/baileyholl/Ars-Nouveau/blob/446925796a97064e9c71f60b4f603e2ef605fe5b/license.txt),
  Bailey Hollingsworth and contributors. Compile target 5.8.0, CurseForge
  file 6379806. The linked contemporary source identifies LGPLv3 for code
  and reserves asset rights. Check each version separately.
- Minecraft, Silent Gear, TiCEX, Avaritia, Draconic Evolution, Brandon's
  Core and other installed mods and resource packs supply their own resources.

## Build tooling

The Gradle wrapper is distributed under Apache-2.0 (LICENSES/Apache-2.0.txt).
See the copyright notices in gradlew and gradlew.bat. The wrapper is part
of the source distribution and is not included in the mod JAR.
