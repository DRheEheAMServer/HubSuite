package cn.dreamgary.hubsuite.quest;

import cn.dreamgary.hubsuite.HubSuite;
import cn.dreamgary.hubsuite.ui.ChestMenuScreen;
import cn.dreamgary.hubsuite.ui.Text;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务界面（箱子式）。
 *
 * <p>一页显示 45 个任务（5 行内容 + 底部导航行）。布局：
 * <pre>
 *   第 0 行起：按 里程碑 → 每日 → 交付 的顺序排列任务条目
 *   最后一行：上一页 / 分类筛选 / 下一页 / 关闭
 * </pre>
 *
 * <p>点条目：
 * <ul>
 *   <li>已完成但没领奖 → 领奖；</li>
 *   <li>交付类且材料够 → 交付并领奖；</li>
 *   <li>未完成 → 只显示进度（不做事）。</li>
 * </ul>
 */
public final class QuestMenu {

    /** 每页条目数（留出最后一行做导航）。 */
    private static final int PAGE_SIZE = 45;

    /** 当前查看的分类（按玩家记，避免翻页时丢失）。 */
    private static final java.util.Map<java.util.UUID, Quest.Kind> FILTER =
            new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<java.util.UUID, Integer> PAGE =
            new java.util.concurrent.ConcurrentHashMap<>();

    private QuestMenu() {
    }

    public static void forget(java.util.UUID uuid) {
        FILTER.remove(uuid);
        PAGE.remove(uuid);
    }

    /** 打开任务界面。 */
    public static void open(ServerPlayer player, Quest.Kind filter, int page) {
        var manager = HubSuite.quests();
        if (manager == null || !manager.config().enabled) {
            player.sendSystemMessage(Text.of("\u00A7c任务系统未启用。"));
            return;
        }
        if (filter == null) {
            filter = FILTER.getOrDefault(player.getUUID(), Quest.Kind.MILESTONE);
        }
        FILTER.put(player.getUUID(), filter);

        List<Quest> list = manager.config().ofKind(filter);
        int pages = Math.max(1, (list.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, pages - 1));
        PAGE.put(player.getUUID(), page);

        List<ChestMenuScreen.Entry> entries = new ArrayList<>();
        int from = page * PAGE_SIZE;
        for (int i = from; i < Math.min(list.size(), from + PAGE_SIZE); i++) {
            entries.add(entryFor(player, manager, list.get(i)));
        }

        // 底部导航行（补齐到整行，槽位固定）
        while (entries.size() < PAGE_SIZE) {
            entries.add(placeholder());
        }
        entries.add(navButton("\u00A77◀ 上一页", page > 0 ? page - 1 : -1, filter, player));
        entries.add(filterButton(manager, filter, player));
        entries.add(navButton("\u00A77下一页 ▶", page < pages - 1 ? page + 1 : -1, filter, player));
        entries.add(ChestMenuScreen.Entry.of(
                new ItemStack(Items.BARRIER),
                "\u00A7c关闭",
                List.of("\u00A77按 ESC 也可以关闭"),
                p -> ChestMenuScreen.forget(p.getUUID())));

        ChestMenuScreen.open(player, "\u00A78\u00A7l空岛任务 \u00A77(" + kindName(filter)
                + " " + (page + 1) + "/" + pages + ")", entries);
    }

    // ------------------------------------------------------------------

    private static ChestMenuScreen.Entry entryFor(ServerPlayer player, QuestManager manager,
                                                  Quest quest) {
        int progress = manager.progressOf(player, quest);
        boolean claimed = manager.isClaimed(player, quest);
        boolean ready = !claimed && manager.isComplete(player, quest);

        List<net.minecraft.network.chat.Component> lore = new ArrayList<>();
        if (quest.description != null && !quest.description.isBlank()) {
            lore.add(Text.of("\u00A77" + Text.stripColors(quest.description)));
        }
        lore.add(net.minecraft.network.chat.Component.empty());

        // 进度条
        lore.add(Text.of("\u00A78进度：\u00A7f" + progress + " \u00A78/ \u00A7f" + quest.amount
                + " " + bar(progress, quest.amount)));
        var goalComp = goalHintComponent(quest);
        if (goalComp != null) {
            lore.add(net.minecraft.network.chat.Component.literal("\u00A78目标：").append(goalComp));
        }

        if (!quest.rewards.isEmpty()) {
            var rewards = net.minecraft.network.chat.Component.literal("\u00A78奖励：");
            for (int i = 0; i < quest.rewards.size(); i++) {
                if (i > 0) {
                    rewards.append(net.minecraft.network.chat.Component.literal(" "));
                }
                rewards.append(formatRewardComponent(quest.rewards.get(i)));
            }
            lore.add(rewards);
        }
        lore.add(net.minecraft.network.chat.Component.empty());

        if (claimed) {
            lore.add(Text.of("\u00A7a✔ 已完成"));
        } else if (quest.kind == Quest.Kind.DELIVER) {
            lore.add(Text.of(manager.canDeliver(player, quest)
                    ? "\u00A7e▶ 点击交付并领取"
                    : "\u00A7c材料不够"));
        } else if (ready) {
            lore.add(Text.of("\u00A7e▶ 点击领取奖励"));
        } else {
            lore.add(Text.of("\u00A78尚未完成"));
        }

        String name = (claimed ? "\u00A78✔ " : ready ? "\u00A7e✦ " : "\u00A7f")
                + Text.stripColors(quest.name);

        return ChestMenuScreen.Entry.ofComponents(iconFor(quest), name, lore, p -> {
            var mgr = HubSuite.quests();
            if (mgr == null) {
                return;
            }
            String error = mgr.claim(p, quest);
            if (error != null) {
                p.sendSystemMessage(Text.of(error));
            }
            // 重新打开以刷新状态
            open(p, quest.kind, PAGE.getOrDefault(p.getUUID(), 0));
        });
    }

