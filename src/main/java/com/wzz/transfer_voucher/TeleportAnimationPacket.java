package com.wzz.transfer_voucher;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class TeleportAnimationPacket {

    public TeleportAnimationPacket() {}

    public static void encode(TeleportAnimationPacket packet, FriendlyByteBuf buf) {}

    public static TeleportAnimationPacket decode(FriendlyByteBuf buf) {
        return new TeleportAnimationPacket();
    }

    public static void handle(TeleportAnimationPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> ClientAnimationHandler::startTeleportAnimation)
        );
        ctx.get().setPacketHandled(true);
    }
}