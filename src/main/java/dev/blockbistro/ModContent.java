package dev.blockbistro;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.Function;

public final class ModContent {
	public static final Item BURGER = registerItem("burger", new Item.Properties()
		.food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.8F).build()));
	public static final Item PLATE = registerItem("plate", new Item.Properties().stacksTo(16));

	public static final Block BREAD_CONTAINER = registerBlock("bread_container", SoundType.WOOD, 2.5F, Block::new);
	public static final Block BURGER_FRIDGE = registerBlock("burger_fridge", SoundType.METAL, 5.0F, Block::new);
	public static final Block STOVE_TOP = registerBlock("stove_top", SoundType.STONE, 3.5F, Block::new);
	public static final Block SINK = registerBlock("sink", SoundType.STONE, 2.0F, Block::new);
	public static final Block TABLE = registerBlock("table", SoundType.WOOD, 2.0F, TableBlock::new);
	public static final Block TRASH_CAN = registerBlock("trash_can", SoundType.METAL, 3.0F, Block::new);

	private ModContent() {
	}

	public static void register() {
		BlockBistroMod.LOGGER.info("Registered Block Bistro items and fixtures.");
	}

	private static Item registerItem(String path, Item.Properties properties) {
		Identifier id = BlockBistroMod.id(path);
		ResourceKey<Item> key = ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, id);
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties.setId(key)));
	}

	private static Block registerBlock(
		String path,
		SoundType sound,
		float strength,
		Function<BlockBehaviour.Properties, Block> factory
	) {
		Identifier id = BlockBistroMod.id(path);
		BlockItemId keys = BlockItemId.create(id, id);
		Block block = factory.apply(BlockBehaviour.Properties.of()
			.strength(strength)
			.sound(sound)
			.setId(keys.block()));
		Registry.register(BuiltInRegistries.BLOCK, keys.block(), block);
		Registry.register(BuiltInRegistries.ITEM, keys.item(),
			new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(keys.item())));
		return block;
	}
}
