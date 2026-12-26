package de.maxzwo.tpodsmp;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogBase.DialogAfterAction;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry.Builder;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogAction.CustomClickAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.kyori.adventure.text.event.ClickCallback.Options;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

final class AdminDialogs106 {
   final SmpCore core;
   final Maintenance state;
   static final String DEFAULT_LINE = "&eBauwelt &8» &a&lJetzt live!";
   final Map<UUID, AdminDialogs106.PendingDelete> pending = new HashMap<>();

   AdminDialogs106(SmpCore var1, Maintenance var2) {
      this.core = var1;
      this.state = var2;
      if (!var2.data.getBoolean("templates-initialized")) {
         var2.data.set("motd-templates.bauwelt.name", "Bauwelt");
         var2.data.set("motd-templates.bauwelt.text", "&eBauwelt &8» &a&lJetzt live!");
         var2.data.set("templates-initialized", true);
         var2.save();
      }
   }

   List<AdminDialogs106.Template> templates() {
      ConfigurationSection var1 = this.state.data.getConfigurationSection("motd-templates");
      ArrayList var2 = new ArrayList();
      if (var1 != null) {
         for (String var4 : var1.getKeys(false)) {
            String var5 = "motd-templates." + var4 + ".";
            String var6 = this.state.data.getString(var5 + "text");
            if (var6 != null) {
               var2.add(new AdminDialogs106.Template(var4, this.state.data.getString(var5 + "name", "Eigene MOTD"), var6));
            }
         }
      }

      return var2;
   }

   String line1() {
      return ProtocolGate.range(this.state.data.getString("motd.1", "&e⭐ &e&lT&b&lP&e&lo&b&lD #FFD700&lNETZWERK &f&o[26.3-26.4.1] &e⭐"));
   }

   String line2() {
      return this.state.data.getString("motd.2", "&eBauwelt &8» &a&lJetzt live!");
   }

   void activate(String var1) {
      validateLine(var1);
      this.state.data.set("motd.2", var1);
      this.state.save();
   }

   static void validateLine(String var0) {
      if (var0 == null || var0.length() > 256 || var0.indexOf(10) >= 0 || var0.indexOf(13) >= 0) {
         throw new IllegalArgumentException("Bitte verwende eine einzelne Zeile mit höchstens 256 Zeichen.");
      }
   }

   String create(String var1, String var2) {
      validateLine(var2);
      if (var1 != null && !var1.isBlank() && var1.length() <= 48 && !var2.isBlank() && var1.indexOf(10) < 0 && var1.indexOf(13) < 0) {
         String var3 = UUID.randomUUID().toString();
         this.state.data.set("motd-templates." + var3 + ".name", var1.trim());
         this.state.data.set("motd-templates." + var3 + ".text", var2);
         this.activate(var2);
         return var3;
      } else {
         throw new IllegalArgumentException("Bitte gib einen Namen und eine zweite Zeile ein.");
      }
   }

   boolean delete(String var1) {
      String var2 = "motd-templates." + var1;
      String var3 = this.state.data.getString(var2 + ".text");
      if (var3 == null) {
         return false;
      }

      this.state.data.set(var2, null);
      if (var3.equals(this.line2())) {
         this.state.data.set("motd.2", this.templates().stream().findFirst().map(AdminDialogs106.Template::text).orElse(""));
      }

      this.state.save();
      return true;
   }

   boolean deleteReady(UUID var1, String var2, long var3) {
      AdminDialogs106.PendingDelete var5 = this.pending.get(var1);
      if (var5 == null || !var5.id().equals(var2) || var3 - var5.time() > 5000000000L) {
         this.pending.put(var1, new AdminDialogs106.PendingDelete(var2, var3));
         return false;
      }

      if (var3 - var5.time() < 750000000L) {
         return false;
      }

      this.pending.remove(var1);
      return true;
   }

