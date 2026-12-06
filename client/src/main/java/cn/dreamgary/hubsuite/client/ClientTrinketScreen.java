package cn.dreamgary.hubsuite.client;

import cn.dreamgary.hubsuite.trinket.TrinketDefs;
import cn.dreamgary.hubsuite.trinket.TrinketMenu;
import cn.dreamgary.hubsuite.trinket.TrinketSlotType;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * 原版像素风（Vanilla+）Curios 风格饰品栏界面：
 * 左侧无缝拼接 5 格饰品侧栏（带空槽位剪影与悬停提示），右侧复用原版背包（3D 人物 + 4 护甲 + 副手 + 虚月共鸣状态）。
 */
public class ClientTrinketScreen extends AbstractContainerScreen<TrinketMenu> {

    public static final Identifier CURIOS_BUTTON_TEX =
            Identifier.fromNamespaceAndPath("hubsuite", "textures/gui/curios_button.png");

    private static final Identifier[] SLOT_SILHOUETTES = {
            Identifier.fromNamespaceAndPath("hubsuite", "textures/gui/slot_amulet.png"),
            Identifier.fromNamespaceAndPath("hubsuite", "textures/gui/slot_ring.png"),
            Identifier.fromNamespaceAndPath("hubsuite", "textures/gui/slot_ring.png"),
            Identifier.fromNamespaceAndPath("hubsuite", "textures/gui/slot_cloak.png"),
            Identifier.fromNamespaceAndPath("hubsuite", "textures/gui/slot_wrist.png")
    };

    private static final int DOCK_PANEL_W = TrinketMenu.DOCK_WIDTH + 4;
    private static final int DOCK_PANEL_H = 104;
    private static final int DOCK_PANEL_Y = 4;

    private static final int BTN_REL_X = TrinketMenu.DOCK_WIDTH + 27;
    private static final int BTN_REL_Y = 9;
    private static final int BTN_SIZE = 14;

    public ClientTrinketScreen(TrinketMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, TrinketMenu.IMAGE_WIDTH, TrinketMenu.IMAGE_HEIGHT);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int invLeft = leftPos + TrinketMenu.DOCK_WIDTH;
        int top = topPos;

