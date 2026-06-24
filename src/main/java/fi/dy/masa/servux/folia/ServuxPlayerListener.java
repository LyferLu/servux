package fi.dy.masa.servux.folia;

import fi.dy.masa.servux.Servux;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class ServuxPlayerListener implements Listener
{
    private final Servux plugin;
    private final Set<UUID> onlinePlayers = new LinkedHashSet<>();

    public ServuxPlayerListener(Servux plugin)
    {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event)
    {
        this.onlinePlayers.add(event.getPlayer().getUniqueId());
        this.plugin.getLogger().fine(() -> "Player joined Servux session tracking: " + event.getPlayer().getName());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event)
    {
        this.onlinePlayers.remove(event.getPlayer().getUniqueId());
        this.plugin.getLogger().fine(() -> "Player left Servux session tracking: " + event.getPlayer().getName());
    }

    public int onlineCount()
    {
        return this.onlinePlayers.size();
    }

    public Set<UUID> onlinePlayers()
    {
        return Collections.unmodifiableSet(this.onlinePlayers);
    }
}