   ActionButton button(Player var1, String var2, String var3, int var4, BiConsumer<Player, DialogResponseView> var5) {
      UUID var6 = var1.getUniqueId();
      CustomClickAction var7 = var5 == null ? null : DialogAction.customClick((var3x, var4x) -> {
         if (var4x instanceof Player var5x && var5x.getUniqueId().equals(var6)) {
            Bukkit.getScheduler().runTask(this.core, () -> {
               if (var5x.isOnline() && this.core.ranks.admin(var5x)) {
                  try {
                     var5.accept(var5x, var3x);
                  } catch (IllegalArgumentException var5xx) {
                     SmpCore.msg(var5x, "&c" + var5xx.getMessage());
                  } catch (Exception var6x) {
                     this.core.getLogger().warning("Dialog: " + var6x);
                     SmpCore.msg(var5x, "&cDie Aktion konnte nicht ausgeführt werden.");
                  }
               }
            });
         }
      }, (Options)Options.builder().uses(1).lifetime(Duration.ofMinutes(10L)).build());
      return ActionButton.create(Style.text(var2), var3 == null ? null : Style.text(var3), var4, var7);
   }

   ActionButton blank() {
      return ActionButton.create(Style.text(""), null, 1, null);
   }

   DialogBody body(String var1) {
      return DialogBody.plainMessage(Style.text(var1), 400);
   }

   void show(Player var1, String var2, List<DialogBody> var3, List<DialogInput> var4, List<ActionButton> var5, ActionButton var6, int var7) {
      var1.showDialog(
         Dialog.create(
            var6x -> ((Builder)var6x.empty())
               .base(DialogBase.builder(Style.text(var2)).body(var3).inputs(var4).pause(false).afterAction(DialogAfterAction.NONE).build())
               .type(DialogType.multiAction(var5, var6, var7))
         )
      );
   }

   ActionButton back(Player var1) {
      return this.button(var1, "&cZurück", "&7Zurück zum MOTD-Menü", 244, (var1x, var2) -> this.motd(var1x, 0));
   }

   void motd(Player var1, int var2) {
      if (!this.core.ranks.admin(var1)) {
         SmpCore.no(var1);
      } else if (this.core.bedrock(var1.getUniqueId())) {
         CommandMessages106.usage(var1, "/adminmotd 2 <Text>");
      } else {
         List var3 = this.templates();
         int var4 = Math.max(0, Math.min(var2, Math.max(0, (var3.size() - 1) / 6)));
         ArrayList var5 = new ArrayList();
         var5.add(this.button(var1, "&eVersion ändern", "&7Versionsbereich bearbeiten", 220, (var1x, var2x) -> this.version(var1x)));
         var5.add(this.blank());

         for (AdminDialogs106.Template var7 : var3.subList(var4 * 6, Math.min(var3.size(), var4 * 6 + 6))) {
            var5.add(this.button(var1, "&b" + var7.name(), var7.text(), 220, (var3x, var4x) -> {
               if (!this.state.data.contains("motd-templates." + var7.id() + ".text")) {
                  this.motd(var3x, var4);
               } else {
                  this.activate(this.state.data.getString("motd-templates." + var7.id() + ".text"));
                  SmpCore.msg(var3x, "&8► &aMOTD aktiviert.");
                  this.motd(var3x, var4);
               }
            }));
            var5.add(this.button(var1, "&c\ud83d\uddd1", "&cLöschen", 20, (var3x, var4x) -> {
               if (this.deleteReady(var3x.getUniqueId(), var7.id(), System.nanoTime())) {
                  if (this.delete(var7.id())) {
                     SmpCore.msg(var3x, "&8► &aDie MOTD-Vorlage wurde gelöscht.");
                  }
               } else {
                  SmpCore.msg(var3x, "&cKlicke erneut zum Löschen.");
               }

               this.motd(var3x, var4);
            }));
         }

         if (var4 > 0) {
            var5.add(this.button(var1, "&7Vorherige Seite", "&7Zurückblättern", 220, (var2x, var3x) -> this.motd(var2x, var4 - 1)));
            var5.add(this.button(var1, "&7◀", null, 20, (var2x, var3x) -> this.motd(var2x, var4 - 1)));
         }

         if ((var4 + 1) * 6 < var3.size()) {
            var5.add(this.button(var1, "&7Nächste Seite", "&7Weitere Vorlagen", 220, (var2x, var3x) -> this.motd(var2x, var4 + 1)));
            var5.add(this.button(var1, "&7▶", null, 20, (var2x, var3x) -> this.motd(var2x, var4 + 1)));
         }

         var5.add(this.button(var1, "&aNeue MOTD erstellen", "&7Eigene zweite Zeile schreiben und speichern", 220, (var1x, var2x) -> this.editor(var1x)));
         var5.add(this.blank());
         this.show(
            var1,
            "&e&lMOTD Verwalten",
            List.of(this.body("&7Feste erste Zeile:\n" + this.line1()), this.body("&7Aktuelle zweite Zeile:\n" + this.line2())),
            List.of(),
            var5,
            this.button(var1, "&cSchließen", "&7Menü schließen", 244, (var1x, var2x) -> {
               this.pending.remove(var1x.getUniqueId());
               var1x.closeDialog();
            }),
            2
         );
      }
   }

