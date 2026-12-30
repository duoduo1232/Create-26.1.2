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
- ✅ Local Catnip 1.x compat layer implemented under `net.createmod.catnip.*` (`CatnipServices`, `ConfigBase`, `ConfigAnnotations`, `BasePacketPayload`/`ServerboundPacketPayload`/`ClientboundPacketPayload`/`CatnipPacketRegistry`, `TriState`, `ConflictSafeKeyMapping`).
- ✅ `CreateNbtHelper` (`writeEnum`/`readEnum`, `putUUID`/`getUUID`/`hasUUID`, `writeBlockPos`, `saveOptional`/`parseOptional`), `SyncedBlockEntity` `ValueInput`/`ValueOutput` ↔ `CompoundTag` bridge, and `CreateLang.CreateLangBuilder.forGoggles` added.
- ✅ Mechanical migrations completed (Catnip/Ponder/Flywheel remaps, MC `26.1.2` renames, `ModelData` package move, `BlockAndTintGetter`, `Util`, `BakedQuad`, `ArmorMaterial`, `LightCoordsUtil`, `ItemUseAnimation`, `ContainerInput`, `FogRenderer`, `RenderTypes`, `getUnitVec3i()`, `sendOverlayMessage`/`sendSystemMessage`, `TRY_WITH_EMPTY_HAND`, `getRandom()`, `getSelectedSlot()`, `CC:Tweaked` peripheral strip, `gametest` excluded).
- ⏳ Remaining `:compileJava` errors: **`2,578`** (down from `5,000+` capped / est. 8,000–12,000!) across **`576` of `2,016`** Java files:
  - Datagen/Generators/Providers (`RegistrateBlockstateProvider`, `ModelFile`, `ConfiguredModel`, `RegistrateRecipeProvider`): ~309 errors
  - `BakedModel` / `BlockStateModel` / `BakedModelWrapper` & renderers (`AllBlockEntityTypes` 100 errors): ~150+ errors
  - `Capabilities.ItemHandler`/`FluidHandler` → `Capabilities.Item`/`Fluid` Transfer API: ~86+ errors
  - `InteractionResultHolder`, `ArmorItem`, `INBTSerializable`/`IAttachmentSerializer`, `RecipeSerializer` record conversion (5 files), remaining `CompoundTag` `Optional` getters.
  - 70 Mixins & 2,625 generated JSONs not yet audited/tested.

## Credits

- Original mod by **simibubi** and **The Create Team / The Creators of Create**.
- Unofficial `26.1.2` port WIP by **duoduo1232** (for the **《星环工厂》Orbital Factory** pack).
