package slabs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slabs.MiniBlockEntity;

/** 구조물을 돌리거나 뒤집어 놓으면 미니 조각의 자리도 함께 돌린다. */
@Mixin(StructureTemplate.class)
abstract class StructureTemplateMixin {
	@WrapOperation(
		method = "placeInWorld",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadWithComponents(Lnet/minecraft/world/level/storage/ValueInput;)V")
	)
	private void slabs$turnPieces(
		final BlockEntity entity, final ValueInput input, final Operation<Void> original, @Local(argsOnly = true) final StructurePlaceSettings settings
	) {
		original.call(entity, input);
		Mirror mirror = settings.getMirror();
		Rotation rotation = settings.getRotation();
		if (entity instanceof MiniBlockEntity mini && (mirror != Mirror.NONE || rotation != Rotation.NONE)) {
			mini.turn(direction -> rotation.rotate(mirror.mirror(direction)));
		}
	}
}
