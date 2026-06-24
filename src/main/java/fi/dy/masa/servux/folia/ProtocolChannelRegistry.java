package fi.dy.masa.servux.folia;

import fi.dy.masa.servux.Servux;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

public class ProtocolChannelRegistry implements PluginMessageListener
{
    private static final List<String> CHANNELS = List.of(
            "servux:hud_metadata",
            "servux:structures",
            "servux:entity_data",
            "servux:litematics",
            "servux:tweaks"
    );

    private final Servux plugin;
    private final HudMetadataProtocolBridge hudBridge;

    public ProtocolChannelRegistry(Servux plugin)
    {
        this.plugin = plugin;
        this.hudBridge = new HudMetadataProtocolBridge(this);
    }

    public void registerAll()
    {
        for (String channel : CHANNELS)
        {
            this.plugin.getServer().getMessenger().registerOutgoingPluginChannel(this.plugin, channel);
            this.plugin.getServer().getMessenger().registerIncomingPluginChannel(this.plugin, channel, this);
        }
    }

    public void unregisterAll()
    {
        for (String channel : CHANNELS)
        {
            this.plugin.getServer().getMessenger().unregisterOutgoingPluginChannel(this.plugin, channel);
            this.plugin.getServer().getMessenger().unregisterIncomingPluginChannel(this.plugin, channel, this);
        }
    }

    public static List<String> channels()
    {
        return CHANNELS;
    }

    public List<String> getChannels()
    {
        return CHANNELS;
    }

    public void send(Player player, String channel, byte[] payload)
    {
        player.sendPluginMessage(this.plugin, channel, payload);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message)
    {
        if (this.hudBridge.supports(channel))
        {
            this.hudBridge.handle(player, message);
            return;
        }

        this.plugin.getLogger().fine(() -> "Received " + message.length + " bytes on channel '" + channel + "' from " + player.getName());
    }
}
