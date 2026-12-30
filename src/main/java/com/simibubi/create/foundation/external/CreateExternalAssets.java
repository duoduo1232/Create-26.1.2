package com.simibubi.create.foundation.external;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.Create;
import com.simibubi.create.content.equipment.clipboard.ClipboardContent;
import com.simibubi.create.content.equipment.clipboard.ClipboardOverrides.ClipboardType;

import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Loads Create's All-Rights-Reserved client assets (textures, models, sounds, etc.)
 * from a user-supplied official {@code create-1.21.1-*.jar} placed in
 * {@code <gamedir>/orbital_external_assets/} and adapts 1.21.1 client assets to
 * MC 26.1.2 formats at runtime.
 *
 * <p>Only client resources under {@code assets/create/} (excluding incompatible 1.21.1
 * shaders/post-effects) and {@code assets/minecraft/atlases/blocks.json} are exposed.
 * No classes, mixins, metadata, or server {@code data/} files from the external jar are ever loaded.
 */
public final class CreateExternalAssets {

	private static final Logger LOGGER = LogUtils.getLogger();
	public static final String EXTERNAL_DIR_NAME = "orbital_external_assets";

	private static final String MINECRAFT_NAMESPACE = "minecraft";
	private static final String CREATE_ASSET_PREFIX = "assets/create/";
	private static final String ITEM_MODEL_PREFIX = "models/item/";
	private static final String ARMOR_TEXTURE_PREFIX = "textures/models/armor/";
	private static final String ARMOR_LAYER_1_SUFFIX = "_layer_1.png";
	private static final String ARMOR_LAYER_2_SUFFIX = "_layer_2.png";
	private static final String BLOCKS_ATLAS_REL_PATH = "atlases/blocks.json";
	private static final String BLOCKS_ATLAS_ZIP_PATH = "assets/minecraft/" + BLOCKS_ATLAS_REL_PATH;

	private static final Set<String> CARDBOARD_ARMOR_ITEMS = Set.of(
		"cardboard_helmet",
		"cardboard_chestplate",
		"cardboard_leggings",
		"cardboard_boots"
	);

	private static final List<String> CARDBOARD_TRIM_MATERIALS = List.of(
		"quartz",
		"iron",
		"netherite",
		"redstone",
		"copper",
		"gold",
		"emerald",
		"diamond",
		"lapis",
		"amethyst"
	);

	private static final List<String> EQUIPMENT_ASSETS = List.of("copper", "cardboard");

	private static final byte[] SYNTHESIZED_BLOCKS_ATLAS = (
		"{\"sources\":[{\"type\":\"minecraft:directory\",\"source\":\"fluid\",\"prefix\":\"fluid/\"}]}"
	).getBytes(StandardCharsets.UTF_8);

	static final PackSelectionConfig PACK_SELECTION_CONFIG =
		new PackSelectionConfig(true, Pack.Position.BOTTOM, false);

	private CreateExternalAssets() {
	}

	public static void onRegisterSelectItemModelProperties(RegisterSelectItemModelPropertyEvent event) {
		event.register(ClipboardType.ID, ClipboardTypeSelectProperty.TYPE);
	}

