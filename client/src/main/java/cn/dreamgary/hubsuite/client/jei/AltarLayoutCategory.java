package cn.dreamgary.hubsuite.client.jei;

import cn.dreamgary.hubsuite.magic.MagicIds;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * JEI 自定义图解分类：虚月祭坛 7×7 俯视阵型摆法。
 */
public final class AltarLayoutCategory implements IRecipeCategory<AltarLayoutCategory.LayoutGuide> {

    public record LayoutGuide() {
    }

    public static final LayoutGuide INSTANCE = new LayoutGuide();

    public static final IRecipeType<LayoutGuide> TYPE =
            IRecipeType.create(Identifier.fromNamespaceAndPath("hubsuite", "altar_layout"), LayoutGuide.class);

    private static final Identifier BG_TEX =
            Identifier.fromNamespaceAndPath("hubsuite", "textures/gui/jei_altar_layout.png");

    private final IDrawable icon;

    public AltarLayoutCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(BuiltInRegistries.ITEM.getValue(MagicIds.MAGIC_PEDESTAL));
    }

    @Override
    public IRecipeType<LayoutGuide> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("虚月祭坛摆法图解");
    }

    @Override
    public int getWidth() {
        return 172;
    }

    @Override
    public int getHeight() {
        return 106;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, LayoutGuide recipe, IFocusGroup focuses) {
        builder.addInputSlot(106, 51)
                .setStandardSlotBackground()
                .add(new ItemStack(BuiltInRegistries.ITEM.getValue(MagicIds.LUNAR_VOID_ALTAR), 1));
        builder.addInputSlot(132, 51)
                .setStandardSlotBackground()
                .add(new ItemStack(BuiltInRegistries.ITEM.getValue(MagicIds.MAGIC_PEDESTAL), 8));
    }

    @Override
    public void draw(LayoutGuide recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, BG_TEX,
                0, 0, 0.0F, 0.0F, 172, 106, 172, 106);
        Font font = Minecraft.getInstance().font;
        graphics.text(font, "7×7 同高平铺", 102, 14, 0xFF2B2B2B, false);
        graphics.text(font, "祭坛 ×1", 113, 26, 0xFF4A237A, false);
        graphics.text(font, "基座 ×8", 113, 38, 0xFF234D7A, false);
        graphics.text(font, "正方向隔 2 格", 102, 73, 0xFF404040, false);
        graphics.text(font, "斜方向 (2,2)", 102, 83, 0xFF404040, false);
        graphics.text(font, "手持基座或祭坛靠近可显示缺失位置", 8, 96, 0xFF555555, false);
    }
}
