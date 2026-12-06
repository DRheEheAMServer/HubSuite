package cn.dreamgary.hubsuite.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 渔桶 Tooltip 共用逻辑（双端共用，客户端通过 {@code ClientBaitBucketTooltip} 挂载）。
 */
public final class BaitBucketTooltip {

    public static final String TAG_BAITS = "hubsuite_baits";
    public static final String TAG_ORDER = "hubsuite_order";

    private BaitBucketTooltip() {
    }

    /** 根据物品 id 判定渔桶容量；不是渔桶返回 0。 */
    public static int capacityOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (HubSuiteItemDefs.WOODEN_FISHING_BUCKET.id().equals(id)) {
            return 64;
        }
        if (HubSuiteItemDefs.IRON_FISHING_BUCKET.id().equals(id)) {
            return 256;
        }
        if (HubSuiteItemDefs.DIAMOND_FISHING_BUCKET.id().equals(id)) {
            return 1024;
        }
        return 0;
    }

    /** 按栈序（栈顶在前）读取渔桶内容物，供客户端展示。 */
    public static Map<Item, Integer> readContents(ItemStack bucket) {
        Map<Item, Integer> raw = new LinkedHashMap<>();
        CustomData data = bucket.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return raw;
        }
        CompoundTag tag = data.copyTag();
        CompoundTag baits = tag.getCompoundOrEmpty(TAG_BAITS);
        for (String key : baits.keySet()) {
            int count = baits.getIntOr(key, 0);
            if (count <= 0) {
                continue;
            }
            Item item = itemOf(key);
            if (item != null && item != Items.AIR) {
                raw.merge(item, count, Integer::sum);
            }
        }
        List<Item> order = new ArrayList<>();
        for (String id : tag.getStringOr(TAG_ORDER, "").split(",")) {
            if (id.isBlank()) {
                continue;
            }
            Item item = itemOf(id.trim());
            if (item != null && raw.containsKey(item) && !order.contains(item)) {
                order.add(item);
            }
        }
        Map<Item, Integer> out = new LinkedHashMap<>();
        for (int i = order.size() - 1; i >= 0; i--) {
            Item item = order.get(i);
            Integer count = raw.get(item);
            if (count != null && count > 0) {
                out.put(item, count);
            }
        }
        raw.entrySet().stream()
                .filter(e -> !out.containsKey(e.getKey()))
                .sorted(Comparator.comparing(e -> String.valueOf(BuiltInRegistries.ITEM.getKey(e.getKey()))))
                .forEach(e -> out.put(e.getKey(), e.getValue()));
        return out;
    }

    public static List<Component> buildTooltip(ItemStack stack) {
        int capacity = capacityOf(stack);
        if (capacity <= 0) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        Map<Item, Integer> contents = readContents(stack);
        if (contents.isEmpty()) {
            lines.add(Component.literal("空的 —— 把钓饵点到桶上装入，右键空格子取出")
                    .withStyle(ChatFormatting.DARK_GRAY));
            return lines;
        }
        int total = 0;
        for (int n : contents.values()) {
            total += n;
        }
        lines.add(Component.literal("内容物 " + total + " / " + capacity)
                .withStyle(ChatFormatting.GRAY));
        var topEntry = contents.entrySet().iterator().next();
        lines.add(Component.literal("栈顶（下一个消耗）：")
                .append(Component.translatable(topEntry.getKey().getDescriptionId()))
                .append(Component.literal(" × " + topEntry.getValue()))
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("左键点=全装 · 右键点=装一个 · 右键空格子=取一组")
                .withStyle(ChatFormatting.DARK_GRAY));
        int count = 0;
        for (Map.Entry<Item, Integer> e : contents.entrySet()) {
            if (count++ >= 3) {
                lines.add(Component.literal("  …还有 " + (contents.size() - 3) + " 种")
                        .withStyle(ChatFormatting.DARK_GRAY));
                break;
            }
            lines.add(Component.literal(" · ")
                    .append(Component.translatable(e.getKey().getDescriptionId()))
                    .append(Component.literal(" × " + e.getValue()))
                    .withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    private static Item itemOf(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        try {
            Identifier parsed = Identifier.tryParse(id);
            return parsed == null ? null : BuiltInRegistries.ITEM.getValue(parsed);
        } catch (Throwable t) {
            return null;
        }
    }
}
