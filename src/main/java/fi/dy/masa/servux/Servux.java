package fi.dy.masa.servux;

import fi.dy.masa.servux.folia.FoliaSchedulerAdapter;
import fi.dy.masa.servux.folia.ProtocolChannelRegistry;
import fi.dy.masa.servux.folia.ServuxCommand;
import fi.dy.masa.servux.folia.ServuxMvpConfig;
import fi.dy.masa.servux.folia.ServuxPlayerListener;
import java.io.IOException;
import java.nio.file.Files;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class Servux extends JavaPlugin
{
    private static Servux instance;
    private FoliaSchedulerAdapter scheduler;
    private ProtocolChannelRegistry protocolChannels;
    private ServuxMvpConfig config;
    private ServuxPlayerListener playerListener;

    public static Servux getInstance()
    {
        return instance;
    }

    @Override
    public void onLoad()
    {
        instance = this;
    }

    @Override
    public void onEnable()
    {
        instance = this;
        this.ensureDataDirectory();

        this.config = new ServuxMvpConfig(this);
        this.config.load();

        this.scheduler = new FoliaSchedulerAdapter(this);
        this.playerListener = new ServuxPlayerListener(this);
        this.getServer().getPluginManager().registerEvents(this.playerListener, this);
        this.protocolChannels = new ProtocolChannelRegistry(this);
        this.applyRuntimeConfig();

        PluginCommand command = this.getCommand(Reference.MOD_ID);
        if (command != null)
        {
            ServuxCommand executor = new ServuxCommand(this, this.protocolChannels, this.config, this.playerListener);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }
        else
        {
            this.getLogger().warning("Command '/servux' was not found in plugin.yml");
        }

        this.getLogger().info("Servux Folia MVP skeleton enabled");
    }

    @Override
    public void onDisable()
    {
        if (this.config != null)
        {
            this.config.save();
        }

        if (this.protocolChannels != null)
        {
            this.protocolChannels.unregisterAll();
            this.protocolChannels = null;
        }

        if (this.scheduler != null)
        {
            this.scheduler.shutdown();
            this.scheduler = null;
        }

        this.playerListener = null;
        this.config = null;
        this.getLogger().info("Servux Folia MVP skeleton disabled");
    }

    public FoliaSchedulerAdapter getSchedulerAdapter()
    {
        return this.scheduler;
    }

    public ProtocolChannelRegistry getProtocolChannels()
    {
        return this.protocolChannels;
    }

    public ServuxMvpConfig getMvpConfig()
    {
        return this.config;
    }

    public ServuxPlayerListener getPlayerListener()
    {
        return this.playerListener;
    }

    public void reloadMvpConfig()
    {
        this.config.load();
        if (this.playerListener != null)
        {
            this.playerListener.clearRegistrations();
        }
        this.applyRuntimeConfig();
    }

    private void applyRuntimeConfig()
    {
        if (this.playerListener != null)
        {
            this.playerListener.clearRegistrations();
        }

        if (this.protocolChannels != null)
        {
            this.protocolChannels.unregisterAll();
            if (this.config.protocolChannelsEnabled())
            {
                this.protocolChannels.registerAll();
            }
        }

        if (this.scheduler != null)
        {
            this.scheduler.shutdown();
            this.scheduler.startHeartbeat(this.config.heartbeatTicks(), () -> this.getLogger().fine("Servux heartbeat"));
        }
    }

    private void ensureDataDirectory()
    {
        try
        {
            Files.createDirectories(this.getDataFolder().toPath());
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to create plugin data directory", e);
        }
    }

    public static void debugLog(String msg, Object... args)
    {
        Logger logger = instance != null ? instance.getLogger() : Logger.getLogger(Reference.MOD_ID);
        logger.log(Level.INFO, String.format(msg, args));
    }

    public static void debugLogError(String msg, Object... args)
    {
        Logger logger = instance != null ? instance.getLogger() : Logger.getLogger(Reference.MOD_ID);
        logger.log(Level.SEVERE, String.format(msg, args));
    }
}
