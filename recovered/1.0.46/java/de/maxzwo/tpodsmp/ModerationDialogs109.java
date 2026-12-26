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
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.event.ClickCallback.Options;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

final class ModerationDialogs109 {
   final SmpCore core;

   ModerationDialogs109(SmpCore var1) {
      this.core = var1;
   }

   ActionButton button(Player var1, String var2, int var3, int var4, BiConsumer<Player, DialogResponseView> var5) {
      UUID var6 = var1.getUniqueId();
      CustomClickAction var7 = var5 == null ? null : DialogAction.customClick((var4x, var5x) -> {
         if (var5x instanceof Player var6x && var6x.getUniqueId().equals(var6)) {
            Bukkit.getScheduler().runTask(this.core, () -> {
               if (var6x.isOnline() && this.core.ranks.rank(var6x) >= var4) {
                  try {
                     var5.accept(var6x, var4x);
                  } catch (IllegalArgumentException | IllegalStateException var6xx) {
                     SmpCore.msg(var6x, "&c" + var6xx.getMessage());
                  } catch (Exception var7x) {
                     this.core.getLogger().log(Level.WARNING, "Moderationsdialog", var7x);
                     SmpCore.msg(var6x, "&cDie Aktion konnte nicht gespeichert werden. Bitte versuche es erneut.");
                  }
               }
            });
         }
      }, (Options)Options.builder().uses(1).lifetime(Duration.ofMinutes(15L)).build());
      return ActionButton.create(Style.text(var2), null, var3, var7);
   }

   ActionButton button(Player var1, String var2, int var3, BiConsumer<Player, DialogResponseView> var4) {
      return this.button(var1, var2, 240, var3, var4);
   }

   ActionButton close(Player var1) {
      return this.button(var1, "Schließen", 180, 0, null);
   }

   DialogBody body(String var1) {
      return DialogBody.plainMessage(Style.text(var1), 500);
   }

   DialogBody link(String var1, String var2, String var3) {
      return DialogBody.plainMessage(Style.text(var1).clickEvent(ClickEvent.runCommand(var3)).hoverEvent(HoverEvent.showText(Style.text(var2))), 500);
   }

   void show(Player var1, String var2, List<DialogBody> var3, List<DialogInput> var4, List<ActionButton> var5, ActionButton var6) {
      this.showType(
         var1, var2, var3, var4, (DialogType)(var5.isEmpty() ? DialogType.notice(var6) : DialogType.multiAction(var5, var6, var5.size() > 1 ? 2 : 1)), true
      );
   }

   void footer(Player var1, String var2, List<DialogBody> var3, List<DialogInput> var4, ActionButton var5, ActionButton var6) {
      this.showType(var1, var2, var3, var4, DialogType.confirmation(var5, var6), false);
   }

   void showType(Player var1, String var2, List<DialogBody> var3, List<DialogInput> var4, DialogType var5, boolean var6) {
      var1.showDialog(
         Dialog.create(
            var5x -> ((Builder)var5x.empty()).base(DialogBase.create(Style.text(var2), null, var6, false, DialogAfterAction.CLOSE, var3, var4)).type(var5)
         )
      );
   }

   String colored(UUID var1, String var2) {
      return Ranks.COLORS[this.core.ranks.rank(var1)] + var2;
   }

   static String clean(String var0, int var1) {
      if (var0 == null) {
         return "";
      }

      var0 = var0.replaceAll("(?i)(?:[&§]?[#][0-9a-f]{6}|[&§][0-9a-z])", "").replaceAll("[\\p{Cc}\\p{Cf}]", " ").trim();
      return var0.length() > var1 ? var0.substring(0, var1) : var0;
   }
}
