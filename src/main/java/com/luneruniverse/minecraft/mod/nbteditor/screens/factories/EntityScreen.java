package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.LinkedHashMap;
import java.util.Map;

import com.luneruniverse.minecraft.mod.nbteditor.containers.ContainerIO;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalEntity;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalNBT;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVMisc;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.ScreenTexts;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigBar;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
import com.luneruniverse.minecraft.mod.nbteditor.screens.containers.ContainerScreen;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.TagNames;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;

import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.nbt.NbtCompound;

public class EntityScreen<L extends LocalNBT> extends LocalEditorScreen<L> {

	public static boolean isSupported(NBTReference<?> ref) {
		LocalNBT nbt = ref.getLocalNBT();
		if (nbt instanceof LocalEntity)
			return true;
		if (nbt instanceof LocalItem li) {
			return li.getEditableItem().getItem() instanceof SpawnEggItem || li.getEditableItem().getItem() == Items.ARMOR_STAND;
		}
		return false;
	}

	private static final Map<String, String> GENERAL_FLAGS = new LinkedHashMap<>();
	private static final Map<String, String> ARMOR_STAND_FLAGS = new LinkedHashMap<>();
	static {
		GENERAL_FLAGS.put("No AI", "NoAI");
		GENERAL_FLAGS.put("Invulnerable", "Invulnerable");
		GENERAL_FLAGS.put("Silent", "Silent");
		GENERAL_FLAGS.put("No Gravity", "NoGravity");
		GENERAL_FLAGS.put("Glowing", "Glowing");
		GENERAL_FLAGS.put("Persistent", "PersistenceRequired");
		GENERAL_FLAGS.put("Custom Name Visible", "CustomNameVisible");

		ARMOR_STAND_FLAGS.put("Armor Stand: Show Arms", "ShowArms");
		ARMOR_STAND_FLAGS.put("Armor Stand: No Base Plate", "NoBasePlate");
		ARMOR_STAND_FLAGS.put("Armor Stand: Small", "Small");
		ARMOR_STAND_FLAGS.put("Armor Stand: Marker", "Marker");
	}

	private final ConfigCategory config;
	private ConfigPanel panel;
	private final Map<String, ConfigValueBoolean> toggles = new LinkedHashMap<>();
	private boolean updating = false;

	public EntityScreen(NBTReference<L> ref) {
		super(TextInst.of("Entity & Spawn Egg"), ref);

		config = new ConfigCategory(TextInst.of("Entity & Spawn Egg"));

		boolean isArmorStand = isArmorStand();
		NbtCompound tag = readEntityTag();

		// Action bar
		ConfigBar actionBar = new ConfigBar();
		actionBar.setConfigurable("reset", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			updating = true;
			NbtCompound cur = readEntityTag();
			for (String key : GENERAL_FLAGS.values())
				cur.remove(key);
			for (String key : ARMOR_STAND_FLAGS.values())
				cur.remove(key);
			writeEntityTag(cur);
			for (ConfigValueBoolean t : toggles.values())
				t.setValue(false);
			updating = false;
			checkSave();
		}));
		if (ContainerIO.isContainer(localNBT)) {
			actionBar.setConfigurable("equip", new ConfigButton(140, TextInst.of("Equipment Slots"), btn ->
					closeSafely(() -> ContainerScreen.show(ref))));
		}
		config.setConfigurable("actions", actionBar);

		addFlagToggles(GENERAL_FLAGS, tag);
		if (isArmorStand)
			addFlagToggles(ARMOR_STAND_FLAGS, tag);
	}

	private void addFlagToggles(Map<String, String> flags, NbtCompound tag) {
		for (Map.Entry<String, String> entry : flags.entrySet()) {
			String label = entry.getKey();
			String nbtKey = entry.getValue();
			boolean val = tag.getBoolean(nbtKey).orElse(false);
			ConfigValueBoolean toggle = new ConfigValueBoolean(val, false, 100, ScreenTexts.ON, ScreenTexts.OFF);
			toggle.addValueListener(src -> {
				if (updating) return;
				NbtCompound cur = readEntityTag();
				if (src.getValidValue())
					cur.putBoolean(nbtKey, true);
				else
					cur.remove(nbtKey);
				writeEntityTag(cur);
				checkSave();
			});
			toggles.put(nbtKey, toggle);
			config.setConfigurable(nbtKey, new ConfigItem<>(TextInst.of(label), toggle));
		}
	}

	private boolean isArmorStand() {
		if (localNBT instanceof LocalEntity le)
			return le.getEntityType() == EntityType.ARMOR_STAND;
		if (localNBT instanceof LocalItem li)
			return li.getEditableItem().getItem() == Items.ARMOR_STAND;
		return false;
	}

	private NbtCompound readEntityTag() {
		if (localNBT instanceof LocalEntity)
			return localNBT.getOrCreateNBT();
		if (localNBT instanceof LocalItem li) {
			NbtCompound nbt = li.getEditableItem().manager$getNbt();
			if (nbt != null)
				return nbt.getCompound(TagNames.ENTITY_TAG).orElse(new NbtCompound()).copy();
		}
		return new NbtCompound();
	}

	private void writeEntityTag(NbtCompound entityTag) {
		if (localNBT instanceof LocalEntity) {
			localNBT.setNBT(entityTag);
			return;
		}
		if (localNBT instanceof LocalItem li) {
			ItemStack item = li.getEditableItem();
			EntityType<?> type = item.getItem() == Items.ARMOR_STAND ? EntityType.ARMOR_STAND : MVMisc.getEntityType(item);
			String id = EntityType.getId(type).toString();
			item.manager$modifyNbt(nbt -> nbt.put(TagNames.ENTITY_TAG, MainUtil.fillId(entityTag, id)));
		}
	}

	@Override
	protected FactoryLink<L> getFactoryLink() {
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
