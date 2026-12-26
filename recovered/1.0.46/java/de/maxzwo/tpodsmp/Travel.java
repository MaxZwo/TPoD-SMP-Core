package de.maxzwo.tpodsmp;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

final class Travel implements Listener {
   final SmpCore core;
   final Set<String> commands = Set.of("tpa", "tpahere", "tpaccept", "tpadeny", "tpacancel");
   final Map<UUID, Travel.Request> requests = new HashMap<>();

   Travel(SmpCore var1) {
      this.core = var1;
      Bukkit.getScheduler().runTaskTimer(var1, this::expire, 20L, 20L);
   }

   String prefix(boolean var1) {
      return var1 ? "&8<&eTPAHERE&8>" : "&8<&eTPA&8>";
   }

   String name(Player var1) {
      return Ranks.COLORS[this.core.ranks.rank(var1)] + var1.getName();
   }

   static Component buttons() {
      return buttons("");
   }

   static Component buttons(String var0) {
      String var1 = var0.isEmpty() ? "" : " " + var0;
      return Style.text("    &8»   ")
         .append(
            Style.text("&7<&aAnnehmen&7>")
               .clickEvent(ClickEvent.runCommand("/tpaccept" + var1))
               .hoverEvent(HoverEvent.showText(Style.text("&b&oKlicke hier, um die Teleportanfrage anzunehmen.")))
         )
         .append(
            Style.text("    &7<&cAblehnen&7>")
               .clickEvent(ClickEvent.runCommand("/tpdeny" + var1))
               .hoverEvent(HoverEvent.showText(Style.text("&b&oKlicke hier, um die Teleportanfrage abzulehnen.")))
         );
   }

   boolean visible(Player var1, Player var2) {
      return var2 != null && var1.canSee(var2) && (this.core.vanish == null || !this.core.vanish.hidden(var1, var2));
   }

   void expire() {
      long var1 = System.currentTimeMillis();

      for (Travel.Request var4 : List.copyOf(this.requests.values())) {
         if (var4.until <= var1) {
            this.requests.remove(var4.to, var4);
            Player var5 = Bukkit.getPlayer(var4.from);
            if (var5 != null) {
               SmpCore.msg(var5, this.prefix(var4.here) + " &cDie Teleportanfrage ist abgelaufen.");
            }
         }
      }
   }

