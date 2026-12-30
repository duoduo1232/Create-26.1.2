package com.simibubi.create.foundation.utility;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.Create;

import net.createmod.catnip.api.lang.Lang;
import net.createmod.catnip.api.lang.LangBuilder;
import net.createmod.catnip.api.client.lang.LangNumberFormat;
import net.createmod.catnip.api.theme.Color;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

public class CreateLang extends Lang {

	public static MutableComponent translateDirect(String key, Object... args) {
		Object[] args1 = LangBuilder.resolveBuilders(args);
		return Component.translatable(Create.ID + "." + key, args1);
	}

	public static List<Component> translatedOptions(String prefix, String... keys) {
		List<Component> result = new ArrayList<>(keys.length);
		for (String key : keys)
			result.add(translate((prefix != null ? prefix + "." : "") + key).component());
		return result;
	}

	public static CreateLangBuilder builder() {
		return new CreateLangBuilder(Create.ID);
	}

	public static CreateLangBuilder blockName(BlockState state) {
		return builder().add(state.getBlock().getName());
	}

	public static CreateLangBuilder itemName(ItemStack stack) {
		return builder().add(stack.getHoverName().copy());
	}

	public static CreateLangBuilder fluidName(FluidStack stack) {
		return builder().add(stack.getHoverName().copy());
	}

	public static CreateLangBuilder number(double d) {
		return builder().text(LangNumberFormat.format(d));
	}

	public static CreateLangBuilder translate(String langKey, Object... args) {
		return builder().translate(langKey, args);
	}

	public static CreateLangBuilder text(String text) {
		return builder().text(text);
	}

	@Deprecated
	public static CreateLangBuilder temporaryText(String text) {
		return builder().text(text);
	}

	public static class CreateLangBuilder extends LangBuilder {
		public CreateLangBuilder(String namespace) {
			super(namespace);
		}

		@Override
		public CreateLangBuilder space() {
			super.space();
			return this;
		}

		@Override
		public CreateLangBuilder newLine() {
			super.newLine();
			return this;
		}

		@Override
		public CreateLangBuilder translate(String langKey, Object... args) {
			super.translate(langKey, args);
			return this;
		}

		@Override
		public CreateLangBuilder text(String text) {
			super.text(text);
			return this;
		}

		@Override
		public CreateLangBuilder text(ChatFormatting format, String text) {
			super.text(format, text);
			return this;
		}

		@Override
		public CreateLangBuilder text(int color, String text) {
			super.text(color, text);
			return this;
		}

		@Override
		public CreateLangBuilder add(LangBuilder other) {
			super.add(other);
			return this;
		}

		@Override
		public CreateLangBuilder add(MutableComponent component) {
			super.add(component);
			return this;
		}

		@Override
		public CreateLangBuilder add(Component component) {
			super.add(component);
			return this;
		}

		@Override
		public CreateLangBuilder style(ChatFormatting format) {
			super.style(format);
			return this;
		}

		@Override
		public CreateLangBuilder color(int color) {
			super.color(color);
			return this;
		}

		@Override
		public CreateLangBuilder color(Color color) {
			super.color(color);
			return this;
		}

		public void forGoggles(List<? super MutableComponent> tooltip) {
			forGoggles(tooltip, 0);
		}

		public void forGoggles(List<? super MutableComponent> tooltip, int indents) {
			tooltip.add(Component.literal(" ".repeat(Math.max(0, 4 + indents))).append(component()));
		}
	}
}
