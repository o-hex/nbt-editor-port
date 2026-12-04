package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.ScreenTexts;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigBar;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;

import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.ItemStack;

public class HideFlagsScreen extends LocalEditorScreen<LocalItem> {

	private static final Map<String, ComponentType<?>> TOOLTIP_COMPONENTS = new LinkedHashMap<>();
	static {
		TOOLTIP_COMPONENTS.put("Enchantments", DataComponentTypes.ENCHANTMENTS);
		TOOLTIP_COMPONENTS.put("Attribute Modifiers", DataComponentTypes.ATTRIBUTE_MODIFIERS);
		TOOLTIP_COMPONENTS.put("Unbreakable", DataComponentTypes.UNBREAKABLE);
		TOOLTIP_COMPONENTS.put("Can Break", DataComponentTypes.CAN_BREAK);
		TOOLTIP_COMPONENTS.put("Can Place On", DataComponentTypes.CAN_PLACE_ON);
		TOOLTIP_COMPONENTS.put("Dyed Color", DataComponentTypes.DYED_COLOR);
		TOOLTIP_COMPONENTS.put("Stored Enchantments", DataComponentTypes.STORED_ENCHANTMENTS);
		TOOLTIP_COMPONENTS.put("Armor Trim", DataComponentTypes.TRIM);
		TOOLTIP_COMPONENTS.put("Jukebox Playable", DataComponentTypes.JUKEBOX_PLAYABLE);
		TOOLTIP_COMPONENTS.put("Potion Contents", DataComponentTypes.POTION_CONTENTS);
		TOOLTIP_COMPONENTS.put("Fireworks", DataComponentTypes.FIREWORKS);
		TOOLTIP_COMPONENTS.put("Firework Explosion", DataComponentTypes.FIREWORK_EXPLOSION);
		TOOLTIP_COMPONENTS.put("Charged Projectiles", DataComponentTypes.CHARGED_PROJECTILES);
		TOOLTIP_COMPONENTS.put("Container", DataComponentTypes.CONTAINER);
		TOOLTIP_COMPONENTS.put("Bundle Contents", DataComponentTypes.BUNDLE_CONTENTS);
		TOOLTIP_COMPONENTS.put("Written Book Content", DataComponentTypes.WRITTEN_BOOK_CONTENT);
		TOOLTIP_COMPONENTS.put("Suspicious Stew Effects", DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);
		TOOLTIP_COMPONENTS.put("Instrument", DataComponentTypes.INSTRUMENT);
		TOOLTIP_COMPONENTS.put("Ominous Bottle Amplifier", DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER);
		TOOLTIP_COMPONENTS.put("Painting Variant", DataComponentTypes.PAINTING_VARIANT);
		TOOLTIP_COMPONENTS.put("Bees", DataComponentTypes.BEES);
	}

	private final ConfigCategory config;
	private ConfigPanel panel;
	private final ConfigValueBoolean hideTooltipToggle;
	private final Map<String, ConfigValueBoolean> componentToggles = new LinkedHashMap<>();
	private boolean updating = false;

	public HideFlagsScreen(ItemReference ref) {
		super(TextInst.of("Hide Flags"), ref);

		config = new ConfigCategory(TextInst.translatable("nbteditor.hide_flags"));

		ConfigBar globalConfig = new ConfigBar();
		globalConfig.setConfigurable("show_all", new ConfigButton(100, TextInst.translatable("nbteditor.hide_flags.show_all"), btn -> setAll(false)));
		globalConfig.setConfigurable("hide_all", new ConfigButton(100, TextInst.translatable("nbteditor.hide_flags.hide_all"), btn -> setAll(true)));
		globalConfig.setConfigurable("reset", new ConfigButton(100, TextInst.of("Default"), btn -> resetDefault()));
		config.setConfigurable("global", globalConfig);

		TooltipDisplayComponent display = getDisplay();

		hideTooltipToggle = new ConfigValueBoolean(display.hideTooltip(), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		hideTooltipToggle.addValueListener(src -> {
			if (updating)
				return;
			TooltipDisplayComponent cur = getDisplay();
			setDisplay(new TooltipDisplayComponent(src.getValidValue(), cur.hiddenComponents()));
		});
		config.setConfigurable("hide_tooltip", new ConfigItem<>(TextInst.of("Hide Entire Tooltip"), hideTooltipToggle));

		for (Map.Entry<String, ComponentType<?>> entry : TOOLTIP_COMPONENTS.entrySet()) {
			String label = entry.getKey();
			ComponentType<?> type = entry.getValue();
			boolean isHidden = display.hiddenComponents().contains(type);
			ConfigValueBoolean toggle = new ConfigValueBoolean(isHidden, false, 100, ScreenTexts.ON, ScreenTexts.OFF);
			toggle.addValueListener(src -> {
				if (updating)
					return;
				TooltipDisplayComponent cur = getDisplay();
				setDisplay(cur.with(type, src.getValidValue()));
			});
			componentToggles.put(label, toggle);
			config.setConfigurable(label, new ConfigItem<>(TextInst.of(label), toggle));
		}
	}

	private TooltipDisplayComponent getDisplay() {
		return localNBT.getEditableItem().getOrDefault(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplayComponent.DEFAULT);
	}

	private void setDisplay(TooltipDisplayComponent next) {
		ItemStack stack = localNBT.getEditableItem();
		if (!next.hideTooltip() && next.hiddenComponents().isEmpty())
			stack.remove(DataComponentTypes.TOOLTIP_DISPLAY);
		else
			stack.set(DataComponentTypes.TOOLTIP_DISPLAY, next);
		checkSave();
	}

	private void setAll(boolean hidden) {
		updating = true;
		LinkedHashSet<ComponentType<?>> hiddenSet = new LinkedHashSet<>();
		for (Map.Entry<String, ComponentType<?>> entry : TOOLTIP_COMPONENTS.entrySet()) {
			componentToggles.get(entry.getKey()).setValue(hidden);
			if (hidden)
				hiddenSet.add(entry.getValue());
		}
		updating = false;
		setDisplay(new TooltipDisplayComponent(hideTooltipToggle.getValidValue(), hiddenSet));
	}

	private void resetDefault() {
		updating = true;
		hideTooltipToggle.setValue(false);
		for (ConfigValueBoolean toggle : componentToggles.values())
			toggle.setValue(false);
		updating = false;
		localNBT.getEditableItem().remove(DataComponentTypes.TOOLTIP_DISPLAY);
		checkSave();
	}

	@Override
	protected FactoryLink<LocalItem> getFactoryLink() {
		return new FactoryLink<>("nbteditor.display", DisplayScreen::new);
	}

	@Override
	protected void initEditor() {
		ConfigPanel newPanel = addDrawableChild(new ConfigPanel(16, 64, width - 32, height - 80, config));
		if (panel != null)
			newPanel.setScroll(panel.getScroll());
		panel = newPanel;
	}

}