	public static void onAddPackFinders(AddPackFindersEvent event) {
		if (event.getPackType() != PackType.CLIENT_RESOURCES) {
			return;
		}
		event.addRepositorySource(consumer -> {
			Path jarPath = findExternalCreateJar();
			if (jarPath == null) {
				LOGGER.warn("[Create 26.1.2] Missing external assets jar! Please place official create-1.21.1-6.0.10.jar into {}/",
					FMLPaths.GAMEDIR.get().resolve(EXTERNAL_DIR_NAME));
				return;
			}
			LOGGER.info("[Create 26.1.2] Loading ARR client assets read-only from {}", jarPath);
			PackLocationInfo location = new PackLocationInfo(
				"create_external_assets",
				Component.literal("Create External Assets (User-Supplied)"),
				PackSource.BUILT_IN,
				Optional.empty()
			);
			Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
				@Override
				public PackResources openPrimary(PackLocationInfo info) {
					return new ExternalAssetsPackResources(info, jarPath);
				}

				@Override
				public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
					return new ExternalAssetsPackResources(info, jarPath);
				}
			};
			Pack pack = Pack.readMetaAndCreate(location, supplier, PackType.CLIENT_RESOURCES, PACK_SELECTION_CONFIG);
			if (pack != null) {
				consumer.accept(pack);
			}
		});
	}

	@Nullable
	private static Path findExternalCreateJar() {
		return findExternalCreateJar(FMLPaths.GAMEDIR.get().resolve(EXTERNAL_DIR_NAME));
	}

	@Nullable
	static Path findExternalCreateJar(Path dir) {
		try {
			Files.createDirectories(dir);
			try (var stream = Files.list(dir)) {
				return stream
					.filter(Files::isRegularFile)
					.filter(p -> {
						String name = p.getFileName().toString().toLowerCase();
						return name.startsWith("create-") && name.endsWith(".jar");
					})
					.sorted()
					.findFirst()
					.orElse(null);
			}
		} catch (IOException e) {
			LOGGER.error("[Create 26.1.2] Failed to scan external assets folder {}", dir, e);
			return null;
		}
	}

	static boolean isBlockedCreateAssetPath(String relativePath) {
		return relativePath.equals("shaders")
			|| relativePath.startsWith("shaders/")
			|| relativePath.equals("post_effect")
			|| relativePath.startsWith("post_effect/");
	}

	private static String normalizeListPrefix(String path) {
		if (path.isEmpty()) {
			return "";
		}
		return path.endsWith("/") ? path : path + "/";
	}

	private static byte[] buildSimpleItemDefinition(String itemName) {
		String json = "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"create:item/" + itemName + "\"}}";
		return json.getBytes(StandardCharsets.UTF_8);
	}

	private static byte[] buildClipboardItemDefinition() {
		String json = "{"
			+ "\"model\":{"
			+ "\"type\":\"minecraft:select\","
			+ "\"property\":\"create:clipboard_type\","
			+ "\"cases\":["
			+ "{\"when\":\"empty\",\"model\":{\"type\":\"minecraft:model\",\"model\":\"create:item/clipboard_0\"}},"
			+ "{\"when\":\"written\",\"model\":{\"type\":\"minecraft:model\",\"model\":\"create:item/clipboard_1\"}},"
			+ "{\"when\":\"editing\",\"model\":{\"type\":\"minecraft:model\",\"model\":\"create:item/clipboard_2\"}}"
			+ "],"
			+ "\"fallback\":{\"type\":\"minecraft:model\",\"model\":\"create:item/clipboard_0\"}"
			+ "}"
			+ "}";
		return json.getBytes(StandardCharsets.UTF_8);
	}

	private static byte[] buildCardboardTrimItemDefinition(String itemName) {
		StringBuilder sb = new StringBuilder(1024);
		sb.append("{\"model\":{\"type\":\"minecraft:select\",\"property\":\"minecraft:trim_material\",\"cases\":[");
		for (int i = 0; i < CARDBOARD_TRIM_MATERIALS.size(); i++) {
			String material = CARDBOARD_TRIM_MATERIALS.get(i);
			if (i > 0) {
				sb.append(',');
			}
			sb.append("{\"when\":\"minecraft:").append(material)
				.append("\",\"model\":{\"type\":\"minecraft:model\",\"model\":\"create:item/")
				.append(itemName).append('_').append(material).append("_trim\"}}");
		}
		sb.append("],\"fallback\":{\"type\":\"minecraft:model\",\"model\":\"create:item/")
			.append(itemName).append("\"}}}");
		return sb.toString().getBytes(StandardCharsets.UTF_8);
	}

	private static byte[] buildEquipmentDefinition(String materialName) {
		String json = "{\"layers\":{"
			+ "\"humanoid\":[{\"texture\":\"create:" + materialName + "\"}],"
			+ "\"humanoid_leggings\":[{\"texture\":\"create:" + materialName + "\"}]"
			+ "}}";
		return json.getBytes(StandardCharsets.UTF_8);
	}

	/**
	 * Custom MC 26.1.2 {@link SelectItemModelProperty} selecting clipboard model variants
	 * from {@link AllDataComponents#CLIPBOARD_CONTENT} (falling back to legacy
	 * {@link AllDataComponents#CLIPBOARD_TYPE} if present).
	 */
	public record ClipboardTypeSelectProperty() implements SelectItemModelProperty<ClipboardType> {

		public static final SelectItemModelProperty.Type<ClipboardTypeSelectProperty, ClipboardType> TYPE =
			SelectItemModelProperty.Type.create(
				MapCodec.unit(new ClipboardTypeSelectProperty()),
				ClipboardType.CODEC
			);

		@Override
		public ClipboardType get(
			ItemStack stack,
			@Nullable ClientLevel level,
			@Nullable LivingEntity owner,
			int seed,
			ItemDisplayContext displayContext
		) {
			ClipboardContent content = stack.get(AllDataComponents.CLIPBOARD_CONTENT);
			if (content != null) {
				return content.type();
			}
			@SuppressWarnings("deprecation")
			ClipboardType legacy = stack.get(AllDataComponents.CLIPBOARD_TYPE);
			return legacy != null ? legacy : ClipboardType.EMPTY;
		}

		@Override
		public Codec<ClipboardType> valueCodec() {
			return ClipboardType.CODEC;
		}

		@Override
		public SelectItemModelProperty.Type<? extends SelectItemModelProperty<ClipboardType>, ClipboardType> type() {
			return TYPE;
		}
	}

	static final class ExternalAssetsPackResources implements PackResources {

		private final PackLocationInfo location;
		private final Path jarPath;
		private final Object zipLock = new Object();

		@Nullable
		private ZipFile zip;
		private boolean closed;

		private final Map<String, ZipEntry> createEntries;
		private final Map<String, byte[]> virtualCreateResources;
		private final Map<String, ZipEntry> remappedArmorEntries;
		@Nullable
		private final ZipEntry blocksAtlasEntry;
		@Nullable
		private final byte[] virtualBlocksAtlas;

		ExternalAssetsPackResources(PackLocationInfo location, Path jarPath) {
			this.location = location;
			this.jarPath = jarPath;

			Map<String, ZipEntry> indexedCreateEntries = new LinkedHashMap<>();
			Map<String, byte[]> synthesizedCreate = new LinkedHashMap<>();
			Map<String, ZipEntry> remappedArmor = new LinkedHashMap<>();
			ZipEntry foundBlocksAtlas = null;
			byte[] synthesizedAtlas = null;

			try {
				ZipFile opened = new ZipFile(jarPath.toFile());
				this.zip = opened;

				Map<String, ZipEntry> armorLayer1 = new HashMap<>();
				Map<String, ZipEntry> armorLayer2 = new HashMap<>();
				Set<String> itemModelNames = new HashSet<>();

				Enumeration<? extends ZipEntry> entries = opened.entries();
				while (entries.hasMoreElements()) {
					ZipEntry entry = entries.nextElement();
					if (entry.isDirectory()) {
						continue;
					}
					String name = entry.getName();
					if (BLOCKS_ATLAS_ZIP_PATH.equals(name)) {
						foundBlocksAtlas = entry;
						continue;
					}
					if (!name.startsWith(CREATE_ASSET_PREFIX)) {
						continue;
					}
					String relPath = name.substring(CREATE_ASSET_PREFIX.length());
					if (isBlockedCreateAssetPath(relPath)) {
						continue;
					}
					indexedCreateEntries.put(relPath, entry);

					if (relPath.startsWith(ITEM_MODEL_PREFIX) && relPath.endsWith(".json")) {
						String itemName = relPath.substring(
							ITEM_MODEL_PREFIX.length(),
							relPath.length() - ".json".length()
						);
						if (!itemName.isEmpty() && itemName.indexOf('/') < 0) {
							itemModelNames.add(itemName);
						}
					} else if (relPath.startsWith(ARMOR_TEXTURE_PREFIX)) {
						String fileName = relPath.substring(ARMOR_TEXTURE_PREFIX.length());
						if (fileName.indexOf('/') < 0) {
							if (fileName.endsWith(ARMOR_LAYER_1_SUFFIX)) {
								String base = fileName.substring(0, fileName.length() - ARMOR_LAYER_1_SUFFIX.length());
								armorLayer1.put(base, entry);
							} else if (fileName.endsWith(ARMOR_LAYER_2_SUFFIX)) {
								String base = fileName.substring(0, fileName.length() - ARMOR_LAYER_2_SUFFIX.length());
								armorLayer2.put(base, entry);
							}
						}
					}
				}

				// 1. Synthesize MC 26.1.2 assets/create/items/*.json definitions
				for (String itemName : itemModelNames) {
					String itemDefPath = "items/" + itemName + ".json";
					if (indexedCreateEntries.containsKey(itemDefPath)) {
						continue;
					}
					if ("clipboard".equals(itemName)) {
						synthesizedCreate.put(itemDefPath, buildClipboardItemDefinition());
					} else if (CARDBOARD_ARMOR_ITEMS.contains(itemName)) {
						synthesizedCreate.put(itemDefPath, buildCardboardTrimItemDefinition(itemName));
					} else {
						synthesizedCreate.put(itemDefPath, buildSimpleItemDefinition(itemName));
					}
				}

				// 2. Synthesize MC 26.1.2 assets/create/equipment/{copper,cardboard}.json
				for (String equipmentName : EQUIPMENT_ASSETS) {
					String equipmentPath = "equipment/" + equipmentName + ".json";
					if (!indexedCreateEntries.containsKey(equipmentPath)) {
						synthesizedCreate.put(equipmentPath, buildEquipmentDefinition(equipmentName));
					}
				}

				// 3. Remap 1.21.1 textures/models/armor/*_layer_{1,2}.png to 26.1.2 entity equipment paths
				for (Map.Entry<String, ZipEntry> e : armorLayer1.entrySet()) {
					String targetPath = "textures/entity/equipment/humanoid/" + e.getKey() + ".png";
					if (!indexedCreateEntries.containsKey(targetPath)) {
						remappedArmor.put(targetPath, e.getValue());
					}
				}
				for (Map.Entry<String, ZipEntry> e : armorLayer2.entrySet()) {
					String targetPath = "textures/entity/equipment/humanoid_leggings/" + e.getKey() + ".png";
					if (!indexedCreateEntries.containsKey(targetPath)) {
						remappedArmor.put(targetPath, e.getValue());
					}
				}

				// Official Create 1.21.1 names copper diving armor textures copper_diving_layer_{1,2}.png;
				// alias them to copper.png when copper_layer_{1,2}.png is absent.
				String copperHumanoid = "textures/entity/equipment/humanoid/copper.png";
				if (!indexedCreateEntries.containsKey(copperHumanoid) && !remappedArmor.containsKey(copperHumanoid)) {
					ZipEntry copperDiving1 = armorLayer1.get("copper_diving");
					if (copperDiving1 != null) {
						remappedArmor.put(copperHumanoid, copperDiving1);
					}
				}
				String copperLeggings = "textures/entity/equipment/humanoid_leggings/copper.png";
				if (!indexedCreateEntries.containsKey(copperLeggings) && !remappedArmor.containsKey(copperLeggings)) {
					ZipEntry fallback = armorLayer2.get("copper_diving");
					if (fallback == null) {
						fallback = armorLayer1.get("copper");
					}
					if (fallback == null) {
						fallback = armorLayer1.get("copper_diving");
					}
					if (fallback != null) {
						remappedArmor.put(copperLeggings, fallback);
					}
				}

				if (foundBlocksAtlas == null) {
					synthesizedAtlas = SYNTHESIZED_BLOCKS_ATLAS;
				}
			} catch (IOException e) {
				LOGGER.error("[Create 26.1.2] Failed to open external assets jar {}", jarPath, e);
			}

			this.createEntries = Collections.unmodifiableMap(indexedCreateEntries);
			this.virtualCreateResources = Collections.unmodifiableMap(synthesizedCreate);
			this.remappedArmorEntries = Collections.unmodifiableMap(remappedArmor);
			this.blocksAtlasEntry = foundBlocksAtlas;
			this.virtualBlocksAtlas = synthesizedAtlas;
		}

		private IoSupplier<InputStream> createZipEntrySupplier(ZipEntry entry) {
			return () -> {
				byte[] data;
				synchronized (zipLock) {
					if (closed || zip == null) {
						throw new IOException("External assets zip is closed: " + jarPath);
					}
					try (InputStream in = zip.getInputStream(entry)) {
						data = in.readAllBytes();
					}
				}
				return new ByteArrayInputStream(data);
			};
		}

		private static IoSupplier<InputStream> createByteSupplier(byte[] data) {
			return () -> new ByteArrayInputStream(data);
		}

		@Nullable
		@Override
		public IoSupplier<InputStream> getRootResource(String... elements) {
			return null;
		}

		@Nullable
		@Override
		public IoSupplier<InputStream> getResource(PackType packType, Identifier id) {
			if (packType != PackType.CLIENT_RESOURCES) {
				return null;
			}
			String namespace = id.getNamespace();
			String relPath = id.getPath();

			if (MINECRAFT_NAMESPACE.equals(namespace)) {
				if (!BLOCKS_ATLAS_REL_PATH.equals(relPath)) {
					return null;
				}
				if (blocksAtlasEntry != null) {
					return createZipEntrySupplier(blocksAtlasEntry);
				}
				return virtualBlocksAtlas != null ? createByteSupplier(virtualBlocksAtlas) : null;
			}

			if (!Create.ID.equals(namespace) || isBlockedCreateAssetPath(relPath)) {
				return null;
			}

			ZipEntry directEntry = createEntries.get(relPath);
			if (directEntry != null) {
				return createZipEntrySupplier(directEntry);
			}

			byte[] virtualBytes = virtualCreateResources.get(relPath);
			if (virtualBytes != null) {
				return createByteSupplier(virtualBytes);
			}

			ZipEntry remappedEntry = remappedArmorEntries.get(relPath);
			if (remappedEntry != null) {
				return createZipEntrySupplier(remappedEntry);
			}

			return null;
		}

		@Override
		public void listResources(PackType packType, String namespace, String path, ResourceOutput output) {
			if (packType != PackType.CLIENT_RESOURCES) {
				return;
			}
			String prefix = normalizeListPrefix(path);

			if (MINECRAFT_NAMESPACE.equals(namespace)) {
				if (BLOCKS_ATLAS_REL_PATH.startsWith(prefix)) {
					Identifier id = Identifier.tryBuild(MINECRAFT_NAMESPACE, BLOCKS_ATLAS_REL_PATH);
					if (id != null) {
						if (blocksAtlasEntry != null) {
							output.accept(id, createZipEntrySupplier(blocksAtlasEntry));
						} else if (virtualBlocksAtlas != null) {
							output.accept(id, createByteSupplier(virtualBlocksAtlas));
						}
					}
				}
				return;
			}

			if (!Create.ID.equals(namespace)) {
				return;
			}

			Set<String> emitted = new HashSet<>();

			for (Map.Entry<String, ZipEntry> e : createEntries.entrySet()) {
				String relPath = e.getKey();
				if (!relPath.startsWith(prefix) || isBlockedCreateAssetPath(relPath)) {
					continue;
				}
				Identifier id = Identifier.tryBuild(Create.ID, relPath);
				if (id != null && emitted.add(relPath)) {
					output.accept(id, createZipEntrySupplier(e.getValue()));
				}
			}

			for (Map.Entry<String, byte[]> e : virtualCreateResources.entrySet()) {
				String relPath = e.getKey();
				if (!relPath.startsWith(prefix) || isBlockedCreateAssetPath(relPath)) {
					continue;
				}
				Identifier id = Identifier.tryBuild(Create.ID, relPath);
				if (id != null && emitted.add(relPath)) {
					output.accept(id, createByteSupplier(e.getValue()));
				}
			}

			for (Map.Entry<String, ZipEntry> e : remappedArmorEntries.entrySet()) {
				String relPath = e.getKey();
				if (!relPath.startsWith(prefix) || isBlockedCreateAssetPath(relPath)) {
					continue;
				}
				Identifier id = Identifier.tryBuild(Create.ID, relPath);
				if (id != null && emitted.add(relPath)) {
					output.accept(id, createZipEntrySupplier(e.getValue()));
				}
			}
		}

		@Override
		public Set<String> getNamespaces(PackType packType) {
			return packType == PackType.CLIENT_RESOURCES
				? Set.of(Create.ID, MINECRAFT_NAMESPACE)
				: Collections.emptySet();
		}

		@SuppressWarnings("unchecked")
		@Nullable
		@Override
		public <T> T getMetadataSection(MetadataSectionType<T> type) {
			if (type == PackMetadataSection.CLIENT_TYPE || type == PackMetadataSection.FALLBACK_TYPE) {
				PackFormat current = SharedConstants.getCurrentVersion().packVersion(PackType.CLIENT_RESOURCES);
				return (T) new PackMetadataSection(
					Component.literal("Create External Assets (User-Supplied)"),
					new InclusiveRange<>(current, current)
				);
			}
			return null;
		}

		@Override
		public PackLocationInfo location() {
			return location;
		}

		@Override
		public void close() {
			synchronized (zipLock) {
				closed = true;
				if (zip != null) {
					try {
						zip.close();
					} catch (IOException ignored) {
					}
					zip = null;
				}
			}
		}
	}
}
