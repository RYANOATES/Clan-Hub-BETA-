package lucipurrclan;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public final class LucipurrClanLauncher
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(LucipurrClanPlugin.class);
        RuneLite.main(args);
    }
}
