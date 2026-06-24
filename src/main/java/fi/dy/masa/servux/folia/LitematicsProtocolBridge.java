package fi.dy.masa.servux.folia;

import fi.dy.masa.servux.Reference;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class LitematicsProtocolBridge
{
    private static final String CHANNEL = "servux:litematics";
    private static final int PACKET_S2C_METADATA = 1;
    private static final int PACKET_C2S_METADATA_REQUEST = 2;
    private static final int PACKET_C2S_BLOCK_ENTITY_REQUEST = 3;
    private static final int PACKET_C2S_ENTITY_REQUEST = 4;
    private static final int PACKET_S2C_BLOCK_NBT_RESPONSE_SIMPLE = 5;
    private static final int PACKET_S2C_ENTITY_NBT_RESPONSE_SIMPLE = 6;
    private static final int PACKET_C2S_BULK_ENTITY_NBT_REQUEST = 7;
    private static final byte TAG_END = 0;
    private static final byte TAG_INT = 3;
    private static final byte TAG_DOUBLE = 6;
    private static final byte TAG_STRING = 8;
    private static final byte TAG_COMPOUND = 10;

    private final ProtocolChannelRegistry registry;
    private final ServuxPlayerListener players;

    public LitematicsProtocolBridge(ProtocolChannelRegistry registry, ServuxPlayerListener players)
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
            return;
        }

        if (!this.players.isRegistered(CHANNEL, playerId))
        {
            return;
        }

        if (packetType == PACKET_C2S_BLOCK_ENTITY_REQUEST)
        {
            this.registry.send(player, CHANNEL, this.createBlockEntityResponse(player, message));
            return;
        }

        if (packetType == PACKET_C2S_ENTITY_REQUEST)
        {
            this.registry.send(player, CHANNEL, this.createEntityResponse(player, message));
            return;
        }

        if (packetType == PACKET_C2S_BULK_ENTITY_NBT_REQUEST)
        {
            this.registry.send(player, CHANNEL, this.createBulkRequestAck());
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
            writeStringTag(data, "name", "litematic_data");
            writeStringTag(data, "id", CHANNEL);
            writeIntTag(data, "version", 1);
            writeStringTag(data, "servux", Reference.MOD_STRING);
            data.writeByte(TAG_END);
            data.flush();
            return output.toByteArray();
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to encode litematics metadata response", e);
        }
    }

    private byte[] createBlockEntityResponse(Player player, byte[] message)
    {
        try
        {
            PacketReader reader = new PacketReader(message);
            reader.readVarInt();
            reader.readVarInt();
            BlockCoordinates pos = reader.readBlockPos();

            BlockState state = player.getWorld().getBlockAt(pos.x(), pos.y(), pos.z()).getState();

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            writeVarInt(output, PACKET_S2C_BLOCK_NBT_RESPONSE_SIMPLE);
            DataOutputStream data = new DataOutputStream(output);
            writeBlockPos(data, pos);
            data.writeByte(TAG_COMPOUND);
            data.writeUTF("");
            writeStringTag(data, "id", state.getType().getKey().toString());
            writeStringTag(data, "world", player.getWorld().getKey().toString());
            writeIntTag(data, "x", pos.x());
            writeIntTag(data, "y", pos.y());
            writeIntTag(data, "z", pos.z());
            writeStringTag(data, "stateType", state.getClass().getSimpleName());
            if (state instanceof TileState tileState)
            {
                writeStringTag(data, "tileData", tileState.getPersistentDataContainer().toString());
            }
            data.writeByte(TAG_END);
            data.flush();
            return output.toByteArray();
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to encode litematics block entity response", e);
        }
    }

    private byte[] createEntityResponse(Player player, byte[] message)
    {
        try
        {
            PacketReader reader = new PacketReader(message);
            reader.readVarInt();
            reader.readVarInt();
            int entityId = reader.readVarInt();

            Entity entity = null;
            for (Entity candidate : player.getWorld().getEntities())
            {
                if (candidate.getEntityId() == entityId)
                {
                    entity = candidate;
                    break;
                }
            }

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            writeVarInt(output, PACKET_S2C_ENTITY_NBT_RESPONSE_SIMPLE);
            DataOutputStream data = new DataOutputStream(output);
            writeVarInt(output, entityId);
            data.writeByte(TAG_COMPOUND);
            data.writeUTF("");

            if (entity != null)
            {
                writeStringTag(data, "id", entity.getType().getKey().toString());
                writeStringTag(data, "uuid", entity.getUniqueId().toString());
                writeDoubleTag(data, "x", entity.getX());
                writeDoubleTag(data, "y", entity.getY());
                writeDoubleTag(data, "z", entity.getZ());
                String serialized = entity.getAsString();
                if (serialized != null)
                {
                    writeStringTag(data, "entityData", serialized);
                }
            }
            else
            {
                writeStringTag(data, "id", "minecraft:unknown");
            }

            data.writeByte(TAG_END);
            data.flush();
            return output.toByteArray();
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to encode litematics entity response", e);
        }
    }

    private byte[] createBulkRequestAck()
    {
        try
        {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            writeVarInt(output, PACKET_S2C_METADATA);
            DataOutputStream data = new DataOutputStream(output);
            data.writeByte(TAG_COMPOUND);
            data.writeUTF("");
            writeStringTag(data, "name", "litematic_data");
            writeStringTag(data, "id", CHANNEL);
            writeIntTag(data, "version", 1);
            writeStringTag(data, "servux", Reference.MOD_STRING);
            writeStringTag(data, "bulkRequest", "acknowledged");
            data.writeByte(TAG_END);
            data.flush();
            return output.toByteArray();
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to encode litematics bulk ack", e);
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

    private static void writeDoubleTag(DataOutputStream output, String name, double value) throws IOException
    {
        output.writeByte(TAG_DOUBLE);
        output.writeUTF(name);
        output.writeDouble(value);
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

    private static void writeBlockPos(DataOutputStream output, BlockCoordinates pos) throws IOException
    {
        long packed = ((long) pos.x() & 0x3FFFFFFL) << 38 | ((long) pos.z() & 0x3FFFFFFL) << 12 | ((long) pos.y() & 0xFFFL);
        output.writeLong(packed);
    }

    private record BlockCoordinates(int x, int y, int z) {}

    private static final class PacketReader
    {
        private final DataInputStream input;

        private PacketReader(byte[] message)
        {
            this.input = new DataInputStream(new ByteArrayInputStream(message));
        }

        private int readVarInt() throws IOException
        {
            int value = 0;
            int position = 0;

            while (true)
            {
                byte current = this.input.readByte();
                value |= (current & 0x7F) << position;
                if ((current & 0x80) == 0)
                {
                    return value;
                }
                position += 7;
                if (position >= 35)
                {
                    throw new IOException("VarInt too large");
                }
            }
        }

        private BlockCoordinates readBlockPos() throws IOException
        {
            long packed = this.input.readLong();
            int x = (int) (packed >> 38);
            int y = (int) (packed << 52 >> 52);
            int z = (int) (packed << 26 >> 38);
            return new BlockCoordinates(x, y, z);
        }
    }
}
