package bountifulfishing.client;

import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.block.Block;

/** 플레이어의 게임에서 버전마다 부르는 방법이 다른 것. */
final class GameClient {
	private GameClient() {
	}

	/** {@code blocks}는 그림에 투명한 곳이 있는 블록이다. */
	static void init(final Block... blocks) {
		BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, blocks);
	}
}
