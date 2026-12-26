package de.maxzwo.tpodsmp;
import java.util.*;
import java.util.concurrent.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import io.papermc.paper.adventure.PaperAdventure;
import io.netty.channel.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
final class SmpPresentation35 implements Listener {
 static final String HANDLER="tpod_smp_display35";
 static final Map<UUID,Names> names=new ConcurrentHashMap<>();
 record Names(net.minecraft.network.chat.Component plain,net.minecraft.network.chat.Component packed){}
 final SmpCore core;
 final Map<UUID,Filter> filters=new HashMap<>();
 final Map<UUID,Channel> channels=new HashMap<>();
 boolean glyphs;
 SmpPresentation35(SmpCore c){core=c;Bukkit.getPluginManager().registerEvents(this,c);for(Player p:Bukkit.getOnlinePlayers())install(p);}
 static String normalizeHex(String s){return s.replaceAll("(?i)&x&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])","&#$1$2$3$4$5$6");}
 static Component straight(Component c){return c.decoration(TextDecoration.ITALIC,false).children(c.children().stream().map(SmpPresentation35::straight).toList());}
 static boolean stablePack(Ranks ranks){
  var c=ranks.core;var p=c.getServer().getServerResourcePack();
  if(p!=null&&!p.getUrl().isBlank()&&PackVersion.SHA1.equalsIgnoreCase(p.getHash()))return true;
  if(!c.getConfig().getString("resource-pack.url","").isBlank()&&PackVersion.SHA1.equalsIgnoreCase(c.getConfig().getString("resource-pack.sha1","")))return true;
  if(c.presentation35!=null){if(!c.presentation35.glyphs&&Bukkit.getOnlinePlayers().stream().anyMatch(c::javaPack))c.presentation35.glyphs=true;return c.presentation35.glyphs;}
  return Bukkit.getOnlinePlayers().stream().anyMatch(c::javaPack);
 }
 static String mode(SmpCore c,Player p,boolean pack){return c.vanish!=null&&c.vanish.active(p)?(pack?" &f\uE326":" &8&lVANISH"):c.stream!=null&&c.stream.active(p)?(pack?" &f\uE327":" &sSTREAMING"):"";}
 static Component name(Ranks r,Player p,boolean pack){return Component.empty().append(straight(Style.text(r.badge(p,pack)+" &f"+p.getName()+mode(r.core,p,pack))));}
 static void refresh(Ranks r,Player p){
  SmpCore c=r.core;boolean shared=stablePack(r);
  String badge=r.badge(p,shared);
  if(c.nameTags!=null)c.nameTags.update(p,badge);
  Component plain=name(r,p,false),packed=name(r,p,true);
  names.put(p.getUniqueId(),new Names(PaperAdventure.asVanilla(plain),PaperAdventure.asVanilla(packed)));
  if(Bukkit.getPluginManager().isPluginEnabled("TAB")&&!c.getConfig().getBoolean("tab.native",false)&&c.tab(p,badge))return;
  Component desired=shared?packed:plain;
  if(!desired.equals(p.playerListName()))p.playerListName(desired);
  if(p.getPlayerListOrder()!=r.rank(p)+1)p.setPlayerListOrder(r.rank(p)+1);
  p.sendPlayerListHeaderAndFooter(Style.text(Presentation105.header(c,p)),Style.text(Presentation105.footer(c,p)));
 }
 static boolean advancement(net.minecraft.network.chat.Component c){
  if(c.getContents() instanceof TranslatableContents t){
   String key=t.getKey();
   if(key.startsWith("commands.advancement.")||key.startsWith("chat.type.advancement."))return true;
   for(Object arg:t.getArgs())if(arg instanceof net.minecraft.network.chat.Component n&&advancement(n))return true;
  }
  for(var sibling:c.getSiblings())if(advancement(sibling))return true;
  return false;
 }
 static final class Filter extends ChannelDuplexHandler {
  volatile boolean packed;
  @Override public void write(ChannelHandlerContext ctx,Object msg,ChannelPromise promise)throws Exception{
   if(msg instanceof ClientboundSystemChatPacket packet){
    if(advancement(packet.content())){promise.trySuccess();return;}
    var content=SmpChat36.straightFeedback(packet.content());
    if(content!=packet.content())msg=new ClientboundSystemChatPacket(content,packet.overlay());
   }
   if(msg instanceof ClientboundPlayerInfoUpdatePacket packet&&packet.actions().contains(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME)){
    var entries=new ArrayList<ClientboundPlayerInfoUpdatePacket.Entry>(packet.entries().size());boolean changed=false;
    for(var e:packet.entries()){
     Names n=names.get(e.profileId());
     if(n==null){entries.add(e);continue;}
     var display=packed?n.packed():n.plain();
     entries.add(new ClientboundPlayerInfoUpdatePacket.Entry(e.profileId(),e.profile(),e.listed(),e.latency(),e.gameMode(),display,e.showHat(),e.listOrder(),e.chatSession()));changed=true;
    }
    if(changed)msg=new ClientboundPlayerInfoUpdatePacket(packet.actions(),entries);
   }
   super.write(ctx,msg,promise);
  }
 }
 void install(Player p){
  if(!(p instanceof CraftPlayer cp)||filters.containsKey(p.getUniqueId()))return;
  Channel ch=cp.getHandle().connection.connection.channel;if(ch==null)return;
  Filter f=new Filter();f.packed=core.javaPack(p);UUID id=p.getUniqueId();filters.put(id,f);channels.put(id,ch);
  ch.eventLoop().execute(()->{if(ch.isActive()&&ch.pipeline().get(HANDLER)==null&&ch.pipeline().get("packet_handler")!=null)ch.pipeline().addBefore("packet_handler",HANDLER,f);});
 }
 void update(Player p){
  Filter f=filters.get(p.getUniqueId());if(f!=null)f.packed=core.javaPack(p);
  for(Player member:Bukkit.getOnlinePlayers())core.ranks.refresh(member);
  if(p instanceof CraftPlayer cp){
   var players=Bukkit.getOnlinePlayers().stream().filter(member->p.canSee(member)).filter(CraftPlayer.class::isInstance).map(CraftPlayer.class::cast).map(CraftPlayer::getHandle).toList();
   if(!players.isEmpty())cp.getHandle().connection.send(new ClientboundPlayerInfoUpdatePacket(EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME),players));
  }
  if(core.pvp!=null)core.pvp.nextLeaderboardRefresh=0;
 }
 @EventHandler(priority=EventPriority.LOWEST) public void join(PlayerJoinEvent e){install(e.getPlayer());core.sendPack(e.getPlayer());Bukkit.getScheduler().runTask(core,()->{if(e.getPlayer().isOnline())update(e.getPlayer());});}
 @EventHandler(priority=EventPriority.MONITOR) public void quit(PlayerQuitEvent e){remove(e.getPlayer().getUniqueId());names.remove(e.getPlayer().getUniqueId());}
 void remove(UUID id){filters.remove(id);Channel ch=channels.remove(id);if(ch!=null)ch.eventLoop().execute(()->{if(ch.pipeline().get(HANDLER)!=null)ch.pipeline().remove(HANDLER);});}
 void close(){for(UUID id:List.copyOf(filters.keySet()))remove(id);names.clear();}
}