    private static ItemStack iconFor(Quest quest) {
        ItemStack stack = QuestEvents.iconOf(quest.icon);
        if (stack.isEmpty()) {
            stack = new ItemStack(Items.PAPER);
        }
        return stack;
    }

    /** 进度条（10 格）。 */
    private static String bar(int progress, int total) {
        if (total <= 0) {
            return "";
        }
        int filled = (int) Math.round(10.0 * Math.min(progress, total) / total);
        StringBuilder sb = new StringBuilder("\u00A78[");
        sb.append("\u00A7a");
        for (int i = 0; i < 10; i++) {
            if (i == filled) {
                sb.append("\u00A78");
            }
            sb.append('|');
        }
        return sb.append("\u00A78]").toString();
    }

    private static net.minecraft.network.chat.Component goalHintComponent(Quest quest) {
        String arg = quest.goalArg();
        return switch (quest.goalType()) {
            case BREAK -> net.minecraft.network.chat.Component.literal("\u00A7f破坏 ").append(resolveItemOrBlockName(arg));
            case PLACE -> net.minecraft.network.chat.Component.literal("\u00A7f放置 ").append(resolveItemOrBlockName(arg));
            case KILL -> net.minecraft.network.chat.Component.literal("\u00A7f击杀 ").append(resolveEntityName(arg));
            case HAVE -> net.minecraft.network.chat.Component.literal("\u00A7f持有 ").append(resolveItemOrBlockName(arg));
            case DELIVER -> net.minecraft.network.chat.Component.literal("\u00A7f交付 ").append(resolveItemOrBlockName(arg));
            case REACH_Y -> net.minecraft.network.chat.Component.literal("\u00A7f到达 Y=" + arg);
            case ENTER -> net.minecraft.network.chat.Component.literal("\u00A7f进入 " + switch (arg) {
                case "classic" -> "经典空岛";
                case "ocean" -> "海岛";
                default -> arg;
            });
            case UNKNOWN -> null;
        };
    }

    private static net.minecraft.network.chat.Component formatRewardComponent(String reward) {
        if (reward == null || reward.isBlank()) {
            return net.minecraft.network.chat.Component.empty();
        }
        int star = reward.lastIndexOf('*');
        String idPart = star > 0 ? reward.substring(0, star) : reward;
        String countPart = star > 0 ? " ×" + reward.substring(star + 1) : "";
        return net.minecraft.network.chat.Component.literal("\u00A77")
                .append(resolveItemOrBlockName(idPart))
                .append(net.minecraft.network.chat.Component.literal(countPart));
    }

    private static net.minecraft.network.chat.Component resolveItemOrBlockName(String rawId) {
        var id = net.minecraft.resources.Identifier.tryParse(rawId);
        if (id != null) {
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id);
            if (item != Items.AIR) {
                return net.minecraft.network.chat.Component.translatable(item.getDescriptionId());
            }
            var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(id);
            if (block != net.minecraft.world.level.block.Blocks.AIR) {
                return net.minecraft.network.chat.Component.translatable(block.getDescriptionId());
            }
        }
        return net.minecraft.network.chat.Component.literal(rawId == null ? "" : rawId.replace("minecraft:", ""));
    }

    private static net.minecraft.network.chat.Component resolveEntityName(String rawId) {
        var id = net.minecraft.resources.Identifier.tryParse(rawId);
        if (id != null && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(id);
            return net.minecraft.network.chat.Component.translatable(type.getDescriptionId());
        }
        return net.minecraft.network.chat.Component.literal(rawId == null ? "" : rawId.replace("minecraft:", ""));
    }

    private static ChestMenuScreen.Entry placeholder() {
        return ChestMenuScreen.Entry.of(new ItemStack(Items.GRAY_STAINED_GLASS_PANE),
                " ", List.of(), p -> {
                });
    }

    private static ChestMenuScreen.Entry navButton(String label, int targetPage,
                                                   Quest.Kind filter, ServerPlayer player) {
        boolean disabled = targetPage < 0;
        return ChestMenuScreen.Entry.of(
                new ItemStack(disabled ? Items.GRAY_DYE : Items.ARROW),
                disabled ? "\u00A78" + Text.stripColors(label) : label,
                List.of(disabled ? "\u00A78没有更多了" : "\u00A77点击翻页"),
                disabled ? p -> {
                } : p -> open(p, filter, targetPage));
    }

    /** 分类切换按钮：每点一次换到下一种。 */
    private static ChestMenuScreen.Entry filterButton(QuestManager manager, Quest.Kind current,
                                                     ServerPlayer player) {
        Quest.Kind next = switch (current) {
            case MILESTONE -> Quest.Kind.DAILY;
            case DAILY -> Quest.Kind.DELIVER;
            case DELIVER -> Quest.Kind.MILESTONE;
        };
        int count = manager.config().ofKind(current).size();
        return ChestMenuScreen.Entry.of(
                new ItemStack(switch (current) {
                    case MILESTONE -> Items.NETHER_STAR;
                    case DAILY -> Items.CLOCK;
                    case DELIVER -> Items.CHEST;
                }),
                "\u00A7b" + kindName(current) + " \u00A77(" + count + ")",
                List.of("\u00A77点击切换到：" + kindName(next)),
                p -> open(p, next, 0));
    }

    private static String kindName(Quest.Kind kind) {
        return switch (kind) {
            case MILESTONE -> "里程碑";
            case DAILY -> "每日任务";
            case DELIVER -> "物资交付";
        };
    }
}
