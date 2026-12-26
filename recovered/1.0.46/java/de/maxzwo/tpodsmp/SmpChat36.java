package de.maxzwo.tpodsmp;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

final class SmpChat36 {
   static final String NOTICE = "&e&oDer Chat wurde geleert.";

   static int lines(SmpCore core) {
      return Math.max(250, Math.min(1000, core.getConfig().getInt("moderation.chatclear-lines", 250)));
   }

   static boolean clear(SmpCore core, CommandSender sender, String[] args) {
      if (core.ranks.rank(sender) < 5) {
         return SmpCore.no(sender);
      }

      if (args.length != 0) {
         CommandMessages106.usage(sender, "/chatclear");
         return true;
      }

      List<Player> recipients = List.copyOf(Bukkit.getOnlinePlayers());
      net.kyori.adventure.text.Component blank = net.kyori.adventure.text.Component.text(" ");
      int lines = lines(core);

      for (Player p : recipients) {
         for (int i = 0; i < lines; i++) {
            p.sendMessage(blank);
         }
      }

      Bukkit.getScheduler().runTask(core, () -> {
         for (Player px : recipients) {
            if (px.isOnline()) {
               SmpCore.msg(px, "&e&oDer Chat wurde geleert.");
            }
         }
      });
      if (!(sender instanceof Player)) {
         SmpCore.msg(sender, "&e&oDer Chat wurde geleert.");
      }

      return true;
   }

   static Component upright(Component c) {
      MutableComponent out = c.plainCopy().setStyle(c.getStyle().withItalic(false));

      for (Component sibling : c.getSiblings()) {
         out.append(upright(sibling));
      }

      if (c.getContents() instanceof TranslatableContents t) {
         Object[] args = (Object[])t.getArgs().clone();

         for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof Component n) {
               args[i] = upright(n);
            }
         }

         out = Component.translatableWithFallback(t.getKey(), t.getFallback(), args).setStyle(c.getStyle().withItalic(false));

         for (Component sibling : c.getSiblings()) {
            out.append(upright(sibling));
         }
      }

      return out;
   }

   static Component straightFeedback(Component c) {
      MutableComponent rebuilt = null;
      if (c.getContents() instanceof TranslatableContents t) {
         Object[] args = (Object[])t.getArgs().clone();
         boolean changed = false;

         for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof Component n) {
               Component next = i == 0
                     && Set.of(
                           "chat.type.admin",
                           "chat.type.text",
                           "chat.type.announcement",
                           "commands.message.display.incoming",
                           "commands.message.display.outgoing"
                        )
                        .contains(t.getKey())
                  ? upright(n)
                  : straightFeedback(n);
               if (next != n) {
                  args[i] = next;
                  changed = true;
               }
            }
         }

         if (changed) {
            rebuilt = Component.translatableWithFallback(t.getKey(), t.getFallback(), args).setStyle(c.getStyle());
         }
      }

      List<Component> siblings = c.getSiblings();
      List<Component> updated = new ArrayList<>(siblings.size());
      boolean changed = false;

      for (Component child : siblings) {
         Component next = straightFeedback(child);
         updated.add(next);
         changed |= next != child;
      }

      if (rebuilt == null && !changed) {
         return c;
      }

      if (rebuilt == null) {
         rebuilt = c.plainCopy().setStyle(c.getStyle());
      }

      for (Component child : updated) {
         rebuilt.append(child);
      }

      return rebuilt;
   }
}
