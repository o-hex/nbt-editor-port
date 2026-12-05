package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.DynamicRegistryManagerHolder;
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
import net.minecraft.component.type.DamageResistantComponent;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.component.type.EnchantableComponent;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.component.type.RepairableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.equipment.EquipmentAssetKeys;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.item.equipment.trim.ArmorTrimMaterial;
import net.minecraft.item.equipment.trim.ArmorTrimPattern;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.Unit;

public class GearScreen extends LocalEditorScreen<LocalItem> {

	private static final Map<String, EquipmentSlot> SLOT_MAP = new LinkedHashMap<>();
	private static final Map<String, TagKey<DamageType>> RESIST_MAP = new LinkedHashMap<>();
	static {
		for (EquipmentSlot s : EquipmentSlot.values())
			SLOT_MAP.put(titleCase(s.name()), s);
		RESIST_MAP.put("Fire", DamageTypeTags.IS_FIRE);
		RESIST_MAP.put("Explosion", DamageTypeTags.IS_EXPLOSION);
		RESIST_MAP.put("Projectile", DamageTypeTags.IS_PROJECTILE);
		RESIST_MAP.put("Lightning", DamageTypeTags.IS_LIGHTNING);
		RESIST_MAP.put("Fall", DamageTypeTags.IS_FALL);
		RESIST_MAP.put("Freezing", DamageTypeTags.IS_FREEZING);
		RESIST_MAP.put("Drowning", DamageTypeTags.IS_DROWNING);
		RESIST_MAP.put("Magic", DamageTypeTags.WITCH_RESISTANT_TO);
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

	private static String resistLabel(DamageResistantComponent res) {
		if (res == null) return "None";
		for (Map.Entry<String, TagKey<DamageType>> e : RESIST_MAP.entrySet()) {
			if (e.getValue().equals(res.types())) return e.getKey();
		}
		return "None";
	}

	private static String formatRepairable(RepairableComponent rep) {
		if (rep == null) return "";
		return rep.items().stream()
				.map(e -> Registries.ITEM.getId(e.value()).toString())
				.collect(Collectors.joining(", "));
	}

	private final ConfigCategory config;
	private ConfigPanel panel;
	private boolean updating = false;

	public GearScreen(ItemReference ref) {
		super(TextInst.of("Gear & Wearables"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Gear & Wearables"));

		EquippableComponent eq = item.get(DataComponentTypes.EQUIPPABLE);

		// Toggles
		ConfigValueBoolean glider = new ConfigValueBoolean(item.contains(DataComponentTypes.GLIDER), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		glider.addValueListener(src -> {
			if (updating) return;
			if (src.getValidValue())
				localNBT.getEditableItem().set(DataComponentTypes.GLIDER, Unit.INSTANCE);
			else
				localNBT.getEditableItem().remove(DataComponentTypes.GLIDER);
			checkSave();
		});

		ConfigValueBoolean totem = new ConfigValueBoolean(item.contains(DataComponentTypes.DEATH_PROTECTION), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		totem.addValueListener(src -> {
			if (updating) return;
			if (src.getValidValue())
				localNBT.getEditableItem().set(DataComponentTypes.DEATH_PROTECTION, DeathProtectionComponent.TOTEM_OF_UNDYING);
			else
				localNBT.getEditableItem().remove(DataComponentTypes.DEATH_PROTECTION);
			checkSave();
		});

		ConfigValueBoolean slotLock = new ConfigValueBoolean(item.contains(DataComponentTypes.CREATIVE_SLOT_LOCK), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		slotLock.addValueListener(src -> {
			if (updating) return;
			if (src.getValidValue())
				localNBT.getEditableItem().set(DataComponentTypes.CREATIVE_SLOT_LOCK, Unit.INSTANCE);
			else
				localNBT.getEditableItem().remove(DataComponentTypes.CREATIVE_SLOT_LOCK);
			checkSave();
		});

		ConfigValueBoolean dispensable = new ConfigValueBoolean(eq == null || eq.dispensable(), true, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean swappable = new ConfigValueBoolean(eq == null || eq.swappable(), true, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean damageOnHurt = new ConfigValueBoolean(eq == null || eq.damageOnHurt(), true, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean equipOnInteract = new ConfigValueBoolean(eq != null && eq.equipOnInteract(), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean canBeSheared = new ConfigValueBoolean(eq != null && eq.canBeSheared(), false, 100, ScreenTexts.ON, ScreenTexts.OFF);

		// Dropdowns
		List<String> slotLabels = new ArrayList<>();
		slotLabels.add("None");
		slotLabels.addAll(SLOT_MAP.keySet());
		ConfigValueDropdown<String> slotDrop = ConfigValueDropdown.forList(
				eq == null ? "None" : titleCase(eq.slot().name()), "None", slotLabels);

		ConfigValueText assetIdField = new ConfigValueText(200,
				(eq != null && eq.assetId().isPresent()) ? eq.assetId().get().getValue().toString() : "", "minecraft:diamond");
		ConfigValueText overlayField = new ConfigValueText(200,
				(eq != null && eq.cameraOverlay().isPresent()) ? eq.cameraOverlay().get().toString() : "", "minecraft:misc/pumpkinblur");
		ConfigValueText equipSoundField = new ConfigValueText(200,
				eq != null ? eq.equipSound().getIdAsString() : "", "minecraft:item.armor.equip_diamond");

		Runnable syncEquippable = () -> {
			if (updating) return;
			String v = slotDrop.getValidValue();
			if ("None".equals(v)) {
				localNBT.getEditableItem().remove(DataComponentTypes.EQUIPPABLE);
			} else {
				EquipmentSlot slot = SLOT_MAP.get(v);
				EquippableComponent.Builder b = EquippableComponent.builder(slot)
						.dispensable(dispensable.getValidValue())
						.swappable(swappable.getValidValue())
						.damageOnHurt(damageOnHurt.getValidValue())
						.equipOnInteract(equipOnInteract.getValidValue())
						.canBeSheared(canBeSheared.getValidValue());
				String assetRaw = assetIdField.getValidValue().trim();
				if (!assetRaw.isEmpty()) {
					try { b.model(RegistryKey.of(EquipmentAssetKeys.REGISTRY_KEY, IdentifierInst.of(assetRaw))); } catch (Exception ignored) {}
				}
				String ovRaw = overlayField.getValidValue().trim();
				if (!ovRaw.isEmpty()) {
					try { b.cameraOverlay(IdentifierInst.of(ovRaw)); } catch (Exception ignored) {}
				}
				String sndRaw = equipSoundField.getValidValue().trim();
				if (!sndRaw.isEmpty()) {
					try {
						Registries.SOUND_EVENT.getEntry(IdentifierInst.of(sndRaw)).ifPresent(b::equipSound);
					} catch (Exception ignored) {}
				}
				localNBT.getEditableItem().set(DataComponentTypes.EQUIPPABLE, b.build());
			}
			checkSave();
		};
		slotDrop.addValueListener(src -> syncEquippable.run());
		dispensable.addValueListener(src -> syncEquippable.run());
		swappable.addValueListener(src -> syncEquippable.run());
		damageOnHurt.addValueListener(src -> syncEquippable.run());
		equipOnInteract.addValueListener(src -> syncEquippable.run());
		canBeSheared.addValueListener(src -> syncEquippable.run());
		assetIdField.addValueListener(src -> { if (!"None".equals(slotDrop.getValidValue())) syncEquippable.run(); });
		overlayField.addValueListener(src -> { if (!"None".equals(slotDrop.getValidValue())) syncEquippable.run(); });
		equipSoundField.addValueListener(src -> { if (!"None".equals(slotDrop.getValidValue())) syncEquippable.run(); });

		List<String> resistLabels = new ArrayList<>();
		resistLabels.add("None");
		resistLabels.addAll(RESIST_MAP.keySet());
		ConfigValueDropdown<String> resistDrop = ConfigValueDropdown.forList(
				resistLabel(item.get(DataComponentTypes.DAMAGE_RESISTANT)), "None", resistLabels);
		resistDrop.addValueListener(src -> {
			if (updating) return;
			String v = src.getValidValue();
			if ("None".equals(v))
				localNBT.getEditableItem().remove(DataComponentTypes.DAMAGE_RESISTANT);
			else
				localNBT.getEditableItem().set(DataComponentTypes.DAMAGE_RESISTANT, new DamageResistantComponent(RESIST_MAP.get(v)));
			checkSave();
		});

		// Blank-when-unset Number & Text fields
		ConfigValueNumber<Integer> maxDmg = ConfigValueNumber.forInt(100, 100, 1, Integer.MAX_VALUE);
		maxDmg.setText(item.contains(DataComponentTypes.MAX_DAMAGE) ? String.valueOf(item.getOrDefault(DataComponentTypes.MAX_DAMAGE, 0)) : "");
		maxDmg.addValueListener(src -> {
			if (updating) return;
			int v = src.getValidValue();
			ItemStack stack = localNBT.getEditableItem();
			if (v < 1) {
				stack.remove(DataComponentTypes.MAX_DAMAGE);
				stack.remove(DataComponentTypes.DAMAGE);
			} else {
				stack.set(DataComponentTypes.MAX_STACK_SIZE, 1);
				if (stack.getCount() > 1)
					stack.setCount(1);
				stack.set(DataComponentTypes.MAX_DAMAGE, v);
			}
			checkSave();
		});

		ConfigValueNumber<Integer> dmg = ConfigValueNumber.forInt(0, 0, 0, Integer.MAX_VALUE);
		dmg.setText(item.contains(DataComponentTypes.DAMAGE) ? String.valueOf(item.getOrDefault(DataComponentTypes.DAMAGE, 0)) : "");
		dmg.addValueListener(src -> {
			if (updating) return;
			ItemStack stack = localNBT.getEditableItem();
			if (stack.contains(DataComponentTypes.MAX_DAMAGE)) {
				stack.set(DataComponentTypes.DAMAGE, src.getValidValue());
				checkSave();
			}
		});

		ConfigValueNumber<Integer> repairCost = ConfigValueNumber.forInt(0, 0, 0, Integer.MAX_VALUE);
		repairCost.setText(item.contains(DataComponentTypes.REPAIR_COST) ? String.valueOf(item.getOrDefault(DataComponentTypes.REPAIR_COST, 0)) : "");
		repairCost.addValueListener(src -> {
			if (updating) return;
			localNBT.getEditableItem().set(DataComponentTypes.REPAIR_COST, src.getValidValue());
			checkSave();
		});

		EnchantableComponent curEnch = item.get(DataComponentTypes.ENCHANTABLE);
		ConfigValueNumber<Integer> enchantable = ConfigValueNumber.forInt(10, 10, 1, 100);
		enchantable.setText(curEnch != null ? String.valueOf(curEnch.value()) : "");
		enchantable.addValueListener(src -> {
			if (updating) return;
			int v = src.getValidValue();
			if (v < 1)
				localNBT.getEditableItem().remove(DataComponentTypes.ENCHANTABLE);
			else
				localNBT.getEditableItem().set(DataComponentTypes.ENCHANTABLE, new EnchantableComponent(v));
			checkSave();
		});

		ConfigValueText repairableField = new ConfigValueText(200,
				formatRepairable(item.get(DataComponentTypes.REPAIRABLE)), "minecraft:diamond");
		repairableField.addValueListener(src -> {
			if (updating) return;
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				restoreDefault(localNBT.getEditableItem(), DataComponentTypes.REPAIRABLE);
				checkSave();
				return;
			}
			List<RegistryEntry<Item>> entries = new ArrayList<>();
			for (String part : raw.split(",")) {
				String p = part.trim();
				if (!p.isEmpty()) {
					try {
						Item it = Registries.ITEM.get(IdentifierInst.of(p));
						if (it != Items.AIR)
							entries.add(Registries.ITEM.getEntry(it));
					} catch (Exception ignored) {}
				}
			}
			if (!entries.isEmpty()) {
				localNBT.getEditableItem().set(DataComponentTypes.REPAIRABLE, new RepairableComponent(RegistryEntryList.of(entries)));
				checkSave();
			}
		});

		RegistryEntry<SoundEvent> curBreak = item.get(DataComponentTypes.BREAK_SOUND);
		ConfigValueText breakSoundField = new ConfigValueText(200,
				curBreak != null ? curBreak.getIdAsString() : "", "minecraft:entity.item.break");
		breakSoundField.addValueListener(src -> {
			if (updating) return;
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				restoreDefault(localNBT.getEditableItem(), DataComponentTypes.BREAK_SOUND);
				checkSave();
			} else {
				try {
					Registries.SOUND_EVENT.getEntry(IdentifierInst.of(raw)).ifPresent(entry -> {
						localNBT.getEditableItem().set(DataComponentTypes.BREAK_SOUND, entry);
						checkSave();
					});
				} catch (Exception ignored) {}
			}
		});

		// Armor Trim dynamic registries
		Map<String, RegistryEntry<ArmorTrimPattern>> trimPatterns = new LinkedHashMap<>();
		List<String> patternLabels = new ArrayList<>();
		patternLabels.add("None");
		DynamicRegistryManagerHolder.get().getOptional(RegistryKeys.TRIM_PATTERN).ifPresent(reg -> {
			List<Map.Entry<String, RegistryEntry<ArmorTrimPattern>>> entries = new ArrayList<>();
			reg.streamEntries().forEach(entry -> {
				Identifier id = entry.registryKey().getValue();
				String label = id.getNamespace().equals("minecraft") ? titleCase(id.getPath()) : id.toString();
				entries.add(Map.entry(label, entry));
			});
			entries.sort((a, b) -> a.getKey().compareToIgnoreCase(b.getKey()));
			for (Map.Entry<String, RegistryEntry<ArmorTrimPattern>> e : entries) {
				trimPatterns.put(e.getKey(), e.getValue());
				patternLabels.add(e.getKey());
			}
		});

		Map<String, RegistryEntry<ArmorTrimMaterial>> trimMaterials = new LinkedHashMap<>();
		List<String> materialLabels = new ArrayList<>();
		materialLabels.add("None");
		DynamicRegistryManagerHolder.get().getOptional(RegistryKeys.TRIM_MATERIAL).ifPresent(reg -> {
			List<Map.Entry<String, RegistryEntry<ArmorTrimMaterial>>> entries = new ArrayList<>();
			reg.streamEntries().forEach(entry -> {
				Identifier id = entry.registryKey().getValue();
				String label = id.getNamespace().equals("minecraft") ? titleCase(id.getPath()) : id.toString();
				entries.add(Map.entry(label, entry));
			});
			entries.sort((a, b) -> a.getKey().compareToIgnoreCase(b.getKey()));
			for (Map.Entry<String, RegistryEntry<ArmorTrimMaterial>> e : entries) {
				trimMaterials.put(e.getKey(), e.getValue());
				materialLabels.add(e.getKey());
			}
		});

		ArmorTrim curTrim = item.get(DataComponentTypes.TRIM);
		String curPatternLabel = "None";
		String curMaterialLabel = "None";
		if (curTrim != null) {
			curPatternLabel = curTrim.pattern().getKey().map(k -> {
				Identifier id = k.getValue();
				return id.getNamespace().equals("minecraft") ? titleCase(id.getPath()) : id.toString();
			}).orElse("None");
			if (!patternLabels.contains(curPatternLabel)) curPatternLabel = "None";
			curMaterialLabel = curTrim.material().getKey().map(k -> {
				Identifier id = k.getValue();
				return id.getNamespace().equals("minecraft") ? titleCase(id.getPath()) : id.toString();
			}).orElse("None");
			if (!materialLabels.contains(curMaterialLabel)) curMaterialLabel = "None";
		}

		ConfigValueDropdown<String> trimPatternDrop = ConfigValueDropdown.forList(curPatternLabel, "None", patternLabels);
		ConfigValueDropdown<String> trimMaterialDrop = ConfigValueDropdown.forList(curMaterialLabel, "None", materialLabels);

		trimPatternDrop.addValueListener(src -> {
			if (updating) return;
			String pat = src.getValidValue();
			if ("None".equals(pat)) {
				updating = true;
				trimMaterialDrop.setValue("None");
				updating = false;
				localNBT.getEditableItem().remove(DataComponentTypes.TRIM);
				checkSave();
				return;
			}
			String mat = trimMaterialDrop.getValidValue();
			if ("None".equals(mat) && materialLabels.size() > 1) {
				mat = materialLabels.contains("Gold") ? "Gold" : materialLabels.get(1);
				updating = true;
				trimMaterialDrop.setValue(mat);
				updating = false;
			}
			RegistryEntry<ArmorTrimPattern> patEntry = trimPatterns.get(pat);
			RegistryEntry<ArmorTrimMaterial> matEntry = trimMaterials.get(mat);
			if (patEntry != null && matEntry != null) {
				localNBT.getEditableItem().set(DataComponentTypes.TRIM, new ArmorTrim(matEntry, patEntry));
				checkSave();
			}
		});

		trimMaterialDrop.addValueListener(src -> {
			if (updating) return;
			String mat = src.getValidValue();
			if ("None".equals(mat)) {
				updating = true;
				trimPatternDrop.setValue("None");
				updating = false;
				localNBT.getEditableItem().remove(DataComponentTypes.TRIM);
				checkSave();
				return;
			}
			String pat = trimPatternDrop.getValidValue();
			if ("None".equals(pat) && patternLabels.size() > 1) {
				pat = patternLabels.contains("Silence") ? "Silence" : patternLabels.get(1);
				updating = true;
				trimPatternDrop.setValue(pat);
				updating = false;
			}
			RegistryEntry<ArmorTrimPattern> patEntry = trimPatterns.get(pat);
			RegistryEntry<ArmorTrimMaterial> matEntry = trimMaterials.get(mat);
			if (patEntry != null && matEntry != null) {
				localNBT.getEditableItem().set(DataComponentTypes.TRIM, new ArmorTrim(matEntry, patEntry));
				checkSave();
			}
		});

		Runnable refreshUI = () -> {
			updating = true;
			ItemStack s = localNBT.getEditableItem();
			EquippableComponent e = s.get(DataComponentTypes.EQUIPPABLE);
			glider.setValue(s.contains(DataComponentTypes.GLIDER));
			totem.setValue(s.contains(DataComponentTypes.DEATH_PROTECTION));
			slotLock.setValue(s.contains(DataComponentTypes.CREATIVE_SLOT_LOCK));
			dispensable.setValue(e == null || e.dispensable());
			swappable.setValue(e == null || e.swappable());
			damageOnHurt.setValue(e == null || e.damageOnHurt());
			equipOnInteract.setValue(e != null && e.equipOnInteract());
			canBeSheared.setValue(e != null && e.canBeSheared());
			slotDrop.setValue(e == null ? "None" : titleCase(e.slot().name()));
			resistDrop.setValue(resistLabel(s.get(DataComponentTypes.DAMAGE_RESISTANT)));
			ArmorTrim tr = s.get(DataComponentTypes.TRIM);
			String trPat = tr != null ? tr.pattern().getKey().map(k -> {
				Identifier id = k.getValue();
				return id.getNamespace().equals("minecraft") ? titleCase(id.getPath()) : id.toString();
			}).orElse("None") : "None";
			String trMat = tr != null ? tr.material().getKey().map(k -> {
				Identifier id = k.getValue();
				return id.getNamespace().equals("minecraft") ? titleCase(id.getPath()) : id.toString();
			}).orElse("None") : "None";
			trimPatternDrop.setValue(patternLabels.contains(trPat) ? trPat : "None");
			trimMaterialDrop.setValue(materialLabels.contains(trMat) ? trMat : "None");
			assetIdField.setValue((e != null && e.assetId().isPresent()) ? e.assetId().get().getValue().toString() : "");
			overlayField.setValue((e != null && e.cameraOverlay().isPresent()) ? e.cameraOverlay().get().toString() : "");
			equipSoundField.setValue(e != null ? e.equipSound().getIdAsString() : "");
			maxDmg.setText(s.contains(DataComponentTypes.MAX_DAMAGE) ? String.valueOf(s.getOrDefault(DataComponentTypes.MAX_DAMAGE, 0)) : "");
			dmg.setText(s.contains(DataComponentTypes.DAMAGE) ? String.valueOf(s.getOrDefault(DataComponentTypes.DAMAGE, 0)) : "");
			repairCost.setText(s.contains(DataComponentTypes.REPAIR_COST) ? String.valueOf(s.getOrDefault(DataComponentTypes.REPAIR_COST, 0)) : "");
			EnchantableComponent en = s.get(DataComponentTypes.ENCHANTABLE);
			enchantable.setText(en != null ? String.valueOf(en.value()) : "");
			repairableField.setValue(formatRepairable(s.get(DataComponentTypes.REPAIRABLE)));
			RegistryEntry<SoundEvent> bs = s.get(DataComponentTypes.BREAK_SOUND);
			breakSoundField.setValue(bs != null ? bs.getIdAsString() : "");
			updating = false;
			checkSave();
		};

		// 1. Action bar
		ConfigBar actions = new ConfigBar();
		actions.setConfigurable("reset_all", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			ItemStack stack = localNBT.getEditableItem();
			restoreDefault(stack, DataComponentTypes.EQUIPPABLE);
			restoreDefault(stack, DataComponentTypes.TRIM);
			restoreDefault(stack, DataComponentTypes.GLIDER);
			restoreDefault(stack, DataComponentTypes.DAMAGE_RESISTANT);
			restoreDefault(stack, DataComponentTypes.DEATH_PROTECTION);
			restoreDefault(stack, DataComponentTypes.CREATIVE_SLOT_LOCK);
			restoreDefault(stack, DataComponentTypes.MAX_DAMAGE);
			restoreDefault(stack, DataComponentTypes.DAMAGE);
			restoreDefault(stack, DataComponentTypes.REPAIR_COST);
			restoreDefault(stack, DataComponentTypes.ENCHANTABLE);
			restoreDefault(stack, DataComponentTypes.REPAIRABLE);
			restoreDefault(stack, DataComponentTypes.BREAK_SOUND);
			refreshUI.run();
		}));
		config.setConfigurable("actions", actions);

		// 2. Toggles
		config.setConfigurable("glider", new ConfigItem<>(TextInst.of("Elytra Glider"), glider));
		config.setConfigurable("totem", new ConfigItem<>(TextInst.of("Totem Protection"), totem));
		config.setConfigurable("slot_lock", new ConfigItem<>(TextInst.of("Creative Slot Lock"), slotLock));
		config.setConfigurable("dispensable", new ConfigItem<>(TextInst.of("Equippable: Dispensable"), dispensable));
		config.setConfigurable("swappable", new ConfigItem<>(TextInst.of("Equippable: Swappable"), swappable));
		config.setConfigurable("damage_on_hurt", new ConfigItem<>(TextInst.of("Equippable: Damage On Hurt"), damageOnHurt));
		config.setConfigurable("equip_on_interact", new ConfigItem<>(TextInst.of("Equippable: Equip On Interact"), equipOnInteract));
		config.setConfigurable("can_be_sheared", new ConfigItem<>(TextInst.of("Equippable: Can Be Sheared"), canBeSheared));

		// 3. Dropdowns
		config.setConfigurable("slot", new ConfigItem<>(TextInst.of("Wearable Slot"), slotDrop));
		config.setConfigurable("resist", new ConfigItem<>(TextInst.of("Damage Resistance"), resistDrop));
		config.setConfigurable("trim_pattern", new ConfigItem<>(TextInst.of("Armor Trim Pattern"), trimPatternDrop));
		config.setConfigurable("trim_material", new ConfigItem<>(TextInst.of("Armor Trim Material"), trimMaterialDrop));

		// 4. Number & Text fields with Default buttons
		config.setConfigurable("max_damage", withDefault("Max Durability", maxDmg, () -> {
			ItemStack stack = localNBT.getEditableItem();
			restoreDefault(stack, DataComponentTypes.MAX_DAMAGE);
			restoreDefault(stack, DataComponentTypes.DAMAGE);
			refreshUI.run();
		}));
		config.setConfigurable("damage", withDefault("Damage Taken", dmg, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.DAMAGE);
			refreshUI.run();
		}));
		config.setConfigurable("repair_cost", withDefault("Anvil Repair Cost", repairCost, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.REPAIR_COST);
			refreshUI.run();
		}));
		config.setConfigurable("enchantable", withDefault("Enchantability", enchantable, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ENCHANTABLE);
			refreshUI.run();
		}));
		config.setConfigurable("asset_id", withDefault("Equippable: Armor Asset ID", assetIdField, () -> {
			updating = true; assetIdField.setValue(""); updating = false; syncEquippable.run();
		}));
		config.setConfigurable("camera_overlay", withDefault("Equippable: Camera Overlay", overlayField, () -> {
			updating = true; overlayField.setValue(""); updating = false; syncEquippable.run();
		}));
		config.setConfigurable("equip_sound", withDefault("Equippable: Equip Sound", equipSoundField, () -> {
			updating = true; equipSoundField.setValue(""); updating = false; syncEquippable.run();
		}));
		config.setConfigurable("repairable", withDefault("Repairable Item IDs", repairableField, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.REPAIRABLE);
			refreshUI.run();
		}));
		config.setConfigurable("break_sound", withDefault("Break Sound ID", breakSoundField, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.BREAK_SOUND);
			refreshUI.run();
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
