package de.maxzwo.tpodsmp;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team.OptionStatus;

final class SmpModeLabels34$Label {
   final Player subject;
   final TextDisplay display;
   final Map<Scoreboard, OptionStatus> teams = new WeakHashMap<>();
   final Map<UUID, Integer> mounted = new HashMap<>();
   final Set<UUID> visible = new HashSet<>();
   boolean tabHiddenByUs;
   boolean tabHidden;
   String last = "";

   SmpModeLabels34$Label(Player var1, TextDisplay var2) {
      this.subject = var1;
      this.display = var2;
   }
}
