package com.luneruniverse.minecraft.mod.nbteditor.commands.factories;

import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.argument;
import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.literal;

import java.util.Optional;

import com.luneruniverse.minecraft.mod.nbteditor.commands.ClientCommand;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.FabricClientCommandSource;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.factories.CombatScreen;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttackRangeComponent;
import net.minecraft.component.type.PiercingWeaponComponent;
import net.minecraft.component.type.SwingAnimationComponent;
import net.minecraft.component.type.UseEffectsComponent;
import net.minecraft.component.type.WeaponComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Formatting;
import net.minecraft.util.SwingAnimationType;

public class CombatCommand extends ClientCommand {

	@Override
	public String getName() {
		return "combat";
	}

	@Override
	public String getExtremeAlias() {
		return "cb";
	}

	@Override
	public void register(LiteralArgumentBuilder<FabricClientCommandSource> builder, String path) {
		builder.executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			MainUtil.client.setScreen(new CombatScreen(ref));
			return Command.SINGLE_SUCCESS;
		});

		// weapon <damage_per_attack> [disable_blocking_sec] | clear
		builder.then(literal("weapon")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.WEAPON);
					ref.saveItem(item, TextInst.literal("Cleared weapon component").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("damage_per_attack", IntegerArgumentType.integer(0))
						.executes(context -> {
							int dmg = IntegerArgumentType.getInteger(context, "damage_per_attack");
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.WEAPON, new WeaponComponent(dmg, 0.0f));
							ref.saveItem(item, TextInst.literal("Set weapon damage_per_attack=" + dmg).formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						})
						.then(argument("disable_blocking_sec", FloatArgumentType.floatArg(0.0f)).executes(context -> {
							int dmg = IntegerArgumentType.getInteger(context, "damage_per_attack");
							float disable = FloatArgumentType.getFloat(context, "disable_blocking_sec");
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.WEAPON, new WeaponComponent(dmg, disable));
							ref.saveItem(item, TextInst.literal("Set weapon damage=" + dmg + ", shield_disable=" + disable + "s").formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						}))));

		// piercing [knockback] [dismounts] | clear
		builder.then(literal("piercing")
				.executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.set(DataComponentTypes.PIERCING_WEAPON, new PiercingWeaponComponent(true, false, Optional.empty(), Optional.empty()));
					ref.saveItem(item, TextInst.literal("Enabled piercing weapon").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.PIERCING_WEAPON);
					ref.saveItem(item, TextInst.literal("Cleared piercing weapon").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("knockback", BoolArgumentType.bool())
						.executes(context -> {
							boolean kb = BoolArgumentType.getBool(context, "knockback");
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.PIERCING_WEAPON, new PiercingWeaponComponent(kb, false, Optional.empty(), Optional.empty()));
							ref.saveItem(item, TextInst.literal("Set piercing weapon (knockback=" + kb + ")").formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						})
						.then(argument("dismounts", BoolArgumentType.bool()).executes(context -> {
							boolean kb = BoolArgumentType.getBool(context, "knockback");
							boolean dismounts = BoolArgumentType.getBool(context, "dismounts");
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.PIERCING_WEAPON, new PiercingWeaponComponent(kb, dismounts, Optional.empty(), Optional.empty()));
							ref.saveItem(item, TextInst.literal("Set piercing weapon (knockback=" + kb + ", dismounts=" + dismounts + ")").formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						}))));

		// range <max_reach> [min_reach] | clear
		builder.then(literal("range")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.ATTACK_RANGE);
					ref.saveItem(item, TextInst.literal("Cleared attack range").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("max_reach", FloatArgumentType.floatArg(0.0f, 64.0f))
						.executes(context -> {
							float max = FloatArgumentType.getFloat(context, "max_reach");
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.ATTACK_RANGE, new AttackRangeComponent(0.0f, max, 0.0f, max, 0.3f, 1.0f));
							ref.saveItem(item, TextInst.literal("Set attack range to " + max).formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						})
						.then(argument("min_reach", FloatArgumentType.floatArg(0.0f, 64.0f)).executes(context -> {
							float max = FloatArgumentType.getFloat(context, "max_reach");
							float min = FloatArgumentType.getFloat(context, "min_reach");
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.ATTACK_RANGE, new AttackRangeComponent(min, max, min, max, 0.3f, 1.0f));
							ref.saveItem(item, TextInst.literal("Set attack range to " + min + ".." + max).formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						}))));

		// mincharge <0.0..1.0> | clear
		builder.then(literal("mincharge")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.MINIMUM_ATTACK_CHARGE);
					ref.saveItem(item, TextInst.literal("Cleared minimum attack charge").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("charge", FloatArgumentType.floatArg(0.0f, 1.0f)).executes(context -> {
					float charge = FloatArgumentType.getFloat(context, "charge");
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.set(DataComponentTypes.MINIMUM_ATTACK_CHARGE, charge);
					ref.saveItem(item, TextInst.literal("Set minimum attack charge to " + charge).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		// swing <whack|stab|none> [duration] | clear
		LiteralArgumentBuilder<FabricClientCommandSource> swingBuilder = literal("swing")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.SWING_ANIMATION);
					ref.saveItem(item, TextInst.literal("Cleared swing animation").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}));
		for (SwingAnimationType type : SwingAnimationType.values()) {
			swingBuilder.then(literal(type.name().toLowerCase())
					.executes(context -> {
						ItemReference ref = ItemReference.getHeldItem();
						ItemStack item = ref.getItem();
						item.set(DataComponentTypes.SWING_ANIMATION, new SwingAnimationComponent(type, 6));
						ref.saveItem(item, TextInst.literal("Set swing animation to " + type.name().toLowerCase()).formatted(Formatting.GREEN));
						return Command.SINGLE_SUCCESS;
					})
					.then(argument("duration", IntegerArgumentType.integer(1, 200)).executes(context -> {
						int duration = IntegerArgumentType.getInteger(context, "duration");
						ItemReference ref = ItemReference.getHeldItem();
						ItemStack item = ref.getItem();
						item.set(DataComponentTypes.SWING_ANIMATION, new SwingAnimationComponent(type, duration));
						ref.saveItem(item, TextInst.literal("Set swing animation to " + type.name().toLowerCase() + " (" + duration + "t)").formatted(Formatting.GREEN));
						return Command.SINGLE_SUCCESS;
					})));
		}
		builder.then(swingBuilder);

		// useeffects <can_sprint> <speed_multiplier> | clear
		builder.then(literal("useeffects")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.USE_EFFECTS);
					ref.saveItem(item, TextInst.literal("Cleared use effects").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("can_sprint", BoolArgumentType.bool())
						.then(argument("speed_multiplier", FloatArgumentType.floatArg(0.0f, 1.0f)).executes(context -> {
							boolean sprint = BoolArgumentType.getBool(context, "can_sprint");
							float speed = FloatArgumentType.getFloat(context, "speed_multiplier");
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.USE_EFFECTS, new UseEffectsComponent(sprint, true, speed));
							ref.saveItem(item, TextInst.literal("Set use effects (sprint=" + sprint + ", speed=" + speed + ")").formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						}))));
	}

}
