package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigList;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPath;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueText;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.component.type.SuspiciousStewEffectsComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

public class PotionScreen extends LocalEditorScreen<LocalItem> {

	private static final String NONE_POTION = "None";

	private final ConfigCategory config;
	private ConfigPanel panel;

	private final Map<String, RegistryEntry<Potion>> potionEntries = new LinkedHashMap<>();
	private final Map<String, RegistryEntry<StatusEffect>> effectEntries = new LinkedHashMap<>();

	private ConfigValueDropdown<String> basePotionValue;
	private ConfigValueText customColorValue;
	private ConfigValueText customNameValue;
	private ConfigValueNumber<Double> durationScaleValue;
	private ConfigList potionEffectsList;
	private ConfigList stewEffectsList;
	private boolean updating = false;

	private static String formatId(Identifier id) {
		return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
	}

	private static <T> void restoreDefault(ItemStack stack, ComponentType<T> type) {
		T def = stack.getDefaultComponents().get(type);
		if (def != null)
			stack.set(type, def);
		else
			stack.remove(type);
	}

	@SuppressWarnings("unchecked")
	private static ConfigValueDropdown<String> getEffectDropdown(ConfigCategory cat) {
		return ((ConfigItem<ConfigValueDropdown<String>>) cat.getConfigurable("effect")).getValue();
	}

	@SuppressWarnings("unchecked")
	private static ConfigValueNumber<Integer> getIntField(ConfigCategory cat, String key) {
		return ((ConfigItem<ConfigValueNumber<Integer>>) cat.getConfigurable(key)).getValue();
	}

	@SuppressWarnings("unchecked")
	private static ConfigValueBoolean getBoolField(ConfigCategory cat, String key) {
		return ((ConfigItem<ConfigValueBoolean>) cat.getConfigurable(key)).getValue();
	}

