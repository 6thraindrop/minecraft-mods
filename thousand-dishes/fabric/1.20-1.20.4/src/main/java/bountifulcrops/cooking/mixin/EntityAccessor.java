package bountifulcrops.cooking.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 엔티티가 있는 월드. 읽는 함수의 이름은 1.21.9에서 바뀌었다. */
@Mixin(Entity.class)
public interface EntityAccessor {
	@Accessor("level")
	Level bountiful$level();
}
