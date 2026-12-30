package net.createmod.catnip.config.ui;

public final class ConfigAnnotations {
	private ConfigAnnotations() {}

	public enum IntDisplay {
		DEFAULT("#"),
		HEX("0x");

		private final String value;

		IntDisplay(String value) {
			this.value = value;
		}

		public String asComment() {
			return "[Display: " + name() + "]";
		}
	}

	public enum RequiresRestart {
		CLIENT("RequiresRestart.CLIENT"),
		SERVER("RequiresRestart.SERVER"),
		BOTH("RequiresRestart.BOTH");

		private final String comment;

		RequiresRestart(String comment) {
			this.comment = comment;
		}

		public String asComment() {
			return "[" + comment + "]";
		}
	}
}
