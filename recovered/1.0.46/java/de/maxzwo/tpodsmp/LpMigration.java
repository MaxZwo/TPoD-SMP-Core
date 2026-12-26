package de.maxzwo.tpodsmp;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

final class LpMigration {
   static String primary(UUID var0) {
      User var1 = LuckPermsProvider.get().getUserManager().getUser(var0);
      return var1 == null ? null : var1.getPrimaryGroup();
   }

   static void importLp(Ranks var0, CommandSender var1) {
      SmpCore var2 = var0.core;
      YamlConfiguration var3 = var0.data;
      Path var4 = var0.file;
      Map var5 = var0.ranks;
      boolean var6 = var0.lp;
      if (!var6) {
         throw new IllegalArgumentException("LuckPerms ist nicht aktiv.");
      }

      var1.sendMessage("LuckPerms-Ränge werden gelesen; bestehende SMP-Zuweisungen bleiben erhalten.");
      LuckPerms var7 = LuckPermsProvider.get();
      var7.getUserManager()
         .getUniqueUsers()
         .thenCompose(var1x -> {
            List var2x = var1x.stream().map(var1xx -> var7.getUserManager().loadUser(var1xx)).toList();
            return CompletableFuture.allOf(var2x.toArray(CompletableFuture[]::new)).thenApply(var1xx -> var2x.stream().map(CompletableFuture::join).toList());
         })
         .whenComplete(
            (var7x, var8) -> Bukkit.getScheduler()
               .runTask(
                  var2,
                  () -> {
                     if (var8 != null) {
                        var1.sendMessage("§cLP-Import fehlgeschlagen: " + var8.getMessage());
                     } else {
                        int var8x = 0;
                        ArrayList var9 = new ArrayList();

                        for (User var11 : var7x) {
                           UUID var12 = var11.getUniqueId();
                           int var13 = Ranks.IDS.indexOf(Ranks.migrationRank(var11.getPrimaryGroup()));
                           if (var13 < 0) {
                              var9.add(var11.getUsername() + ": " + var11.getPrimaryGroup());
                           } else {
                              if (!var3.contains("players." + var12 + ".rank")) {
                                 var3.set("players." + var12 + ".rank", Ranks.IDS.get(var13));
                                 var3.set("players." + var12 + ".name", var11.getUsername());
                                 var5.put(var12, var13);
                                 var8x++;
                              }

                              List var14 = var11.getNodes().stream().map(Object::toString).toList();
                              var3.set("lp-audit.users." + var12, var14);
                              ArrayList var15 = new ArrayList();
                              ArrayList var16 = new ArrayList();
                              boolean var17 = var11.resolveInheritedNodes(QueryOptions.nonContextual())
                                 .stream()
                                 .anyMatch(var0xxx -> var0xxx.hasExpiry() || !var0xxx.getContexts().isEmpty() || var0xxx.getKey().contains("*"));
                              if (var17) {
                                 var9.add(var11.getUsername() + ": zeit-/kontextgebundene oder Wildcard-Rechte");
                              } else {
                                 for (Entry var19 : var11.getCachedData().getPermissionData(QueryOptions.nonContextual()).getPermissionMap().entrySet()) {
                                    String var20 = (String)var19.getKey();
                                    if (!var20.startsWith("group.")
                                       && !var20.startsWith("prefix.")
                                       && !var20.startsWith("suffix.")
                                       && !var20.startsWith("meta.")
                                       && !var20.startsWith("weight.")
                                       && !var20.startsWith("worldguard.region.bypass.")
                                       && !var20.startsWith("tpod.")
                                       && !var20.contains("*")) {
                                       (var19.getValue() ? var15 : var16).add(var20);
                                    }
                                 }

                                 var3.set("grants." + var12, var15);
                                 var3.set("denials." + var12, var16);
                              }
                           }
                        }

                        for (Group var22 : var7.getGroupManager().getLoadedGroups()) {
                           var3.set("lp-audit.groups." + var22.getName(), var22.getNodes().stream().map(Object::toString).toList());
                        }

                        var3.set("lp-audit.unknown-groups", var9);
                        Store.save(var3, var4);
                        Bukkit.getOnlinePlayers().forEach(var0::apply);
                        var1.sendMessage(
                           "§a"
                              + var8x
                              + " Rangzuweisungen übernommen. §eLP-Berechtigungen noch prüfen; LP bleibt vorerst installiert. Nicht zugeordnet: "
                              + var9.size()
                        );
                     }
                  }
               )
         );
   }
}
