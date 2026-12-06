package cn.dreamgary.hubsuite.client.mixin;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 清除创造模式标签页的缓存参数，便于客户端切换维度后强制重建物品栏。
 */
@Mixin(CreativeModeTabs.class)
public interface CreativeModeTabsAccessor {

    @Accessor("CACHED_PARAMETERS")
    static void hubsuite$setCachedParameters(CreativeModeTab.ItemDisplayParameters params) {
        throw new AssertionError();
    }
}
