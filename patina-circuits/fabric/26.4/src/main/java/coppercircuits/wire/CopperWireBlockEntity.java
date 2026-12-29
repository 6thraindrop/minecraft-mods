package coppercircuits.wire;

import coppercircuits.Content;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.blockgetter.v2.RenderDataBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 한 칸의 여섯 면에 붙은 전선들. 어느 면에 있는지는 블록 상태가, 나머지는 여기가 맡는다. */
public class CopperWireBlockEntity extends BlockEntity implements RenderDataBlockEntity, Turnable {
	private final @Nullable Strand[] strands = new Strand[6];
	private @Nullable VoxelShape shape;

	public CopperWireBlockEntity(final BlockPos pos, final BlockState state) {
		super(Content.WIRE_BLOCK_ENTITY, pos, state);
	}

	public @Nullable Strand strand(final Direction face) {
		if (!CopperWireBlock.hasFace(this.getBlockState(), face)) {
			return null;
		}

		// 명령어나 구조물로 놓으면 블록 상태만 있으므로 새 전선으로 채운다
		int index = face.get3DDataValue();
		if (this.strands[index] == null) {
			this.strands[index] = new Strand();
		}

		return this.strands[index];
	}

	void put(final Direction face, final @Nullable Strand strand) {
		this.strands[face.get3DDataValue()] = strand;
		this.changed();
	}

	@Override
	public void turn(final UnaryOperator<Direction> turn) {
		@Nullable Strand[] before = this.strands.clone();
		for (Direction face : Direction.values()) {
			Strand strand = before[face.get3DDataValue()];
			if (strand != null) {
				strand.turn(turn);
			}

			this.strands[turn.apply(face).get3DDataValue()] = strand;
		}

		this.changed();
	}

	/** 저장하고, 보이는 모습도 다시 보낸다. */
	void changed() {
		this.shape = null;
		this.setChanged();
		if (this.level instanceof ServerLevel server) {
			// 블록 상태는 그대로여서, 길찾기까지 다시 살피는 sendBlockUpdated는 필요 없다
			server.getChunkSource().blockChanged(this.worldPosition);
		} else if (this.level != null) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** 비교기가 읽는 값이 없으므로 비교기에게는 알리지 않는다. 전선의 신호는 {@link WireNetwork}가 따로 알린다. */
	@Override
	public void setChanged() {
		if (this.level != null) {
			this.level.blockEntityChanged(this.worldPosition);
		}
	}

	VoxelShape shape() {
		if (this.shape == null) {
			VoxelShape all = Shapes.empty();
			for (Direction face : Direction.values()) {
				Strand strand = this.strand(face);
				if (strand != null) {
					all = Shapes.or(all, WireShapes.of(face, strand.arms));
				}
			}

			this.shape = all;
		}

		return this.shape;
	}

	@Override
	public Object getRenderData() {
		List<WireView.Part> parts = new ArrayList<>();
		for (Direction face : Direction.values()) {
			Strand strand = this.strand(face);
			if (strand != null) {
				parts.add(new WireView.Part(face, strand.coat, strand.age, strand.strength(), strand.arms, strand.wrapped, strand.links));
			}
		}

		return new WireView(List.copyOf(parts));
	}

	@Override
	public void setBlockState(final BlockState state) {
		super.setBlockState(state);
		this.shape = null;
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		for (Direction face : Direction.values()) {
			Strand strand = this.strand(face);
			if (strand != null) {
				strand.save(output.child(face.getSerializedName()));
			}
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		for (Direction face : Direction.values()) {
			this.strands[face.get3DDataValue()] = input.child(face.getSerializedName()).map(Strand::load).orElse(null);
		}

		this.shape = null;
		if (this.level != null && this.level.isClientSide()) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(final HolderGetter.Provider registries) {
		return this.saveCustomOnly(registries);
	}
}
