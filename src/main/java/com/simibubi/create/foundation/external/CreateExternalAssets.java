package com.simibubi.create.foundation.external;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.simibubi.create.Create;

import net.minecraft.SharedConstants;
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
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Loads Create's All-Rights-Reserved client assets (textures, models, sounds, etc.)
 * from a user-supplied official {@code create-1.21.1-*.jar} placed in
 * {@code <gamedir>/orbital_external_assets/}.
 *
 * <p>Only entries under {@code assets/create/} are exposed as a client resource pack.
 * No classes, mixins, metadata, or data files from the external jar are ever loaded.
 */
public final class CreateExternalAssets {

	private static final Logger LOGGER = LogUtils.getLogger();
	public static final String EXTERNAL_DIR_NAME = "orbital_external_assets";
	private static final String ASSET_PREFIX = "assets/create/";

	private CreateExternalAssets() {
	}

	public static void onAddPackFinders(AddPackFindersEvent event) {
		if (event.getPackType() != PackType.CLIENT_RESOURCES) {
			return;
		}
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
		PackSelectionConfig selection = new PackSelectionConfig(true, Pack.Position.TOP, true);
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
		event.addRepositorySource(consumer -> {
			Pack pack = Pack.readMetaAndCreate(location, supplier, PackType.CLIENT_RESOURCES, selection);
			if (pack != null) {
				consumer.accept(pack);
			}
		});
	}

	@Nullable
	private static Path findExternalCreateJar() {
		Path dir = FMLPaths.GAMEDIR.get().resolve(EXTERNAL_DIR_NAME);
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

	private static final class ExternalAssetsPackResources implements PackResources {

		private final PackLocationInfo location;
		private final Path jarPath;
		@Nullable
		private ZipFile zip;

		private ExternalAssetsPackResources(PackLocationInfo location, Path jarPath) {
			this.location = location;
			this.jarPath = jarPath;
			try {
				this.zip = new ZipFile(jarPath.toFile());
			} catch (IOException e) {
				LOGGER.error("[Create 26.1.2] Failed to open external assets jar {}", jarPath, e);
			}
		}

		@Nullable
		@Override
		public IoSupplier<InputStream> getRootResource(String... elements) {
			return null;
		}

		@Nullable
		@Override
		public IoSupplier<InputStream> getResource(PackType packType, Identifier id) {
			if (packType != PackType.CLIENT_RESOURCES || !Create.ID.equals(id.getNamespace()) || zip == null) {
				return null;
			}
			String entryName = ASSET_PREFIX + id.getPath();
			ZipEntry entry = zip.getEntry(entryName);
			if (entry == null || entry.isDirectory()) {
				return null;
			}
			return () -> zip.getInputStream(entry);
		}

		@Override
		public void listResources(PackType packType, String namespace, String path, ResourceOutput output) {
			if (packType != PackType.CLIENT_RESOURCES || !Create.ID.equals(namespace) || zip == null) {
				return;
			}
			String prefix = path.isEmpty() ? ASSET_PREFIX : ASSET_PREFIX + path + "/";
			Enumeration<? extends ZipEntry> entries = zip.entries();
			while (entries.hasMoreElements()) {
				ZipEntry entry = entries.nextElement();
				if (entry.isDirectory()) {
					continue;
				}
				String name = entry.getName();
				if (!name.startsWith(prefix)) {
					continue;
				}
				Identifier id = Identifier.tryBuild(Create.ID, name.substring(ASSET_PREFIX.length()));
				if (id != null) {
					output.accept(id, () -> zip.getInputStream(entry));
				}
			}
		}

		@Override
		public Set<String> getNamespaces(PackType packType) {
			return packType == PackType.CLIENT_RESOURCES ? Set.of(Create.ID) : Collections.emptySet();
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
