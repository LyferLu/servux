package fi.dy.masa.servux.folia;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fi.dy.masa.servux.Servux;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ServuxMvpConfig
{
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Servux plugin;
    private final Path configFile;
    private boolean protocolChannelsEnabled = true;
    private long heartbeatTicks = 20L;

    public ServuxMvpConfig(Servux plugin)
    {
        this.plugin = plugin;
        this.configFile = this.plugin.getDataFolder().toPath().resolve("servux.json");
    }

    public void load()
    {
        if (!Files.exists(this.configFile))
        {
            this.save();
            return;
        }

        try (Reader reader = Files.newBufferedReader(this.configFile))
        {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root == null)
            {
                return;
            }

            this.protocolChannelsEnabled = !root.has("protocolChannelsEnabled") || root.get("protocolChannelsEnabled").getAsBoolean();
            if (root.has("heartbeatTicks"))
            {
                this.heartbeatTicks = Math.max(1L, root.get("heartbeatTicks").getAsLong());
            }
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to load MVP config", e);
        }
    }

    public void save()
    {
        JsonObject root = new JsonObject();
        root.addProperty("protocolChannelsEnabled", this.protocolChannelsEnabled);
        root.addProperty("heartbeatTicks", this.heartbeatTicks);

        JsonArray channels = new JsonArray();
        for (String channel : ProtocolChannelRegistry.channels())
        {
            channels.add(channel);
        }
        root.add("registeredProtocolChannels", channels);

        try (Writer writer = Files.newBufferedWriter(this.configFile))
        {
            GSON.toJson(root, writer);
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to save MVP config", e);
        }
    }

    public boolean protocolChannelsEnabled()
    {
        return this.protocolChannelsEnabled;
    }

    public long heartbeatTicks()
    {
        return this.heartbeatTicks;
    }

    public List<String> registeredChannels()
    {
        return ProtocolChannelRegistry.channels();
    }
}
