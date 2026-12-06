package cn.dreamgary.hubsuite.trinket;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Curios 风格 5 格饰品栏菜单（双端共用）：左侧 28px 侧栏对接原版 176×166 背包（含 4 护甲 + 副手）。
 */
public class TrinketMenu extends AbstractContainerMenu {

    public static final Identifier ID = Identifier.fromNamespaceAndPath("hubsuite", "trinkets");
    public static final int DOCK_WIDTH = 28;
    public static final int IMAGE_WIDTH = DOCK_WIDTH + 176;
    public static final int IMAGE_HEIGHT = 166;

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };
    private static final int[] ARMOR_INV_INDICES = {39, 38, 37, 36};

    public static MenuType<TrinketMenu> registerType() {
        return Registry.register(BuiltInRegistries.MENU, ID,
                new MenuType<>(TrinketMenu::new, FeatureFlags.DEFAULT_FLAGS));
    }

    @SuppressWarnings("unchecked")
    private static MenuType<TrinketMenu> menuType() {
        return (MenuType<TrinketMenu>) BuiltInRegistries.MENU.getValue(ID);
    }

    private final Container trinkets;

    /** 客户端构造：内容由服务端同步。 */
    public TrinketMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(TrinketSlotType.SLOT_COUNT));
    }

    public TrinketMenu(int containerId, Inventory playerInventory, Container trinkets) {
        super(menuType(), containerId);
        this.trinkets = trinkets;

        // 0..4: 左侧 Curios 风格 5 格饰品槽
        for (TrinketSlotType type : TrinketSlotType.values()) {
            addSlot(new Slot(trinkets, type.index(), 7, 12 + type.index() * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return TrinketDefs.accepts(type, stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }

        // 5..31: 玩家主背包 3×9（与原版 inventory.png 对齐：x = DOCK_WIDTH + 8, y = 84）
        int invLeft = DOCK_WIDTH + 8;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9,
                        invLeft + col * 18, 84 + row * 18));
            }
        }

        // 32..40: 快捷栏 9 格（y = 142）
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, invLeft + col * 18, 142));
        }

        // 41..44: 4 格护甲槽（x = DOCK_WIDTH + 8, y = 8, 26, 44, 62）
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            EquipmentSlot eqSlot = ARMOR_SLOTS[i];
            int invIdx = ARMOR_INV_INDICES[i];
            addSlot(new Slot(playerInventory, invIdx, invLeft, 8 + i * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return playerInventory.player.getEquipmentSlotForItem(stack) == eqSlot;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }

        // 45: 副手槽（x = DOCK_WIDTH + 77, y = 62）
        addSlot(new Slot(playerInventory, 40, DOCK_WIDTH + 77, 62));
    }

    public Container trinketContainer() {
        return trinkets;
    }

    @Override
    public boolean stillValid(Player player) {
        return trinkets.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int trinketCount = TrinketSlotType.SLOT_COUNT;
        int invStart = trinketCount;
        int invEnd = invStart + 36;
        if (index < trinketCount || index >= invEnd) {
            if (!moveItemStackTo(stack, invStart, invEnd, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (TrinketDefs.isTrinket(stack)) {
                if (!moveItemStackTo(stack, 0, trinketCount, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                EquipmentSlot eq = player.getEquipmentSlotForItem(stack);
                if (eq.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                    int armorSlotIdx = invEnd + (3 - eq.getIndex());
                    if (!moveItemStackTo(stack, armorSlotIdx, armorSlotIdx + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            }
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }
}
