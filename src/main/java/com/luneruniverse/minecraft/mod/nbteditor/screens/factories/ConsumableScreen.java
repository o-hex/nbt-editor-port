package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.List;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.ScreenTexts;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.UseCooldownComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;

public class ConsumableScreen extends LocalEditorScreen<LocalItem> {

	private final ConfigCategory config;
	private ConfigPanel panel;

	public ConsumableScreen(ItemReference ref) {
		super(TextInst.of("Consumable & Food"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Consumable & Food"));

		FoodComponent food = item.get(DataComponentTypes.FOOD);
		ConfigValueNumber<Integer> nutrition = ConfigValueNumber.forInt(food == null ? 0 : food.nutrition(), 0, 0, 100);
		nutrition.addValueListener(src -> {
			ItemStack stack = localNBT.getEditableItem();
			FoodComponent prev = stack.get(DataComponentTypes.FOOD);
			float sat = prev == null ? 0.6f : prev.saturation();
			boolean always = prev != null && prev.canAlwaysEat();
			stack.set(DataComponentTypes.FOOD, new FoodComponent(src.getValidValue(), sat, always));
			if (!stack.contains(DataComponentTypes.CONSUMABLE))
				stack.set(DataComponentTypes.CONSUMABLE, ConsumableComponents.FOOD);
			checkSave();
		});
		config.setConfigurable("nutrition", new ConfigItem<>(TextInst.of("Food Nutrition"), nutrition));

		ConfigValueNumber<Double> saturation = ConfigValueNumber.forDouble(food == null ? 0.0 : (double) food.saturation(), 0.0, 0.0, 100.0);
		saturation.addValueListener(src -> {
			ItemStack stack = localNBT.getEditableItem();
			FoodComponent prev = stack.get(DataComponentTypes.FOOD);
			int nut = prev == null ? 4 : prev.nutrition();
			boolean always = prev != null && prev.canAlwaysEat();
			stack.set(DataComponentTypes.FOOD, new FoodComponent(nut, src.getValidValue().floatValue(), always));
			if (!stack.contains(DataComponentTypes.CONSUMABLE))
				stack.set(DataComponentTypes.CONSUMABLE, ConsumableComponents.FOOD);
			checkSave();
		});
		config.setConfigurable("saturation", new ConfigItem<>(TextInst.of("Food Saturation"), saturation));

		ConfigValueBoolean alwaysEat = new ConfigValueBoolean(food != null && food.canAlwaysEat(), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		alwaysEat.addValueListener(src -> {
			ItemStack stack = localNBT.getEditableItem();
			FoodComponent prev = stack.get(DataComponentTypes.FOOD);
			int nut = prev == null ? 4 : prev.nutrition();
			float sat = prev == null ? 0.6f : prev.saturation();
			stack.set(DataComponentTypes.FOOD, new FoodComponent(nut, sat, src.getValidValue()));
			if (!stack.contains(DataComponentTypes.CONSUMABLE))
				stack.set(DataComponentTypes.CONSUMABLE, ConsumableComponents.FOOD);
			checkSave();
		});
		config.setConfigurable("always_eat", new ConfigItem<>(TextInst.of("Can Always Eat"), alwaysEat));

		ConsumableComponent cons = item.get(DataComponentTypes.CONSUMABLE);
		ConfigValueNumber<Double> consumeSec = ConfigValueNumber.forDouble(cons == null ? 1.6 : (double) cons.consumeSeconds(), 1.6, 0.0, 60.0);
		consumeSec.addValueListener(src -> {
			ItemStack stack = localNBT.getEditableItem();
			ConsumableComponent prev = stack.get(DataComponentTypes.CONSUMABLE);
			UseAction act = prev == null ? UseAction.EAT : prev.useAction();
			ConsumableComponent.Builder cb = ConsumableComponent.builder()
					.consumeSeconds(src.getValidValue().floatValue())
					.useAction(act);
			if (prev != null) {
				cb.sound(prev.sound()).consumeParticles(prev.hasConsumeParticles());
				prev.onConsumeEffects().forEach(cb::consumeEffect);
			}
			stack.set(DataComponentTypes.CONSUMABLE, cb.build());
			checkSave();
		});
		config.setConfigurable("consume_sec", new ConfigItem<>(TextInst.of("Consume Time (sec)"), consumeSec));

		List<String> actions = new ArrayList<>();
		for (UseAction a : UseAction.values())
			actions.add(a.name());
		String curAction = cons == null ? "EAT" : cons.useAction().name();
		ConfigValueDropdown<String> actionDrop = ConfigValueDropdown.forList(curAction, "EAT", actions);
		actionDrop.addValueListener(src -> {
			ItemStack stack = localNBT.getEditableItem();
			ConsumableComponent prev = stack.get(DataComponentTypes.CONSUMABLE);
			float sec = prev == null ? 1.6f : prev.consumeSeconds();
			ConsumableComponent.Builder cb = ConsumableComponent.builder()
					.consumeSeconds(sec)
					.useAction(UseAction.valueOf(src.getValidValue()));
			if (prev != null) {
				cb.sound(prev.sound()).consumeParticles(prev.hasConsumeParticles());
				prev.onConsumeEffects().forEach(cb::consumeEffect);
			}
			stack.set(DataComponentTypes.CONSUMABLE, cb.build());
			checkSave();
		});
		config.setConfigurable("use_action", new ConfigItem<>(TextInst.of("Use Animation"), actionDrop));

		UseCooldownComponent cd = item.get(DataComponentTypes.USE_COOLDOWN);
		ConfigValueNumber<Double> cooldown = ConfigValueNumber.forDouble(cd == null ? 0.0 : (double) cd.seconds(), 0.0, 0.0, 3600.0);
		cooldown.addValueListener(src -> {
			float v = src.getValidValue().floatValue();
			if (v <= 0.0f)
				localNBT.getEditableItem().remove(DataComponentTypes.USE_COOLDOWN);
			else
				localNBT.getEditableItem().set(DataComponentTypes.USE_COOLDOWN, new UseCooldownComponent(v));
			checkSave();
		});
		config.setConfigurable("cooldown", new ConfigItem<>(TextInst.of("Use Cooldown (sec, 0=none)"), cooldown));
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
