package cn.dreamgary.hubsuite.client.jei;

import cn.dreamgary.hubsuite.client.ClientScopeVisibility;
import cn.dreamgary.hubsuite.item.ContentScope;
import cn.dreamgary.hubsuite.item.HubSuiteItemDefs;
import cn.dreamgary.hubsuite.magic.MagicIds;
import cn.dreamgary.hubsuite.magic.MagicRecipeDefs;
import cn.dreamgary.hubsuite.ocean.OceanBlockIds;
import cn.dreamgary.hubsuite.ocean.OceanFishDefs;
import cn.dreamgary.hubsuite.rod.AssemblyTableIds;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * HubSuite 客户端 JEI 插件（软依赖，装了 JEI 自动加载）。
 */
@JeiPlugin
public final class HubSuiteJeiPlugin implements IModPlugin {

    private static final Identifier UID = Identifier.fromNamespaceAndPath("hubsuite", "jei_plugin");
    private static volatile IJeiRuntime runtime;
    private static final Set<ContentScope.Domain> hiddenDomains = EnumSet.noneOf(ContentScope.Domain.class);

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new LunarVoidAltarCategory(registration.getJeiHelpers().getGuiHelper()),
                new AltarLayoutCategory(registration.getJeiHelpers().getGuiHelper()),
                new OceanFishingCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(LunarVoidAltarCategory.TYPE, MagicRecipeDefs.all());
        registration.addRecipes(AltarLayoutCategory.TYPE, List.of(AltarLayoutCategory.INSTANCE));
        registration.addRecipes(OceanFishingCategory.TYPE, OceanFishDefs.jeiEntries());

        registration.addIngredientInfo(
                item(MagicIds.BLAZING_MOON_CRYSTAL),
                Component.literal("【过载淬炼】将月光水晶放在月光祭坛白天暴晒，过载度达到 75% ~ 95% 时及时取下，即可淬炼升华为炽月晶（容量 1500、充能效率 ×1.5）。超过 100% 会碎裂！"));
        registration.addIngredientInfo(
                item(MagicIds.VOID_CRYSTAL),
                Component.literal("【虚空侵蚀】在经典空岛 Y <= -48 的虚空边缘放置任意方块，随时间侵蚀为不可破坏的蚀空凝晶（原方块越硬耗时越久但含能越高）。手持虚空晶核右键吸取后方块消散。"));
        registration.addIngredientInfo(
                item(MagicIds.VOID_CORE),
                Component.literal("手持虚空晶核右键 Y <= -48 处生成的「蚀空凝晶」即可吸收虚空能；白天放在露天祭坛/基座上或丢在地上会流失能量。"));
        registration.addIngredientInfo(
                item(MagicIds.MOON_ALTAR),
                Component.literal("夜晚露天放置月光水晶或炽月晶即可充能（满月最快）；白天露天放置会累积过载。"));
        registration.addIngredientInfo(
                item(MagicIds.LUNAR_BLOOM_TOTEM),
                Component.literal("摆在农田或树场旁并放入月光水晶/炽月晶，夜晚自动消耗月能催熟周围 5×5（满月 7×7）作物与树苗。"));
        registration.addIngredientInfo(
                item(MagicIds.VOID_BRACER),
                Component.literal("按饰品栏快捷键（默认 B）、点击人物框左上角「✦」按钮或输入 /trinket 打开 5 格虚月饰品栏；月系与虚空系饰品 1:1 佩戴时触发虚月平衡共鸣（法杖与饰品能耗 -25%）。"));
        registration.addIngredientInfo(
                item(OceanBlockIds.FISH_TRAP),
                Component.literal("【海岛蟹笼】放在海岛的水中或水边即可自动缓慢捕获基础海产与沙砾；手持水域鱼饵右键可充能加速（2 倍速）。"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(LunarVoidAltarCategory.TYPE, item(MagicIds.LUNAR_VOID_ALTAR));
        registration.addCraftingStation(LunarVoidAltarCategory.TYPE, item(MagicIds.MAGIC_PEDESTAL));
        registration.addCraftingStation(AltarLayoutCategory.TYPE, item(MagicIds.LUNAR_VOID_ALTAR));
        registration.addCraftingStation(AltarLayoutCategory.TYPE, item(MagicIds.MAGIC_PEDESTAL));
        registration.addCraftingStation(OceanFishingCategory.TYPE, Items.FISHING_ROD);
        registration.addCraftingStation(OceanFishingCategory.TYPE, item(AssemblyTableIds.ID));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        hiddenDomains.clear();
        refreshForDimension(ClientScopeVisibility.currentDimension());
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        hiddenDomains.clear();
    }

    /** 按当前维度动态隐藏/恢复非本子服的物品、专属配方页签与工作台配方。 */
    public static void refreshForDimension(Identifier dimId) {
        IJeiRuntime rt = runtime;
        if (rt == null) {
            return;
        }
        ContentScope.Domain active = ContentScope.domainOfDimension(dimId);
        IIngredientManager ingredientManager = rt.getIngredientManager();
        for (ContentScope.Domain domain : ContentScope.Domain.values()) {
            boolean shouldHide = domain != active;
            List<ItemStack> stacks = domainStacks(domain);
            if (stacks.isEmpty()) {
                continue;
            }
            if (shouldHide && !hiddenDomains.contains(domain)) {
                ingredientManager.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, stacks);
                hiddenDomains.add(domain);
            } else if (!shouldHide && hiddenDomains.contains(domain)) {
                ingredientManager.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, stacks);
                hiddenDomains.remove(domain);
            }
        }

