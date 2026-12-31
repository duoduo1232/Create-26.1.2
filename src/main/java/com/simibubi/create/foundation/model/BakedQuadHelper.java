package com.simibubi.create.foundation.model;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * MC 26.1.2 port of Create's BakedQuad helper matching the new {@link BakedQuad} record layout.
 */
public final class BakedQuadHelper {

	public static final VertexFormat FORMAT = DefaultVertexFormat.BLOCK;
	public static final int VERTEX_STRIDE = FORMAT.getVertexSize() / 4;

	public static final int X_OFFSET = 0;
	public static final int Y_OFFSET = 1;
	public static final int Z_OFFSET = 2;
	public static final int COLOR_OFFSET = 3;
	public static final int U_OFFSET = 4;
	public static final int V_OFFSET = 5;
	public static final int LIGHT_OFFSET = 6;
	public static final int NORMAL_OFFSET = 7;

	private BakedQuadHelper() {}

	public static BakedQuad clone(BakedQuad quad) {
		return new BakedQuad(
			new Vector3f(quad.position0()),
			new Vector3f(quad.position1()),
			new Vector3f(quad.position2()),
			new Vector3f(quad.position3()),
			quad.packedUV0(),
			quad.packedUV1(),
			quad.packedUV2(),
			quad.packedUV3(),
			quad.direction(),
			quad.materialInfo(),
			quad.bakedNormals(),
			quad.bakedColors()
		);
	}

	public static BakedQuad cloneWithCustomGeometry(BakedQuad quad, int[] vertexData) {
		return cloneWithCustomGeometry(quad, vertexData, quad.materialInfo());
	}

	public static BakedQuad cloneWithCustomGeometry(BakedQuad quad, int[] vertexData, TextureAtlasSprite sprite) {
		BakedQuad.MaterialInfo info = quad.materialInfo();
		if (sprite != null && sprite != info.sprite()) {
			info = new BakedQuad.MaterialInfo(
				sprite,
				info.layer(),
				info.itemRenderType(),
				info.tintIndex(),
				info.shade(),
				info.lightEmission(),
				info.ambientOcclusion()
			);
		}
		return cloneWithCustomGeometry(quad, vertexData, info);
	}

	public static BakedQuad cloneWithCustomGeometry(BakedQuad quad, int[] vertexData, BakedQuad.MaterialInfo materialInfo) {
		Vector3fc p0 = new Vector3f(Float.intBitsToFloat(vertexData[X_OFFSET]), Float.intBitsToFloat(vertexData[Y_OFFSET]), Float.intBitsToFloat(vertexData[Z_OFFSET]));
		Vector3fc p1 = new Vector3f(Float.intBitsToFloat(vertexData[VERTEX_STRIDE + X_OFFSET]), Float.intBitsToFloat(vertexData[VERTEX_STRIDE + Y_OFFSET]), Float.intBitsToFloat(vertexData[VERTEX_STRIDE + Z_OFFSET]));
		Vector3fc p2 = new Vector3f(Float.intBitsToFloat(vertexData[2 * VERTEX_STRIDE + X_OFFSET]), Float.intBitsToFloat(vertexData[2 * VERTEX_STRIDE + Y_OFFSET]), Float.intBitsToFloat(vertexData[2 * VERTEX_STRIDE + Z_OFFSET]));
		Vector3fc p3 = new Vector3f(Float.intBitsToFloat(vertexData[3 * VERTEX_STRIDE + X_OFFSET]), Float.intBitsToFloat(vertexData[3 * VERTEX_STRIDE + Y_OFFSET]), Float.intBitsToFloat(vertexData[3 * VERTEX_STRIDE + Z_OFFSET]));
		return new BakedQuad(
			p0, p1, p2, p3,
			packUV(getU(vertexData, 0), getV(vertexData, 0)),
			packUV(getU(vertexData, 1), getV(vertexData, 1)),
			packUV(getU(vertexData, 2), getV(vertexData, 2)),
			packUV(getU(vertexData, 3), getV(vertexData, 3)),
			quad.direction(),
			materialInfo,
			quad.bakedNormals(),
			quad.bakedColors()
		);
	}

