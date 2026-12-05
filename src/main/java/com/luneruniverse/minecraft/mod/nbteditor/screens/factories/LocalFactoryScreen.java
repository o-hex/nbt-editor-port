package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import com.luneruniverse.minecraft.mod.nbteditor.commands.OpenCommand;
import com.luneruniverse.minecraft.mod.nbteditor.commands.factories.AttributesCommand;
import com.luneruniverse.minecraft.mod.nbteditor.commands.factories.BlockStatesCommand;
import com.luneruniverse.minecraft.mod.nbteditor.commands.factories.SignboardCommand;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalNBT;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReference;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.NBTEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.containers.ContainerScreen;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.component.ComponentChanges;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public class LocalFactoryScreen<L extends LocalNBT> extends LocalEditorScreen<L> {

	public static final Identifier FACTORY_ICON = IdentifierInst.of("nbteditor", "textures/factory.png");

	public record LocalFactoryReference(Text buttonText, Predicate<NBTReference<?>> supported, Predicate<NBTReference<?>> modified, Consumer<NBTReference<?>> factory) {
		public LocalFactoryReference(Text buttonText, Predicate<NBTReference<?>> supported, Consumer<NBTReference<?>> factory) {
			this(buttonText, supported, ref -> false, factory);
		}
	}
	public static final List<LocalFactoryReference> BASIC_FACTORIES = new ArrayList<>();

	private static boolean hasModified(NBTReference<?> ref, ComponentType<?>... types) {
		if (!(ref instanceof ItemReference itemRef))
			return false;
		ComponentChanges changes = itemRef.getItem().getComponentChanges();
		for (ComponentType<?> type : types) {
			if (changes.get(type) != null)
				return true;
		}
		return false;
	}

	private static void addFactory(String key, Predicate<NBTReference<?>> supported, Predicate<NBTReference<?>> modified, Function<NBTReference<?>, Screen> screen) {
		BASIC_FACTORIES.add(new LocalFactoryReference(TextInst.translatable(key), supported, modified,
				ref -> MainUtil.client.setScreen(screen.apply(ref))));
	}
	private static void addFactory(String key, Predicate<NBTReference<?>> supported, Function<NBTReference<?>, Screen> screen) {
		addFactory(key, supported, ref -> false, screen);
	}
	private static <T extends NBTReference<?>> void addFactory(String key, Predicate<T> supported, Function<T, Screen> screen, Class<T> clazz) {
		addFactory(key, ref -> clazz.isInstance(ref) && supported.test(clazz.cast(ref)), ref -> false, ref -> screen.apply(clazz.cast(ref)));
	}
	private static void addFactory(String key, Function<NBTReference<?>, Screen> screen) {
		addFactory(key, ref -> true, ref -> false, screen);
	}
	private static <T extends NBTReference<?>> void addFactory(String key, Function<T, Screen> screen, Class<T> clazz) {
		addFactory(key, ref -> true, screen, clazz);
	}
	private static void addItemFactory(String key, Function<ItemReference, Screen> screen, ComponentType<?>... watched) {
		addFactory(key, ItemReference.class::isInstance, ref -> hasModified(ref, watched), ref -> screen.apply((ItemReference) ref));
	}

	static {
		addFactory("nbteditor", NBTEditorScreen::new);
		BASIC_FACTORIES.add(new LocalFactoryReference(TextInst.translatable("nbteditor.container"),
				OpenCommand.CONTAINER_FILTER, ref -> false, ContainerScreen::show));
		addFactory("nbteditor.book", ref -> ref.getItem().getItem() == Items.WRITTEN_BOOK, BookScreen::new, ItemReference.class);
		addFactory("nbteditor.display", DisplayScreen::new);
		addFactory("nbteditor.signboard", SignboardCommand.SIGNBOARD_FILTER, SignboardScreen::new);
		addFactory("nbteditor.enchantments", EnchantmentsScreen::new, ItemReference.class);
		addFactory("nbteditor.attributes", AttributesCommand.ATTRIBUTES_FILTER, AttributesScreen::new);
		addFactory("nbteditor.block_states", BlockStatesCommand.BLOCK_FILTER, BlockStatesScreen::new);
		addFactory("nbteditor.entity", EntityScreen::isSupported, EntityScreen::new);
		addFactory("nbteditor.text_display", TextDisplayScreen::isSupported, TextDisplayScreen::new);
		addItemFactory("nbteditor.appearance", AppearanceScreen::new,
				DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, DataComponentTypes.RARITY,
				DataComponentTypes.ITEM_MODEL, DataComponentTypes.DYED_COLOR, DataComponentTypes.TOOLTIP_STYLE,
				DataComponentTypes.CUSTOM_MODEL_DATA);
		addItemFactory("nbteditor.gear", GearScreen::new,
				DataComponentTypes.EQUIPPABLE, DataComponentTypes.TRIM, DataComponentTypes.GLIDER, DataComponentTypes.DAMAGE_RESISTANT,
				DataComponentTypes.DEATH_PROTECTION, DataComponentTypes.CREATIVE_SLOT_LOCK,
				DataComponentTypes.MAX_DAMAGE, DataComponentTypes.DAMAGE, DataComponentTypes.REPAIR_COST,
				DataComponentTypes.ENCHANTABLE, DataComponentTypes.REPAIRABLE, DataComponentTypes.BREAK_SOUND);
		addItemFactory("nbteditor.combat", CombatScreen::new,
				DataComponentTypes.WEAPON, DataComponentTypes.BLOCKS_ATTACKS, DataComponentTypes.ATTACK_RANGE,
				DataComponentTypes.MINIMUM_ATTACK_CHARGE, DataComponentTypes.PIERCING_WEAPON, DataComponentTypes.KINETIC_WEAPON,
				DataComponentTypes.SWING_ANIMATION, DataComponentTypes.USE_EFFECTS, DataComponentTypes.INTANGIBLE_PROJECTILE);
		addItemFactory("nbteditor.consumable", ConsumableScreen::new,
				DataComponentTypes.FOOD, DataComponentTypes.CONSUMABLE, DataComponentTypes.USE_COOLDOWN, DataComponentTypes.USE_REMAINDER);
		addItemFactory("nbteditor.potion", PotionScreen::new,
				DataComponentTypes.POTION_CONTENTS, DataComponentTypes.POTION_DURATION_SCALE, DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);
		addItemFactory("nbteditor.tool", ToolScreen::new, DataComponentTypes.TOOL);
	}

	private final ConfigCategory config;
	private ConfigPanel panel;

	public LocalFactoryScreen(NBTReference<L> ref) {
		super(TextInst.of("Factories"), ref);
		this.config = new ConfigCategory();
		for (LocalFactoryReference factory : BASIC_FACTORIES) {
			if (factory.supported().test(ref)) {
				Text label = factory.modified().test(ref)
						? TextInst.copy(factory.buttonText()).append(TextInst.literal(" *").formatted(Formatting.GOLD))
						: factory.buttonText();
				this.config.setConfigurable(factory.buttonText().getString(), new ConfigButton(160, label,
						btn -> factory.factory().accept(ref)));
			}
		}
		if (ref instanceof ItemReference itemRef) {
			this.config.setConfigurable("strip_all", new ConfigButton(160,
					TextInst.literal("Strip All Components").formatted(Formatting.RED), btn -> {
						ItemStack old = itemRef.getItem();
						ItemStack clean = new ItemStack(old.getItem(), old.getCount());
						itemRef.saveItem(clean, TextInst.literal("Stripped all custom components").formatted(Formatting.GREEN));
						MainUtil.client.setScreen(new LocalFactoryScreen<>(ref));
					}));
		}
	}

	@Override
	protected boolean isSaveRequried() {
		return false;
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
