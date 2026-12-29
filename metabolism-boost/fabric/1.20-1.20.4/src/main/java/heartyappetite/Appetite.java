package heartyappetite;

/** Added to the game's FoodData, which does not know whose food it is. */
public interface Appetite {
	int VANILLA_MAX_FOOD = 20;

	int heartyAppetite$getMaxFood();

	void heartyAppetite$setMaxFood(int maxFood);

	/** One food for each point of maximum health, but never less than in the game. */
	static int maxFood(final float maxHealth) {
		return Math.max(VANILLA_MAX_FOOD, (int)maxHealth);
	}
}
