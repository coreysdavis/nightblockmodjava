package dev.nightblock;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

/** The only two packets in the mod, both for hold-to-revive. */
public final class Net {
    private Net() {}

    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Nightblock.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** Client -> server: the revive key went down or came up. */
    public record ReviveKey(boolean held) {}

    /** Server -> client: you are (or are no longer) standing at a downed teammate. */
    public record ReviveNear(boolean near) {}

    static void register() {
        CHANNEL.registerMessage(0, ReviveKey.class, (m, b) -> b.writeBoolean(m.held()), b -> new ReviveKey(b.readBoolean()), (m, ctx) -> {
            ServerPlayer sender = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (sender != null) Game.setReviveKey(sender, m.held());
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(1, ReviveNear.class, (m, b) -> b.writeBoolean(m.near()), b -> new ReviveNear(b.readBoolean()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.setNear(m.near())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void sendNear(ServerPlayer p, boolean near) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new ReviveNear(near));
    }
}
