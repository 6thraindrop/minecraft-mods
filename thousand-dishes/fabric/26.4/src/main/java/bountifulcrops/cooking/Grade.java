package bountifulcrops.cooking;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** 요리의 등급과 요리사가 사는 값. */
public enum Grade implements StringRepresentable {
	SIMPLE("simple", 8, 1),
	COMMON("common", 4, 1),
	FINE("fine", 2, 1),
	PREMIUM("premium", 1, 2);

	static final Codec<Grade> CODEC = StringRepresentable.fromEnum(Grade::values);
	private final String id;
	/** 요리 {@code sold}개를 에메랄드 {@code emeralds}개에 산다. */
	final int sold;
	final int emeralds;

	Grade(final String id, final int sold, final int emeralds) {
		this.id = id;
		this.sold = sold;
		this.emeralds = emeralds;
	}

	@Override
	public String getSerializedName() {
		return this.id;
	}
}
