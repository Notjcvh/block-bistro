package dev.blockbistro;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class BistroGame {
	private static final int INTERIOR_SIZE = 24;
	private static final int WALL_HEIGHT = 4;
	private static final int BURGER_REWARD = 8;
	private static final Map<MinecraftServer, RestaurantState> RESTAURANTS = new WeakHashMap<>();

	private BistroGame() {
	}

	public static void registerEvents() {
		ServerLifecycleEvents.SERVER_STOPPED.register(RESTAURANTS::remove);
	}

	public static int help(CommandContext<CommandSourceStack> context) {
		context.getSource().sendSuccess(() -> Component.literal(
			"Block Bistro: /bistro create | start | status | serve | close"), false);
		return Command.SINGLE_SUCCESS;
	}

	public static int createRestaurant(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		ServerLevel level = player.level();
		BlockPos center = player.blockPosition();
		RestaurantBounds bounds = RestaurantBounds.around(center, player.getDirection());

		generateRoom(level, bounds);
		RestaurantState state = new RestaurantState(level.dimension(), bounds);
		RESTAURANTS.put(context.getSource().getServer(), state);
		BistroNetworking.openMenu(player);

		context.getSource().sendSuccess(() -> Component.literal(
			"Created a 24x24 Block Bistro with windows. Choose Burger to receive the setup kit."), true);
		return Command.SINGLE_SUCCESS;
	}

	public static void selectBurger(ServerPlayer player) {
		RestaurantState state = RESTAURANTS.get(player.level().getServer());
		if (state == null || state.phase != RestaurantPhase.MENU_SELECTION) {
			player.sendSystemMessage(Component.literal("Create a restaurant first with /bistro create."));
			return;
		}

		state.menu = "Burger";
		state.phase = RestaurantPhase.SETUP;
		giveStarterKit(player);
		player.sendSystemMessage(Component.literal(
			"Burger selected! Place every fixture inside the restaurant, then run /bistro start."));
	}

	public static int startDay(CommandContext<CommandSourceStack> context) {
		RestaurantState state = requireRestaurant(context.getSource());
		if (state == null) {
			return 0;
		}
		if (state.phase == RestaurantPhase.MENU_SELECTION) {
			context.getSource().sendFailure(Component.literal("Choose Burger in the menu screen first."));
			return 0;
		}
		if (state.phase == RestaurantPhase.SERVICE) {
			context.getSource().sendFailure(Component.literal("The bistro is already serving customers."));
			return 0;
		}

		List<String> missing = missingFixtures(context.getSource().getServer(), state);
		if (!missing.isEmpty()) {
			context.getSource().sendFailure(Component.literal(
				"Setup is incomplete. Still needed inside the room: " + String.join(", ", missing)));
			return 0;
		}

		state.day++;
		state.customerGoal = 2 + state.day;
		state.served = 0;
		state.phase = RestaurantPhase.SERVICE;
		context.getSource().sendSuccess(() -> Component.literal(
			"Day %d started! Today's fixed customer count is %d."
				.formatted(state.day, state.customerGoal)), true);
		return Command.SINGLE_SUCCESS;
	}

	public static int status(CommandContext<CommandSourceStack> context) {
		RestaurantState state = requireRestaurant(context.getSource());
		if (state == null) {
			return 0;
		}

		String detail = switch (state.phase) {
			case MENU_SELECTION -> "Choose Burger in the menu screen";
			case SETUP -> {
				List<String> missing = missingFixtures(context.getSource().getServer(), state);
				yield missing.isEmpty() ? "Ready: run /bistro start" : "Missing: " + String.join(", ", missing);
			}
			case SERVICE -> "Served: %d/%d".formatted(state.served, state.customerGoal);
		};

		context.getSource().sendSuccess(() -> Component.literal(
			"Phase: %s | Menu: %s | Day: %d | Coins: %d | %s"
				.formatted(state.phase.displayName, state.menu, state.day, state.coins, detail)), false);
		return Command.SINGLE_SUCCESS;
	}

	public static int serve(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		RestaurantState state = requireRestaurant(context.getSource());
		if (state == null) {
			return 0;
		}
		if (state.phase != RestaurantPhase.SERVICE) {
			context.getSource().sendFailure(Component.literal("Start the day before serving a Burger."));
			return 0;
		}

		ServerPlayer player = context.getSource().getPlayerOrException();
		ItemStack heldItem = player.getMainHandItem();
		if (!heldItem.is(ModContent.BURGER)) {
			context.getSource().sendFailure(Component.literal(
				"Temporary test flow: hold a Block Bistro Burger, then run /bistro serve."));
			return 0;
		}

		heldItem.shrink(1);
		state.served++;
		state.coins += BURGER_REWARD;
		if (state.served >= state.customerGoal) {
			state.phase = RestaurantPhase.SETUP;
			context.getSource().sendSuccess(() -> Component.literal(
				"Day %d complete! You now have %d coins."
					.formatted(state.day, state.coins)), true);
			return Command.SINGLE_SUCCESS;
		}

		context.getSource().sendSuccess(() -> Component.literal(
			"Burger served for %d coins (%d/%d customers)."
				.formatted(BURGER_REWARD, state.served, state.customerGoal)), true);
		return Command.SINGLE_SUCCESS;
	}

	public static int closeDay(CommandContext<CommandSourceStack> context) {
		RestaurantState state = requireRestaurant(context.getSource());
		if (state == null) {
			return 0;
		}
		if (state.phase != RestaurantPhase.SERVICE) {
			context.getSource().sendFailure(Component.literal("The bistro is not currently serving."));
			return 0;
		}

		state.phase = RestaurantPhase.SETUP;
		context.getSource().sendSuccess(() -> Component.literal(
			"Day closed early at %d/%d customers."
				.formatted(state.served, state.customerGoal)), true);
		return Command.SINGLE_SUCCESS;
	}

	private static RestaurantState requireRestaurant(CommandSourceStack source) {
		RestaurantState state = RESTAURANTS.get(source.getServer());
		if (state == null) {
			source.sendFailure(Component.literal("No restaurant exists yet. Run /bistro create."));
			return null;
		}
		return state;
	}

	private static void giveStarterKit(ServerPlayer player) {
		give(player, new ItemStack(ModContent.BREAD_CONTAINER));
		give(player, new ItemStack(ModContent.BURGER_FRIDGE));
		give(player, new ItemStack(ModContent.STOVE_TOP));
		give(player, new ItemStack(ModContent.PLATE, 4));
		give(player, new ItemStack(ModContent.SINK));
		give(player, new ItemStack(ModContent.TABLE, 2));
		give(player, new ItemStack(ModContent.TRASH_CAN));
	}

	private static void give(ServerPlayer player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false, true);
		}
	}

	private static List<String> missingFixtures(MinecraftServer server, RestaurantState state) {
		ServerLevel level = server.getLevel(state.dimension);
		if (level == null) {
			return List.of("restaurant dimension unavailable");
		}

		Map<Block, Integer> counts = new LinkedHashMap<>();
		counts.put(ModContent.BREAD_CONTAINER, 0);
		counts.put(ModContent.BURGER_FRIDGE, 0);
		counts.put(ModContent.STOVE_TOP, 0);
		counts.put(ModContent.SINK, 0);
		counts.put(ModContent.TABLE, 0);
		counts.put(ModContent.TRASH_CAN, 0);

		RestaurantBounds bounds = state.bounds;
		for (int x = bounds.minX; x <= bounds.maxX; x++) {
			for (int z = bounds.minZ; z <= bounds.maxZ; z++) {
				for (int y = bounds.floorY + 1; y <= bounds.floorY + WALL_HEIGHT + 1; y++) {
					Block block = level.getBlockState(new BlockPos(x, y, z)).getBlock();
					if (counts.containsKey(block)) {
						counts.put(block, counts.get(block) + 1);
					}
				}
			}
		}

		List<String> missing = new ArrayList<>();
		addMissing(missing, counts.get(ModContent.BREAD_CONTAINER), 1, "Bread Container");
		addMissing(missing, counts.get(ModContent.BURGER_FRIDGE), 1, "Burger Fridge");
		addMissing(missing, counts.get(ModContent.STOVE_TOP), 1, "Stove Top");
		addMissing(missing, counts.get(ModContent.SINK), 1, "Sink");
		addMissing(missing, counts.get(ModContent.TABLE), 2, "Tables");
		addMissing(missing, counts.get(ModContent.TRASH_CAN), 1, "Trash Can");
		return missing;
	}

	private static void addMissing(List<String> missing, int actual, int required, String name) {
		if (actual < required) {
			missing.add(name + " " + actual + "/" + required);
		}
	}

	private static void generateRoom(ServerLevel level, RestaurantBounds bounds) {
		for (int x = bounds.minX - 1; x <= bounds.maxX + 1; x++) {
			for (int z = bounds.minZ - 1; z <= bounds.maxZ + 1; z++) {
				level.setBlock(new BlockPos(x, bounds.floorY, z), Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
			}
		}

		for (int x = bounds.minX; x <= bounds.maxX; x++) {
			for (int z = bounds.minZ; z <= bounds.maxZ; z++) {
				for (int y = bounds.floorY + 1; y <= bounds.floorY + WALL_HEIGHT + 2; y++) {
					level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				}
			}
		}

		for (int y = bounds.floorY + 1; y <= bounds.floorY + WALL_HEIGHT; y++) {
			for (int x = bounds.minX - 1; x <= bounds.maxX + 1; x++) {
				level.setBlock(new BlockPos(x, y, bounds.minZ - 1), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
				level.setBlock(new BlockPos(x, y, bounds.maxZ + 1), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
			}
			for (int z = bounds.minZ - 1; z <= bounds.maxZ + 1; z++) {
				level.setBlock(new BlockPos(bounds.minX - 1, y, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
				level.setBlock(new BlockPos(bounds.maxX + 1, y, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
			}
		}

		addWindows(level, bounds);
		openEntrance(level, bounds);
	}

	private static void addWindows(ServerLevel level, RestaurantBounds bounds) {
		int centerX = bounds.minX + INTERIOR_SIZE / 2;
		int centerZ = bounds.minZ + INTERIOR_SIZE / 2;
		for (int offset = -8; offset <= 7; offset++) {
			if (offset > -5 && offset < 4) {
				continue;
			}
			for (int y = bounds.floorY + 2; y <= bounds.floorY + 3; y++) {
				level.setBlock(new BlockPos(centerX + offset, y, bounds.minZ - 1), Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
				level.setBlock(new BlockPos(centerX + offset, y, bounds.maxZ + 1), Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
				level.setBlock(new BlockPos(bounds.minX - 1, y, centerZ + offset), Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
				level.setBlock(new BlockPos(bounds.maxX + 1, y, centerZ + offset), Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	private static void openEntrance(ServerLevel level, RestaurantBounds bounds) {
		int centerX = bounds.minX + INTERIOR_SIZE / 2;
		int centerZ = bounds.minZ + INTERIOR_SIZE / 2;
		for (int y = bounds.floorY + 1; y <= bounds.floorY + 3; y++) {
			switch (bounds.entrance) {
				case NORTH -> {
					setAir(level, centerX - 1, y, bounds.minZ - 1);
					setAir(level, centerX, y, bounds.minZ - 1);
				}
				case SOUTH -> {
					setAir(level, centerX - 1, y, bounds.maxZ + 1);
					setAir(level, centerX, y, bounds.maxZ + 1);
				}
				case WEST -> {
					setAir(level, bounds.minX - 1, y, centerZ - 1);
					setAir(level, bounds.minX - 1, y, centerZ);
				}
				case EAST -> {
					setAir(level, bounds.maxX + 1, y, centerZ - 1);
					setAir(level, bounds.maxX + 1, y, centerZ);
				}
				default -> throw new IllegalStateException("Entrance must be horizontal");
			}
		}
	}

	private static void setAir(ServerLevel level, int x, int y, int z) {
		level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
	}

	private enum RestaurantPhase {
		MENU_SELECTION("Menu Selection"),
		SETUP("Setup"),
		SERVICE("Serving Customers");

		private final String displayName;

		RestaurantPhase(String displayName) {
			this.displayName = displayName;
		}
	}

	private static final class RestaurantState {
		private final ResourceKey<Level> dimension;
		private final RestaurantBounds bounds;
		private RestaurantPhase phase = RestaurantPhase.MENU_SELECTION;
		private String menu = "Not selected";
		private int day;
		private int customerGoal;
		private int served;
		private int coins;

		private RestaurantState(ResourceKey<Level> dimension, RestaurantBounds bounds) {
			this.dimension = dimension;
			this.bounds = bounds;
		}
	}

	private record RestaurantBounds(
		int minX,
		int maxX,
		int minZ,
		int maxZ,
		int floorY,
		Direction entrance
	) {
		private static RestaurantBounds around(BlockPos center, Direction entrance) {
			return new RestaurantBounds(
				center.getX() - INTERIOR_SIZE / 2,
				center.getX() + INTERIOR_SIZE / 2 - 1,
				center.getZ() - INTERIOR_SIZE / 2,
				center.getZ() + INTERIOR_SIZE / 2 - 1,
				center.getY() - 1,
				entrance
			);
		}
	}
}
