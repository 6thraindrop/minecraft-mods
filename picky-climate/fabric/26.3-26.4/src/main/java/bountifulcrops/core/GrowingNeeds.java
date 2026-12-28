package bountifulcrops.core;

import java.util.Set;

/** 작물이 자라는 데 필요한 기후와 제철. 기후는 그중 하나만 맞으면 된다. */
public record GrowingNeeds(Set<Climate> climates, Set<Season> seasons) {
}
