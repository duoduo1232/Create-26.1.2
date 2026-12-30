package com.simibubi.create.foundation.render;

import java.util.function.BiFunction;
import java.util.function.Function;

import com.simibubi.create.Create;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * MC 26.1.2 port of Create's custom render types using {@link RenderPipelines} and {@link RenderSetup}.
 */
public final class RenderTypes {
	private static final RenderType ENTITY_SOLID_BLOCK_MIPPED =
		net.minecraft.client.renderer.rendertype.RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS);

	private static final RenderType ENTITY_CUTOUT_BLOCK_MIPPED =
		net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS);

	private static final RenderType ENTITY_TRANSLUCENT_BLOCK_MIPPED =
		net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentCullItemTarget(TextureAtlas.LOCATION_BLOCKS);

	private static final RenderType ADDITIVE = RenderType.create(
		createLayerName("additive"),
		RenderSetup.builder(RenderPipelines.TRANSLUCENT_BLOCK)
			.withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
			.useLightmap()
			.useOverlay()
			.createRenderSetup());

	private static final RenderType ITEM_GLOWING_SOLID =
		net.minecraft.client.renderer.rendertype.RenderTypes.itemCutout(TextureAtlas.LOCATION_BLOCKS);

	private static final RenderType ITEM_GLOWING_TRANSLUCENT =
		net.minecraft.client.renderer.rendertype.RenderTypes.itemTranslucent(TextureAtlas.LOCATION_BLOCKS);

	private static final Function<Identifier, RenderType> CHAIN = Util.memoize(texture ->
		RenderType.create(
			createLayerName("chain_conveyor_chain"),
			RenderSetup.builder(RenderPipelines.CUTOUT_BLOCK)
				.withTexture("Sampler0", texture)
				.useLightmap()
				.useOverlay()
				.createRenderSetup()));

	public static final BiFunction<Identifier, Boolean, RenderType> TRAIN_MAP = Util.memoize(RenderTypes::getTrainMap);

	private static RenderType getTrainMap(Identifier locationIn, boolean linearFiltering) {
		return RenderType.create(
			createLayerName("create_train_map"),
			RenderSetup.builder(RenderPipelines.TEXT)
				.withTexture("Sampler0", locationIn)
				.useLightmap()
				.createRenderSetup());
	}

	public static RenderType entitySolidBlockMipped() {
		return ENTITY_SOLID_BLOCK_MIPPED;
	}

	public static RenderType entityCutoutBlockMipped() {
		return ENTITY_CUTOUT_BLOCK_MIPPED;
	}

	public static RenderType entityTranslucentBlockMipped() {
		return ENTITY_TRANSLUCENT_BLOCK_MIPPED;
	}

	public static RenderType additive() {
		return ADDITIVE;
	}

	public static RenderType itemGlowingSolid() {
		return ITEM_GLOWING_SOLID;
	}

	public static RenderType itemGlowingTranslucent() {
		return ITEM_GLOWING_TRANSLUCENT;
	}

	public static RenderType chain(Identifier location) {
		return CHAIN.apply(location);
	}

	private static String createLayerName(String name) {
		return Create.ID + ":" + name;
	}

	private RenderTypes() {}
}