        // 1. 复用原版背包底图（176×166）
        g.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_LOCATION,
                invLeft, top, 0.0F, 0.0F, 176, 166, 256, 256);

        // 2. 用原版灰底盖住右上角 2×2 合成区，改为显示「虚月饰品 / 虚月共鸣」状态卡
        g.fill(invLeft + 86, top + 6, invLeft + 170, top + 79, 0xFFC6C6C6);
        drawResonanceCard(g, invLeft + 88, top + 8, 80, 68);

        // 3. 左侧无缝 Curios 5 格饰品侧栏（向右多画 4px 压住背包左边框，消除双线接缝）
        int dockTop = top + DOCK_PANEL_Y;
        g.fill(leftPos, dockTop, leftPos + DOCK_PANEL_W, dockTop + DOCK_PANEL_H, 0xFFC6C6C6);
        // 外黑框（上、左、下）
        g.fill(leftPos, dockTop, leftPos + DOCK_PANEL_W - 3, dockTop + 1, 0xFF000000);
        g.fill(leftPos, dockTop, leftPos + 1, dockTop + DOCK_PANEL_H, 0xFF000000);
        g.fill(leftPos, dockTop + DOCK_PANEL_H - 1, leftPos + DOCK_PANEL_W - 3, dockTop + DOCK_PANEL_H, 0xFF000000);
        // 立体高光/阴影边
        g.fill(leftPos + 1, dockTop + 1, leftPos + DOCK_PANEL_W - 3, dockTop + 2, 0xFFFFFFFF);
        g.fill(leftPos + 1, dockTop + 1, leftPos + 2, dockTop + DOCK_PANEL_H - 1, 0xFFFFFFFF);
        g.fill(leftPos + 1, dockTop + DOCK_PANEL_H - 2, leftPos + DOCK_PANEL_W - 3, dockTop + DOCK_PANEL_H - 1, 0xFF555555);

        // 4. 5 个原版凹陷槽位框 + 空槽位剪影图标
        for (int i = 0; i < TrinketSlotType.SLOT_COUNT; i++) {
            int sx = leftPos + 6;
            int sy = top + 11 + i * 18;
            drawVanillaSlot(g, sx, sy);
            if (!menu.getSlot(i).hasItem()) {
                g.blit(RenderPipelines.GUI_TEXTURED, SLOT_SILHOUETTES[i],
                        sx + 1, sy + 1, 0.0F, 0.0F, 16, 16, 16, 16);
            }
        }

        // 5. 3D 玩家模型（与原版背包一致，跟随鼠标）
        if (minecraft != null && minecraft.player != null) {
            InventoryScreen.extractEntityInInventoryFollowsMouse(
                    g, invLeft + 26, top + 8, invLeft + 75, top + 78,
                    30, 0.0625F, mouseX, mouseY, minecraft.player);
        }

        // 6. 人物框左上角 14×14 Curios 开关按钮（悬停帧 u=14，打开激活帧 u=28）
        boolean hoverBtn = isHoveringToggle(mouseX, mouseY);
        float u = hoverBtn ? 14.0F : 28.0F;
        g.blit(RenderPipelines.GUI_TEXTURED, CURIOS_BUTTON_TEX,
                leftPos + BTN_REL_X, top + BTN_REL_Y,
                u, 0.0F, BTN_SIZE, BTN_SIZE, 42, 14);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // 界面空间紧凑，不绘制默认 "Inventory" 标签以免与侧栏重叠
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractTooltip(g, mouseX, mouseY);

        if (isHoveringToggle(mouseX, mouseY)) {
            g.setTooltipForNextFrame(font,
                    Component.literal("§f返回原版背包 §7[" + ClientTrinketUi.keyLabel() + "]"), mouseX, mouseY);
            return;
        }

        for (int i = 0; i < TrinketSlotType.SLOT_COUNT; i++) {
            int sx = leftPos + 6;
            int sy = topPos + 11 + i * 18;
            if (mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18 && !menu.getSlot(i).hasItem()) {
                TrinketSlotType type = TrinketSlotType.byIndex(i);
                g.setTooltipForNextFrame(font,
                        List.of(
                                Component.literal("§f" + type.label() + "槽位"),
                                Component.literal("§7可佩戴" + type.category().displayName() + "类虚月饰品")
                        ),
                        Optional.empty(), mouseX, mouseY);
                return;
            }
        }

        int rx = leftPos + TrinketMenu.DOCK_WIDTH + 88;
        int ry = topPos + 8;
        if (mouseX >= rx && mouseX < rx + 80 && mouseY >= ry && mouseY < ry + 68) {
            g.setTooltipForNextFrame(font,
                    List.of(
                            Component.literal("§d虚月平衡共鸣"),
                            Component.literal("§7月系与虚空系饰品 1:1 佩戴时触发"),
                            Component.literal("§a法杖与饰品能耗 -25%")
                    ),
                    Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() == 0 && isHoveringToggle((int) event.x(), (int) event.y())) {
            switchToVanillaInventory();
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (ClientTrinketUi.isOpenKey(event)) {
            switchToVanillaInventory();
            return true;
        }
        return super.keyPressed(event);
    }

    private void switchToVanillaInventory() {
        if (minecraft != null && minecraft.player != null) {
            minecraft.player.closeContainer();
            minecraft.setScreen(new InventoryScreen(minecraft.player));
        }
    }

    private boolean isHoveringToggle(int mouseX, int mouseY) {
        int bx = leftPos + BTN_REL_X;
        int by = topPos + BTN_REL_Y;
        return mouseX >= bx && mouseX < bx + BTN_SIZE && mouseY >= by && mouseY < by + BTN_SIZE;
    }

    private void drawVanillaSlot(GuiGraphicsExtractor g, int sx, int sy) {
        g.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
        g.fill(sx, sy, sx + 18, sy + 1, 0xFF373737);
        g.fill(sx, sy, sx + 1, sy + 18, 0xFF373737);
        g.fill(sx + 17, sy, sx + 18, sy + 18, 0xFFFFFFFF);
        g.fill(sx, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
    }

    private void drawResonanceCard(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        // 原版凹陷内框
        g.fill(x, y, x + w, y + h, 0xFFB8B8BE);
        g.fill(x, y, x + w, y + 1, 0xFF555555);
        g.fill(x, y, x + 1, y + h, 0xFF555555);
        g.fill(x + 1, y + h - 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + w - 1, y + 1, x + w, y + h, 0xFFFFFFFF);

        int moon = 0;
        int voidCount = 0;
        Container c = menu.trinketContainer();
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack stack = c.getItem(i);
            TrinketDefs.Def def = TrinketDefs.of(stack);
            if (def == null) {
                continue;
            }
            if (def.faction() == TrinketDefs.Faction.MOON) {
                moon++;
            } else if (def.faction() == TrinketDefs.Faction.VOID) {
                voidCount++;
            }
        }
        boolean balanced = moon > 0 && moon == voidCount;

        g.text(font, "虚月饰品", x + 6, y + 6, 0xFF404040, false);
        g.text(font, "月:" + moon + "  虚:" + voidCount, x + 6, y + 22, 0xFF3355AA, false);
        if (balanced) {
            g.text(font, "✦ 平衡共鸣", x + 6, y + 38, 0xFF5B2C91, false);
            g.text(font, "能耗 -25%", x + 6, y + 50, 0xFF2E7D32, false);
        } else {
            g.text(font, "1:1 激活共鸣", x + 6, y + 40, 0xFF666666, false);
        }
    }
}
