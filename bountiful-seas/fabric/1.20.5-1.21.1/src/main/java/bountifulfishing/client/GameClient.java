package bountifulfishing.client;

import bountifulfishing.BountifulFishing;
import java.lang.reflect.Field;
import java.util.Map;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/** 플레이어의 게임에서 버전마다 부르는 방법이 다른 것. */
final class GameClient {
	private GameClient() {
	}

	/** {@code blocks}는 그림에 투명한 곳이 있는 블록이다. */
	static void init(final Block... blocks) {
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), blocks);
		showCastRods();
	}

	/** 우리 낚싯대도 찌를 던지면 바닐라의 낚싯대처럼 모양이 바뀌게 한다. 1.21.4부터는 아이템 모양 파일이 한다. */
	private static void showCastRods() {
		try {
			Map<Item, Object> properties = null;
			for (Field field : Class.forName("net.minecraft.class_5272").getDeclaredFields()) {
				field.setAccessible(true);
				if (field.get(null) instanceof Map<?, ?> map && map.containsKey(Items.FISHING_ROD)) {
					@SuppressWarnings("unchecked")
					Map<Item, Object> found = (Map<Item, Object>)map;
					properties = found;
				}
			}
			properties.put(BountifulFishing.IRON_FISHING_ROD, properties.get(Items.FISHING_ROD));
			properties.put(BountifulFishing.DIAMOND_FISHING_ROD, properties.get(Items.FISHING_ROD));
		} catch (ClassNotFoundException newer) {
			// 1.21.4부터
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}
}
