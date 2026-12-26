package de.maxzwo.tpodsmp;

import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;

final class OwnerInventory43 implements Listener {
    private final SmpCore core;
    OwnerInventory43(SmpCore core){ this.core=core; }

    private static final class View implements InventoryHolder {
        final Player target;
        final Inventory inv;
        View(Player target){
            this.target=target;
            inv=Bukkit.createInventory(this,45,Style.text("&8Inventar von "+target.getName()));
            for(int i=41;i<45;i++)inv.setItem(i,CreativeAxe39.filler());
            refresh();
        }
        public Inventory getInventory(){return inv;}
        void refresh(){
            for(int i=0;i<41;i++){
                ItemStack live=target.getInventory().getItem(i);
                if(!Objects.equals(live,inv.getItem(i)))inv.setItem(i,copy(live));
            }
        }
    }

    static boolean open(SmpCore core,Player owner,String name){
        if(core.ranks.rank(owner)!=Ranks.INHABER)return SmpCore.no(owner);
        Player target=Bukkit.getPlayerExact(name);
        if(target==null||!owner.canSee(target)){SmpCore.msg(owner,"&cDieser Spieler ist nicht online.");return true;}
        if(target.equals(owner)){SmpCore.msg(owner,"&cÖffne dein eigenes Inventar mit der Inventartaste.");return true;}
        View view=new View(target);
        owner.openInventory(view.inv);
        new org.bukkit.scheduler.BukkitRunnable(){
            public void run(){
                if(!owner.isOnline()||owner.getOpenInventory().getTopInventory().getHolder()!=view){cancel();return;}
                if(!target.isOnline()||core.ranks.rank(owner)!=Ranks.INHABER){owner.closeInventory();cancel();return;}
                view.refresh();
            }
        }.runTaskTimer(core,1,3);
        return true;
    }
    static boolean empty(ItemStack i){return i==null||i.getType().isAir()||i.getAmount()<1;}
    static ItemStack copy(ItemStack i){return empty(i)?null:i.clone();}
    static ItemStack amount(ItemStack i,int n){if(n<1)return null;ItemStack result=i.clone();result.setAmount(n);return result;}
    static ItemStack transfer(ItemStack stack,Player dest){
        return dest.getInventory().addItem(stack.clone()).get(0);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof View v)||!(e.getWhoClicked() instanceof Player p))return;
        if(!v.target.isOnline()||core.ranks.rank(p)!=Ranks.INHABER){e.setCancelled(true);return;}
        if(e.getAction()==InventoryAction.COLLECT_TO_CURSOR){e.setCancelled(true);return;}
        if(e.getClickedInventory()==null)return;
        if(e.getRawSlot()>=45){
            if(e.getAction()!=InventoryAction.MOVE_TO_OTHER_INVENTORY)return;
            e.setCancelled(true);
            if(!empty(e.getCurrentItem()))e.setCurrentItem(transfer(e.getCurrentItem(),v.target));
        }else{
            e.setCancelled(true);
            int i=e.getRawSlot();
            if(i<0||i>=41)return;
            PlayerInventory inv=v.target.getInventory();
            ItemStack live=copy(inv.getItem(i)), hand=copy(p.getItemOnCursor());
            if(!Objects.equals(live,copy(e.getCurrentItem()))){v.refresh();return;}
            if(e.isShiftClick()){
                if(live!=null)inv.setItem(i,transfer(live,p));
            }else if(e.getClick()==ClickType.LEFT||e.getClick()==ClickType.RIGHT){
                boolean right=e.getClick()==ClickType.RIGHT;
                if(hand==null){
                    if(live==null)return;
                    int count=right?(live.getAmount()+1)/2:live.getAmount();
                    inv.setItem(i,amount(live,live.getAmount()-count));
                    p.setItemOnCursor(amount(live,count));
                }else if(live==null||live.isSimilar(hand)){
                    int have=live==null?0:live.getAmount();
                    int count=Math.min(right?1:hand.getAmount(),hand.getMaxStackSize()-have);
                    if(count<=0)return;
                    inv.setItem(i,amount(hand,have+count));
                    p.setItemOnCursor(amount(hand,hand.getAmount()-count));
                }else{
                    inv.setItem(i,hand);
                    p.setItemOnCursor(live);
                }
            }
        }
        v.refresh();
        v.target.updateInventory();
    }
    @EventHandler public void drag(InventoryDragEvent e){
        if(e.getView().getTopInventory().getHolder() instanceof View&&e.getRawSlots().stream().anyMatch(i->i<45))e.setCancelled(true);
    }
    @EventHandler public void change(PlayerChangedWorldEvent e){closeViews(e.getPlayer());}
    @EventHandler public void quit(PlayerQuitEvent e){closeViews(e.getPlayer());}
    void closeViews(Player who){
        for(Player p:Bukkit.getOnlinePlayers())if(p.getOpenInventory().getTopInventory().getHolder() instanceof View v&&(who==p||v.target==who))p.closeInventory();
    }
}
