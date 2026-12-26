package de.maxzwo.tpodsmp;
import java.util.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.*;
import org.bukkit.configuration.file.YamlConfiguration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
final class ChatColors40 {
 static final class Holder implements InventoryHolder {Inventory inv;public Inventory getInventory(){return inv;}}
 static final YamlConfiguration CFG=load();
 static YamlConfiguration load(){try(var in=ChatColors40.class.getResourceAsStream("/chatcolors40.yml")){return YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(in,StandardCharsets.UTF_8));}catch(Exception e){return new YamlConfiguration();}}
 static final String[] keys={"black","dark_blue","dark_green","dark_aqua","dark_red","dark_purple","gold","gray","dark_gray","blue","green","aqua","red","light_purple","yellow","white","l","m","n","o","r","g","h","i","j","p","q"};
 static final String[] names={"Schwarz","Dunkelblau","Dunkelgrün","Türkis","Dunkelrot","Magenta","Gold","Hellgrau","Grau","Blau","Grün","Aqua","Rot","Pink","Gelb","Weiß","Fett","Durchgestrichen","Unterstrichen","Kursiv","Reset","Hellblau","Hellgrün","Violett","Beige","Braun","Orange"};
 static void open(Player p){
  Holder h=new Holder();h.inv=Bukkit.createInventory(h,54,Component.text("     ").append(BuildTools121.gradient("Mögliche Chatfarben",0xFF2B2B,0xFFD400,0x00FF9A,0x0062FF,0xFF00A8)));
  for(int i=0;i<54;i++)h.inv.setItem(i,CreativeAxe39.filler());
  for(int i=36;i<=44;i++)h.inv.setItem(i,CreativeAxe39.item(Material.PURPLE_STAINED_GLASS_PANE," "));
  h.inv.setItem(4,CreativeAxe39.item(Material.CREEPER_BANNER_PATTERN,"&2Minecraft Farben"));h.inv.setItem(40,CreativeAxe39.item(Material.NETHER_STAR,"&eTPoD Farben"));
  for(int i=0;i<keys.length;i++){
   char code=i<16?Integer.toHexString(i).charAt(0):keys[i].charAt(0);
   String base="befehle-regeln.chatcolors.items."+keys[i]+".";
   int slot=CFG.getInt(base+"slot",i<16?9+i:i<21?27+i-16:45+i-21);
   String fmt="&"+code;String title=i<16?fmt+"&l"+names[i]:i<21?"&f"+fmt+names[i]:fmt+"&l"+names[i];
   ItemStack head=CreativeAxe39.item(Material.PLAYER_HEAD,title);
   // Show the ampersand literally rather than passing it through the legacy parser.
   SkullMeta m=(SkullMeta)head.getItemMeta();
   m.lore(List.of(Style.text("&8▸ &7Code: &f").append(Component.text("&"+code,net.kyori.adventure.text.format.NamedTextColor.WHITE)).decoration(TextDecoration.ITALIC,false),Style.text("&8▸ &7Beispiel: "+fmt+"Einen wunderschönen Tag!").decoration(TextDecoration.ITALIC,false)));
   String encoded=CFG.getString(base+"head-value","");
   try{
    if(encoded.isEmpty())throw new IllegalArgumentException();
    var json=com.google.gson.JsonParser.parseString(new String(Base64.getDecoder().decode(encoded),StandardCharsets.UTF_8)).getAsJsonObject();
    String url=json.getAsJsonObject("textures").getAsJsonObject("SKIN").get("url").getAsString();
    var profile=Bukkit.createPlayerProfile(UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8)));
    var textures=profile.getTextures();textures.setSkin(URI.create(url.replace("http://","https://")).toURL());profile.setTextures(textures);m.setOwnerProfile(profile);
   }catch(Exception ex){if(i<16||i>=21)m.setItemModel(NamespacedKey.minecraft("tpod/home_colors/"+code));}
   head.setItemMeta(m);h.inv.setItem(slot,head);
  }
  p.openInventory(h.inv);
 }
}