   void editor(Player var1) {
      TextDialogInput var2 = DialogInput.text("name", 300, Style.text("&eName"), true, "", 48, null);
      TextDialogInput var3 = DialogInput.text("text", 300, Style.text("&eZweite Zeile"), true, "", 256, null);
      this.show(
         var1,
         "&6&lNeue MOTD erstellen",
         List.of(this.body("&7Feste erste Zeile:\n" + this.line1()), this.body("&7Schreibe deine zweite Zeile.\n&7Farbcodes und Hexfarben werden unterstützt.")),
         List.of(var2, var3),
         List.of(this.button(var1, "&aSpeichern und aktivieren", null, 300, (var1x, var2x) -> {
            this.create(var2x.getText("name"), var2x.getText("text"));
            SmpCore.msg(var1x, "&8► &aMOTD gespeichert und aktiviert.");
            this.motd(var1x, 0);
         })),
         this.back(var1),
         1
      );
   }

   void version(Player var1) {
      TextDialogInput var2 = DialogInput.text("version", 300, Style.text("&eVersion"), true, "26.3-26.4.1", 48, null);
      this.show(
         var1,
         "&6&lVersion ändern",
         List.of(this.body("&7Zugelassener Java-Versionsbereich: &f26.3-26.4.1")),
         List.of(var2),
         List.of(this.button(var1, "&aSpeichern", "&7Der zugelassene Bereich bleibt unverändert.", 300, (var1x, var2x) -> {
            if (!"26.3-26.4.1".equals(var2x.getText("version"))) {
               SmpCore.msg(var1x, "&cNur 26.3-26.4.1 ist zugelassen.");
               this.version(var1x);
            } else {
               this.state.data.set("motd.1", "&e⭐ &e&lT&b&lP&e&lo&b&lD #FFD700&lNETZWERK &f&o[26.3-26.4.1] &e⭐");
               this.state.save();
               this.motd(var1x, 0);
            }
         })),
         this.back(var1),
         1
      );
   }

   void rank(Player var1, OfflinePlayer var2) {
      if (!this.core.ranks.admin(var1)) {
         SmpCore.no(var1);
      } else {
         int var3 = this.core.ranks.rank(var1);
         int var4 = this.core.ranks.rank(var2.getUniqueId());
         if (var4 >= var3) {
            SmpCore.msg(var1, "&cDiesen Rang darfst du nicht ändern.");
         } else if (this.core.bedrock(var1.getUniqueId())) {
            CommandMessages106.usage(var1, "/adminrang " + var2.getName() + " <Rang>");
         } else {
            ArrayList var5 = new ArrayList();

            for (int var6 = 0; var6 < Ranks.NAMES.size(); var6++) {
               int var7 = var6;
               String var8 = Ranks.NAMES.get(var6);
               if (var6 == var4) {
                  var5.add(this.button(var1, "&c&m" + var8, "&7Aktueller Rang", 150, null));
               } else if (var6 >= var3) {
                  var5.add(this.button(var1, "&7&m" + var8, "&cDiesen Rang darfst du nicht vergeben.", 150, null));
               } else {
                  var5.add(this.button(var1, this.core.ranks.label(var6), "&7&oDen Rang " + var8 + " setzen", 150, (var3x, var4x) -> {
                     this.core.ranks.assign(var3x, var2.getUniqueId().toString(), Ranks.IDS.get(var7));
                     var3x.closeDialog();
                  }));
               }
            }

            this.show(
               var1,
               "&7Rang von " + Ranks.COLORS[var4] + var2.getName() + " &7ändern",
               List.of(this.body("&7Aktueller Rang: " + this.core.ranks.label(var4))),
               List.of(),
               var5,
               this.button(var1, "&cSchließen", "&7Menü schließen", 150, (var0, var1x) -> var0.closeDialog()),
               3
            );
         }
      }
   }

   record PendingDelete(String id, long time) {
   }

   record Template(String id, String name, String text) {
   }
}