	public static BakedQuad withLightEmission(BakedQuad quad, int lightEmission) {
		BakedQuad.MaterialInfo info = quad.materialInfo();
		if (info.lightEmission() >= lightEmission)
			return quad;
		BakedQuad.MaterialInfo emissiveInfo = new BakedQuad.MaterialInfo(
			info.sprite(),
			info.layer(),
			info.itemRenderType(),
			info.tintIndex(),
			info.shade(),
			lightEmission,
			info.ambientOcclusion()
		);
		return new BakedQuad(
			quad.position0(),
			quad.position1(),
			quad.position2(),
			quad.position3(),
			quad.packedUV0(),
			quad.packedUV1(),
			quad.packedUV2(),
			quad.packedUV3(),
			quad.direction(),
			emissiveInfo,
			quad.bakedNormals(),
			quad.bakedColors()
		);
	}

	public static int[] toVertices(BakedQuad quad) {
		int[] data = new int[4 * VERTEX_STRIDE];
		for (int i = 0; i < 4; i++) {
			Vector3fc pos = quad.position(i);
			setXYZ(data, i, new Vec3(pos.x(), pos.y(), pos.z()));
			long uv = quad.packedUV(i);
			setU(data, i, Float.intBitsToFloat((int) (uv >>> 32)));
			setV(data, i, Float.intBitsToFloat((int) uv));
		}
		return data;
	}

	private static long packUV(float u, float v) {
		return ((long) Float.floatToRawIntBits(u) << 32) | (Float.floatToRawIntBits(v) & 0xFFFFFFFFL);
	}

	public static Vec3 getXYZ(int[] vertexData, int vertex) {
		float x = Float.intBitsToFloat(vertexData[vertex * VERTEX_STRIDE + X_OFFSET]);
		float y = Float.intBitsToFloat(vertexData[vertex * VERTEX_STRIDE + Y_OFFSET]);
		float z = Float.intBitsToFloat(vertexData[vertex * VERTEX_STRIDE + Z_OFFSET]);
		return new Vec3(x, y, z);
	}

	public static void setXYZ(int[] vertexData, int vertex, Vec3 xyz) {
		vertexData[vertex * VERTEX_STRIDE + X_OFFSET] = Float.floatToRawIntBits((float) xyz.x);
		vertexData[vertex * VERTEX_STRIDE + Y_OFFSET] = Float.floatToRawIntBits((float) xyz.y);
		vertexData[vertex * VERTEX_STRIDE + Z_OFFSET] = Float.floatToRawIntBits((float) xyz.z);
	}

	public static Vec3 getNormalXYZ(int[] vertexData, int vertex) {
		int data = vertexData[vertex * VERTEX_STRIDE + NORMAL_OFFSET];
		float x = (byte) (data >> 24 & 0xFF) / 127f;
		float y = (byte) (data >> 16 & 0xFF) / 127f;
		float z = (byte) (data >> 8 & 0xFF) / 127f;
		return new Vec3(x, y, z);
	}

	public static void setNormalXYZ(int[] vertexData, int vertex, Vec3 xyz) {
		int x = Byte.toUnsignedInt((byte) (Mth.clamp(xyz.x, -1.0f, 1.0f) * 127));
		int y = Byte.toUnsignedInt((byte) (Mth.clamp(xyz.y, -1.0f, 1.0f) * 127));
		int z = Byte.toUnsignedInt((byte) (Mth.clamp(xyz.z, -1.0f, 1.0f) * 127));
		int data = (x << 24) | (y << 16) | (z << 8);
		vertexData[vertex * VERTEX_STRIDE + NORMAL_OFFSET] = data;
	}

	public static float getU(int[] vertexData, int vertex) {
		return Float.intBitsToFloat(vertexData[vertex * VERTEX_STRIDE + U_OFFSET]);
	}

	public static float getV(int[] vertexData, int vertex) {
		return Float.intBitsToFloat(vertexData[vertex * VERTEX_STRIDE + V_OFFSET]);
	}

	public static void setU(int[] vertexData, int vertex, float u) {
		vertexData[vertex * VERTEX_STRIDE + U_OFFSET] = Float.floatToRawIntBits(u);
	}

	public static void setV(int[] vertexData, int vertex, float v) {
		vertexData[vertex * VERTEX_STRIDE + V_OFFSET] = Float.floatToRawIntBits(v);
	}
}
