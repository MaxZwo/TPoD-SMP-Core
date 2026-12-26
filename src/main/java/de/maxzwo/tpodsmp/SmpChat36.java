package de.maxzwo.tpodsmp;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
final class SmpChat36 {
 static final String NOTICE="&e&oDer Chat wurde geleert.";
 // One packet per blank line avoids a client trimming a giant multi-line component.
 static int lines(SmpCore core){return Math.max(250,Math.min(1000,core.getConfig().getInt("moderation.chatclear-lines",250)));}
 static boolean clear(SmpCore core,CommandSender sender,String[] args){
  if(core.ranks.rank(sender)<Ranks.SUPPORTER)return SmpCore.no(sender);
  if(args.length!=0){CommandMessages106.usage(sender,"/chatclear");return true;}
  List<Player> recipients=List.copyOf(Bukkit.getOnlinePlayers());
  Component blank=Component.text(" ");
  int lines=lines(core);
  for(Player p:recipients)for(int i=0;i<lines;i++)p.sendMessage(blank);
  Bukkit.getScheduler().runTask(core,()->{for(Player p:recipients)if(p.isOnline())SmpCore.msg(p,NOTICE);});
  if(!(sender instanceof Player))SmpCore.msg(sender,NOTICE);
  return true;
 }
 static net.minecraft.network.chat.Component upright(net.minecraft.network.chat.Component c){
  MutableComponent out=c.plainCopy().setStyle(c.getStyle().withItalic(false));
  for(var sibling:c.getSiblings())out.append(upright(sibling));
  if(c.getContents() instanceof TranslatableContents t){
   Object[] args=t.getArgs().clone();
   for(int i=0;i<args.length;i++)if(args[i] instanceof net.minecraft.network.chat.Component n)args[i]=upright(n);
   out=net.minecraft.network.chat.Component.translatableWithFallback(t.getKey(),t.getFallback(),args).setStyle(c.getStyle().withItalic(false));
   for(var sibling:c.getSiblings())out.append(upright(sibling));
  }
  return out;
 }
 // Only sender names in vanilla feedback are made non-italic; message decoration is retained.
 static net.minecraft.network.chat.Component straightFeedback(net.minecraft.network.chat.Component c){
  MutableComponent rebuilt=null;
  if(c.getContents() instanceof TranslatableContents t){
   Object[] args=t.getArgs().clone();boolean changed=false;
   for(int i=0;i<args.length;i++)if(args[i] instanceof net.minecraft.network.chat.Component n){
    var next=i==0&&Set.of("chat.type.admin","chat.type.text","chat.type.announcement","commands.message.display.incoming","commands.message.display.outgoing").contains(t.getKey())?upright(n):straightFeedback(n);
    if(next!=n){args[i]=next;changed=true;}
   }
   if(changed)rebuilt=net.minecraft.network.chat.Component.translatableWithFallback(t.getKey(),t.getFallback(),args).setStyle(c.getStyle());
  }
  List<net.minecraft.network.chat.Component> siblings=c.getSiblings();
  List<net.minecraft.network.chat.Component> updated=new ArrayList<>(siblings.size());
  boolean changed=false;for(var child:siblings){var next=straightFeedback(child);updated.add(next);changed|=next!=child;}
  if(rebuilt==null&&!changed)return c;
  if(rebuilt==null)rebuilt=c.plainCopy().setStyle(c.getStyle());
  for(var child:updated)rebuilt.append(child);
  return rebuilt;
 }
}
