package fi.dy.masa.servux;

import java.nio.file.Path;

public class Reference
{
    public static final String MOD_ID = "servux";
    public static final String MOD_NAME = "Servux";
    public static final String MOD_VERSION = detectVersion();
    public static final String MC_VERSION = "26.1.2";
    public static final String MOD_TYPE = "folia";
    public static final String MOD_STRING = MOD_ID + "-" + MOD_TYPE + "-" + MC_VERSION + "-" + MOD_VERSION;
    public static final boolean DEV_DEBUG = false;
    public static final boolean ANSI_MODE = DEV_DEBUG;

    public static final Path DEFAULT_RUN_DIR = Path.of(".").toAbsolutePath().normalize();
    public static final Path DEFAULT_CONFIG_DIR = DEFAULT_RUN_DIR.resolve("plugins").resolve(MOD_NAME);

    private static String detectVersion()
    {
        Servux plugin = Servux.getInstance();
        return plugin != null ? plugin.getDescription().getVersion() : "dev";
    }
}
