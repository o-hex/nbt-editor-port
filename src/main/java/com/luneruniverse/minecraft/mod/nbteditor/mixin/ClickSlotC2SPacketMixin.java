package com.luneruniverse.minecraft.mod.nbteditor.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.luneruniverse.minecraft.mod.nbteditor.NBTEditorClient;
import com.luneruniverse.minecraft.mod.nbteditor.packets.ClickSlotC2SPacketParent;
import com.luneruniverse.minecraft.mod.nbteditor.screens.ConfigScreen;

import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;

// 1.21.11: ClickSlotC2SPacket is a Record class
@Mixin(ClickSlotC2SPacket.class)
public abstract class ClickSlotC2SPacketMixin implements ClickSlotC2SPacketParent {
	private static final int NO_SLOT_RESTRICTIONS_FLAG = 0b01000000;

	// 1.21.11: Record accessor method returns byte
	@Shadow
	public abstract byte button();

	// 1.21.11 constructor: (int syncId, int revision, short slot, byte button, SlotActionType, Int2ObjectMap<ItemStackHash>, ItemStackHash)
	@ModifyVariable(method = "<init>(IISBLnet/minecraft/screen/slot/SlotActionType;Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;Lnet/minecraft/screen/sync/ItemStackHash;)V", at = @At("HEAD"), ordinal = 0)
	private static byte init(byte button) {
		if (ConfigScreen.isNoSlotRestrictions() && NBTEditorClient.SERVER_CONN.isEditingExpanded())
			return (byte) (button | NO_SLOT_RESTRICTIONS_FLAG);
		return button;
	}

	// 1.21.11: Record accessor returns byte
	@Inject(method = "button()B", at = @At("RETURN"), cancellable = true)
	private void button(CallbackInfoReturnable<Byte> info) {
		info.setReturnValue((byte) (info.getReturnValue() & ~NO_SLOT_RESTRICTIONS_FLAG));
	}

	@Override
	public boolean isNoSlotRestrictions() {
		return (button() & NO_SLOT_RESTRICTIONS_FLAG) != 0;
	}
}
