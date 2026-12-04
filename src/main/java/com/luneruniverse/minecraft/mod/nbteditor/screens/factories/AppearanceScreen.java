package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigBar;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueText;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class AppearanceScreen extends LocalEditorScreen<LocalItem> {

	private static final Map<String, Rarity> RARITY_MAP = new LinkedHashMap<>();
	static {
		RARITY_MAP.put("Common", Rarity.COMMON);
		RARITY_MAP.put("Uncommon", Rarity.UNCOMMON);
		RARITY_MAP.put("Rare", Rarity.RARE);
		RARITY_MAP.put("Epic", Rarity.EPIC);
	}

	private final ConfigCategory config;
	private ConfigPanel panel;
	private boolean updating = false;

	public AppearanceScreen(ItemReference ref) {
		super(TextInst.of("Appearance"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Appearance"));

		// Dropdowns
		Boolean glintVal = item.get(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
		String glintCur = glintVal == null ? "Default" : (glintVal ? "On" : "Off");
		ConfigValueDropdown<String> glint = ConfigValueDropdown.forList(glintCur, "Default", List.of("Default", "On", "Off"));
		glint.addValueListener(src -> {
			if (updating) return;
			String v = src.getValidValue();
			if ("Default".equals(v))
				localNBT.getEditableItem().remove(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
			else
				localNBT.getEditableItem().set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, "On".equals(v));
			checkSave();
		});

		Rarity rarityVal = item.get(DataComponentTypes.RARITY);
		String rarityCur = "Default";
		if (rarityVal != null) {
			for (Map.Entry<String, Rarity> e : RARITY_MAP.entrySet()) {
				if (e.getValue() == rarityVal) {
					rarityCur = e.getKey();
					break;
				}
			}
		}
		ConfigValueDropdown<String> rarity = ConfigValueDropdown.forList(rarityCur, "Default",
				List.of("Default", "Common", "Uncommon", "Rare", "Epic"));
		rarity.addValueListener(src -> {
			if (updating) return;
			String v = src.getValidValue();
			if ("Default".equals(v))
				localNBT.getEditableItem().remove(DataComponentTypes.RARITY);
			else
				localNBT.getEditableItem().set(DataComponentTypes.RARITY, RARITY_MAP.get(v));
			checkSave();
		});

		// Text fields
		Identifier modelId = item.get(DataComponentTypes.ITEM_MODEL);
		ConfigValueText model = new ConfigValueText(200, modelId == null ? "" : modelId.toString(), "minecraft:diamond_sword");
		model.addValueListener(src -> {
			if (updating) return;
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				localNBT.getEditableItem().remove(DataComponentTypes.ITEM_MODEL);
				checkSave();
			} else {
				try {
					localNBT.getEditableItem().set(DataComponentTypes.ITEM_MODEL, IdentifierInst.of(raw));
					checkSave();
				} catch (Exception ignored) {}
			}
		});

		DyedColorComponent dyed = item.get(DataComponentTypes.DYED_COLOR);
		ConfigValueText dyeHex = new ConfigValueText(200, dyed == null ? "" : String.format("#%06X", dyed.rgb() & 0xFFFFFF), "#FF00AA");
		dyeHex.addValueListener(src -> {
			if (updating) return;
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				localNBT.getEditableItem().remove(DataComponentTypes.DYED_COLOR);
				checkSave();
			} else {
				String hex = raw.startsWith("#") ? raw.substring(1) : raw;
				try {
					int rgb = Integer.parseInt(hex, 16) & 0xFFFFFF;
					localNBT.getEditableItem().set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(rgb));
					checkSave();
				} catch (NumberFormatException ignored) {}
			}
		});

		Identifier tooltipId = item.get(DataComponentTypes.TOOLTIP_STYLE);
		ConfigValueText tooltipStyle = new ConfigValueText(200, tooltipId == null ? "" : tooltipId.toString(), "namespace:style");
		tooltipStyle.addValueListener(src -> {
			if (updating) return;
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				localNBT.getEditableItem().remove(DataComponentTypes.TOOLTIP_STYLE);
				checkSave();
			} else {
				try {
					localNBT.getEditableItem().set(DataComponentTypes.TOOLTIP_STYLE, IdentifierInst.of(raw));
					checkSave();
				} catch (Exception ignored) {}
			}
		});

		// 1. Action bar
		ConfigBar actions = new ConfigBar();
		actions.setConfigurable("reset_all", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			updating = true;
			ItemStack stack = localNBT.getEditableItem();
			stack.remove(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
			stack.remove(DataComponentTypes.RARITY);
			stack.remove(DataComponentTypes.ITEM_MODEL);
			stack.remove(DataComponentTypes.DYED_COLOR);
			stack.remove(DataComponentTypes.TOOLTIP_STYLE);
			glint.setValue("Default");
			rarity.setValue("Default");
			model.setValue("");
			dyeHex.setValue("");
			tooltipStyle.setValue("");
			updating = false;
			checkSave();
		}));
		config.setConfigurable("actions", actions);

		// 2. Dropdowns
		config.setConfigurable("glint", new ConfigItem<>(TextInst.of("Glint Override"), glint));
		config.setConfigurable("rarity", new ConfigItem<>(TextInst.of("Rarity"), rarity));

		// 3. Text fields with Default buttons
		config.setConfigurable("model", withDefault("Item Model ID", model, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.ITEM_MODEL);
			model.setValue("");
			updating = false;
			checkSave();
		}));
		config.setConfigurable("dyecolor", withDefault("Dye Color (#RRGGBB)", dyeHex, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.DYED_COLOR);
			dyeHex.setValue("");
			updating = false;
			checkSave();
		}));
		config.setConfigurable("tooltipstyle", withDefault("Tooltip Style ID", tooltipStyle, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.TOOLTIP_STYLE);
			tooltipStyle.setValue("");
			updating = false;
			checkSave();
		}));
	}

	private ConfigBar withDefault(String label, ConfigValueText field, Runnable onReset) {
		ConfigBar row = new ConfigBar();
		row.setConfigurable("val", new ConfigItem<>(TextInst.of(label), field));
		row.setConfigurable("def", new ConfigButton(60, TextInst.of("Default"), btn -> onReset.run()));
		return row;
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
