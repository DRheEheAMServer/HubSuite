package cn.dreamgary.hubsuite.client;

import cn.dreamgary.hubsuite.item.BaitBucketTooltip;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

/**
 * 渔桶的客户端 Tooltip：展示容量、栈顶鱼饵与内容物明细。
 */
public final class ClientBaitBucketTooltip {

    private ClientBaitBucketTooltip() {
    }

    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (BaitBucketTooltip.capacityOf(stack) > 0) {
                lines.addAll(BaitBucketTooltip.buildTooltip(stack));
            }
        });
    }
}
