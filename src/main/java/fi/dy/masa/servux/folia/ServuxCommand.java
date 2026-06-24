package fi.dy.masa.servux.folia;

import fi.dy.masa.servux.Reference;
import fi.dy.masa.servux.Servux;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

public class ServuxCommand implements CommandExecutor, TabCompleter
{
    private static final List<String> SUBCOMMANDS = List.of("reload", "save", "list");

    private final Servux plugin;
    private final ProtocolChannelRegistry channels;
    private final ServuxMvpConfig config;
    private final ServuxPlayerListener playerListener;

    public ServuxCommand(Servux plugin, ProtocolChannelRegistry channels, ServuxMvpConfig config, ServuxPlayerListener playerListener)
    {
        this.plugin = plugin;
        this.channels = channels;
        this.config = config;
        this.playerListener = playerListener;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args)
    {
        if (args.length == 0 || args[0].equalsIgnoreCase("list"))
        {
            sender.sendMessage(ChatColor.GOLD + "Servux Folia MVP skeleton");
            sender.sendMessage(ChatColor.GRAY + "Version: " + this.plugin.getDescription().getVersion());
            sender.sendMessage(ChatColor.GRAY + "Protocol channels enabled: " + this.config.protocolChannelsEnabled());
            sender.sendMessage(ChatColor.GRAY + "Protocol channels: " + String.join(", ", this.channels.getChannels()));
            sender.sendMessage(ChatColor.GRAY + "Tracked players: " + this.playerListener.onlineCount());
            sender.sendMessage(ChatColor.GRAY + "Registered structure clients: " + this.playerListener.registeredCount("servux:structures"));
            sender.sendMessage(ChatColor.GRAY + "Registered entity clients: " + this.playerListener.registeredCount("servux:entity_data"));
            sender.sendMessage(ChatColor.GRAY + "Registered tweaks clients: " + this.playerListener.registeredCount("servux:tweaks"));
            sender.sendMessage(ChatColor.GRAY + "Registered litematics clients: " + this.playerListener.registeredCount("servux:litematics"));
            sender.sendMessage(ChatColor.GRAY + "Heartbeat ticks: " + this.config.heartbeatTicks());
            sender.sendMessage(ChatColor.GRAY + "Data folder: " + this.plugin.getDataFolder().getAbsolutePath());
            return true;
        }

        if (args[0].equalsIgnoreCase("reload"))
        {
            if (!sender.hasPermission(Reference.MOD_ID + ".commands.reload"))
            {
                sender.sendMessage(ChatColor.RED + "You do not have permission to reload Servux.");
                return true;
            }

            this.plugin.reloadMvpConfig();
            sender.sendMessage(ChatColor.GREEN + "Servux MVP config reloaded and applied.");
            return true;
        }

        if (args[0].equalsIgnoreCase("save"))
        {
            if (!sender.hasPermission(Reference.MOD_ID + ".commands.save"))
            {
                sender.sendMessage(ChatColor.RED + "You do not have permission to save Servux state.");
                return true;
            }

            this.config.save();
            sender.sendMessage(ChatColor.GREEN + "Servux MVP config saved.");
            return true;
        }

        sender.sendMessage(ChatColor.RED + "Usage: /" + label + " [reload|save|list]");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args)
    {
        if (args.length != 1)
        {
            return List.of();
        }

        String prefix = args[0].toLowerCase();
        List<String> matches = new ArrayList<>();
        for (String subcommand : SUBCOMMANDS)
        {
            if (subcommand.startsWith(prefix))
            {
                matches.add(subcommand);
            }
        }

        return matches;
    }
}
