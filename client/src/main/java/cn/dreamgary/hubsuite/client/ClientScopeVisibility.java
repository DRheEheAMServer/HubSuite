package cn.dreamgary.hubsuite.client;

import cn.dreamgary.hubsuite.client.jei.HubSuiteJeiPlugin;
import cn.dreamgary.hubsuite.client.mixin.CreativeModeTabsAccessor;
import cn.dreamgary.hubsuite.item.ContentScope;
import cn.dreamgary.hubsuite.item.HubSuiteCreativeTabs;
import java.util.Objects;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;

/**
 * 客户端跨空岛/子服可见性控制器：
 * <ul>
 *   <li>每次维度变化时重建创造模式物品栏（仅保留当前作用域内容）；</li>
 *   <li>若安装了 JEI，同步刷新 JEI 物品列表、专属分类与合成配方可见性；</li>
 *   <li>供背包「✦」饰品按钮与快捷键 {@code B} 查询当前是否处于经典空岛。</li>
 * </ul>
 */
public final class ClientScopeVisibility {

    private static Identifier lastDimension;
    private static boolean initialized;

    private ClientScopeVisibility() {
    }

    public static void register() {
        HubSuiteCreativeTabs.setActiveDimensionSupplier(ClientScopeVisibility::currentDimension);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null) {
                initialized = false;
                lastDimension = null;
                return;
            }
            Identifier dimId = client.level.dimension().identifier();
            if (!initialized || !Objects.equals(dimId, lastDimension)) {
                lastDimension = dimId;
                initialized = true;
                refreshClientViews(client, dimId);
            }
        });
    }

    public static Identifier currentDimension() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? null : mc.level.dimension().identifier();
    }

    public static boolean isClassicSkyblock() {
        return ContentScope.domainOfDimension(currentDimension()) == ContentScope.Domain.CLASSIC;
    }

    public static boolean isOceanSkyblock() {
        return ContentScope.domainOfDimension(currentDimension()) == ContentScope.Domain.OCEAN;
    }

    private static void refreshClientViews(Minecraft client, Identifier dimId) {
        CreativeModeTabsAccessor.hubsuite$setCachedParameters(null);
        if (client.player != null && client.level != null) {
            CreativeModeTabs.tryRebuildTabContents(
                    client.player.connection.enabledFeatures(),
                    client.player.canUseGameMasterBlocks(),
                    client.level.registryAccess());
        }
        if (FabricLoader.getInstance().isModLoaded("jei")) {
            try {
                HubSuiteJeiPlugin.refreshForDimension(dimId);
            } catch (Throwable t) {
                HubSuiteClient.LOGGER.warn("刷新 JEI 维度可见性失败：{}", t.toString());
            }
        }
    }
}
