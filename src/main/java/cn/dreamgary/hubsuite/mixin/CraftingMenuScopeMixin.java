package cn.dreamgary.hubsuite.mixin;

import cn.dreamgary.hubsuite.item.ContentScope;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 阻止在非对应子服/空岛维度通过工作台或背包 2×2 合成栏合成专属物品。
 */
@Mixin(CraftingMenu.class)
public abstract class CraftingMenuScopeMixin {

    @Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"))
    private static void hubsuite$filterScopedCraftingResult(
            AbstractContainerMenu menu,
            ServerLevel level,
            Player player,
            CraftingContainer craftSlots,
            ResultContainer resultSlots,
            RecipeHolder<CraftingRecipe> recipeHint,
            CallbackInfo ci) {
        ItemStack result = resultSlots.getItem(0);
        if (result.isEmpty()) {
            return;
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(result.getItem());
        if (ContentScope.isItemAllowed(itemId, level.dimension().identifier())) {
            return;
        }
        resultSlots.setItem(0, ItemStack.EMPTY);
        menu.setRemoteSlot(0, ItemStack.EMPTY);
        if (player instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundContainerSetSlotPacket(
                    menu.containerId, menu.incrementStateId(), 0, ItemStack.EMPTY));
        }
    }
}
