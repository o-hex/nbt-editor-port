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

import net.minecraft.component.ComponentType;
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

	private static <T> void restoreDefault(ItemStack stack, ComponentType<T> type) {
		T def = stack.getDefaultComponents().get(type);
		if (def != null)
			stack.set(type, def);
		else
			stack.remove(type);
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
		ConfigValueDropdown<String> actionDrop = ConfigValueDropdown.forList(
				cons == null ? "Eat" : titleCase(cons.useAction().name()), "Eat", actions);

		// Blank-when-unset Number & Text fields
		ConfigValueNumber<Integer> nutrition = ConfigValueNumber.forInt(4, 4, 0, 100);
		nutrition.setText(food != null ? String.valueOf(food.nutrition()) : "");
		ConfigValueNumber<Double> saturation = ConfigValueNumber.forDouble(2.4, 2.4, 0.0, 100.0);
		saturation.setText(food != null ? String.valueOf(food.saturation()) : "");
		ConfigValueNumber<Double> consumeSec = ConfigValueNumber.forDouble(1.6, 1.6, 0.0, 60.0);
		consumeSec.setText(cons != null ? String.valueOf(cons.consumeSeconds()) : "");
		ConfigValueText consumeSound = new ConfigValueText(200,
				cons != null ? cons.sound().getIdAsString() : "", "minecraft:entity.generic.eat");
		ConfigValueNumber<Double> cooldown = ConfigValueNumber.forDouble(1.0, 1.0, 0.01, 3600.0);
		cooldown.setText(cd != null ? String.valueOf(cd.seconds()) : "");
		String curGroup = (cd != null && cd.cooldownGroup().isPresent()) ? cd.cooldownGroup().get().toString() : "";
		ConfigValueText cdGroup = new ConfigValueText(200, curGroup, "namespace:group");
		String curRem = rem == null ? "" : Registries.ITEM.getId(rem.convertInto().getItem()).toString();
		ConfigValueText remItem = new ConfigValueText(200, curRem, "minecraft:glass_bottle");

		// Listeners
		Runnable syncFood = () -> {
			if (updating) return;
			ItemStack stack = localNBT.getEditableItem();
			int nut = nutrition.isValueValid() ? nutrition.getValidValue() : 4;
			float sat = saturation.isValueValid() ? saturation.getValidValue().floatValue() : 2.4f;
			stack.set(DataComponentTypes.FOOD, new FoodComponent(nut, sat, alwaysEat.getValidValue()));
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
			float sec = consumeSec.isValueValid() ? consumeSec.getValidValue().floatValue() : (prev != null ? prev.consumeSeconds() : 1.6f);
			ConsumableComponent.Builder cb = ConsumableComponent.builder()
					.consumeSeconds(sec)
					.useAction(ACTION_MAP.get(actionDrop.getValidValue()))
					.consumeParticles(particles.getValidValue());
			String sndRaw = consumeSound.getValidValue().trim();
			if (!sndRaw.isEmpty()) {
				try {
					Registries.SOUND_EVENT.getEntry(IdentifierInst.of(sndRaw)).ifPresent(cb::sound);
				} catch (Exception ignored) {}
			} else if (prev != null) {
				cb.sound(prev.sound());
			}
			if (prev != null)
				prev.onConsumeEffects().forEach(cb::consumeEffect);
			stack.set(DataComponentTypes.CONSUMABLE, cb.build());
			checkSave();
		};
		consumeSec.addValueListener(src -> syncConsumable.run());
		actionDrop.addValueListener(src -> syncConsumable.run());
		particles.addValueListener(src -> syncConsumable.run());
		consumeSound.addValueListener(src -> syncConsumable.run());

		Runnable syncCooldown = () -> {
			if (updating) return;
			if (!cooldown.isValueValid()) return;
			float sec = cooldown.getValidValue().floatValue();
			if (sec <= 0.0f) {
				localNBT.getEditableItem().remove(DataComponentTypes.USE_COOLDOWN);
				checkSave();
				return;
			}
			String grp = cdGroup.getValidValue().trim();
			Optional<Identifier> grpId = Optional.empty();
			if (!grp.isEmpty()) {
				try { grpId = Optional.of(IdentifierInst.of(grp)); } catch (Exception ignored) {}
			}
			localNBT.getEditableItem().set(DataComponentTypes.USE_COOLDOWN, new UseCooldownComponent(sec, grpId));
			checkSave();
		};
		cooldown.addValueListener(src -> syncCooldown.run());
		cdGroup.addValueListener(src -> {
			if (updating) return;
			if (cooldown.isValueValid() && cooldown.getValidValue().floatValue() > 0.0f)
				syncCooldown.run();
		});

		remItem.addValueListener(src -> {
			if (updating) return;
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				restoreDefault(localNBT.getEditableItem(), DataComponentTypes.USE_REMAINDER);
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

		Runnable refreshUI = () -> {
			updating = true;
			ItemStack s = localNBT.getEditableItem();
			FoodComponent f = s.get(DataComponentTypes.FOOD);
			ConsumableComponent c = s.get(DataComponentTypes.CONSUMABLE);
			UseCooldownComponent u = s.get(DataComponentTypes.USE_COOLDOWN);
			UseRemainderComponent r = s.get(DataComponentTypes.USE_REMAINDER);
			alwaysEat.setValue(f != null && f.canAlwaysEat());
			particles.setValue(c == null || c.hasConsumeParticles());
			actionDrop.setValue(c == null ? "Eat" : titleCase(c.useAction().name()));
			nutrition.setText(f != null ? String.valueOf(f.nutrition()) : "");
			saturation.setText(f != null ? String.valueOf(f.saturation()) : "");
			consumeSec.setText(c != null ? String.valueOf(c.consumeSeconds()) : "");
			consumeSound.setValue(c != null ? c.sound().getIdAsString() : "");
			cooldown.setText(u != null ? String.valueOf(u.seconds()) : "");
			cdGroup.setValue((u != null && u.cooldownGroup().isPresent()) ? u.cooldownGroup().get().toString() : "");
			remItem.setValue(r == null ? "" : Registries.ITEM.getId(r.convertInto().getItem()).toString());
			updating = false;
			checkSave();
		};

		// 1. Action bar
		ConfigBar actionBar = new ConfigBar();
		actionBar.setConfigurable("reset_all", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			ItemStack stack = localNBT.getEditableItem();
			restoreDefault(stack, DataComponentTypes.FOOD);
			restoreDefault(stack, DataComponentTypes.CONSUMABLE);
			restoreDefault(stack, DataComponentTypes.USE_COOLDOWN);
			restoreDefault(stack, DataComponentTypes.USE_REMAINDER);
			refreshUI.run();
		}));
		config.setConfigurable("actions", actionBar);

		// 2. Toggles
		config.setConfigurable("always_eat", new ConfigItem<>(TextInst.of("Can Always Eat"), alwaysEat));
		config.setConfigurable("particles", new ConfigItem<>(TextInst.of("Consume Particles"), particles));

		// 3. Dropdowns
		config.setConfigurable("use_action", new ConfigItem<>(TextInst.of("Use Animation"), actionDrop));

		// 4. Number & Text fields with Default buttons
		config.setConfigurable("nutrition", withDefault("Food Nutrition", nutrition, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.FOOD); refreshUI.run(); }));
		config.setConfigurable("saturation", withDefault("Food Saturation", saturation, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.FOOD); refreshUI.run(); }));
		config.setConfigurable("consume_sec", withDefault("Consume Time (sec)", consumeSec, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.CONSUMABLE); refreshUI.run(); }));
		config.setConfigurable("consume_sound", withDefault("Consume Sound ID", consumeSound, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.CONSUMABLE); refreshUI.run(); }));
		config.setConfigurable("cooldown", withDefault("Use Cooldown (sec)", cooldown, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.USE_COOLDOWN); refreshUI.run(); }));
		config.setConfigurable("cd_group", withDefault("Cooldown Group ID", cdGroup, () -> {
			updating = true; cdGroup.setValue(""); updating = false;
			if (localNBT.getEditableItem().contains(DataComponentTypes.USE_COOLDOWN)) syncCooldown.run();
		}));
		config.setConfigurable("remainder", withDefault("Use Remainder Item ID", remItem, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.USE_REMAINDER); refreshUI.run(); }));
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
