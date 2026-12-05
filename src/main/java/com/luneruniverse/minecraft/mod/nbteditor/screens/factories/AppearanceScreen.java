package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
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

	private static <T> void restoreDefault(ItemStack stack, ComponentType<T> type) {
		T def = stack.getDefaultComponents().get(type);
		if (def != null)
			stack.set(type, def);
		else
			stack.remove(type);
	}

	private static String rarityLabel(Rarity r) {
		if (r == null) return "Default";
		for (Map.Entry<String, Rarity> e : RARITY_MAP.entrySet()) {
			if (e.getValue() == r) return e.getKey();
		}
		return "Default";
	}

	private static String formatFloats(List<Float> list) {
		return list.stream().map(String::valueOf).collect(Collectors.joining(", "));
	}
	private static String formatStrings(List<String> list) {
		return String.join(", ", list);
	}
	private static String formatFlags(List<Boolean> list) {
		return list.stream().map(String::valueOf).collect(Collectors.joining(", "));
	}
	private static String formatColors(List<Integer> list) {
		return list.stream().map(c -> String.format("#%06X", c & 0xFFFFFF)).collect(Collectors.joining(", "));
	}

	private final ConfigCategory config;
	private ConfigPanel panel;
	private boolean updating = false;

	public AppearanceScreen(ItemReference ref) {
		super(TextInst.of("Appearance"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Appearance"));

		Boolean glintVal = item.get(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
		ConfigValueDropdown<String> glint = ConfigValueDropdown.forList(
				glintVal == null ? "Default" : (glintVal ? "On" : "Off"), "Default", List.of("Default", "On", "Off"));
		glint.addValueListener(src -> {
			if (updating) return;
			String v = src.getValidValue();
			if ("Default".equals(v))
				restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
			else
				localNBT.getEditableItem().set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, "On".equals(v));
			checkSave();
		});

		ConfigValueDropdown<String> rarity = ConfigValueDropdown.forList(
				rarityLabel(item.get(DataComponentTypes.RARITY)), "Default",
				List.of("Default", "Common", "Uncommon", "Rare", "Epic"));
		rarity.addValueListener(src -> {
			if (updating) return;
			String v = src.getValidValue();
			if ("Default".equals(v))
				restoreDefault(localNBT.getEditableItem(), DataComponentTypes.RARITY);
			else
				localNBT.getEditableItem().set(DataComponentTypes.RARITY, RARITY_MAP.get(v));
			checkSave();
		});

		Identifier modelId = item.get(DataComponentTypes.ITEM_MODEL);
		ConfigValueText model = new ConfigValueText(200, modelId == null ? "" : modelId.toString(), "minecraft:diamond_sword");
		model.addValueListener(src -> {
			if (updating) return;
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ITEM_MODEL);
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
				restoreDefault(localNBT.getEditableItem(), DataComponentTypes.DYED_COLOR);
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
				restoreDefault(localNBT.getEditableItem(), DataComponentTypes.TOOLTIP_STYLE);
				checkSave();
			} else {
				try {
					localNBT.getEditableItem().set(DataComponentTypes.TOOLTIP_STYLE, IdentifierInst.of(raw));
					checkSave();
				} catch (Exception ignored) {}
			}
		});

		CustomModelDataComponent cmd = item.get(DataComponentTypes.CUSTOM_MODEL_DATA);
		ConfigValueText cmdFloats = new ConfigValueText(200, cmd == null ? "" : formatFloats(cmd.floats()), "1.0, 2.5");
		ConfigValueText cmdStrings = new ConfigValueText(200, cmd == null ? "" : formatStrings(cmd.strings()), "tag1, tag2");
		ConfigValueText cmdFlags = new ConfigValueText(200, cmd == null ? "" : formatFlags(cmd.flags()), "true, false");
		ConfigValueText cmdColors = new ConfigValueText(200, cmd == null ? "" : formatColors(cmd.colors()), "#FF0000, #00FF00");

		Runnable syncCmd = () -> {
			if (updating) return;
			List<Float> floats = new ArrayList<>();
			for (String s : cmdFloats.getValidValue().split(",")) {
				String t = s.trim();
				if (!t.isEmpty()) {
					try { floats.add(Float.parseFloat(t)); } catch (NumberFormatException ignored) {}
				}
			}
			List<String> strings = new ArrayList<>();
			for (String s : cmdStrings.getValidValue().split(",")) {
				String t = s.trim();
				if (!t.isEmpty()) strings.add(t);
			}
			List<Boolean> flags = new ArrayList<>();
			for (String s : cmdFlags.getValidValue().split(",")) {
				String t = s.trim().toLowerCase();
				if ("true".equals(t) || "false".equals(t))
					flags.add(Boolean.parseBoolean(t));
			}
			List<Integer> colors = new ArrayList<>();
			for (String s : cmdColors.getValidValue().split(",")) {
				String t = s.trim();
				if (t.startsWith("#")) t = t.substring(1);
				if (!t.isEmpty()) {
					try { colors.add(Integer.parseInt(t, 16) & 0xFFFFFF); } catch (NumberFormatException ignored) {}
				}
			}
			if (floats.isEmpty() && strings.isEmpty() && flags.isEmpty() && colors.isEmpty())
				restoreDefault(localNBT.getEditableItem(), DataComponentTypes.CUSTOM_MODEL_DATA);
			else
				localNBT.getEditableItem().set(DataComponentTypes.CUSTOM_MODEL_DATA,
						new CustomModelDataComponent(floats, flags, strings, colors));
			checkSave();
		};
		cmdFloats.addValueListener(src -> syncCmd.run());
		cmdStrings.addValueListener(src -> syncCmd.run());
		cmdFlags.addValueListener(src -> syncCmd.run());
		cmdColors.addValueListener(src -> syncCmd.run());

		Runnable refreshUI = () -> {
			updating = true;
			ItemStack s = localNBT.getEditableItem();
			Boolean g = s.get(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
			glint.setValue(g == null ? "Default" : (g ? "On" : "Off"));
			rarity.setValue(rarityLabel(s.get(DataComponentTypes.RARITY)));
			Identifier m = s.get(DataComponentTypes.ITEM_MODEL);
			model.setValue(m == null ? "" : m.toString());
			DyedColorComponent d = s.get(DataComponentTypes.DYED_COLOR);
			dyeHex.setValue(d == null ? "" : String.format("#%06X", d.rgb() & 0xFFFFFF));
			Identifier ts = s.get(DataComponentTypes.TOOLTIP_STYLE);
			tooltipStyle.setValue(ts == null ? "" : ts.toString());
			CustomModelDataComponent c = s.get(DataComponentTypes.CUSTOM_MODEL_DATA);
			cmdFloats.setValue(c == null ? "" : formatFloats(c.floats()));
			cmdStrings.setValue(c == null ? "" : formatStrings(c.strings()));
			cmdFlags.setValue(c == null ? "" : formatFlags(c.flags()));
			cmdColors.setValue(c == null ? "" : formatColors(c.colors()));
			updating = false;
			checkSave();
		};

		// 1. Action bar
		ConfigBar actions = new ConfigBar();
		actions.setConfigurable("reset_all", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			ItemStack stack = localNBT.getEditableItem();
			restoreDefault(stack, DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
			restoreDefault(stack, DataComponentTypes.RARITY);
			restoreDefault(stack, DataComponentTypes.ITEM_MODEL);
			restoreDefault(stack, DataComponentTypes.DYED_COLOR);
			restoreDefault(stack, DataComponentTypes.TOOLTIP_STYLE);
			restoreDefault(stack, DataComponentTypes.CUSTOM_MODEL_DATA);
			refreshUI.run();
		}));
		config.setConfigurable("actions", actions);

		// 2. Dropdowns
		config.setConfigurable("glint", new ConfigItem<>(TextInst.of("Glint Override"), glint));
		config.setConfigurable("rarity", new ConfigItem<>(TextInst.of("Rarity"), rarity));

		// 3. Text fields with Default buttons
		config.setConfigurable("model", withDefault("Item Model ID", model, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ITEM_MODEL);
			refreshUI.run();
		}));
		config.setConfigurable("dyecolor", withDefault("Dye Color (#RRGGBB)", dyeHex, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.DYED_COLOR);
			refreshUI.run();
		}));
		config.setConfigurable("tooltipstyle", withDefault("Tooltip Style ID", tooltipStyle, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.TOOLTIP_STYLE);
			refreshUI.run();
		}));
		config.setConfigurable("cmd_floats", withDefault("CustomModelData: Floats", cmdFloats, () -> {
			updating = true; cmdFloats.setValue(""); updating = false; syncCmd.run();
		}));
		config.setConfigurable("cmd_strings", withDefault("CustomModelData: Strings", cmdStrings, () -> {
			updating = true; cmdStrings.setValue(""); updating = false; syncCmd.run();
		}));
		config.setConfigurable("cmd_flags", withDefault("CustomModelData: Flags", cmdFlags, () -> {
			updating = true; cmdFlags.setValue(""); updating = false; syncCmd.run();
		}));
		config.setConfigurable("cmd_colors", withDefault("CustomModelData: Colors", cmdColors, () -> {
			updating = true; cmdColors.setValue(""); updating = false; syncCmd.run();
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
