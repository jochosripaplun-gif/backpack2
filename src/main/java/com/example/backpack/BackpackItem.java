package com.example.backpack;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

public class BackpackItem extends Item {
    public BackpackItem(Settings settings) { super(settings); }

    // Keeps backpacks out of backpacks, shulker boxes and bundles
    @Override
    public boolean canBeNested() { return false; }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack bag = user.getStackInHand(hand);
        if (!world.isClient) {
            SimpleInventory inv = new SimpleInventory(27) {
                @Override
                public boolean canPlayerUse(PlayerEntity player) {
                    return player.getStackInHand(hand) == bag;
                }
            };
            load(bag, inv);
            inv.addListener(changed -> save(bag, inv));
            user.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, playerInv, player) ->
                new ShulkerBoxScreenHandler(syncId, playerInv, inv) {
                    // The open backpack itself cannot be moved
                    @Override
                    public void onSlotClick(int slot, int button, SlotActionType type, PlayerEntity p) {
                        if (slot >= 0 && slot < slots.size() && getSlot(slot).getStack() == bag) return;
                        if (type == SlotActionType.SWAP && p.getInventory().getStack(button) == bag) return;
                        super.onSlotClick(slot, button, type, p);
                    }
                }, bag.getName()));
        }
        return TypedActionResult.success(bag, world.isClient);
    }

    private static void load(ItemStack bag, SimpleInventory inv) {
        NbtCompound nbt = bag.getNbt();
        if (nbt == null) return;
        DefaultedList<ItemStack> list = DefaultedList.ofSize(inv.size(), ItemStack.EMPTY);
        Inventories.readNbt(nbt, list);
        for (int i = 0; i < list.size(); i++) inv.setStack(i, list.get(i));
    }

    private static void save(ItemStack bag, SimpleInventory inv) {
        DefaultedList<ItemStack> list = DefaultedList.ofSize(inv.size(), ItemStack.EMPTY);
        for (int i = 0; i < list.size(); i++) list.set(i, inv.getStack(i));
        Inventories.writeNbt(bag.getOrCreateNbt(), list);
    }
}
