package cn.dreamgary.hubsuite.client.mixin;

import cn.dreamgary.hubsuite.client.ClientScopeVisibility;
import cn.dreamgary.hubsuite.client.ClientTrinketScreen;
import cn.dreamgary.hubsuite.client.ClientTrinketUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Curios 风格背包角标按钮：在玩家背包界面人物框左上角加一个 14×14 像素风「✦」小按钮，点击展开虚月饰品栏。
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractContainerScreen<InventoryMenu> {

    protected InventoryScreenMixin(InventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void hubsuite$addTrinketButton(CallbackInfo ci) {
        if (!ClientScopeVisibility.isClassicSkyblock()) {
            return;
        }
        AbstractButton btn = new AbstractButton(leftPos + 27, topPos + 9, 14, 14, Component.empty()) {
            @Override
            public void onPress(InputWithModifiers input) {
                ClientTrinketUi.sendOpen();
            }

            @Override
            protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
                float u = isHoveredOrFocused() ? 14.0F : 0.0F;
                g.blit(RenderPipelines.GUI_TEXTURED, ClientTrinketScreen.CURIOS_BUTTON_TEX,
                        getX(), getY(), u, 0.0F, 14, 14, 42, 14);
            }

            @Override
            protected void updateWidgetNarration(NarrationElementOutput narration) {
                defaultButtonNarrationText(narration);
            }
        };
        btn.setTooltip(Tooltip.create(Component.literal(
                "§f打开虚月饰品栏 §7[" + ClientTrinketUi.keyLabel() + "]")));
        addRenderableWidget(btn);
    }
}
