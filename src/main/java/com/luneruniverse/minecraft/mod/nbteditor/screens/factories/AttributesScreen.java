package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalEntity;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalNBT;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVRegistry;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVTooltip;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReference;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigBar;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigHiddenDataNamed;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigList;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPath;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.EntityTagReferences;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.ItemTagReferences;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.specific.data.AttributeData;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.specific.data.AttributeData.AttributeModifierData;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.specific.data.AttributeData.AttributeModifierData.AttributeModifierId;

import net.minecraft.entity.attribute.ClampedEntityAttribute;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public class AttributesScreen<L extends LocalNBT> extends LocalEditorScreen<L> {

	private static String formatAttrId(Identifier id) {
		return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
	}

	private static String titleCase(String raw) {
		String clean = raw.contains(":") ? raw.substring(raw.indexOf(':') + 1) : raw;
		String[] parts = clean.split("_");
		StringBuilder sb = new StringBuilder();
		for (String p : parts) {
			if (p.isEmpty()) continue;
			if (!sb.isEmpty()) sb.append(' ');
			sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
		}
		return sb.toString();
	}

	private static ConfigButton createExtremeAmountBtn(String key, boolean mostPositive, boolean infinity) {
		return new ConfigButton(28, TextInst.translatable(key), btn -> {
			ConfigCategory attribute = (ConfigCategory) btn.getParent().getParent();
			EntityAttribute type = ATTRIBUTES.get(getConfigAttribute(attribute).getValidValue());

			double min = Double.MIN_VALUE;
			double max = Double.MAX_VALUE;
			if (type instanceof ClampedEntityAttribute clamped) {
				min = clamped.getMinValue();
				max = clamped.getMaxValue();
			}

			double value;
			if (!infinity) {
				value = mostPositive ? max : min;
			} else {
				value = mostPositive ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;
			}
			getConfigAmount(attribute).setValue(value);
		}, new MVTooltip(key + ".desc"));
	}

	private static final Map<String, EntityAttribute> ATTRIBUTES = new LinkedHashMap<>();
	private static final ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId> BASE_ATTRIBUTE_ENTRY;
	private static final ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId> ATTRIBUTE_ENTRY;

	private static final List<String> COMBAT_ATTRS = List.of(
			"attack_damage", "attack_speed", "attack_knockback", "sweeping_damage_ratio");
	private static final List<String> DEFENSE_ATTRS = List.of(
			"max_health", "armor", "armor_toughness", "knockback_resistance",
			"explosion_knockback_resistance", "max_absorption", "burning_time", "oxygen_bonus");
	private static final List<String> MOVEMENT_ATTRS = List.of(
			"movement_speed", "flying_speed", "jump_strength", "gravity",
			"safe_fall_distance", "fall_damage_multiplier", "step_height",
			"sneaking_speed", "movement_efficiency", "water_movement_efficiency");
	private static final List<String> REACH_MINING_ATTRS = List.of(
			"scale", "block_interaction_range", "entity_interaction_range",
			"block_break_speed", "mining_efficiency", "submerged_mining_speed");

	static {
		List<Map.Entry<String, EntityAttribute>> sorted = new ArrayList<>();
		MVRegistry.ATTRIBUTE.getEntrySet().forEach(e ->
				sorted.add(Map.entry(formatAttrId(e.getKey()), e.getValue())));
		sorted.sort((a, b) -> a.getKey().compareToIgnoreCase(b.getKey()));
		for (Map.Entry<String, EntityAttribute> e : sorted)
			ATTRIBUTES.put(e.getKey(), e.getValue());

		String firstAttribute = ATTRIBUTES.keySet().stream().findFirst().orElse("attack_damage");
		List<String> attrKeys = new ArrayList<>(ATTRIBUTES.keySet());

		// Compact 2-row entry for Entity base attributes
		ConfigCategory visibleBase = new ConfigCategory();
		ConfigBar baseRow1 = new ConfigBar();
		baseRow1.setConfigurable("attribute", new ConfigItem<>(TextInst.of("Attr"),
				ConfigValueDropdown.forList(firstAttribute, firstAttribute, attrKeys)));
		visibleBase.setConfigurable("row1", baseRow1);
		ConfigBar baseRow2 = new ConfigBar();
		baseRow2.setConfigurable("number", new ConfigItem<>(TextInst.of("Base"),
				ConfigValueNumber.forDouble(0, 0, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY)));
		baseRow2.setConfigurable("max", createExtremeAmountBtn("nbteditor.attributes.amount.max", true, false));
		baseRow2.setConfigurable("min", createExtremeAmountBtn("nbteditor.attributes.amount.min", false, false));
		baseRow2.setConfigurable("infinity", createExtremeAmountBtn("nbteditor.attributes.amount.infinity", true, true));
		baseRow2.setConfigurable("negative_infinity", createExtremeAmountBtn("nbteditor.attributes.amount.negative_infinity", false, true));
		visibleBase.setConfigurable("row2", baseRow2);
		BASE_ATTRIBUTE_ENTRY = new ConfigHiddenDataNamed<>(visibleBase, AttributeModifierId.randomUUID(), (id, defaults) -> AttributeModifierId.randomUUID());

		// Compact 2-row entry for Item attribute modifiers
		ConfigCategory visible = new ConfigCategory();
		ConfigBar row1 = new ConfigBar();
		row1.setConfigurable("attribute", new ConfigItem<>(TextInst.of("Attr"),
				ConfigValueDropdown.forList(firstAttribute, firstAttribute, attrKeys)));
		row1.setConfigurable("operation", new ConfigItem<>(TextInst.of("Op"), ConfigValueDropdown.forEnum(
				AttributeModifierData.Operation.ADD, AttributeModifierData.Operation.ADD, AttributeModifierData.Operation.class)));
		row1.setConfigurable("slot", new ConfigItem<>(TextInst.of("Slot"), ConfigValueDropdown.forFilteredEnum(
				AttributeModifierData.Slot.ANY, AttributeModifierData.Slot.ANY, AttributeModifierData.Slot.class, AttributeModifierData.Slot::isInThisVersion)));
		visible.setConfigurable("row1", row1);

		ConfigBar row2 = new ConfigBar();
		row2.setConfigurable("number", new ConfigItem<>(TextInst.of("Amt"),
				ConfigValueNumber.forDouble(0, 0, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY)));
		row2.setConfigurable("max", createExtremeAmountBtn("nbteditor.attributes.amount.max", true, false));
		row2.setConfigurable("min", createExtremeAmountBtn("nbteditor.attributes.amount.min", false, false));
		row2.setConfigurable("infinity", createExtremeAmountBtn("nbteditor.attributes.amount.infinity", true, true));
		row2.setConfigurable("negative_infinity", createExtremeAmountBtn("nbteditor.attributes.amount.negative_infinity", false, true));
		visible.setConfigurable("row2", row2);

		ATTRIBUTE_ENTRY = new ConfigHiddenDataNamed<>(visible, AttributeModifierId.randomUUID(), (id, defaults) -> AttributeModifierId.randomUUID());
	}

	@SuppressWarnings("unchecked")
	private static ConfigValueDropdown<String> getConfigAttribute(ConfigCategory attribute) {
		return ((ConfigItem<ConfigValueDropdown<String>>) ((ConfigBar) attribute.getConfigurable("row1")).getConfigurable("attribute")).getValue();
	}
	@SuppressWarnings("unchecked")
	private static ConfigValueDropdown<AttributeModifierData.Operation> getConfigOperation(ConfigCategory attribute) {
		return ((ConfigItem<ConfigValueDropdown<AttributeModifierData.Operation>>) ((ConfigBar) attribute.getConfigurable("row1")).getConfigurable("operation")).getValue();
	}
	@SuppressWarnings("unchecked")
	private static ConfigValueDropdown<AttributeModifierData.Slot> getConfigSlot(ConfigCategory attribute) {
		return ((ConfigItem<ConfigValueDropdown<AttributeModifierData.Slot>>) ((ConfigBar) attribute.getConfigurable("row1")).getConfigurable("slot")).getValue();
	}
	@SuppressWarnings("unchecked")
	private static ConfigValueNumber<Double> getConfigAmount(ConfigCategory attribute) {
		return ((ConfigItem<ConfigValueNumber<Double>>) ((ConfigBar) attribute.getConfigurable("row2")).getConfigurable("number")).getValue();
	}

	private final boolean modifiers;
	private final ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId> entryTemplate;
	private final ConfigCategory root;
	private final ConfigList attributes;
	private final Map<String, ConfigValueBoolean> checklistToggles = new LinkedHashMap<>();
	private ConfigButton randomizeIdsBtn;
	private ConfigValueDropdown<AttributeModifierData.Slot> defaultSlotDropdown;
	private ConfigPanel panel;
	private boolean updating = false;

	public AttributesScreen(NBTReference<L> ref) {
		super(TextInst.of("Attributes"), ref);

		this.modifiers = (ref instanceof ItemReference);
		this.entryTemplate = (modifiers ? ATTRIBUTE_ENTRY : BASE_ATTRIBUTE_ENTRY);
		this.root = new ConfigCategory();

		List<AttributeData> initial = (localNBT instanceof LocalItem localItem ?
				ItemTagReferences.ATTRIBUTES.get(localItem.getEditableItem()) :
				EntityTagReferences.ATTRIBUTES.get((LocalEntity) localNBT));

		this.attributes = new ConfigList(TextInst.of("Active Modifiers"), false, entryTemplate);
		populateList(initial);

		// 1. Top Actions Bar
		ConfigBar actionRow = new ConfigBar();
		if (modifiers) {
			randomizeIdsBtn = new ConfigButton(145, TextInst.of("Randomize All IDs"), btn -> randomizeAllIds());
			actionRow.setConfigurable("randomize_ids", randomizeIdsBtn);

			if (localNBT instanceof LocalItem localItem) {
				actionRow.setConfigurable("load_defaults", new ConfigButton(130, TextInst.of("Load Vanilla Defaults"), btn -> {
					ItemStack vanilla = new ItemStack(localItem.getEditableItem().getItem());
					List<AttributeData> defs = ItemTagReferences.ATTRIBUTES.get(vanilla);
					updating = true;
					try {
						attributes.clearConfigurables();
						for (AttributeData d : defs) {
							AttributeData fresh = d.modifierData().isPresent()
									? new AttributeData(d.attribute(), d.value(),
											d.modifierData().get().operation(), d.modifierData().get().slot(),
											AttributeModifierId.randomUUID())
									: d;
							addEntryToList(fresh);
						}
					} finally {
						updating = false;
					}
					syncAndRefresh();
				}));
			}
		}
		actionRow.setConfigurable("clear_all", new ConfigButton(75, TextInst.of("Clear All"), btn -> {
			updating = true;
			try {
				attributes.clearConfigurables();
			} finally {
				updating = false;
			}
			syncAndRefresh();
		}));
		root.setConfigurable("actions", actionRow);

		// 2. Bulk Slot Bar (items only)
		if (modifiers) {
			ConfigBar slotRow = new ConfigBar();
			defaultSlotDropdown = ConfigValueDropdown.forFilteredEnum(
					AttributeModifierData.Slot.ANY, AttributeModifierData.Slot.ANY,
					AttributeModifierData.Slot.class, AttributeModifierData.Slot::isInThisVersion);
			slotRow.setConfigurable("default_slot", new ConfigItem<>(TextInst.of("Default / Bulk Slot"), defaultSlotDropdown));
			slotRow.setConfigurable("apply_slots", new ConfigButton(95, TextInst.of("Set All Slots"), btn -> {
				AttributeModifierData.Slot target = defaultSlotDropdown.getValidValue();
				updating = true;
				try {
					for (ConfigPath path : attributes.getConfigurables().values()) {
						@SuppressWarnings("unchecked")
						ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId> hidden =
								(ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId>) path;
						getConfigSlot(hidden.getVisible()).setValue(target);
					}
				} finally {
					updating = false;
				}
				syncAndRefresh();
			}));
			root.setConfigurable("slot_bar", slotRow);
		}

		// 3. Quick-Add Bar (1-click most common attributes)
		ConfigBar quickRow1 = new ConfigBar();
		addQuickBtn(quickRow1, "+ Damage", "attack_damage", 5.0);
		addQuickBtn(quickRow1, "+ Atk Speed", "attack_speed", 1.0);
		addQuickBtn(quickRow1, "+ Health", "max_health", 10.0);
		addQuickBtn(quickRow1, "+ Armor", "armor", 4.0);
		root.setConfigurable("quick1", quickRow1);

		ConfigBar quickRow2 = new ConfigBar();
		addQuickBtn(quickRow2, "+ Toughness", "armor_toughness", 2.0);
		addQuickBtn(quickRow2, "+ Move Speed", "movement_speed", 0.05);
		addQuickBtn(quickRow2, "+ Scale", "scale", 0.5);
		addQuickBtn(quickRow2, "+ Reach", "entity_interaction_range", 2.0);
		root.setConfigurable("quick2", quickRow2);

		// 4. Active Modifiers List
		attributes.addValueListener(source -> {
			if (!updating)
				syncAndRefresh();
		});
		root.setConfigurable("active", attributes);

		// 5. Grouped Quick-Toggle Checklist for all attributes
		ConfigCategory checklist = new ConfigCategory(TextInst.of("Quick-Toggle All Attributes"));
		Set<String> placed = new HashSet<>();
		addChecklistGroup(checklist, "combat", "Combat", COMBAT_ATTRS, placed);
		addChecklistGroup(checklist, "defense", "Defense & Health", DEFENSE_ATTRS, placed);
		addChecklistGroup(checklist, "movement", "Movement & Physics", MOVEMENT_ATTRS, placed);
		addChecklistGroup(checklist, "reach", "Reach, Size & Mining", REACH_MINING_ATTRS, placed);

		List<String> remaining = new ArrayList<>();
		for (String key : ATTRIBUTES.keySet()) {
			if (!placed.contains(key))
				remaining.add(key);
		}
		if (!remaining.isEmpty())
			addChecklistGroup(checklist, "other", "Other Attributes", remaining, placed);
		root.setConfigurable("checklist", checklist);

		refreshChecklistAndDupes();
	}

	private void addQuickBtn(ConfigBar bar, String label, String attrKey, double defaultAmt) {
		if (!ATTRIBUTES.containsKey(attrKey))
			return;
		bar.setConfigurable(attrKey, new ConfigButton(88, TextInst.of(label), btn -> {
			AttributeModifierData.Slot slot = (defaultSlotDropdown != null)
					? defaultSlotDropdown.getValidValue() : AttributeModifierData.Slot.ANY;
			EntityAttribute attr = ATTRIBUTES.get(attrKey);
			AttributeData data = modifiers
					? new AttributeData(attr, defaultAmt, AttributeModifierData.Operation.ADD, slot, AttributeModifierId.randomUUID())
					: new AttributeData(attr, defaultAmt);
			updating = true;
			try {
				addEntryToList(data);
			} finally {
				updating = false;
			}
			syncAndRefresh();
		}));
	}

	private void addChecklistGroup(ConfigCategory parent, String key, String title, List<String> attrKeys, Set<String> placed) {
		ConfigCategory group = new ConfigCategory(TextInst.of(title));
		boolean any = false;
		for (String attrKey : attrKeys) {
			if (!ATTRIBUTES.containsKey(attrKey))
				continue;
			placed.add(attrKey);
			any = true;
			ConfigValueBoolean toggle = new ConfigValueBoolean(false, false, 60, TextInst.of("On"), TextInst.of("Off"));
			toggle.addValueListener(v -> {
				if (updating)
					return;
				if (v.getValidValue()) {
					AttributeModifierData.Slot slot = (defaultSlotDropdown != null)
							? defaultSlotDropdown.getValidValue() : AttributeModifierData.Slot.ANY;
					EntityAttribute attr = ATTRIBUTES.get(attrKey);
					AttributeData data = modifiers
							? new AttributeData(attr, 1.0, AttributeModifierData.Operation.ADD, slot, AttributeModifierId.randomUUID())
							: new AttributeData(attr, 1.0);
					updating = true;
					try {
						addEntryToList(data);
					} finally {
						updating = false;
					}
					syncAndRefresh();
				} else {
					removeAttributeByKey(attrKey);
				}
			});
			checklistToggles.put(attrKey, toggle);
			group.setConfigurable(attrKey, new ConfigItem<>(TextInst.of(titleCase(attrKey)), toggle));
		}
		if (any)
			parent.setConfigurable(key, group);
	}

	private void removeAttributeByKey(String attrKey) {
		List<AttributeData> current = readAttributesFromList();
		EntityAttribute target = ATTRIBUTES.get(attrKey);
		List<AttributeData> filtered = new ArrayList<>();
		for (AttributeData d : current) {
			if (d.attribute() != target)
				filtered.add(d);
		}
		updating = true;
		try {
			attributes.clearConfigurables();
			populateList(filtered);
		} finally {
			updating = false;
		}
		syncAndRefresh();
	}

	private void populateList(List<AttributeData> list) {
		for (AttributeData attribute : list)
			addEntryToList(attribute);
	}

	private void addEntryToList(AttributeData attribute) {
		ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId> hidden = entryTemplate.clone(true);
		ConfigCategory cfg = hidden.getVisible();

		String attrKey = formatAttrId(MVRegistry.ATTRIBUTE.getId(attribute.attribute()));
		if (ATTRIBUTES.containsKey(attrKey))
			getConfigAttribute(cfg).setValue(attrKey);
		getConfigAmount(cfg).setValue(attribute.value());

		if (modifiers && attribute.modifierData().isPresent()) {
			AttributeModifierData mod = attribute.modifierData().get();
			getConfigOperation(cfg).setValue(mod.operation());
			getConfigSlot(cfg).setValue(mod.slot());
			hidden.setData(mod.id());
		}

		attributes.addConfigurable(hidden);
	}

	@SuppressWarnings("unchecked")
	private List<AttributeData> readAttributesFromList() {
		List<AttributeData> result = new ArrayList<>();
		for (ConfigPath path : attributes.getConfigurables().values()) {
			ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId> hidden =
					(ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId>) path;
			ConfigCategory cfg = hidden.getVisible();

			EntityAttribute attribute = ATTRIBUTES.get(getConfigAttribute(cfg).getValidValue());
			if (attribute == null)
				continue;
			double amount = getConfigAmount(cfg).getValidValue();

			if (modifiers) {
				AttributeModifierData.Operation operation = getConfigOperation(cfg).getValidValue();
				AttributeModifierData.Slot slot = getConfigSlot(cfg).getValidValue();
				AttributeModifierId id = hidden.getData();
				result.add(new AttributeData(attribute, amount, operation, slot, id));
			} else {
				result.add(new AttributeData(attribute, amount));
			}
		}
		return result;
	}

	@SuppressWarnings("unchecked")
	private void randomizeAllIds() {
		if (!modifiers)
			return;
		updating = true;
		try {
			for (ConfigPath path : attributes.getConfigurables().values()) {
				ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId> hidden =
						(ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId>) path;
				hidden.setData(AttributeModifierId.randomUUID());
			}
		} finally {
			updating = false;
		}
		syncAndRefresh();
	}

	private void syncAndRefresh() {
		List<AttributeData> newAttributes = readAttributesFromList();
		if (localNBT instanceof LocalItem localItem)
			ItemTagReferences.ATTRIBUTES.set(localItem.getEditableItem(), newAttributes);
		else
			EntityTagReferences.ATTRIBUTES.set((LocalEntity) localNBT, newAttributes);
		refreshChecklistAndDupes();
		checkSave();
	}

	@SuppressWarnings("unchecked")
	private void refreshChecklistAndDupes() {
		Set<String> activeKeys = new HashSet<>();
		Set<Identifier> seenIds = new HashSet<>();
		int dupes = 0;

		for (ConfigPath path : attributes.getConfigurables().values()) {
			ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId> hidden =
					(ConfigHiddenDataNamed<ConfigCategory, AttributeModifierId>) path;
			activeKeys.add(getConfigAttribute(hidden.getVisible()).getValidValue());
			if (modifiers && hidden.getData() != null) {
				if (!seenIds.add(hidden.getData().getIdentifier()))
					dupes++;
			}
		}

		updating = true;
		try {
			for (Map.Entry<String, ConfigValueBoolean> e : checklistToggles.entrySet()) {
				boolean shouldBeOn = activeKeys.contains(e.getKey());
				if (e.getValue().getValidValue() != shouldBeOn)
					e.getValue().setValue(shouldBeOn);
			}
		} finally {
			updating = false;
		}

		if (randomizeIdsBtn != null) {
			if (dupes > 0) {
				randomizeIdsBtn.setMessage(TextInst.literal("Randomize IDs (" + dupes + " dup!)").formatted(Formatting.RED));
			} else {
				randomizeIdsBtn.setMessage(TextInst.of("Randomize All IDs"));
			}
		}
	}

	@Override
	protected void initEditor() {
		ConfigPanel newPanel = addDrawableChild(new ConfigPanel(16, 64, width - 32, height - 80, root));
		if (panel != null)
			newPanel.setScroll(panel.getScroll());
		panel = newPanel;
	}

}
