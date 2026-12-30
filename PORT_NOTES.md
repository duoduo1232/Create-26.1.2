# Create 26.1.2 (WIP MIT-Code-Only Port)

This branch is an **in-progress, unofficial Minecraft `26.1.2` / NeoForge `26.1.2.130` (Java 25) port** of [Creators-of-Create/Create](https://github.com/Creators-of-Create/Create) (`mc1.21.1/dev`, commit `c09e7a396d1a979ccd8637fd85551fa54132c33a`).

## License & ARR Asset Compliance

- **MIT Code**: All code and files outside `./src/main/resources/assets/` are MIT-licensed by **The Create Team / The Creators of Create**. See [`LICENSE.md`](LICENSE.md).
- **ARR Assets Excluded**: `./src/main/resources/assets/` (All Rights Reserved) has been **completely stripped from both the working tree and Git history** of this branch.
- **External Assets Loader**: [`CreateExternalAssets.java`](src/main/java/com/simibubi/create/foundation/external/CreateExternalAssets.java) loads client assets read-only from a player-supplied official `create-1.21.1-6.0.10.jar` placed inside `<gamedir>/orbital_external_assets/`. No classes, mixins, metadata, or data files from the external jar are loaded.
- **Build Guard**: `build.gradle` excludes `assets/create/textures/**`, `assets/create/sounds/**`, `assets/create/models/block/**`, and `assets/create/models/item/**` from built JARs.

## Current Port Status (WIP — Does Not Compile Yet)

- ✅ Official `26.1.2` dependencies configured and resolved:
  - `Registrate MC26.1-1.5.7` (`maven.gegy.dev/releases`)
  - `Flywheel 1.0.7-mc26.1-16` (`maven.createmod.net`)
  - `Catnip 1.0.52+mc26.1.2` (`maven.createmod.net`)
  - `Ponder 1.0.52+mc26.1.2` (`maven.createmod.net`)
  - `JEI 29.54.0.123`, `Curios 15.0.1+26.1.2`
- ✅ `META-INF/accesstransformer.cfg` updated (`createMinecraftArtifacts` passes on MC `26.1.2` / NeoForge `26.1.2.130`).
- ✅ `CreateExternalAssets` loader wired into `CreateClient`.
- ✅ First mechanical pass completed across 1,134 Java files (2,141 Catnip/Ponder/Flywheel import remaps + 2,503 MC `26.1.2` renames).
- ⏳ Remaining `:compileJava` errors: capped at `5,000` (est. 8,000–12,000 full):
  - `Catnip 1.0.52` Services / Config / Networking v2 rewrite (~650+ hits)
  - `CompoundTag` `Optional` getters & `ValueInput`/`ValueOutput` (~1,144+ hits)
  - NeoForge Transfer API, `ModelData`/`BakedModel`, `BlockEntityRenderer` render states, `ArmorItem`/`armortrim`, `LayeredDraw`, `Level.random` -> `getRandom()`, `Inventory.selected`
  - 70 Mixins & 2,625 generated JSONs not yet migrated/tested.

## Credits

- Original mod by **simibubi** and **The Create Team / The Creators of Create**.
- Unofficial `26.1.2` port WIP by **duoduo1232** (for the **《星环工厂》Orbital Factory** pack).
