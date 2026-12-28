package coppercircuits.wire;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import org.jspecify.annotations.Nullable;

/** 화면에 그릴 때 쓰는 전선 한 칸의 모습. 그리는 스레드로 넘기므로 바뀌지 않는다. */
public record WireView(List<Part> parts) {
	public record Part(Direction face, @Nullable DyeColor coat, WeatherState age, int strength, int arms, int wrapped, int links) {
		public boolean reaches(final Direction direction) {
			return Strand.has(this.arms, direction);
		}

		public boolean wraps(final Direction direction) {
			return Strand.has(this.wrapped, direction);
		}

		public boolean isLinked(final Direction direction) {
			return Strand.has(this.links, direction);
		}
	}
}
