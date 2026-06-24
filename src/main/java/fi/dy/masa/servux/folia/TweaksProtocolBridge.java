package fi.dy.masa.servux.folia;

import fi.dy.masa.servux.Reference;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;
import org.bukkit.entity.Player;

public class TweaksProtocolBridge
{
    private static final String CHANNEL = "servux:tweaks";
    private static final int PACKET_S2C_METADATA = 1;
    private static final int PACKET_C2S_METADATA_REQUEST = 2;
    private static final byte TAG_END = 0;
    private static final byte TAG_BYTE = 1;
    private static final byte TAG_INT = 3;
    private static final byte TAG_STRING = 8;
    private static final byte TAG_COMPOUND = 10;

    private final ProtocolChannelRegistry registry;
    private final ServuxPlayerListener players;

    public TweaksProtocolBridge(ProtocolChannelRegistry registry, ServuxPlayerListener players)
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

        if (packetType == PACKET_C2S_METADATA_REQUEST)
        {
            this.players.register(CHANNEL, playerId);
            this.registry.send(player, CHANNEL, this.createMetadataResponse());
        }
    }

    private byte[] createMetadataResponse()
    {
        try
        {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            writeVarInt(output, PACKET_S2C_METADATA);

            DataOutputStream data = new DataOutputStream(output);
            data.writeByte(TAG_COMPOUND);
            data.writeUTF("");
            writeStringTag(data, "name", "tweaks_data");
            writeStringTag(data, "id", CHANNEL);
            writeIntTag(data, "version", 1);
            writeStringTag(data, "servux", Reference.MOD_STRING);
            writeBooleanTag(data, "stackingShulkers", false);
            writeIntTag(data, "stackingShulkersMax", 64);
            data.writeByte(TAG_END);
            data.flush();
            return output.toByteArray();
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to encode tweaks metadata response", e);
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
