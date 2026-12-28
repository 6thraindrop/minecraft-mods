package coppercircuits;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class CopperCircuits implements ModInitializer {
	public static final String MOD_ID = "useful_copper_easy_redstone";

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Content.init();
	}
}
