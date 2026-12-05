package com.luneruniverse.minecraft.mod.nbteditor.screens.containers;

import org.lwjgl.glfw.GLFW;

import com.luneruniverse.minecraft.mod.nbteditor.NBTEditorClient;
import com.luneruniverse.minecraft.mod.nbteditor.containers.ArmorHandsContainerIO;
import com.luneruniverse.minecraft.mod.nbteditor.containers.ContainerIO;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalBlock;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalEntity;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalNBT;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVMisc;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVTooltip;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReference;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ContainerItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.ConfigScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.factories.LocalFactoryScreen;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;

import net.minecraft.block.Blocks;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public class ContainerScreen<L extends LocalNBT> extends ClientHandledScreen {
	
	public static <L extends LocalNBT> void show(NBTReference<L> ref) {
		if (!ref.exists() || !ContainerIO.isContainer(ref.getLocalNBT())) {
			ref.showParent();
			return;
		}
		
		NBTEditorClient.CURSOR_MANAGER.showBranch(new ContainerScreen<>(ref));
	}
	
	private final Text unsavedTitle;
	
	private final NBTReference<L> ref;
	private final L localNBT;
	private final int numSlots;
	private final boolean equipmentContainer;
	private boolean saved;
	
	private boolean navigationClicked;
	
	private ContainerScreen(NBTReference<L> ref) {
		super(new ClientScreenHandler(3), TextInst.literal("Nbt Editor >> ").append(ref.getLocalNBT().getName()));

		this.unsavedTitle = TextInst.copy(title).append("*");
		
		this.ref = ref;
		this.localNBT = LocalNBT.copy(ref.getLocalNBT());
		this.numSlots = ContainerIO.getMaxSize(localNBT);
		this.equipmentContainer = this.numSlots == ArmorHandsContainerIO.SLOT_KEYS.length &&
				(localNBT instanceof LocalEntity || (localNBT instanceof LocalItem li &&
						(li.getEditableItem().getItem() instanceof SpawnEggItem || li.getEditableItem().getItem() == Items.ARMOR_STAND)));
		this.saved = true;
		
		setSlotTextures(resolveSlotTextures(localNBT, this.equipmentContainer));
		
		ItemStack[] contents = ContainerIO.read(localNBT);
		for (int i = 0; i < contents.length; i++)
			handler.getSlot(i).setStackNoCallbacks(contents[i] == null ? ItemStack.EMPTY : contents[i].copy());
	}
	
	private static Identifier[] resolveSlotTextures(LocalNBT localNBT, boolean equipmentContainer) {
		if (localNBT instanceof LocalBlock lb && lb.getBlock() == Blocks.BREWING_STAND)
			return SlotTexture.BREWING_STAND;
		if (localNBT instanceof LocalItem li) {
			if (li.getEditableItem().getItem() == Items.BREWING_STAND)
				return SlotTexture.BREWING_STAND;
			if (li.getEditableItem().getItem() == Items.ARMOR_STAND)
				return SlotTexture.EQUIPMENT;
			if (li.getEditableItem().getItem() instanceof SpawnEggItem)
				return resolveEntityTextures(MVMisc.getEntityType(li.getEditableItem()), equipmentContainer);
		}
		if (localNBT instanceof LocalEntity le)
			return resolveEntityTextures(le.getEntityType(), equipmentContainer);
		return null;
	}
	
	private static Identifier[] resolveEntityTextures(EntityType<?> type, boolean equipmentContainer) {
		if (type == EntityType.HORSE)
			return new Identifier[] { SlotTexture.SADDLE, SlotTexture.HORSE_ARMOR };
		if (type == EntityType.SKELETON_HORSE || type == EntityType.ZOMBIE_HORSE || type == EntityType.CAMEL
				|| type == EntityType.DONKEY || type == EntityType.MULE)
			return new Identifier[] { SlotTexture.SADDLE };
		if (type == EntityType.LLAMA || type == EntityType.TRADER_LLAMA)
			return new Identifier[] { SlotTexture.LLAMA_ARMOR };
		if (type == EntityType.VILLAGER || type == EntityType.ALLAY || equipmentContainer)
			return SlotTexture.EQUIPMENT;
		return null;
	}
	
	@Override
	protected void init() {
		super.init();
		
		if (ref instanceof ItemReference item && item.isLockable()) {
			this.addDrawableChild(MVMisc.newButton(16, 64, 83, 20, ConfigScreen.isLockSlots() ? TextInst.translatable("nbteditor.client_chest.slots.unlock") : TextInst.translatable("nbteditor.client_chest.slots.lock"), btn -> {
				navigationClicked = true;
				if (ConfigScreen.isLockSlotsRequired()) {
					btn.active = false;
					ConfigScreen.setLockSlots(true);
				} else
					ConfigScreen.setLockSlots(!ConfigScreen.isLockSlots());
				btn.setMessage(ConfigScreen.isLockSlots() ? TextInst.translatable("nbteditor.client_chest.slots.unlock") : TextInst.translatable("nbteditor.client_chest.slots.lock"));
			})).active = !ConfigScreen.isLockSlotsRequired();
		}
		
		addDrawableChild(MVMisc.newTexturedButton(width - 36, 22, 20, 20, 20,
				LocalFactoryScreen.FACTORY_ICON,
				btn -> client.setScreen(new LocalFactoryScreen<>(ref)),
				new MVTooltip("nbteditor.factory")));
	}
	
	@Override
	protected Text getRenderedTitle() {
		return saved ? title : unsavedTitle;
	}

	@Override
	protected void drawMouseoverTooltip(DrawContext context, int mouseX, int mouseY) {
		super.drawMouseoverTooltip(context, mouseX, mouseY);
		if (equipmentContainer && focusedSlot != null && focusedSlot.inventory == this.handler.getInventory()) {
			int idx = focusedSlot.getIndex();
			if (idx >= 0 && idx < ArmorHandsContainerIO.SLOT_NAMES.length && focusedSlot.getStack().isEmpty()) {
				context.drawTooltip(textRenderer,
						TextInst.literal("Equipment Slot: " + ArmorHandsContainerIO.SLOT_NAMES[idx]).formatted(Formatting.GOLD),
						mouseX, mouseY);
			}
		}
	}
	
	@Override
	public boolean mouseClicked(Click click, boolean handled) {
		navigationClicked = false;
		return super.mouseClicked(click, handled);
	}
	
	@Override
	protected void onMouseClick(Slot slot, int slotId, int button, SlotActionType actionType) {
		if (navigationClicked)
			return;
		
		super.onMouseClick(slot, slotId, button, actionType);
	}
	@Override
	public boolean allowEnchantmentCombine() {
		return true;
	}
	@Override
	public LockedSlotsInfo getLockedSlotsInfo() {
		LockedSlotsInfo info = (ref instanceof ItemReference itemRef && itemRef.isLocked()
				? LockedSlotsInfo.ITEMS_LOCKED : LockedSlotsInfo.NONE).copy();
		if (ref instanceof ItemReference itemRef)
			info.addPlayerSlot(itemRef);
		
		for (int slot = numSlots; slot < 27; slot++)
			info.addContainerSlot(slot);
		
		return info;
	}
	@Override
	public void onChange() {
		save();
	}
	private void save() {
		ItemStack[] contents = new ItemStack[this.handler.getInventory().size()];
		for (int i = 0; i < contents.length; i++)
			contents[i] = this.handler.getInventory().getStack(i);
		ContainerIO.write(localNBT, contents);
		
		saved = false;
		ref.saveLocalNBT(localNBT, () -> {
			saved = true;
		});
	}
	
	public boolean keyPressed(KeyInput input) {
		int keyCode = input.key();
		if (MainUtil.client.options.inventoryKey.matchesKey(input)) {
			ref.showParent();
			return true;
		}

		if (focusedSlot != null && (focusedSlot.id < numSlots || focusedSlot.inventory != this.handler.getInventory())) {
			if (keyCode != GLFW.GLFW_KEY_DELETE || !getLockedSlotsInfo().isBlocked(focusedSlot, true)) {
				if (handleKeybind(keyCode, focusedSlot, () -> show(ref), slot -> getContainerRef(slot.getIndex())))
					return true;
			}
		}

		return super.keyPressed(input);
	}
	private ContainerItemReference<L> getContainerRef(int slot) {
		ItemStack[] contents = new ItemStack[this.handler.getInventory().size()];
		for (int i = 0; i < contents.length; i++)
			contents[i] = this.handler.getInventory().getStack(i);
		return new ContainerItemReference<>(ref, ContainerIO.getWrittenSlotIndex(localNBT, contents, slot));
	}
	
	@Override
	protected void handledScreenTick() {
		if (!ref.exists())
			ref.showParent();
	}
	
	@Override
	public boolean shouldPause() {
		return true;
	}
	
	public NBTReference<L> getReference() {
		return ref;
	}
	
	@Override
	public void close() {
		ref.escapeParent();
	}
	@Override
	public void removed() {
		for (int i = numSlots; i < 27; i++) { // Items that will get deleted
			ItemStack item = this.handler.getInventory().getStack(i);
			if (item != null && !item.isEmpty())
				MainUtil.get(item, true);
		}
	}
	
}
