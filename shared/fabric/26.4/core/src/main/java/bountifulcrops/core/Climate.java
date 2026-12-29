package bountifulcrops.core;

import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;

/** 작물의 고향 기후. 야생 작물이 나는 곳과 농부의 거래를 정한다. 바이옴 목록은 데이터 태그 {@code shared_soil:climate/<이름>}에 있다. */
public enum Climate {
	TEMPERATE, COLD, HOT, DRY, WET;

	/** 기후 모드가 있어야 작물이 자라는 곳을 가린다. 없으면 어디서나 자란다. */
	public static final boolean LIMITS_GROWTH = FabricLoader.getInstance().isModLoaded("picky_climate");

	public final TagKey<Biome> biomes =
		TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(BountifulCore.ID, "climate/" + this.name().toLowerCase()));

	public static Climate byName(final String name) {
		return valueOf(name.toUpperCase());
	}

	public Component displayName() {
		return Component.translatable("climate." + BountifulCore.ID + "." + this.name().toLowerCase(Locale.ROOT));
	}

	/** 건조 기후의 야생 작물과 나무는 사막의 모래에서도 자란다. */
	boolean growsOnSand(final BlockState soil) {
		return this == DRY && soil.is(BlockTags.SAND);
	}

	public boolean matches(final Holder<Biome> biome) {
		return biome.is(this.biomes);
	}
}
