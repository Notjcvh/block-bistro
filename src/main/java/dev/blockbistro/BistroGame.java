package dev.blockbistro;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

public final class BistroGame {
	private static final int DAY_LENGTH_TICKS = 20 * 120;
	private static final MenuItem[] MENU = {
		new MenuItem(Items.BREAD, "Bread", 4),
		new MenuItem(Items.BAKED_POTATO, "Baked Potato", 6),
		new MenuItem(Items.COOKED_CHICKEN, "Cooked Chicken", 8)
	};
	private static final Map<MinecraftServer, Session> SESSIONS = new WeakHashMap<>();
	private static final Random RANDOM = new Random();

	private BistroGame() {
	}

	public static void registerEvents() {
		ServerTickEvents.END_SERVER_TICK.register(BistroGame::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(SESSIONS::remove);
	}

	public static int help(CommandContext<CommandSourceStack> context) {
		context.getSource().sendSuccess(() -> Component.literal(
			"Block Bistro: /bistro start | status | serve | close"), false);
		return Command.SINGLE_SUCCESS;
	}

	public static int startDay(CommandContext<CommandSourceStack> context) {
		MinecraftServer server = context.getSource().getServer();
		Session previous = SESSIONS.get(server);

		if (previous != null && previous.active) {
			context.getSource().sendFailure(Component.literal(
				"The bistro is already open. Use /bistro status to see the current order."));
			return 0;
		}

		int day = previous == null ? 1 : previous.day + 1;
		Session session = new Session(day, 2 + day, randomMenuItem());
		SESSIONS.put(server, session);

		context.getSource().sendSuccess(() -> Component.literal(
			"Block Bistro day %d has started! Serve %d dishes in two minutes. First order: %s."
				.formatted(session.day, session.goal, session.order.name)), true);
		return Command.SINGLE_SUCCESS;
	}

	public static int status(CommandContext<CommandSourceStack> context) {
		Session session = activeSession(context.getSource());
		if (session == null) {
			return 0;
		}

		int seconds = (session.ticksRemaining + 19) / 20;
		context.getSource().sendSuccess(() -> Component.literal(
			"Day %d | Order: %s | Served: %d/%d | Coins: %d | Time: %ds"
				.formatted(session.day, session.order.name, session.served, session.goal,
					session.coins, seconds)), false);
		return Command.SINGLE_SUCCESS;
	}

	public static int serve(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Session session = activeSession(context.getSource());
		if (session == null) {
			return 0;
		}

		ServerPlayer player = context.getSource().getPlayerOrException();
		ItemStack heldItem = player.getMainHandItem();
		if (!heldItem.is(session.order.item)) {
			context.getSource().sendFailure(Component.literal(
				"That is not the order. Hold %s in your main hand and try again."
					.formatted(session.order.name)));
			return 0;
		}

		heldItem.shrink(1);
		session.served++;
		session.coins += session.order.reward;

		if (session.served >= session.goal) {
			session.active = false;
			context.getSource().sendSuccess(() -> Component.literal(
				"Kitchen cleared! Day %d complete with %d coins."
					.formatted(session.day, session.coins)), true);
			return Command.SINGLE_SUCCESS;
		}

		int reward = session.order.reward;
		session.order = randomMenuItem();
		context.getSource().sendSuccess(() -> Component.literal(
			"Order served for %d coins! Next order: %s (%d/%d served)."
				.formatted(reward, session.order.name, session.served, session.goal)), true);
		return Command.SINGLE_SUCCESS;
	}

	public static int closeDay(CommandContext<CommandSourceStack> context) {
		Session session = activeSession(context.getSource());
		if (session == null) {
			return 0;
		}

		session.active = false;
		context.getSource().sendSuccess(() -> Component.literal(
			"Bistro closed early: %d/%d dishes served and %d coins earned."
				.formatted(session.served, session.goal, session.coins)), true);
		return Command.SINGLE_SUCCESS;
	}

	private static Session activeSession(CommandSourceStack source) {
		Session session = SESSIONS.get(source.getServer());
		if (session == null || !session.active) {
			source.sendFailure(Component.literal("The bistro is closed. Start a day with /bistro start."));
			return null;
		}
		return session;
	}

	private static MenuItem randomMenuItem() {
		return MENU[RANDOM.nextInt(MENU.length)];
	}

	private static void tick(MinecraftServer server) {
		Session session = SESSIONS.get(server);
		if (session == null || !session.active) {
			return;
		}

		session.ticksRemaining--;
		if (session.ticksRemaining > 0) {
			return;
		}

		session.active = false;
		server.getPlayerList().broadcastSystemMessage(Component.literal(
			"Time! Block Bistro day %d ended with %d/%d dishes served and %d coins."
				.formatted(session.day, session.served, session.goal, session.coins)), false);
	}

	private record MenuItem(Item item, String name, int reward) {
	}

	private static final class Session {
		private final int day;
		private final int goal;
		private int served;
		private int coins;
		private int ticksRemaining = DAY_LENGTH_TICKS;
		private MenuItem order;
		private boolean active = true;

		private Session(int day, int goal, MenuItem order) {
			this.day = day;
			this.goal = goal;
			this.order = order;
		}
	}
}
