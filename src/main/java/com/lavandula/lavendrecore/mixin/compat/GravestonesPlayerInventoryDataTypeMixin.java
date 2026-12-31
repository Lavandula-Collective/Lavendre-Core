package com.lavandula.lavendrecore.mixin.compat;

import com.lavandula.lavendrecore.toolslot.ToolSlotInventory;
import com.lavandula.lavendrecore.toolslot.ToolType;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.DataResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stores Tool Slot contents alongside Gravestones' normal player inventory payload. */
@Pseudo
@Mixin(targets = "net.pneumono.gravestones.content.PlayerInventoryDataType", remap = false)
abstract class GravestonesPlayerInventoryDataTypeMixin {
    @Unique private static final String LAVENDRE_TOOL_SLOTS = "lavendre_core:tool_slots";

    @Inject(method = "writeData", at = @At("TAIL"), remap = false)
    private void lavendre$writeToolSlots(NbtCompound nbt, DynamicOps<NbtElement> ops, PlayerEntity player, CallbackInfo ci) {
        ToolSlotInventory toolSlots = ToolSlotInventory.of(player.getInventory());
        NbtList saved = new NbtList();
        for (int i = 0; i < toolSlots.size(); i++) {
            ItemStack stack = toolSlots.getStack(i);
            if (stack.isEmpty()) continue;
            int slotIndex = i;
            DataResult<NbtElement> encoded = ItemStack.CODEC.encodeStart(ops, stack);
            encoded.result().ifPresent(element -> {
                NbtCompound entry = new NbtCompound();
                entry.putInt("slot", slotIndex);
                entry.put("stack", element);
                saved.add(entry);
                toolSlots.setStack(slotIndex, ItemStack.EMPTY);
            });
        }
        if (!saved.isEmpty()) nbt.put(LAVENDRE_TOOL_SLOTS, saved);
    }

    @Inject(method = "onCollect", at = @At("TAIL"), remap = false)
    private void lavendre$restoreToolSlots(NbtCompound nbt, DynamicOps<NbtElement> ops, World world, BlockPos pos,
                                            PlayerEntity player, int experience, CallbackInfo ci) {
        NbtList saved = nbt.getList(LAVENDRE_TOOL_SLOTS, NbtElement.COMPOUND_TYPE);
        ToolSlotInventory toolSlots = ToolSlotInventory.of(player.getInventory());
        for (int entryIndex = 0; entryIndex < saved.size(); entryIndex++) {
            NbtCompound entry = saved.getCompound(entryIndex);
            int slot = entry.getInt("slot");
            ItemStack stack = ItemStack.CODEC.parse(ops, entry.get("stack")).result().orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) continue;
            ToolType canonicalType = ToolType.forStack(stack);
            if (canonicalType != null && toolSlots.getStack(canonicalType.ordinal()).isEmpty()) {
                toolSlots.setStack(canonicalType.ordinal(), stack);
            } else if (canonicalType == null && slot >= 0 && slot < toolSlots.size()
                    && toolSlots.getStack(slot).isEmpty()) {
                // Keep unrecognized legacy items recoverable in their recorded slot.
                toolSlots.setStack(slot, stack);
            } else if (!player.getInventory().insertStack(stack)) {
                ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        nbt.remove(LAVENDRE_TOOL_SLOTS);
    }

    @Inject(method = "onBreak", at = @At("TAIL"), remap = false)
    private void lavendre$dropToolSlots(NbtCompound nbt, DynamicOps<NbtElement> ops, World world, BlockPos pos,
                                         int experience, CallbackInfo ci) {
        NbtList saved = nbt.getList(LAVENDRE_TOOL_SLOTS, NbtElement.COMPOUND_TYPE);
        for (int entryIndex = 0; entryIndex < saved.size(); entryIndex++) {
            ItemStack stack = ItemStack.CODEC.parse(ops, saved.getCompound(entryIndex).get("stack"))
                    .result().orElse(ItemStack.EMPTY);
            if (!stack.isEmpty()) ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
        nbt.remove(LAVENDRE_TOOL_SLOTS);
    }
}