        IRecipeManager recipeManager = rt.getRecipeManager();
        if (active == ContentScope.Domain.CLASSIC) {
            recipeManager.unhideRecipeCategory(LunarVoidAltarCategory.TYPE);
            recipeManager.unhideRecipeCategory(AltarLayoutCategory.TYPE);
        } else {
            recipeManager.hideRecipeCategory(LunarVoidAltarCategory.TYPE);
            recipeManager.hideRecipeCategory(AltarLayoutCategory.TYPE);
        }
        if (active == ContentScope.Domain.OCEAN) {
            recipeManager.unhideRecipeCategory(OceanFishingCategory.TYPE);
        } else {
            recipeManager.hideRecipeCategory(OceanFishingCategory.TYPE);
        }

        List<RecipeHolder<CraftingRecipe>> allCrafting = recipeManager.createRecipeLookup(RecipeTypes.CRAFTING)
                .includeHidden()
                .get()
                .toList();
        List<RecipeHolder<CraftingRecipe>> toHide = new ArrayList<>();
        List<RecipeHolder<CraftingRecipe>> toShow = new ArrayList<>();
        for (RecipeHolder<CraftingRecipe> holder : allCrafting) {
            Identifier recipeId = holder.id().identifier();
            if (!HubSuiteItemDefs.NAMESPACE.equals(recipeId.getNamespace())) {
                continue;
            }
            if (ContentScope.isRecipeAllowed(recipeId, dimId)) {
                toShow.add(holder);
            } else {
                toHide.add(holder);
            }
        }
        if (!toHide.isEmpty()) {
            recipeManager.hideRecipes(RecipeTypes.CRAFTING, toHide);
        }
        if (!toShow.isEmpty()) {
            recipeManager.unhideRecipes(RecipeTypes.CRAFTING, toShow);
        }
    }

    private static List<ItemStack> domainStacks(ContentScope.Domain domain) {
        List<Identifier> ids = ContentScope.itemsForDomain(domain);
        List<ItemStack> stacks = new ArrayList<>(ids.size());
        for (Identifier id : ids) {
            Item item = BuiltInRegistries.ITEM.getValue(id);
            if (item != Items.AIR) {
                stacks.add(new ItemStack(item));
            }
        }
        return stacks;
    }

    private static Item item(Identifier id) {
        return BuiltInRegistries.ITEM.getValue(id);
    }
}
