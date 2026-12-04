package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;

import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DamageResistantComponent;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.component.type.EnchantableComponent;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.TagKey;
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

		// Number fields
		int defMaxDmg = item.getDefaultComponents().getOrDefault(DataComponentTypes.MAX_DAMAGE, 0);
		ConfigValueNumber<Integer> maxDmg = ConfigValueNumber.forInt(
				item.getOrDefault(DataComponentTypes.MAX_DAMAGE, 0), defMaxDmg, 1, Integer.MAX_VALUE);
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

		ConfigValueNumber<Integer> dmg = ConfigValueNumber.forInt(
				item.getOrDefault(DataComponentTypes.DAMAGE, 0), 0, 0, Integer.MAX_VALUE);
		dmg.addValueListener(src -> {
			if (updating) return;
			ItemStack stack = localNBT.getEditableItem();
			if (stack.contains(DataComponentTypes.MAX_DAMAGE)) {
				stack.set(DataComponentTypes.DAMAGE, src.getValidValue());
				checkSave();
			}
		});

		ConfigValueNumber<Integer> repairCost = ConfigValueNumber.forInt(
				item.getOrDefault(DataComponentTypes.REPAIR_COST, 0), 0, 0, Integer.MAX_VALUE);
		repairCost.addValueListener(src -> {
			if (updating) return;
			localNBT.getEditableItem().set(DataComponentTypes.REPAIR_COST, src.getValidValue());
			checkSave();
		});

		EnchantableComponent defEnch = item.getDefaultComponents().get(DataComponentTypes.ENCHANTABLE);
		EnchantableComponent curEnch = item.get(DataComponentTypes.ENCHANTABLE);
		ConfigValueNumber<Integer> enchantable = ConfigValueNumber.forInt(
				curEnch == null ? 0 : curEnch.value(), defEnch == null ? 0 : defEnch.value(), 1, 100);
		enchantable.addValueListener(src -> {
			if (updating) return;
			int v = src.getValidValue();
			if (v < 1)
				localNBT.getEditableItem().remove(DataComponentTypes.ENCHANTABLE);
			else
				localNBT.getEditableItem().set(DataComponentTypes.ENCHANTABLE, new EnchantableComponent(v));
			checkSave();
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
			maxDmg.setValue(s.getOrDefault(DataComponentTypes.MAX_DAMAGE, 0));
			dmg.setValue(s.getOrDefault(DataComponentTypes.DAMAGE, 0));
			repairCost.setValue(s.getOrDefault(DataComponentTypes.REPAIR_COST, 0));
			EnchantableComponent en = s.get(DataComponentTypes.ENCHANTABLE);
			enchantable.setValue(en == null ? 0 : en.value());
			updating = false;
			checkSave();
		};

		// 1. Action bar
		ConfigBar actions = new ConfigBar();
		actions.setConfigurable("reset_all", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			ItemStack stack = localNBT.getEditableItem();
			restoreDefault(stack, DataComponentTypes.EQUIPPABLE);
			restoreDefault(stack, DataComponentTypes.GLIDER);
			restoreDefault(stack, DataComponentTypes.DAMAGE_RESISTANT);
			restoreDefault(stack, DataComponentTypes.DEATH_PROTECTION);
			restoreDefault(stack, DataComponentTypes.CREATIVE_SLOT_LOCK);
			restoreDefault(stack, DataComponentTypes.MAX_DAMAGE);
			restoreDefault(stack, DataComponentTypes.DAMAGE);
			restoreDefault(stack, DataComponentTypes.REPAIR_COST);
			restoreDefault(stack, DataComponentTypes.ENCHANTABLE);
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

		// 4. Number fields with Default buttons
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
	}

	private ConfigBar withDefault(String label, ConfigValueNumber<?> field, Runnable onReset) {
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
