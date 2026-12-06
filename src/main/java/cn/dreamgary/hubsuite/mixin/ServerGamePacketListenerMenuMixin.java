package cn.dreamgary.hubsuite.mixin;

import cn.dreamgary.hubsuite.HubSuite;
import cn.dreamgary.hubsuite.ui.ChestMenuScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 接管箱子式菜单的点击。
 *
 * <p>箱子界面默认允许把物品拿走。这里在 {@code handleContainerClick} 的
 * **最前面**就把包截下来交给 {@link ChestMenuScreen}，
 * 原版逻辑一点都不执行 —— 所以物品既不会被拿走，
 * 也不会因为 shift 点击、拖拽、数字键交换产生副作用。
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerMenuMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleContainerClick",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
                    shift = At.Shift.AFTER),
            cancellable = true)
    private void hubsuite$handleMenuClick(ServerboundContainerClickPacket packet, CallbackInfo ci) {
        if (player == null) {
            return;
        }
        if (ChestMenuScreen.handleClick(player, packet.containerId(), packet.slotNum())) {
            ci.cancel();
        }
    }

    @Inject(method = "handlePlayerAction",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
                    shift = At.Shift.AFTER),
            cancellable = true)
    private void hubsuite$blockUnauthDrop(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (player == null) {
            return;
        }
        var action = packet.getAction();
        if (action != ServerboundPlayerActionPacket.Action.DROP_ITEM
                && action != ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS) {
            return;
        }
        var auth = HubSuite.authManager();
        if (auth != null && !auth.isAuthenticated(player)) {
            player.sendSystemMessage(Component.literal("\u00A7c请先完成注册或登录。"), true);
            player.inventoryMenu.sendAllDataToRemote();
            ci.cancel();
        }
    }
}
