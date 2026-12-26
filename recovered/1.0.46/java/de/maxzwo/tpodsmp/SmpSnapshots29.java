package de.maxzwo.tpodsmp;

import de.maxzwo.tpodcore.WorldPaths574;
import de.maxzwo.tpodcore.WorldSnapshotStore458;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

final class SmpSnapshots29 {
   final SmpCore core;
   final Path root;
   final Path settings;
   final Path store;
   final Properties config;

   SmpSnapshots29(SmpCore c) throws IOException {
      this.core = c;
      this.root = Bukkit.getWorldContainer().toPath().toRealPath();
      this.store = c.dir().toAbsolutePath().normalize().resolve("world-reset");
      this.settings = this.store.resolve("settings.properties");
      this.config = WorldSnapshotStore458.properties(this.settings);
   }

   String name(String key) {
      return this.core.getConfig().getString("worlds." + key, key.equals("lobby") ? "Lobby" : "pvp");
   }

   Path resolve(String key) throws IOException {
      return WorldPaths574.resolve(this.root, this.name(key));
   }

   Path snapshot(String key, Path world) {
      return this.store.resolve("snapshots").resolve(key + (WorldPaths574.dimension(world) ? ".paper26" : ""));
   }

   boolean enabled(String k) {
      return Boolean.parseBoolean(this.config.getProperty(k + ".enabled", "true"));
   }

   boolean capture(String k) {
      return Boolean.parseBoolean(this.config.getProperty(k + ".save", "false"));
   }

   void beforeWorlds() throws IOException {
      Properties server = WorldSnapshotStore458.properties(this.root.resolve("server.properties"));
      Path base = this.root.resolve(server.getProperty("level-name", "world")).normalize();

      for (String key : List.of("lobby", "pvp")) {
         Path w = this.resolve(key);
         if (w == null) {
            this.core.getLogger().info("Weltvorlage " + this.name(key) + ": Welt fehlt noch; wird beim nächsten vollständigen Start geprüft.");
         } else if (!w.equals(base)
            && !w.equals(base.resolve("dimensions/minecraft/overworld"))
            && !w.equals(base.resolve("dimensions/minecraft/the_nether"))
            && !w.equals(base.resolve("dimensions/minecraft/the_end"))) {
            if (Bukkit.getWorlds().stream().anyMatch(x -> x.getWorldFolder().toPath().toAbsolutePath().normalize().equals(w))) {
               throw new IOException("Welt bereits geladen: " + w);
            }

            WorldSnapshotStore458.recoverIfNeeded(w);
            Path s = this.snapshot(key, w);
            WorldSnapshotStore458.recoverSnapshot(s);
            if (this.enabled(key) || this.capture(key)) {
               if (Files.exists(s) && !WorldSnapshotStore458.exists(s)) {
                  throw new IOException("Unvollständige Weltvorlage: " + s);
               }

               if (!this.capture(key) && WorldSnapshotStore458.exists(s)) {
                  WorldSnapshotStore458.restore(w, s);
                  this.core.getLogger().info("Weltvorlage " + this.name(key) + " wiederhergestellt.");
               } else {
                  WorldSnapshotStore458.capture(w, s);
                  this.config.setProperty(key + ".save", "false");
                  this.config.setProperty(key + ".saved-at", Instant.now().toString());
                  WorldSnapshotStore458.properties(this.settings, this.config);
                  this.core.getLogger().info("Weltvorlage " + this.name(key) + " gespeichert: " + s);
               }
            }
         } else {
            this.core.getLogger().warning("Weltvorlage " + this.name(key) + " übersprungen (Hauptwelt / Survival-Speicher).");
         }
      }
   }

   boolean command(CommandSender s, String[] a) throws IOException {
      if (!this.core.ranks.admin(s)) {
         return SmpCore.no(s);
      }

      if (a.length != 0 && (a.length != 1 || !a[0].equalsIgnoreCase("status"))) {
         if (a.length == 2 && Set.of("speichern", "aktivieren", "deaktivieren", "abbrechen").contains(a[0].toLowerCase(Locale.ROOT))) {
            List<String> keys = new ArrayList<>();

            for (String k : List.of("lobby", "pvp")) {
               if (a[1].equalsIgnoreCase("alle")
                  || a[1].equalsIgnoreCase(k)
                  || a[1].equalsIgnoreCase(this.name(k))
                  || k.equals("lobby") && a[1].equalsIgnoreCase("spawn")) {
                  keys.add(k);
               }
            }

            if (keys.isEmpty()) {
               SmpCore.msg(s, "&cNur Spawn und PvP können gespeichert werden.");
               return true;
            }

            for (String k : keys) {
               switch (a[0].toLowerCase(Locale.ROOT)) {
                  case "speichern":
                     this.config.setProperty(k + ".save", "true");
                     break;
                  case "abbrechen":
                     this.config.setProperty(k + ".save", "false");
                     break;
                  case "aktivieren":
                     this.config.setProperty(k + ".enabled", "true");
                     break;
                  case "deaktivieren":
                     this.config.setProperty(k + ".enabled", "false");
               }
            }

            WorldSnapshotStore458.properties(this.settings, this.config);
            SmpCore.msg(s, "&aWeltvorlagen-Einstellung gespeichert. Wirksam beim nächsten vollständigen Neustart.");
            return true;
         } else {
            SmpCore.msg(s, "&c/adminweltreset status|speichern|aktivieren|deaktivieren|abbrechen Lobby|pvp|alle");
            return true;
         }
      } else {
         for (String k : List.of("lobby", "pvp")) {
            SmpCore.msg(
               s,
               "&e"
                  + this.name(k)
                  + " &8» "
                  + (this.enabled(k) ? "&aAktiv" : "&cDeaktiviert")
                  + " &7| "
                  + (this.capture(k) ? "Speicherung vorgemerkt" : this.config.getProperty(k + ".saved-at", "noch keine Vorlage"))
            );
         }

         SmpCore.msg(s, "&7/adminweltreset speichern|aktivieren|deaktivieren|abbrechen Lobby|pvp|alle");
         return true;
      }
   }

   List<String> tabs(String[] a) {
      return a.length == 1
         ? List.of("status", "speichern", "aktivieren", "deaktivieren", "abbrechen")
         : (a.length == 2 ? List.of("Lobby", "pvp", "alle") : List.of());
   }
}
