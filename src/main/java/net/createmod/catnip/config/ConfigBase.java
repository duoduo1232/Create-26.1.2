package net.createmod.catnip.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Local 26.1.2 compatibility layer for Catnip 1.x ConfigBase, backed by NeoForge ModConfigSpec.
 */
public abstract class ConfigBase {
	public ModConfigSpec specification;
	protected int depth;
	protected List<CValue<?, ?>> allValues;
	protected List<ConfigBase> children;

	public void registerAll(final ModConfigSpec.Builder builder) {
		for (CValue<?, ?> value : getAllValues()) {
			value.register(builder);
		}
	}

	public void onLoad() {
		if (children != null) {
			children.forEach(ConfigBase::onLoad);
		}
	}

	public void onReload() {
		if (children != null) {
			children.forEach(ConfigBase::onReload);
		}
	}

	public abstract String getName();

	public int getDepth() {
		return depth;
	}

	private List<CValue<?, ?>> getAllValues() {
		if (allValues == null) {
			allValues = new ArrayList<>();
		}
		return allValues;
	}

	protected ConfigBool b(boolean current, String name, String... comment) {
		return new ConfigBool(name, current, comment);
	}

	protected ConfigFloat f(float current, float min, float max, String name, String... comment) {
		return new ConfigFloat(name, current, min, max, comment);
	}

	protected ConfigFloat f(float current, float min, String name, String... comment) {
		return f(current, min, Float.MAX_VALUE, name, comment);
	}

	protected ConfigInt i(int current, int min, int max, String name, String... comment) {
		return new ConfigInt(name, current, min, max, comment);
	}

	protected ConfigInt i(int current, int min, String name, String... comment) {
		return i(current, min, Integer.MAX_VALUE, name, comment);
	}

	protected <T extends Enum<T>> ConfigEnum<T> e(T defaultValue, String name, String... comment) {
		return new ConfigEnum<>(name, defaultValue, comment);
	}

	protected ConfigGroup group(int depth, String name, String... comment) {
		return new ConfigGroup(name, depth, comment);
	}

	protected <T extends ConfigBase> T nested(int depth, Supplier<T> constructor, String... comment) {
		T config = constructor.get();
		new ConfigGroup(config.getName(), depth, comment);
		new CValue<Boolean, ModConfigSpec.BooleanValue>(config.getName(), builder -> {
			config.depth = depth;
			config.registerAll(builder);
			if (config.depth > depth) {
				builder.pop(config.depth - depth);
			}
			return null;
		}, comment);
		if (children == null) {
			children = new ArrayList<>();
		}
		children.add(config);
		return config;
	}

	public class CValue<V, T extends ModConfigSpec.ConfigValue<V>> {
		protected ModConfigSpec.ConfigValue<V> value;
		protected String name;
		private final String[] comment;
		private final Function<ModConfigSpec.Builder, T> provider;

		public CValue(String name, Function<ModConfigSpec.Builder, T> provider, String... comment) {
			this.name = name;
			this.comment = comment;
			this.provider = provider;
			getAllValues().add(this);
		}

		public void register(final ModConfigSpec.Builder builder) {
			if (comment != null && comment.length > 0) {
				builder.comment(comment);
			}
			value = provider.apply(builder);
		}

		@SuppressWarnings("unchecked")
		public V get() {
			return value != null ? value.get() : null;
		}

		public void set(V value) {
			if (this.value != null) {
				this.value.set(value);
			}
		}

		public String getName() {
			return name;
		}
	}

	public class ConfigBool extends CValue<Boolean, ModConfigSpec.BooleanValue> {
		private final boolean def;

		public ConfigBool(String name, boolean def, String... comment) {
			super(name, builder -> builder.define(name, def), comment);
			this.def = def;
		}

		@Override
		public Boolean get() {
			return value != null ? value.get() : def;
		}
	}

	public class ConfigInt extends CValue<Integer, ModConfigSpec.IntValue> {
		public final int min;
		public final int max;
		private final int def;

		public ConfigInt(String name, int current, int min, int max, String... comment) {
			super(name, builder -> builder.defineInRange(name, current, min, max), comment);
			this.min = min;
			this.max = max;
			this.def = current;
		}

		@Override
		public Integer get() {
			return value != null ? value.get() : def;
		}
	}

	public class ConfigFloat extends CValue<Double, ModConfigSpec.DoubleValue> {
		public final float min;
		public final float max;
		private final float def;

		public ConfigFloat(String name, float current, float min, float max, String... comment) {
			super(name, builder -> builder.defineInRange(name, (double) current, (double) min, (double) max), comment);
			this.min = min;
			this.max = max;
			this.def = current;
		}

		public float getF() {
			return get().floatValue();
		}

		@Override
		public Double get() {
			return value != null ? value.get() : (double) def;
		}
	}

	public class ConfigEnum<T extends Enum<T>> extends CValue<T, ModConfigSpec.EnumValue<T>> {
		private final T def;

		public ConfigEnum(String name, T defaultValue, String... comment) {
			super(name, builder -> builder.defineEnum(name, defaultValue), comment);
			this.def = defaultValue;
		}

		@Override
		public T get() {
			return value != null ? value.get() : def;
		}
	}

	public class ConfigGroup extends CValue<Boolean, ModConfigSpec.BooleanValue> {
		private final int groupDepth;
		private final String[] groupComment;

		public ConfigGroup(String name, int depth, String... comment) {
			super(name, builder -> null, comment);
			this.groupDepth = depth;
			this.groupComment = comment;
		}

		@Override
		public void register(final ModConfigSpec.Builder builder) {
			if (depth > groupDepth) {
				builder.pop(depth - groupDepth);
			} else if (depth == groupDepth && depth > 0) {
				builder.pop();
			}
			if (groupComment != null && groupComment.length > 0) {
				builder.comment(groupComment);
			}
			if (groupDepth > 0) {
				builder.push(name);
			}
			depth = groupDepth;
		}
	}
}
