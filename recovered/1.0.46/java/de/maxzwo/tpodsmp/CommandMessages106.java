package de.maxzwo.tpodsmp;

import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.command.UnknownCommandEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

final class CommandMessages106 implements Listener {
   static final String UNKNOWN = "&cDieser Befehl existiert nicht!\n&8• &7Alle für dich ausführbaren Befehle: &e/befehle";
   final SmpCore core;

   CommandMessages106(SmpCore var1) {
      this.core = var1;
   }

   static void usage(CommandSender var0, String var1) {
      SmpCore.msg(var0, "&cNutze: &7'" + var1.replace("\n", "'\n&cNutze: &7'") + "'");
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void unknown(UnknownCommandEvent var1) {
      if (var1.getSender() instanceof Player) {
         var1.message(Style.text("&cDieser Befehl existiert nicht!\n&8• &7Alle für dich ausführbaren Befehle: &e/befehle"));
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void inaccessible(PlayerCommandPreprocessEvent var1) {
      String var2 = var1.getMessage().substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
      Command var3 = Bukkit.getCommandMap().getCommand(var2);
      PluginCommand var4 = this.core.getCommand(var2);
      if (!var2.contains(":") && var4 != null && this.core.punish != null && this.core.punish.commands.contains(var4.getName()) && var3 != var4) {
         var1.setCancelled(true);
         if (!this.core.ranks.commandAllowed(var1.getPlayer(), var4.getName())) {
            SmpCore.no(var1.getPlayer());
         } else {
            String var6 = var1.getMessage().substring(1 + var2.length()).trim();
            var4.execute(var1.getPlayer(), var2, var6.isEmpty() ? new String[0] : var6.split("\\s+"));
         }
      } else {
         if (var3 instanceof PluginCommand var5
            && var5.getPlugin() == this.core
            && (!this.core.ranks.commandAllowed(var1.getPlayer(), var5.getName()) || !var5.testPermissionSilent(var1.getPlayer()))) {
            var1.setCancelled(true);
            SmpCore.msg(var1.getPlayer(), "&cDieser Befehl existiert nicht!\n&8• &7Alle für dich ausführbaren Befehle: &e/befehle");
         }
      }
   }
}
