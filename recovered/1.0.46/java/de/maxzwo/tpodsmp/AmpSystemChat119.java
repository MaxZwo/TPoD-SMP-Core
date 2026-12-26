package de.maxzwo.tpodsmp;

import java.util.regex.Pattern;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.Filter.Result;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.filter.AbstractFilter;
import org.bukkit.plugin.java.JavaPlugin;

public final class AmpSystemChat119 extends AbstractFilter {
   static final String LOGGER = "net.minecraft.server.MinecraftServer";
   static final Pattern ANSI = Pattern.compile("\\x1B\\[[0-9;:]*m");
   static final Pattern LEGACY = Pattern.compile("(?i)§[0-9a-fk-orx]");
   static final Pattern DUPLICATE = Pattern.compile("^System chat: \\.?[A-Za-z0-9_]{1,32} (?:joined|left) the game$");
   private static LoggerConfig attached;
   private static AmpSystemChat119 instance;

   static boolean duplicate(String var0, Level var1, String var2) {
      if ("net.minecraft.server.MinecraftServer".equals(var0) && var1 == Level.INFO && var2 != null && var2.contains("System chat:")) {
         String var3 = LEGACY.matcher(ANSI.matcher(var2).replaceAll("")).replaceAll("").trim();
         return DUPLICATE.matcher(var3).matches();
      } else {
         return false;
      }
   }

   public Result filter(LogEvent var1) {
      return var1 != null
            && var1.getThrown() == null
            && var1.getMessage() != null
            && duplicate(var1.getLoggerName(), var1.getLevel(), var1.getMessage().getFormattedMessage())
         ? Result.DENY
         : Result.NEUTRAL;
   }

   public static synchronized void install(JavaPlugin var0) {
      if (instance == null && var0.getConfig().getBoolean("amp-system-chat-workaround", true)) {
         try {
            if (!(LogManager.getContext(false) instanceof LoggerContext var1)) {
               var0.getLogger().warning("AMP-Kompatibilität: Log4j-Kontext nicht verfügbar.");
               return;
            }

            LoggerConfig var5 = var1.getConfiguration().getLoggerConfig("net.minecraft.server.MinecraftServer");
            AmpSystemChat119 var3 = new AmpSystemChat119();
            var3.start();
            var5.addFilter(var3);
            attached = var5;
            instance = var3;
            var0.getLogger().info("AMP-Kompatibilität aktiv: doppelte native Join-/Quit-Systemlogzeilen werden gefiltert (Spielchat unverändert).");
         } catch (RuntimeException | LinkageError var4) {
            var0.getLogger().warning("AMP-Kompatibilität konnte nicht aktiviert werden: " + var4.getClass().getSimpleName());
         }
      }
   }

   public static synchronized void uninstall() {
      try {
         if (attached != null && instance != null) {
            attached.removeFilter(instance);
            instance.stop();
         }
      } finally {
         attached = null;
         instance = null;
      }
   }
}
