package com.simibubi.create.foundation.utility;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.RegistryOps;

import org.jetbrains.annotations.Nullable;

/**
 * Local MC 26.1.2 bridge replacing removed {@code Component.Serializer} helpers
 * using {@link ComponentSerialization#CODEC}.
 */
public final class CreateComponentSerializer {
	private CreateComponentSerializer() {}

	public static String toJson(Component component, HolderLookup.Provider registries) {
		var ops = RegistryOps.create(JsonOps.INSTANCE, registries);
		return ComponentSerialization.CODEC.encodeStart(ops, component)
			.result()
			.map(JsonElement::toString)
			.orElse("\"\"");
	}

	public static JsonElement toJsonTree(Component component, HolderLookup.Provider registries) {
		var ops = RegistryOps.create(JsonOps.INSTANCE, registries);
		return ComponentSerialization.CODEC.encodeStart(ops, component)
			.result()
			.orElseGet(() -> JsonParser.parseString("\"\""));
	}

	@Nullable
	public static Component fromJson(String json, HolderLookup.Provider registries) {
		if (json == null || json.isBlank()) return null;
		try {
			JsonElement element = JsonParser.parseString(json);
			return fromJson(element, registries);
		} catch (Exception e) {
			return null;
		}
	}

	@Nullable
	public static Component fromJson(JsonElement element, HolderLookup.Provider registries) {
		var ops = RegistryOps.create(JsonOps.INSTANCE, registries);
		return ComponentSerialization.CODEC.parse(ops, element).result().orElse(null);
	}

	@Nullable
	public static Component fromJsonLenient(String json, HolderLookup.Provider registries) {
		return fromJson(json, registries);
	}

	public static Component fromJsonLenient(JsonElement element, HolderLookup.Provider registries) {
		Component c = fromJson(element, registries);
		return c != null ? c : Component.empty();
	}
}
