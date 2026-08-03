package dev.blockbistro;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Map;

public final class TableBlock extends Block {
	public static final BooleanProperty NORTH_SEAT = BooleanProperty.create("north_seat");
	public static final BooleanProperty EAST_SEAT = BooleanProperty.create("east_seat");
	public static final BooleanProperty SOUTH_SEAT = BooleanProperty.create("south_seat");
	public static final BooleanProperty WEST_SEAT = BooleanProperty.create("west_seat");

	private static final Map<Direction, BooleanProperty> SEATS = Map.of(
		Direction.NORTH, NORTH_SEAT,
		Direction.EAST, EAST_SEAT,
		Direction.SOUTH, SOUTH_SEAT,
		Direction.WEST, WEST_SEAT
	);

	public TableBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState()
			.setValue(NORTH_SEAT, true)
			.setValue(EAST_SEAT, true)
			.setValue(SOUTH_SEAT, true)
			.setValue(WEST_SEAT, true));
	}

	@Override
	protected InteractionResult useWithoutItem(
		BlockState state,
		Level level,
		BlockPos pos,
		Player player,
		BlockHitResult hit
	) {
		if (!player.isCrouching()) {
			if (player instanceof ServerPlayer serverPlayer) {
				serverPlayer.sendSystemMessage(Component.literal(
					"No customer is seated here yet. This table will serve customers in the next milestone."), true);
			}
			return InteractionResult.SUCCESS;
		}

		BooleanProperty seat = SEATS.get(hit.getDirection());
		if (seat == null) {
			return InteractionResult.PASS;
		}

		boolean enabled = !state.getValue(seat);
		if (!level.isClientSide()) {
			level.setBlockAndUpdate(pos, state.setValue(seat, enabled));
			if (player instanceof ServerPlayer serverPlayer) {
				serverPlayer.sendSystemMessage(Component.literal(
					"%s seat %s".formatted(capitalize(hit.getDirection().getName()), enabled ? "enabled" : "disabled")), true);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH_SEAT, EAST_SEAT, SOUTH_SEAT, WEST_SEAT);
	}

	private static String capitalize(String value) {
		return Character.toUpperCase(value.charAt(0)) + value.substring(1);
	}
}
