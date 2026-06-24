package fi.dy.masa.servux.folia;

import fi.dy.masa.servux.Servux;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class FoliaSchedulerAdapter
{
    private final Servux plugin;
    private final List<ScheduledTask> tasks = new ArrayList<>();

    public FoliaSchedulerAdapter(Servux plugin)
    {
        this.plugin = plugin;
    }

    public void startHeartbeat(long periodTicks, Runnable task)
    {
        ScheduledTask scheduledTask = this.plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(this.plugin, ignored -> task.run(), 1L, periodTicks);
        this.tasks.add(scheduledTask);
    }

    public void runAsync(Runnable task)
    {
        ScheduledTask scheduledTask = this.plugin.getServer().getAsyncScheduler().runNow(this.plugin, ignored -> task.run());
        this.tasks.add(scheduledTask);
    }

    public void runAsyncDelayed(long delay, TimeUnit unit, Runnable task)
    {
        ScheduledTask scheduledTask = this.plugin.getServer().getAsyncScheduler().runDelayed(this.plugin, ignored -> task.run(), delay, unit);
        this.tasks.add(scheduledTask);
    }

    public void shutdown()
    {
        for (ScheduledTask task : this.tasks)
        {
            task.cancel();
        }

        this.tasks.clear();
    }
}
