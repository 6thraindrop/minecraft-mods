package bountifulfishing.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.level.biome.Biome;

/** 시험 도우미. */
final class Fishing {
	private Fishing() {
	}

	/** 구조물 칸 밖의 자리 둘레를 바이옴 하나로 바꾼다. */
	static void fillBiome(final GameTestHelper test, final BlockPos pos, final ResourceKey<Biome> biome) {
		BlockPos center = test.absolutePos(pos);
		FillBiomeCommand.fill(
			test.getLevel(), center.offset(-8, -8, -8), center.offset(8, 8, 8), test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome)
		);
	}
}