	public PotionScreen(ItemReference ref) {
		super(TextInst.of("Potion & Stew"), ref);
		this.config = new ConfigCategory();

		// Build sorted Potion registry map
		List<String> potionNames = new ArrayList<>();
		potionNames.add(NONE_POTION);
		List<Map.Entry<String, RegistryEntry<Potion>>> sortedPotions = new ArrayList<>();
		Registries.POTION.streamEntries().forEach(entry ->
				sortedPotions.add(Map.entry(formatId(entry.registryKey().getValue()), entry)));
		sortedPotions.sort((a, b) -> a.getKey().compareToIgnoreCase(b.getKey()));
		for (Map.Entry<String, RegistryEntry<Potion>> e : sortedPotions) {
			potionEntries.put(e.getKey(), e.getValue());
			potionNames.add(e.getKey());
		}

		// Build sorted StatusEffect registry map
		List<String> effectNames = new ArrayList<>();
		List<Map.Entry<String, RegistryEntry<StatusEffect>>> sortedEffects = new ArrayList<>();
		Registries.STATUS_EFFECT.streamEntries().forEach(entry ->
				sortedEffects.add(Map.entry(formatId(entry.registryKey().getValue()), entry)));
		sortedEffects.sort((a, b) -> a.getKey().compareToIgnoreCase(b.getKey()));
		for (Map.Entry<String, RegistryEntry<StatusEffect>> e : sortedEffects) {
			effectEntries.put(e.getKey(), e.getValue());
			effectNames.add(e.getKey());
		}
		String firstEffect = effectNames.isEmpty() ? "speed" : effectNames.get(0);

		ItemStack stack = localNBT.getEditableItem();
		PotionContentsComponent pc = stack.get(DataComponentTypes.POTION_CONTENTS);
		Float durScale = stack.get(DataComponentTypes.POTION_DURATION_SCALE);
		SuspiciousStewEffectsComponent stew = stack.get(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);

		// --- Potion Section ---
		ConfigCategory potionCat = new ConfigCategory(TextInst.of("Potion"));

		String curBase = NONE_POTION;
		if (pc != null && pc.potion().isPresent()) {
			curBase = pc.potion().get().getKey().map(k -> formatId(k.getValue())).orElse(NONE_POTION);
			if (!potionNames.contains(curBase))
				curBase = NONE_POTION;
		}
		basePotionValue = ConfigValueDropdown.forList(curBase, NONE_POTION, potionNames);
		basePotionValue.addValueListener(v -> applyPotion());
		potionCat.setConfigurable("base_potion", new ConfigItem<>(TextInst.of("Base Potion"), basePotionValue));

		String curColor = (pc != null && pc.customColor().isPresent())
				? String.format("#%06X", pc.customColor().get() & 0xFFFFFF) : "";
		customColorValue = new ConfigValueText(100, curColor, "#RRGGBB");
		customColorValue.addValueListener(v -> applyPotion());
		potionCat.setConfigurable("custom_color", new ConfigItem<>(TextInst.of("Custom Color"), customColorValue));

		String curCustomName = (pc != null && pc.customName().isPresent()) ? pc.customName().get() : "";
		customNameValue = new ConfigValueText(150, curCustomName, "e.g. healing");
		customNameValue.addValueListener(v -> applyPotion());
		potionCat.setConfigurable("custom_name", new ConfigItem<>(TextInst.of("Custom Name Key"), customNameValue));

		durationScaleValue = ConfigValueNumber.forDouble(durScale != null ? durScale.doubleValue() : 1.0, 1.0, 0.01, 1000.0);
		if (durScale == null)
			durationScaleValue.setText("");
		durationScaleValue.addValueListener(v -> {
			if (updating)
				return;
			ItemStack s = localNBT.getEditableItem();
			if (v.isValueValid()) {
				double val = v.getValidValue();
				if (val > 0.0)
					s.set(DataComponentTypes.POTION_DURATION_SCALE, (float) val);
			} else if (v.getText().trim().isEmpty()) {
				s.remove(DataComponentTypes.POTION_DURATION_SCALE);
			}
			checkSave();
		});
		potionCat.setConfigurable("duration_scale", new ConfigItem<>(TextInst.of("Duration Scale"), durationScaleValue));

		// Custom Potion Effects list
		ConfigCategory effectTemplate = new ConfigCategory();
		effectTemplate.setConfigurable("effect", new ConfigItem<>(TextInst.of("Effect"),
				ConfigValueDropdown.forList(firstEffect, firstEffect, effectNames)));
		effectTemplate.setConfigurable("amplifier", new ConfigItem<>(TextInst.of("Amplifier (0=I)"),
				ConfigValueNumber.forInt(0, 0, 0, 255)));
		effectTemplate.setConfigurable("duration", new ConfigItem<>(TextInst.of("Duration (Ticks, -1=Inf)"),
				ConfigValueNumber.forInt(600, 600, -1, Integer.MAX_VALUE)));
		effectTemplate.setConfigurable("ambient", new ConfigItem<>(TextInst.of("Ambient"),
				new ConfigValueBoolean(false, false, 70, TextInst.of("Yes"), TextInst.of("No"))));
		effectTemplate.setConfigurable("particles", new ConfigItem<>(TextInst.of("Show Particles"),
				new ConfigValueBoolean(true, true, 70, TextInst.of("Yes"), TextInst.of("No"))));
		effectTemplate.setConfigurable("icon", new ConfigItem<>(TextInst.of("Show Icon"),
				new ConfigValueBoolean(true, true, 70, TextInst.of("Yes"), TextInst.of("No"))));

		potionEffectsList = new ConfigList(TextInst.of("Custom Effects"), false, effectTemplate);
		if (pc != null) {
			for (StatusEffectInstance inst : pc.customEffects()) {
				ConfigCategory entry = effectTemplate.clone(true);
				String effId = inst.getEffectType().getKey().map(k -> formatId(k.getValue())).orElse(firstEffect);
				if (effectNames.contains(effId))
					getEffectDropdown(entry).setValue(effId);
				getIntField(entry, "amplifier").setValue(inst.getAmplifier());
				getIntField(entry, "duration").setValue(inst.getDuration());
				getBoolField(entry, "ambient").setValue(inst.isAmbient());
				getBoolField(entry, "particles").setValue(inst.shouldShowParticles());
				getBoolField(entry, "icon").setValue(inst.shouldShowIcon());
				potionEffectsList.addConfigurable(entry);
			}
		}
		potionEffectsList.addValueListener(src -> applyPotion());
		potionCat.setConfigurable("custom_effects", potionEffectsList);

		potionCat.setConfigurable("reset_potion", new ConfigButton(150, TextInst.of("Reset Potion to Default"), btn -> {
			updating = true;
			try {
				ItemStack s = localNBT.getEditableItem();
				restoreDefault(s, DataComponentTypes.POTION_CONTENTS);
				restoreDefault(s, DataComponentTypes.POTION_DURATION_SCALE);
				PotionContentsComponent defPc = s.get(DataComponentTypes.POTION_CONTENTS);
				Float defScale = s.get(DataComponentTypes.POTION_DURATION_SCALE);

				String defBase = NONE_POTION;
				if (defPc != null && defPc.potion().isPresent()) {
					defBase = defPc.potion().get().getKey().map(k -> formatId(k.getValue())).orElse(NONE_POTION);
					if (!potionNames.contains(defBase))
						defBase = NONE_POTION;
				}
				basePotionValue.setValue(defBase);
				customColorValue.setValue((defPc != null && defPc.customColor().isPresent())
						? String.format("#%06X", defPc.customColor().get() & 0xFFFFFF) : "");
				customNameValue.setValue((defPc != null && defPc.customName().isPresent())
						? defPc.customName().get() : "");
				durationScaleValue.setText(defScale != null ? String.valueOf(defScale.doubleValue()) : "");
				potionEffectsList.clearConfigurables();
				if (defPc != null) {
					for (StatusEffectInstance inst : defPc.customEffects()) {
						ConfigCategory entry = effectTemplate.clone(true);
						String effId = inst.getEffectType().getKey().map(k -> formatId(k.getValue())).orElse(firstEffect);
						if (effectNames.contains(effId))
							getEffectDropdown(entry).setValue(effId);
						getIntField(entry, "amplifier").setValue(inst.getAmplifier());
						getIntField(entry, "duration").setValue(inst.getDuration());
						getBoolField(entry, "ambient").setValue(inst.isAmbient());
						getBoolField(entry, "particles").setValue(inst.shouldShowParticles());
						getBoolField(entry, "icon").setValue(inst.shouldShowIcon());
						potionEffectsList.addConfigurable(entry);
					}
				}
			} finally {
				updating = false;
			}
			checkSave();
		}));
		config.setConfigurable("potion", potionCat);

		// --- Suspicious Stew Section ---
		ConfigCategory stewCat = new ConfigCategory(TextInst.of("Suspicious Stew"));

		ConfigCategory stewTemplate = new ConfigCategory();
		stewTemplate.setConfigurable("effect", new ConfigItem<>(TextInst.of("Effect"),
				ConfigValueDropdown.forList(firstEffect, firstEffect, effectNames)));
		stewTemplate.setConfigurable("duration", new ConfigItem<>(TextInst.of("Duration (Ticks)"),
				ConfigValueNumber.forInt(160, 160, 1, Integer.MAX_VALUE)));

		stewEffectsList = new ConfigList(TextInst.of("Stew Effects"), false, stewTemplate);
		if (stew != null) {
			for (SuspiciousStewEffectsComponent.StewEffect eff : stew.effects()) {
				ConfigCategory entry = stewTemplate.clone(true);
				String effId = eff.effect().getKey().map(k -> formatId(k.getValue())).orElse(firstEffect);
				if (effectNames.contains(effId))
					getEffectDropdown(entry).setValue(effId);
				getIntField(entry, "duration").setValue(eff.duration());
				stewEffectsList.addConfigurable(entry);
			}
		}
		stewEffectsList.addValueListener(src -> applyStew());
		stewCat.setConfigurable("stew_effects", stewEffectsList);

		stewCat.setConfigurable("reset_stew", new ConfigButton(150, TextInst.of("Reset Stew to Default"), btn -> {
			updating = true;
			try {
				ItemStack s = localNBT.getEditableItem();
				restoreDefault(s, DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);
				SuspiciousStewEffectsComponent defStew = s.get(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);
				stewEffectsList.clearConfigurables();
				if (defStew != null) {
					for (SuspiciousStewEffectsComponent.StewEffect eff : defStew.effects()) {
						ConfigCategory entry = stewTemplate.clone(true);
						String effId = eff.effect().getKey().map(k -> formatId(k.getValue())).orElse(firstEffect);
						if (effectNames.contains(effId))
							getEffectDropdown(entry).setValue(effId);
						getIntField(entry, "duration").setValue(eff.duration());
						stewEffectsList.addConfigurable(entry);
					}
				}
			} finally {
				updating = false;
			}
			checkSave();
		}));
		config.setConfigurable("stew", stewCat);
	}

