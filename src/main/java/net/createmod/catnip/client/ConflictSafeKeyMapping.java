package net.createmod.catnip.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public class ConflictSafeKeyMapping extends KeyMapping {
	public ConflictSafeKeyMapping(String name, int keyCode, Category category) {
		super(name, keyCode, category);
	}

	public ConflictSafeKeyMapping(String name, InputConstants.Type type, int keyCode, Category category) {
		super(name, type, keyCode, category);
	}
}