   boolean command(Player var1, String var2, String[] var3) {
      boolean var4 = var2.equals("tpa") || var2.equals("tpahere");
      boolean var5 = var2.equals("tpaccept") || var2.equals("tpadeny");
      if (var4 ? var3.length == 1 : (var5 ? var3.length <= 1 : var3.length == 0)) {
         UUID var6 = var1.getUniqueId();
         this.expire();
         if (var4) {
            Player var13 = Bukkit.getPlayerExact(var3[0]);
            if (!this.visible(var1, var13) || !this.visible(var13, var1)) {
               SmpCore.msg(var1, "&cDieser Spieler ist aktuell nicht online!");
               return true;
            } else if (var13.getUniqueId().equals(var6)) {
               SmpCore.msg(var1, "&cDas ergibt doch kein Sinn..");
               return true;
            } else if (this.requests.values().stream().anyMatch(var1x -> var1x.from.equals(var6))) {
               SmpCore.msg(var1, "&cDu hast bereits eine offene Teleportanfrage!");
               return true;
            } else if (this.requests.containsKey(var13.getUniqueId())) {
               SmpCore.msg(var1, "&cDieser Spieler hat bereits eine offene Teleportanfrage!");
               return true;
            } else {
               boolean var14 = var2.equals("tpahere");
               Travel.Request var15 = new Travel.Request(var6, var13.getUniqueId(), var14, System.currentTimeMillis() + 60000L, UUID.randomUUID());
               this.requests.put(var13.getUniqueId(), var15);
               String var16 = this.prefix(var14);
               SmpCore.msg(var1, var16 + " &eDu hast " + this.name(var13) + " &eeine Teleportanfrage gesendet.");
               String var17 = Presentation105.worldName(this.core, var1.getWorld().getName());
               SmpCore.msg(
                  var13,
                  var16
                     + " &eDer Spieler "
                     + this.name(var1)
                     + (
                        var14
                           ? " &8<" + Presentation105.worldColor(var17) + var17 + "&8> &emöchte, dass du dich zu ihm teleportierst."
                           : " &emöchte sich zu dir teleportieren."
                     )
               );
               var13.sendMessage(buttons(var15.token.toString()));
               return true;
            }
         } else {
            if (var2.equals("tpacancel")) {
               boolean var12 = this.requests.values().removeIf(var2x -> {
                  if (!var2x.from.equals(var6)) {
                     return false;
                  }

                  Player var3x = Bukkit.getPlayer(var2x.to);
                  if (var3x != null) {
                     SmpCore.msg(var3x, this.prefix(var2x.here) + " &cDie Teleportanfrage wurde abgebrochen.");
                  }

                  return true;
               });
               SmpCore.msg(var1, var12 ? "&cDie Teleportanfrage wurde abgebrochen." : "&cDu hast aktuell keine offene Teleportanfrage!");
               return true;
            }

            Travel.Request var7 = this.requests.get(var6);
            if (var7 != null && (var3.length != 1 || var7.token.toString().equals(var3[0]))) {
               this.requests.remove(var6, var7);
               Player var8 = Bukkit.getPlayer(var7.from);
               String var9 = this.prefix(var7.here);
               if (!this.visible(var1, var8) || !this.visible(var8, var1)) {
                  SmpCore.msg(var1, "&cDieser Spieler ist aktuell nicht online!");
                  return true;
               } else if (var2.equals("tpadeny")) {
                  SmpCore.msg(var8, var9 + " " + this.name(var1) + " &ehat deine Teleportanfrage &cabgelehnt&e.");
                  SmpCore.msg(var1, var9 + " &eDu hast die Teleportanfrage von " + this.name(var8) + " &cabgelehnt&e.");
                  return true;
               } else {
                  Player var10 = var7.here ? var1 : var8;
                  Player var11 = var7.here ? var8 : var1;
                  var10.leaveVehicle();
                  var10.teleportAsync(var11.getLocation(), TeleportCause.COMMAND).whenComplete((var4x, var5x) -> {
                     if (this.core.isEnabled()) {
                        Bukkit.getScheduler().runTask(this.core, () -> {
                           if (var5x == null && Boolean.TRUE.equals(var4x)) {
                              if (var8.isOnline()) {
                                 SmpCore.msg(var8, var9 + " " + this.name(var1) + " &ehat deine Teleportanfrage &eangenommen&e.");
                              }

                              if (var1.isOnline()) {
                                 SmpCore.msg(var1, var9 + " &eDu hast die Teleportanfrage von " + this.name(var8) + " &eangenommen&e.");
                              }
                           } else {
                              if (var1.isOnline()) {
                                 SmpCore.msg(var1, var9 + " &cDie Teleportanfrage wurde abgebrochen.");
                              }

                              if (var8.isOnline()) {
                                 SmpCore.msg(var8, var9 + " &cDie Teleportanfrage wurde abgebrochen.");
                              }
                           }
                        });
                     }
                  });
                  return true;
               }
            } else {
               SmpCore.msg(var1, "&cDu hast aktuell keine offene Teleportanfrage!");
               return true;
            }
         }
      } else {
         CommandMessages106.usage(var1, "/" + var2 + (var4 ? " <Spieler>" : ""));
         return true;
      }
   }

   @EventHandler
   public void quit(PlayerQuitEvent var1) {
      UUID var2 = var1.getPlayer().getUniqueId();
      this.requests.values().removeIf(var1x -> var1x.from.equals(var2) || var1x.to.equals(var2));
   }

   record Request(UUID from, UUID to, boolean here, long until, UUID token) {
   }
}
