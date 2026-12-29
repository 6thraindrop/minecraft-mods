package coppercircuits.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import coppercircuits.wire.Turnable;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StructureTemplate.class)
abstract class StructureTemplateMixin {
	@WrapOperation(
		method = "placeInWorld",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadWithComponents(Lnet/minecraft/world/level/storage/ValueInput;)V")
	)
	private void coppercircuits$turnWires(
		final BlockEntity entity, final ValueInput input, final Operation<Void> original, @Local(argsOnly = true) final StructurePlaceSettings settings
	) {
		original.call(entity, input);
		Mirror mirror = settings.getMirror();
		Rotation rotation = settings.getRotation();
		if (entity instanceof Turnable turnable && (mirror != Mirror.NONE || rotation != Rotation.NONE)) {
			turnable.turn(direction -> rotation.rotate(mirror.mirror(direction)));
		}
	}
}
