package com.eternalcraft;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The 3 rune slots. Only runes stored here have any effect. */
final class RuneMenu extends AbstractContainerMenu {
    static final int SLOTS = 3;
    static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, EternalCraft.MODID);
    static final RegistryObject<MenuType<RuneMenu>> TYPE = MENUS.register("runes",
        () -> new MenuType<RuneMenu>(RuneMenu::new, FeatureFlags.DEFAULT_FLAGS));

    static String key(int slot) {
        return "ec_rune" + slot;
    }

    /** The player's rune inventory, saved in persistent data. */
    private static final class Box extends SimpleContainer {
        private ServerPlayer owner;

        Box() {
            super(SLOTS);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (owner == null) return;
            for (int i = 0; i < SLOTS; i++) {
                owner.getPersistentData().putString(key(i), Extras.idOf(getItem(i)));
            }
        }
    }

    static int open(ServerPlayer player) {
        var box = new Box();
        for (int i = 0; i < SLOTS; i++) {
            String name = player.getPersistentData().getStringOr(key(i), "");
            if (name.isEmpty()) continue;
            var item = ForgeRegistries.ITEMS.getValue(Identifier.fromNamespaceAndPath(EternalCraft.MODID, name));
            if (item != null) box.setItem(i, new ItemStack(item));
        }
        box.owner = player;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new RuneMenu(id, inventory, box),
            Component.literal("Runes")));
        return 1;
    }

    private static boolean isRune(ItemStack stack) {
        return Extras.idOf(stack).startsWith("rune_");
    }

    /** Constructor used by the client. */
    RuneMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SLOTS));
    }

    private RuneMenu(int id, Inventory inventory, Container runes) {
        super(TYPE.get(), id);
        for (int i = 0; i < SLOTS; i++) {
            addSlot(new Slot(runes, i, 62 + i * 18, 35, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isRune(stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addStandardInventorySlots(inventory, 8, 84);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < SLOTS) {
            if (!moveItemStackTo(stack, SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!isRune(stack) || !moveItemStackTo(stack, 0, SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
