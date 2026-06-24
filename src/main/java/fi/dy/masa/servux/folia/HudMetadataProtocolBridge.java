package fi.dy.masa.servux.folia;

import fi.dy.masa.servux.Reference;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import org.bukkit.World;
import org.bukkit.entity.Player;

public class HudMetadataProtocolBridge
{
    private static final String CHANNEL = "servux:hud_metadata";
    private static final int PACKET_S2C_METADATA = 1;
    private static final int PACKET_C2S_METADATA_REQUEST = 2;
    private static final int PACKET_S2C_SPAWN_DATA = 3;
    private static final int PACKET_C2S_SPAWN_DATA_REQUEST = 4;
    private static final int PACKET_S2C_WEATHER_TICK = 5;
    private static final byte TAG_END = 0;
    private static final byte TAG_BYTE = 1;
    private static final byte TAG_INT = 3;
    private static final byte TAG_STRING = 8;
    private static final byte TAG_COMPOUND = 10;

    private final ProtocolChannelRegistry registry;

    public HudMetadataProtocolBridge(ProtocolChannelRegistry registry)
    {
        this.registry = registry;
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
        if (packetType == PACKET_C2S_METADATA_REQUEST)
        {
            this.registry.send(player, CHANNEL, this.createMetadataResponse(player));
            return;
        }

        if (packetType == PACKET_C2S_SPAWN_DATA_REQUEST)
        {
            this.registry.send(player, CHANNEL, this.createSpawnResponse(player));
            this.registry.send(player, CHANNEL, this.createWeatherResponse(player));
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

            writeStringTag(data, "name", "hud_data");
            writeStringTag(data, "id", CHANNEL);
            writeIntTag(data, "version", 2);
            writeStringTag(data, "servux", Reference.MOD_STRING);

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
            throw new IllegalStateException("Failed to encode HUD metadata response", e);
        }
    }

    private byte[] createSpawnResponse(Player player)
    {
        try
        {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            writeVarInt(output, PACKET_S2C_SPAWN_DATA);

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
            throw new IllegalStateException("Failed to encode HUD spawn response", e);
        }
    }

    private byte[] createWeatherResponse(Player player)
    {
        try
        {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            writeVarInt(output, PACKET_S2C_WEATHER_TICK);

            DataOutputStream data = new DataOutputStream(output);
            data.writeByte(TAG_COMPOUND);
            data.writeUTF("");
            writeStringTag(data, "id", CHANNEL);
            writeStringTag(data, "servux", Reference.MOD_STRING);

            World world = player.getWorld();
            writeBooleanTag(data, "isRaining", world.hasStorm());
            writeBooleanTag(data, "isThundering", world.isThundering());
            data.writeByte(TAG_END);
            data.flush();
            return output.toByteArray();
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to encode HUD weather response", e);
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

    private static void writeBooleanTag(DataOutputStream output, String name, boolean value) throws IOException
    {
        output.writeByte(TAG_BYTE);
        output.writeUTF(name);
        output.writeByte(value ? 1 : 0);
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
