package dev.nightblock;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * A stand-in player with no client behind it, for testing multiplayer behaviour alone.
 * Only reachable through /nb debug, which exists only when the JVM is started with -Dnightblock.debug=true.
 */
final class DebugBot {
    private DebugBot() {}

    static boolean enabled() {
        return Boolean.getBoolean("nightblock.debug");
    }

    static ServerPlayer spawn(MinecraftServer server, String name) {
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(("nightblock-bot:" + name).getBytes(StandardCharsets.UTF_8)), name);
        ServerPlayer bot = new ServerPlayer(server, server.overworld(), profile);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        channel.attr(Connection.ATTRIBUTE_PROTOCOL).set(ConnectionProtocol.PLAY);
        server.getPlayerList().placeNewPlayer(connection, bot);
        return bot;
    }
}
