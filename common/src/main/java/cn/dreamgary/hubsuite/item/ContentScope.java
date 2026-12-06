package cn.dreamgary.hubsuite.item;

import cn.dreamgary.hubsuite.magic.MagicIds;
import cn.dreamgary.hubsuite.ocean.OceanBlockIds;
import cn.dreamgary.hubsuite.ocean.OceanFishDefs;
import cn.dreamgary.hubsuite.rod.AssemblyTableIds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;

/**
 * 跨空岛/子服内容可见性域划分：
 * <ul>
 *   <li>{@link Domain#CLASSIC}：经典空岛虚月律魔法系统（{@code hubsuite:skyblock_classic*}）；</li>
 *   <li>{@link Domain#OCEAN}：海岛钓鱼装配、蟹笼、奇鱼与海味料理（{@code hubsuite:skyblock_ocean*}）。</li>
 * </ul>
 * 不在本表内的原版或第三方物品返回 {@code null}（全服通用）。
 */
public final class ContentScope {

    public enum Domain {
        CLASSIC,
        OCEAN
    }

    private static final Map<Identifier, Domain> ITEM_DOMAINS = buildItemDomains();

    private ContentScope() {
    }

    private static Map<Identifier, Domain> buildItemDomains() {
        Map<Identifier, Domain> map = new HashMap<>();
        for (Identifier id : MagicIds.ALL_ITEMS) {
            map.put(id, Domain.CLASSIC);
        }
        map.put(OceanBlockIds.FISH_TRAP, Domain.OCEAN);
        for (Identifier id : OceanFishDefs.ALL_ITEM_IDS) {
            map.put(id, Domain.OCEAN);
        }
        map.put(AssemblyTableIds.ID, Domain.OCEAN);
        map.put(HubSuiteItemDefs.NETHER_STRING.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.WOODEN_FISHING_BUCKET.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.IRON_FISHING_BUCKET.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.DIAMOND_FISHING_BUCKET.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.BASIC_BAIT.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.REFINED_BAIT.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.ABYSSAL_BAIT.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.EMBER_BAIT.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.MAGMA_BAIT.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.INFERNAL_BAIT.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.TREASURE_BAIT.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.TWIN_BAIT.id(), Domain.OCEAN);
        map.put(HubSuiteItemDefs.LAVA_ROD.id(), Domain.OCEAN);
        return Map.copyOf(map);
    }

    /** 识别维度所属的内容域；大厅/生存/创造/空岛中转等非专属维度返回 {@code null}。 */
    public static Domain domainOfDimension(Identifier dimId) {
        if (dimId == null) {
            return null;
        }
        String path = dimId.getPath();
        if (path.contains("skyblock_classic")) {
            return Domain.CLASSIC;
        }
        if (path.contains("skyblock_ocean")) {
            return Domain.OCEAN;
        }
        return null;
    }

    public static Domain domainOfItem(Identifier itemId) {
        return itemId == null ? null : ITEM_DOMAINS.get(itemId);
    }

    public static boolean isItemAllowed(Identifier itemId, Identifier dimId) {
        Domain itemDomain = domainOfItem(itemId);
        if (itemDomain == null) {
            return true;
        }
        return itemDomain == domainOfDimension(dimId);
    }

    public static Domain domainOfRecipe(Identifier recipeId) {
        if (recipeId == null || !HubSuiteItemDefs.NAMESPACE.equals(recipeId.getNamespace())) {
            return null;
        }
        Domain direct = domainOfItem(recipeId);
        if (direct != null) {
            return direct;
        }
        String path = recipeId.getPath();
        if (path.startsWith("lunar_")
                || path.startsWith("magic_")
                || path.startsWith("moon_")
                || path.startsWith("void_")) {
            return Domain.CLASSIC;
        }
        return Domain.OCEAN;
    }

    public static boolean isRecipeAllowed(Identifier recipeId, Identifier dimId) {
        Domain recipeDomain = domainOfRecipe(recipeId);
        if (recipeDomain == null) {
            return true;
        }
        return recipeDomain == domainOfDimension(dimId);
    }

    public static List<Identifier> itemsForDomain(Domain domain) {
        if (domain == null) {
            return List.of();
        }
        List<Identifier> result = new ArrayList<>();
        for (Map.Entry<Identifier, Domain> entry : ITEM_DOMAINS.entrySet()) {
            if (entry.getValue() == domain) {
                result.add(entry.getKey());
            }
        }
        return List.copyOf(result);
    }
}