	private void applyPotion() {
		if (updating)
			return;
		ItemStack s = localNBT.getEditableItem();

		String base = basePotionValue.getValidValue();
		Optional<RegistryEntry<Potion>> potionOpt = (!NONE_POTION.equals(base) && potionEntries.containsKey(base))
				? Optional.of(potionEntries.get(base))
				: Optional.empty();

		Optional<Integer> colorOpt = Optional.empty();
		String colorStr = customColorValue.getValidValue().trim();
		if (!colorStr.isEmpty()) {
			String hex = colorStr.startsWith("#") ? colorStr.substring(1) : colorStr;
			if (hex.length() == 6) {
				try {
					colorOpt = Optional.of(Integer.parseInt(hex, 16) & 0xFFFFFF);
				} catch (NumberFormatException ignored) {}
			}
		}

		String nameStr = customNameValue.getValidValue().trim();
		Optional<String> nameOpt = nameStr.isEmpty() ? Optional.empty() : Optional.of(nameStr);

		List<StatusEffectInstance> effects = new ArrayList<>();
		for (ConfigPath path : potionEffectsList.getConfigurables().values()) {
			ConfigCategory cat = (ConfigCategory) path;
			String effName = getEffectDropdown(cat).getValidValue();
			RegistryEntry<StatusEffect> effEntry = effectEntries.get(effName);
			if (effEntry == null)
				continue;
			int amp = getIntField(cat, "amplifier").isValueValid() ? getIntField(cat, "amplifier").getValidValue() : 0;
			int dur = getIntField(cat, "duration").isValueValid() ? getIntField(cat, "duration").getValidValue() : 600;
			boolean ambient = getBoolField(cat, "ambient").getValidValue();
			boolean particles = getBoolField(cat, "particles").getValidValue();
			boolean icon = getBoolField(cat, "icon").getValidValue();
			effects.add(new StatusEffectInstance(effEntry, dur, amp, ambient, particles, icon));
		}

		if (potionOpt.isEmpty() && colorOpt.isEmpty() && nameOpt.isEmpty() && effects.isEmpty()) {
			s.remove(DataComponentTypes.POTION_CONTENTS);
		} else {
			s.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(potionOpt, colorOpt, effects, nameOpt));
		}
		checkSave();
	}

	private void applyStew() {
		if (updating)
			return;
		ItemStack s = localNBT.getEditableItem();

		List<SuspiciousStewEffectsComponent.StewEffect> effects = new ArrayList<>();
		for (ConfigPath path : stewEffectsList.getConfigurables().values()) {
			ConfigCategory cat = (ConfigCategory) path;
			String effName = getEffectDropdown(cat).getValidValue();
			RegistryEntry<StatusEffect> effEntry = effectEntries.get(effName);
			if (effEntry == null)
				continue;
			int dur = getIntField(cat, "duration").isValueValid() ? getIntField(cat, "duration").getValidValue() : 160;
			effects.add(new SuspiciousStewEffectsComponent.StewEffect(effEntry, Math.max(1, dur)));
		}

		if (effects.isEmpty()) {
			s.remove(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);
		} else {
			s.set(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS, new SuspiciousStewEffectsComponent(effects));
		}
		checkSave();
	}

	@Override
	protected void initEditor() {
		ConfigPanel newPanel = addDrawableChild(new ConfigPanel(16, 64, width - 32, height - 80, config));
		if (panel != null)
			newPanel.setScroll(panel.getScroll());
		panel = newPanel;
	}

	@Override
	protected void renderEditor(MatrixStack matrices, int mouseX, int mouseY, float delta) {
	}

}
