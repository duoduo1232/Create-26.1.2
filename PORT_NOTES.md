# Create 26.1.2 (MIT-Code-Only Self-Port — Compiles & Jars)

This branch (`26.1.2-clean`, pushed to `duoduo1232/Create-26.1.2` branch `26.1.2`) is an **unofficial Minecraft `26.1.2` / NeoForge `26.1.2.130` (Java 25) port** of [Creators-of-Create/Create](https://github.com/Creators-of-Create/Create) (`mc1.21.1/dev`, commit `c09e7a396d1a979ccd8637fd85551fa54132c33a`).

## License & ARR Asset Compliance

- **MIT Code**: All code and files outside `./src/main/resources/assets/` are MIT-licensed by **The Create Team / The Creators of Create**. See [`LICENSE.md`](LICENSE.md).
- **ARR Assets Excluded**: `./src/main/resources/assets/` (All Rights Reserved) has been **completely stripped from both the working tree and Git history** of this branch.
- **External Assets Loader**: [`CreateExternalAssets.java`](src/main/java/com/simibubi/create/foundation/external/CreateExternalAssets.java) loads client assets read-only from a player-supplied official `create-1.21.1-6.0.10.jar` placed inside `<gamedir>/orbital_external_assets/`. No classes, mixins, metadata, or data files from the external jar are loaded.
- **Build Guard & JAR Verification**: `build.gradle` excludes `assets/create/textures/**`, `assets/create/sounds/**`, `assets/create/models/block/**`, and `assets/create/models/item/**`. Verified on `build/libs/create-26.1.2-6.0.11-port.1.jar` (`9.84 MB`, `7,788` entries):
  - `assets/create/textures/`: `0`
  - `assets/create/sounds/`: `0`
  - `assets/create/models/block/`: `0`
  - `assets/create/models/item/`: `0` (zero files under `assets/create/models/`)
  - Bundled `META-INF/jarjar/`: `Registrate-MC26.1-1.5.7.jar`, `catnip-neoforge-1.0.52+mc26.1.2.jar`, `ponder-neoforge-1.0.52+mc26.1.2.jar`.
  - Contains `META-INF/neoforge.mods.toml`, `create.mixins.json`, and `Create_LICENSE.md`.

## Build Status

- ✅ **`:compileJava` — `0` errors (`BUILD SUCCESSFUL`)** on Java 25.0.1 + Gradle 9.7.0 (100 deprecation/unchecked warnings mainly from NeoForge `IFluidHandler`/`IItemHandler` removal notices and `NBTHelper`).
- ✅ **`:jarJar` & `:jar` — `BUILD SUCCESSFUL`** (`create-26.1.2-6.0.11-port.1.jar`).
- ⏳ **In-game runtime launch test not yet run** (requires player-supplied external Create assets + full modpack instance).

## Key 26.1.2 Port Changes

- **Dependencies**: `Registrate MC26.1-1.5.7`, `Flywheel 1.0.7-mc26.1-16`, `Catnip 1.0.52+mc26.1.2`, `Ponder 1.0.52+mc26.1.2`, `JEI 29.54.0.123`, `Curios 15.0.1+26.1.2`.
- **Catnip 1.x Compat Layer** under `net.createmod.catnip.*` (`CatnipServices`, `ConfigBase`, `ConfigAnnotations`, packet payloads/registry, `TriState`, `ConflictSafeKeyMapping`).
- **MC 26.1.2 / NeoForge 26.1.2.130 Core API Migrations**:
  - `ValueInput`/`ValueOutput` save/load (`SyncedBlockEntity`, `CreateValueIo`, contraptions, entities, `SavedDataType` replacing `SavedData.Factory`).
  - `Capabilities.Item.BLOCK` / `Capabilities.Fluid.BLOCK` Transfer API (`ResourceHandler<ItemResource>` / `FluidResource`) bridged via `CreateLegacyCaps`.
  - `EntityDataSerializers.OPTIONAL_UUID` → `EntityDataSerializers.STRING` (`AbstractContraptionEntity`, `OrientedContraptionEntity`, `CarriageContraptionEntity`).
  - Rendering pipeline updated to `BlockStateModel`/`BlockAndTintGetter`/`BlockEntityRenderState`/`CameraRenderState`/`SubmitNodeCollector` (`BlockEntityRenderHelper.submitVirtual`, `SchematicRenderer`, `StationMapDecorationRenderer`, `CardboardArmorHandlerClient`, `CopycatModel`, `BeltModel` UV write-back fix).
  - Recipe/crafting APIs (`ShapedRecipe`/`StonecutterRecipe` `ItemStackTemplate`, `MechanicalCraftingRecipe`, `SequencedAssemblyRecipe`, `BlockCuttingCategory`, `TagGen.CreateTagsProvider` using `RegistrateTagsProvider.rawBuilder`).
  - `VirtualRenderWorld` updated with `playSeededSound`, `levelEvent`, `getSeaLevel`, and `getWorldBorder`.
  - `VirtualFluidBuilder` updated to Registrate MC26.1 6-arg `FluidBuilder` ctor.
  - `PlacementHelpers.register(T)` returning `T`, `PlacementOffset.placeInWorld` returning `InteractionResult`, `CampfireBlockEntity.placeFood` 3-arg, `TeleportTransition`, `EnvironmentAttributes.WATER_EVAPORATES`, `LightCoordsUtil.FULL_BRIGHT`.
- **Excluded Legacy 1.21.1 Datagen / Dev / Disabled Optional Compat** (in `build.gradle`):
  - Legacy datagen (`infrastructure/data/**`, `*RecipeGen.java`, `CreateRecipeProvider.java`, `api/data/recipe/**`, `TrainHatInfoProvider.java`, `**/*Generator.java`, `AssetLookup`, `BlockStateGen`, `DamageTypeTagGen`, `DirectionalAxisBlockStateGen`, `ModelGen`, `SpecialBlockStateGen`, `SimpleDatagenIngredient`, `SpecialCopycatPanelBlockState`).
  - Optional/dev integrations (`compat/computercraft/implementation/**`, `compat/farmersdelight/**`, `compat/ftb/**`, `compat/sodium/**`, `compat/trainmap/**`, `compat/curios/**`, `foundation/mixin/compat/xaeros/**`, `infrastructure/gametest/**`).
  - Removed 1.21.1 mixin classes (`Ingredient$ValueMixin`, `GameTestHelperAccessor`, `AgeableListModelAccessor`, `ItemModelGeneratorsAccessor`).

## Audits Completed

### Mixin Audit (`src/main/resources/create.mixins.json`)
- Removed 7 excluded/obsolete entries: `Ingredient$ValueMixin`, `accessor.GameTestHelperAccessor`, `accessor.ItemModelGeneratorsAccessor`, `accessor.AgeableListModelAccessor`, and 3 `compat.xaeros.*` mixins.
- Verified all **57 remaining mixins** have existing `.java` files, are not excluded in `build.gradle`, and target classes that exist in `minecraft-patched-26.1.2.130-merged.jar`.

### Data JSON Audit (`src/main/resources/data/` + `src/generated/resources/data/`)
- Converted **`1,874`** recipe JSON files from 1.21.1 `{"item": "..."}` / `{"tag": "..."}` to MC 26.1.2 compact format (`"mod:item"` / `"#mod:tag"`), including nested `sequenced_assembly` steps.
- Converted **`4`** multi-item list recipe files (`tree_fertilizer`, `track_observer_from_other_plates`, `environmental/dirt_path`, `pressing/path`) to flat string arrays, and **`sequenced_assembly/track.json`** to `neoforge:compound` (`children: ["#c:nuggets/iron", "#c:nuggets/zinc"]`).
- Final scan across **`4,547`** data JSON files:
  - Bad JSON: **`0`**
  - Legacy attribute IDs (`generic.*`/`player.*`/`zombie.*`): **`0`**
  - Legacy `{"item"}`/`{"tag"}` ingredient objects: **`0`**

## Known Follow-Ups for First In-Game Test

- Verify visual rendering once official Create assets are placed in `<gamedir>/orbital_external_assets/`:
  - `AnimatedKinetics` / JEI preview partial models (`GuiGameElement.of(PartialModel)` removed in Catnip 1.0.52).
  - `RenderHighlightEvent.Block` / `RenderTooltipEvent.Color` removed in NeoForge 26.1.2 (block outline/tooltip overlays).
  - `CardboardArmorStealthOverlay` and `LayeredArmorItem` (legacy 1.21.1 `BaseArmorItem` body removed).
  - `CopycatModel` emissivity flag (handled via `BlockStateModel` materialFlags in 26.1.2).
  - `assets/create/items/*.json` item definition files (expected from MC 1.21.4+ client resource pack / external asset adapter when testing with official 1.21.1 assets).
  - Fluid recipe JSONs using legacy `{"type": "neoforge:tag", "amount": ..., "tag": ...}` rely on `FluidIngredientOld.CODEC` fallback — verify loading in-game.
  - Some NeoForge `IFluidHandler`/`IItemHandler` deprecation warnings remain (bridged via `CreateLegacyCaps`).

## Credits

- Original mod by **simibubi** and **The Create Team / The Creators of Create**.
- Unofficial `26.1.2` port by **duoduo1232** (for the **《星环工厂》Orbital Factory** pack).
