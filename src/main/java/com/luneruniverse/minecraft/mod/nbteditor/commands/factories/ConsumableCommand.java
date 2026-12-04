package com.luneruniverse.minecraft.mod.nbteditor.commands.factories;

import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.argument;
import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.literal;

import java.util.Optional;

import com.luneruniverse.minecraft.mod.nbteditor.commands.ClientCommand;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.FabricClientCommandSource;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.factories.ConsumableScreen;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.UseCooldownComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;
import net.minecraft.util.Formatting;

public class ConsumableCommand extends ClientCommand {

	@Override
	public String getName() {
		return "consumable";
	}

	@Override
	public String getExtremeAlias() {
		return "c";
	}

	@Override
	public void register(LiteralArgumentBuilder<FabricClientCommandSource> builder, String path) {
		builder.executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			MainUtil.client.setScreen(new ConsumableScreen(ref));
			return Command.SINGLE_SUCCESS;
		});

		// food <nutrition> <saturation> [always_eat]
		builder.then(literal("food")
				.then(argument("nutrition", IntegerArgumentType.integer(0))
						.then(argument("saturation", FloatArgumentType.floatArg(0.0f))
								.executes(context -> {
									int nutrition = IntegerArgumentType.getInteger(context, "nutrition");
									float saturation = FloatArgumentType.getFloat(context, "saturation");
									return applyFood(nutrition, saturation, false);
								})
								.then(argument("always_eat", BoolArgumentType.bool()).executes(context -> {
									int nutrition = IntegerArgumentType.getInteger(context, "nutrition");
									float saturation = FloatArgumentType.getFloat(context, "saturation");
									boolean always = BoolArgumentType.getBool(context, "always_eat");
									return applyFood(nutrition, saturation, always);
								})))));

		// speed <seconds> [animation]
		LiteralArgumentBuilder<FabricClientCommandSource> speedArg = literal("speed");
		var secNode = argument("seconds", FloatArgumentType.floatArg(0.0f))
				.executes(context -> {
					float seconds = FloatArgumentType.getFloat(context, "seconds");
					return applySpeed(seconds, UseAction.EAT);
				});
		for (UseAction action : UseAction.values()) {
			secNode.then(literal(action.name().toLowerCase()).executes(context -> {
				float seconds = FloatArgumentType.getFloat(context, "seconds");
				return applySpeed(seconds, action);
			}));
		}
		builder.then(speedArg.then(secNode));

		// cooldown <seconds> [group]
		builder.then(literal("cooldown")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.USE_COOLDOWN);
					ref.saveItem(item, TextInst.literal("Cleared use cooldown").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("seconds", FloatArgumentType.floatArg(0.01f))
						.executes(context -> {
							float seconds = FloatArgumentType.getFloat(context, "seconds");
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.USE_COOLDOWN, new UseCooldownComponent(seconds));
							ref.saveItem(item, TextInst.literal("Set use cooldown to " + seconds + "s").formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						})
						.then(argument("group", StringArgumentType.greedyString()).executes(context -> {
							float seconds = FloatArgumentType.getFloat(context, "seconds");
							String group = StringArgumentType.getString(context, "group").trim();
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.USE_COOLDOWN, new UseCooldownComponent(seconds, Optional.of(IdentifierInst.of(group))));
							ref.saveItem(item, TextInst.literal("Set use cooldown to " + seconds + "s (group=" + group + ")").formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						}))));

		// clear
		builder.then(literal("clear").executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			ItemStack item = ref.getItem();
			item.remove(DataComponentTypes.FOOD);
			item.remove(DataComponentTypes.CONSUMABLE);
			item.remove(DataComponentTypes.USE_COOLDOWN);
			ref.saveItem(item, TextInst.literal("Cleared food, consumable, and cooldown components").formatted(Formatting.GREEN));
			return Command.SINGLE_SUCCESS;
		}));
	}

	private int applyFood(int nutrition, float saturation, boolean alwaysEat) throws CommandSyntaxException {
		ItemReference ref = ItemReference.getHeldItem();
		ItemStack item = ref.getItem();
		item.set(DataComponentTypes.FOOD, new FoodComponent(nutrition, saturation, alwaysEat));
		if (!item.contains(DataComponentTypes.CONSUMABLE))
			item.set(DataComponentTypes.CONSUMABLE, ConsumableComponents.FOOD);
		ref.saveItem(item, TextInst.literal("Set food (nutrition=" + nutrition + ", saturation=" + saturation + ", alwaysEat=" + alwaysEat + ")").formatted(Formatting.GREEN));
		return Command.SINGLE_SUCCESS;
	}

	private int applySpeed(float seconds, UseAction action) throws CommandSyntaxException {
		ItemReference ref = ItemReference.getHeldItem();
		ItemStack item = ref.getItem();
		ConsumableComponent existing = item.get(DataComponentTypes.CONSUMABLE);
		ConsumableComponent.Builder cb = ConsumableComponent.builder()
				.consumeSeconds(seconds)
				.useAction(action);
		if (existing != null) {
			cb.sound(existing.sound()).consumeParticles(existing.hasConsumeParticles());
			existing.onConsumeEffects().forEach(cb::consumeEffect);
		}
		item.set(DataComponentTypes.CONSUMABLE, cb.build());
		ref.saveItem(item, TextInst.literal("Set consume speed to " + seconds + "s (" + action.name().toLowerCase() + ")").formatted(Formatting.GREEN));
		return Command.SINGLE_SUCCESS;
	}

}
