package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.ScreenTexts;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigBar;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValue;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueText;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.UseCooldownComponent;
import net.minecraft.component.type.UseRemainderComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.consume.UseAction;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class ConsumableScreen extends LocalEditorScreen<LocalItem> {

	private static final Map<String, UseAction> ACTION_MAP = new LinkedHashMap<>();
	static {
		for (UseAction a : UseAction.values())
			ACTION_MAP.put(titleCase(a.name()), a);
	}

	private static String titleCase(String raw) {
		String[] parts = raw.toLowerCase().split("_");
		StringBuilder sb = new StringBuilder();
		for (String p : parts) {
			if (p.isEmpty()) continue;
			if (!sb.isEmpty()) sb.append(' ');
			sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
		}
		return sb.toString();
	}

	private final ConfigCategory config;
	private ConfigPanel panel;
	private boolean updating = false;

	public ConsumableScreen(ItemReference ref) {
		super(TextInst.of("Consumable & Food"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Consumable & Food"));

		FoodComponent food = item.get(DataComponentTypes.FOOD);
		ConsumableComponent cons = item.get(DataComponentTypes.CONSUMABLE);
		UseCooldownComponent cd = item.get(DataComponentTypes.USE_COOLDOWN);
		UseRemainderComponent rem = item.get(DataComponentTypes.USE_REMAINDER);

		// Toggles
		ConfigValueBoolean alwaysEat = new ConfigValueBoolean(food != null && food.canAlwaysEat(), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean particles = new ConfigValueBoolean(cons == null || cons.hasConsumeParticles(), true, 100, ScreenTexts.ON, ScreenTexts.OFF);

		// Dropdown
		List<String> actions = new ArrayList<>(ACTION_MAP.keySet());
		String curAction = cons == null ? "Eat" : titleCase(cons.useAction().name());
		ConfigValueDropdown<String> actionDrop = ConfigValueDropdown.forList(curAction, "Eat", actions);

		// Number & text fields
		ConfigValueNumber<Integer> nutrition = ConfigValueNumber.forInt(food == null ? 0 : food.nutrition(), 0, 0, 100);
		ConfigValueNumber<Double> saturation = ConfigValueNumber.forDouble(food == null ? 0.0 : (double) food.saturation(), 0.0, 0.0, 100.0);
		ConfigValueNumber<Double> consumeSec = ConfigValueNumber.forDouble(cons == null ? 1.6 : (double) cons.consumeSeconds(), 1.6, 0.0, 60.0);
		ConfigValueNumber<Double> cooldown = ConfigValueNumber.forDouble(cd == null ? 0.0 : (double) cd.seconds(), 0.0, 0.01, 3600.0);
		String curGroup = (cd != null && cd.cooldownGroup().isPresent()) ? cd.cooldownGroup().get().toString() : "";
		ConfigValueText cdGroup = new ConfigValueText(200, curGroup, "namespace:group");
		String curRem = rem == null ? "" : Registries.ITEM.getId(rem.convertInto().getItem()).toString();
		ConfigValueText remItem = new ConfigValueText(200, curRem, "minecraft:glass_bottle");

		// Listeners
		Runnable syncFood = () -> {
			if (updating) return;
			ItemStack stack = localNBT.getEditableItem();
			stack.set(DataComponentTypes.FOOD, new FoodComponent(
					nutrition.getValidValue(), saturation.getValidValue().floatValue(), alwaysEat.getValidValue()));
			if (!stack.contains(DataComponentTypes.CONSUMABLE))
				stack.set(DataComponentTypes.CONSUMABLE, ConsumableComponents.FOOD);
			checkSave();
		};
		nutrition.addValueListener(src -> syncFood.run());
		saturation.addValueListener(src -> syncFood.run());
		alwaysEat.addValueListener(src -> syncFood.run());

		Runnable syncConsumable = () -> {
			if (updating) return;
			ItemStack stack = localNBT.getEditableItem();
			ConsumableComponent prev = stack.get(DataComponentTypes.CONSUMABLE);
			ConsumableComponent.Builder cb = ConsumableComponent.builder()
					.consumeSeconds(consumeSec.getValidValue().floatValue())
					.useAction(ACTION_MAP.get(actionDrop.getValidValue()))
					.consumeParticles(particles.getValidValue());
			if (prev != null) {
				cb.sound(prev.sound());
				prev.onConsumeEffects().forEach(cb::consumeEffect);
			}
			stack.set(DataComponentTypes.CONSUMABLE, cb.build());
			checkSave();
		};
		consumeSec.addValueListener(src -> syncConsumable.run());
		actionDrop.addValueListener(src -> syncConsumable.run());
		particles.addValueListener(src -> syncConsumable.run());

		Runnable syncCooldown = () -> {
			if (updating) return;
			float sec = cooldown.getValidValue().floatValue();
			if (sec <= 0.0f) {
				localNBT.getEditableItem().remove(DataComponentTypes.USE_COOLDOWN);
				checkSave();
				return;
			}
			String grp = cdGroup.getValidValue().trim();
			Optional<Identifier> grpId = Optional.empty();
			if (!grp.isEmpty()) {
				try {
					grpId = Optional.of(IdentifierInst.of(grp));
				} catch (Exception ignored) {}
			}
			localNBT.getEditableItem().set(DataComponentTypes.USE_COOLDOWN, new UseCooldownComponent(sec, grpId));
			checkSave();
		};
		cooldown.addValueListener(src -> syncCooldown.run());
		cdGroup.addValueListener(src -> {
			if (updating) return;
			if (cooldown.getValidValue().floatValue() > 0.0f)
				syncCooldown.run();
		});

		remItem.addValueListener(src -> {
			if (updating) return;
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				localNBT.getEditableItem().remove(DataComponentTypes.USE_REMAINDER);
				checkSave();
			} else {
				try {
					Item target = Registries.ITEM.get(IdentifierInst.of(raw));
					if (target != Items.AIR) {
						localNBT.getEditableItem().set(DataComponentTypes.USE_REMAINDER, new UseRemainderComponent(new ItemStack(target)));
						checkSave();
					}
				} catch (Exception ignored) {}
			}
		});

		// 1. Action bar
		ConfigBar actionBar = new ConfigBar();
		actionBar.setConfigurable("reset_all", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			updating = true;
			ItemStack stack = localNBT.getEditableItem();
			stack.remove(DataComponentTypes.FOOD);
			stack.remove(DataComponentTypes.CONSUMABLE);
			stack.remove(DataComponentTypes.USE_COOLDOWN);
			stack.remove(DataComponentTypes.USE_REMAINDER);
			alwaysEat.setValue(false);
			particles.setValue(true);
			actionDrop.setValue("Eat");
			nutrition.setValue(0);
			saturation.setValue(0.0);
			consumeSec.setValue(1.6);
			cooldown.setValue(0.0);
			cdGroup.setValue("");
			remItem.setValue("");
			updating = false;
			checkSave();
		}));
		config.setConfigurable("actions", actionBar);

		// 2. Toggles
		config.setConfigurable("always_eat", new ConfigItem<>(TextInst.of("Can Always Eat"), alwaysEat));
		config.setConfigurable("particles", new ConfigItem<>(TextInst.of("Consume Particles"), particles));

		// 3. Dropdowns
		config.setConfigurable("use_action", new ConfigItem<>(TextInst.of("Use Animation"), actionDrop));

		// 4. Number & Text fields with Default buttons
		config.setConfigurable("nutrition", withDefault("Food Nutrition", nutrition, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.FOOD);
			nutrition.setValue(0);
			saturation.setValue(0.0);
			alwaysEat.setValue(false);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("saturation", withDefault("Food Saturation", saturation, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.FOOD);
			nutrition.setValue(0);
			saturation.setValue(0.0);
			alwaysEat.setValue(false);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("consume_sec", withDefault("Consume Time (sec)", consumeSec, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.CONSUMABLE);
			consumeSec.setValue(1.6);
			actionDrop.setValue("Eat");
			particles.setValue(true);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("cooldown", withDefault("Use Cooldown (sec)", cooldown, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.USE_COOLDOWN);
			cooldown.setValue(0.0);
			cdGroup.setValue("");
			updating = false;
			checkSave();
		}));
		config.setConfigurable("cd_group", withDefault("Cooldown Group ID", cdGroup, () -> {
			updating = true;
			cdGroup.setValue("");
			updating = false;
			if (localNBT.getEditableItem().contains(DataComponentTypes.USE_COOLDOWN))
				syncCooldown.run();
		}));
		config.setConfigurable("remainder", withDefault("Use Remainder Item ID", remItem, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.USE_REMAINDER);
			remItem.setValue("");
			updating = false;
			checkSave();
		}));
	}

	private <T, V extends ConfigValue<T, V>> ConfigBar withDefault(String label, V field, Runnable onReset) {
		ConfigBar row = new ConfigBar();
		row.setConfigurable("val", new ConfigItem<>(TextInst.of(label), field));
		row.setConfigurable("def", new ConfigButton(60, TextInst.of("Default"), btn -> onReset.run()));
		return row;
	}

	@Override
	protected FactoryLink<LocalItem> getFactoryLink() {
		return null;
	}

	@Override
	protected void initEditor() {
		ConfigPanel newPanel = addDrawableChild(new ConfigPanel(16, 64, width - 32, height - 80, config));
		if (panel != null)
			newPanel.setScroll(panel.getScroll());
		panel = newPanel;
	}

}
