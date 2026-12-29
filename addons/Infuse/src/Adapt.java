import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.io.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public class Adapt implements Opcodes {
    static String scope="integration/Scope";
    static MethodInsnNode call(String name,String desc){return new MethodInsnNode(INVOKESTATIC,scope,name,desc,false);}
    static void guard(MethodNode m,InsnList load,String test,String desc,boolean task) {
        LabelNode ok=new LabelNode();
        load.add(call(test,desc));
        load.add(new JumpInsnNode(IFNE,ok));
        if(task){load.add(new VarInsnNode(ALOAD,0));load.add(new MethodInsnNode(INVOKEVIRTUAL,"org/bukkit/scheduler/BukkitRunnable","cancel","()V",false));}
        if(m.desc.endsWith(")Z"))load.add(new InsnNode(ICONST_1));
        load.add(new InsnNode(m.desc.endsWith(")Z")?IRETURN:RETURN));
        load.add(ok);
        m.instructions.insert(load);
    }
    static InsnList argument(int index){var i=new InsnList();i.add(new VarInsnNode(ALOAD,index));return i;}
    static byte[] adapt(byte[] bytes) {
        ClassNode c=new ClassNode();new ClassReader(bytes).accept(c,0);
        // RecipeBook handles world access and uniqueness for both crafting paths.
        if(c.name.equals("dev/duckiee2/Managers/InfuseRecipeManager")){
            boolean removed=c.methods.removeIf(method->method.name.equals("onPrepareCraft")
                && method.desc.equals("(Lorg/bukkit/event/inventory/PrepareItemCraftEvent;)V"));
            if(!removed)throw new IllegalStateException("Expected brewing-only restriction missing");
        }
        for(MethodNode m:c.methods) {
            if(c.name.equals("dev/duckiee2/Infuse") && m.name.equals("onEnable")){
                for(var ins:m.instructions.toArray())if(ins instanceof LdcInsnNode str && "controls".equals(str.cst)){
                    var first=ins.getPrevious();
                    while(first.getOpcode()<0)first=first.getPrevious();
                    var end=ins.getNext();
                    while(!(end instanceof MethodInsnNode call && call.owner.equals("org/bukkit/command/PluginCommand") && call.name.startsWith("set")))end=end.getNext();
                    var after=end.getNext();
                    for(var current=first;current!=after;){var next=current.getNext();if(current.getOpcode()>=0)m.instructions.remove(current);current=next;}
                }
            }
            if(c.name.equals("dev/duckiee2/Infuse") && m.name.equals("onEnable")){
                var reset=argument(0);
                reset.add(new FieldInsnNode(PUTSTATIC,scope,"plugin","Ldev/duckiee2/Infuse;"));
                reset.add(new VarInsnNode(ALOAD,0));
                reset.add(call("resetEquippedOnce","(Ldev/duckiee2/Infuse;)V"));
                m.instructions.insert(reset);
            }
            if(c.name.endsWith("/ControlsManager") && (m.name.equals("getControls")||m.name.equals("isCommandControls"))){
                var enabled=new InsnList();
                if(m.name.equals("getControls")){enabled.add(new LdcInsnNode("offhand"));enabled.add(new InsnNode(ARETURN));}
                else {enabled.add(new InsnNode(ICONST_1));enabled.add(new InsnNode(IRETURN));}
                m.instructions.insert(enabled);
            }
            for(var ins:m.instructions.toArray()) {
                if(ins instanceof LdcInsnNode literal && "infuse".equals(literal.cst) && c.name.endsWith("/InfuseCommand"))literal.cst="infuseadmin";
                if(ins instanceof LdcInsnNode text && text.cst instanceof String value && value.contains("/infuse "))text.cst=value.replace("/infuse ","/infuseadmin ");
                if(ins instanceof MethodInsnNode f) {
                    if(m.name.equals("dropEffect") && f.owner.equals("org/bukkit/World") && f.name.equals("dropItemNaturally")){
                        m.instructions.set(f,new MethodInsnNode(INVOKESTATIC,"integration/RecipeBook","drop","(Lorg/bukkit/World;Lorg/bukkit/Location;Lorg/bukkit/inventory/ItemStack;)Lorg/bukkit/entity/Item;",false));
                        continue;
                    }
                    if(m.name.equals("createByKey") && f.name.equals("setItemMeta")){
                        var model=new InsnList();model.add(new InsnNode(DUP));model.add(new VarInsnNode(ALOAD,0));
                        model.add(call("model","(Lorg/bukkit/inventory/meta/ItemMeta;Ljava/lang/String;)V"));m.instructions.insertBefore(f,model);
                    }
                    if(m.name.equals("craftFromGUI") && f.name.equals("matchesRecipe")){
                        var check=new InsnList(); check.add(new VarInsnNode(ALOAD,1));check.add(new VarInsnNode(ALOAD,6));
                        check.add(new MethodInsnNode(INVOKESTATIC,"integration/RecipeBook","brew","(ZLorg/bukkit/entity/Player;Ljava/lang/String;)Z",false));
                        m.instructions.insert(f,check);
                    }
                    if(f.owner.equals("org/bukkit/Server") && f.name.equals("sendMessage") && f.desc.equals("(Lnet/kyori/adventure/text/Component;)V"))
                        m.instructions.set(f,call("announce","(Lorg/bukkit/Server;Lnet/kyori/adventure/text/Component;)V"));
                    else if(m.name.startsWith("lambda$activateSpark") && f.name.equals("isOnline")){
                        m.instructions.insertBefore(f,new VarInsnNode(ALOAD,2));
                        m.instructions.set(f,call("sameWorld","(Lorg/bukkit/entity/Player;Lorg/bukkit/Location;)Z"));
                    }
                    else if(f.owner.equals("org/bukkit/Location") && f.name.equals("distance")) m.instructions.set(f,call("distance","(Lorg/bukkit/Location;Lorg/bukkit/Location;)D"));
                    else if(f.owner.equals("org/bukkit/Bukkit")) {
                        String use=switch(f.name){case "getOnlinePlayers"->"players";case "getPlayer"->"lookup";case "getPlayerExact"->"exact";default->null;};
                        if(use!=null)m.instructions.set(f,call(use,f.desc));
                    } else if(f.name.equals("getAttribute") && f.owner.equals("org/bukkit/entity/Player"))
                        m.instructions.set(f,call("attribute","(Lorg/bukkit/entity/Player;Lorg/bukkit/attribute/Attribute;)Lorg/bukkit/attribute/AttributeInstance;"));
                    else if(f.name.equals("addPotionEffect") && f.desc.equals("(Lorg/bukkit/potion/PotionEffect;)Z"))
                        m.instructions.set(f,call("potion","(Lorg/bukkit/entity/LivingEntity;Lorg/bukkit/potion/PotionEffect;)Z"));
                }
                if(ins.getOpcode()==RETURN && c.name.equals("dev/duckiee2/Infuse")) {
                    if(m.name.equals("onEnable")) {var i=argument(0);i.add(call("start","(Ldev/duckiee2/Infuse;)V"));m.instructions.insertBefore(ins,i);}
                    if(m.name.equals("onDisable"))m.instructions.insertBefore(ins,call("stop","()V"));
                }
            }
            if(m.name.equals("onFirstJoin")) {m.instructions.insert(new InsnNode(RETURN));continue;}
            if(m.desc.matches("\\(Lorg/bukkit/event/[^;]+;\\)V"))guard(m,argument(1),"event","(Lorg/bukkit/event/Event;)Z",false);
            if(m.name.equals("onCommand"))guard(m,argument(1),"command","(Lorg/bukkit/command/CommandSender;)Z",false);
            if(m.name.startsWith("lambda$") && !m.name.startsWith("lambda$activateSpark") && m.desc.contains("Lorg/bukkit/entity/Player;") && m.desc.endsWith(")V")){
                int index=(m.access&ACC_STATIC)==0?1:0;
                for(Type arg:Type.getArgumentTypes(m.desc)){
                    if(arg.getDescriptor().equals("Lorg/bukkit/entity/Player;")){
                        guard(m,argument(index),"active","(Lorg/bukkit/entity/Player;)Z",false);break;
                    }
                    index+=arg.getSize();
                }
            }
            if(m.name.equals("run") && c.superName.equals("org/bukkit/scheduler/BukkitRunnable"))
                for(FieldNode f:c.fields)if(f.desc.equals("Lorg/bukkit/entity/Player;")){
                    var i=argument(0);i.add(new FieldInsnNode(GETFIELD,c.name,f.name,f.desc));guard(m,i,"active","(Lorg/bukkit/entity/Player;)Z",true);break;
                }
        }
        var writer=new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        c.accept(writer);return writer.toByteArray();
    }
    public static void main(String[] args)throws Exception{
        try(var in=new JarFile(args[0])){
            for(var entry:Collections.list(in.entries())){
                if(entry.isDirectory())continue;
                Path dest=Path.of(args[1]).resolve(entry.getName());
                Files.createDirectories(dest.getParent());
                byte[] bytes=in.getInputStream(entry).readAllBytes();
                Files.write(dest,entry.getName().endsWith(".class")?adapt(bytes):bytes);
            }
        }
    }
}










