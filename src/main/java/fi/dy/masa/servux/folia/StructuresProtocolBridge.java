package fi.dy.masa.servux.folia;

import fi.dy.masa.servux.Reference;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;
import org.bukkit.World;
import org.bukkit.entity.Player;

public class StructuresProtocolBridge
{
    private static final String CHANNEL = "servux:structures";
    private static final int PACKET_S2C_METADATA = 1;
    private static final int PACKET_C2S_STRUCTURES_REGISTER = 3;
    private static final int PACKET_C2S_STRUCTURES_UNREGISTER = 4;
    private static final int PACKET_C2S_REQUEST_SPAWN_METADATA = 11;
    private static final int PACKET_S2C_SPAWN_METADATA = 10;
    private static final byte TAG_END = 0;
    private static final byte TAG_INT = 3;
    private static final byte TAG_STRING = 8;
    private static final byte TAG_COMPOUND = 10;

    private final ProtocolChannelRegistry registry;
    private final ServuxPlayerListener players;

    public StructuresProtocolBridge(ProtocolChannelRegistry registry, ServuxPlayerListener players)
    {
        this.registry = registry;
        this.players = players;
    }

    public boolean supports(String channel)
    {
        return CHANNEL.equals(channel);
    }

    public void handle(Player player, byte[] message)
    {
        if (message.length == 0)
        {
            return;
        }

        int packetType = readVarInt(message);
        UUID playerId = player.getUniqueId();

        if (packetType == PACKET_C2S_STRUCTURES_REGISTER)
        {
            this.players.register(CHANNEL, playerId);
            this.registry.send(player, CHANNEL, this.createMetadataResponse(player));
            return;
        }

        if (packetType == PACKET_C2S_STRUCTURES_UNREGISTER)
        {
            this.players.unregister(CHANNEL, playerId);
            return;
        }

        if (packetType == PACKET_C2S_REQUEST_SPAWN_METADATA && this.players.isRegistered(CHANNEL, playerId))
        {
            this.registry.send(player, CHANNEL, this.createSpawnMetadataResponse(player));
        }
    }

    private byte[] createMetadataResponse(Player player)
    {
        try
        {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            writeVarInt(output, PACKET_S2C_METADATA);

            DataOutputStream data = new DataOutputStream(output);
            data.writeByte(TAG_COMPOUND);
            data.writeUTF("");
            writeStringTag(data, "name", "structure_bounding_boxes");
            writeStringTag(data, "id", CHANNEL);
            writeIntTag(data, "version", 2);
            writeStringTag(data, "servux", Reference.MOD_STRING);
            writeIntTag(data, "timeout", 600);
            data.writeByte(TAG_END);
            data.flush();
            return output.toByteArray();
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to encode structures metadata response", e);
        }
    }

    private byte[] createSpawnMetadataResponse(Player player)
    {
        try
        {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            writeVarInt(output, PACKET_S2C_SPAWN_METADATA);

            DataOutputStream data = new DataOutputStream(output);
            data.writeByte(TAG_COMPOUND);
            data.writeUTF("");
            writeStringTag(data, "id", CHANNEL);
            writeStringTag(data, "servux", Reference.MOD_STRING);
            writeIntTag(data, "version", 2);

            World world = player.getWorld();
            writeStringTag(data, "spawnDimension", world.getKey().toString());
            writeIntTag(data, "spawnPosX", world.getSpawnLocation().getBlockX());
            writeIntTag(data, "spawnPosY", world.getSpawnLocation().getBlockY());
            writeIntTag(data, "spawnPosZ", world.getSpawnLocation().getBlockZ());
            data.writeByte(TAG_END);
            data.flush();
            return output.toByteArray();
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to encode structures spawn metadata response", e);
        }
    }

    private static void writeStringTag(DataOutputStream output, String name, String value) throws IOException
    {
        output.writeByte(TAG_STRING);
        output.writeUTF(name);
        output.writeUTF(value);
    }

    private static void writeIntTag(DataOutputStream output, String name, int value) throws IOException
    {
        output.writeByte(TAG_INT);
        output.writeUTF(name);
        output.writeInt(value);
    }

    private static int readVarInt(byte[] bytes)
    {
        int value = 0;
        int position = 0;

        for (byte current : bytes)
        {
            value |= (current & 0x7F) << position;
            if ((current & 0x80) == 0)
            {
                return value;
            }
            position += 7;
            if (position >= 35)
            {
                break;
            }
        }

        return -1;
    }

    private static void writeVarInt(ByteArrayOutputStream output, int value)
    {
        int remaining = value;
        do
        {
            int part = remaining & 0x7F;
            remaining >>>= 7;
            if (remaining != 0)
            {
                part |= 0x80;
            }
            output.write(part);
        }
        while (remaining != 0);
    }
}
