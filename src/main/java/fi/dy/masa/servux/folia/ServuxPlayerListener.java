package fi.dy.masa.servux.folia;

import fi.dy.masa.servux.Servux;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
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
    private final Map<String, Set<UUID>> channelRegistrations = new HashMap<>();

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
        UUID uuid = event.getPlayer().getUniqueId();
        this.onlinePlayers.remove(uuid);
        this.channelRegistrations.values().forEach(players -> players.remove(uuid));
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

    public boolean register(String channel, UUID playerId)
    {
        return this.channelRegistrations.computeIfAbsent(channel, ignored -> new LinkedHashSet<>()).add(playerId);
    }

    public boolean unregister(String channel, UUID playerId)
    {
        Set<UUID> players = this.channelRegistrations.get(channel);
        return players != null && players.remove(playerId);
    }

    public void clearRegistrations()
    {
        this.channelRegistrations.clear();
    }

    public boolean isRegistered(String channel, UUID playerId)
    {
        Set<UUID> players = this.channelRegistrations.get(channel);
        return players != null && players.contains(playerId);
    }

    public int registeredCount(String channel)
    {
        Set<UUID> players = this.channelRegistrations.get(channel);
        return players != null ? players.size() : 0;
    }
}
