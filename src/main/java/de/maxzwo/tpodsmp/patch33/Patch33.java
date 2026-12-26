import org.objectweb.asm.*;
import java.nio.file.*;
public class Patch33 {
 static final String P="de/maxzwo/tpodsmp/";
 public static void main(String[] args)throws Exception{
  var reader=new ClassReader(Files.readAllBytes(Path.of(args[0])));
  var writer=new ClassWriter(reader,ClassWriter.COMPUTE_MAXS);
  String owner=reader.getClassName();int[] count={0};
  reader.accept(new ClassVisitor(Opcodes.ASM9,writer){
   @Override public MethodVisitor visitMethod(int a,String n,String d,String sig,String[] ex){
    MethodVisitor m=super.visitMethod(a,n,d,sig,ex);
    String target=null,desc=null;boolean stat=(a&Opcodes.ACC_STATIC)!=0;
    if(owner.equals(P+"Vanish")&&n.equals("staffRank")&&d.equals("(I)Z")){target="staffRank";desc=d;}
    if(owner.equals(P+"Vanish")&&n.equals("canSeeVanish")&&d.equals("(Lorg/bukkit/command/CommandSender;)Z")){target="seeVanish";desc="(L"+owner+";Lorg/bukkit/command/CommandSender;)Z";}
    if(n.equals("indicator")&&d.equals("(Lorg/bukkit/entity/Player;)Ljava/lang/String;")){target="indicator";desc="(L"+owner+";Lorg/bukkit/entity/Player;)Ljava/lang/String;";}
    if(target==null)return m;
    count[0]++;m.visitCode();
    if(stat)m.visitVarInsn(Opcodes.ILOAD,0);else {m.visitVarInsn(Opcodes.ALOAD,0);m.visitVarInsn(Opcodes.ALOAD,1);}
    m.visitMethodInsn(Opcodes.INVOKESTATIC,P+"SmpPolish33",target,desc,false);
    m.visitInsn(d.endsWith("Z")?Opcodes.IRETURN:Opcodes.ARETURN);m.visitMaxs(0,0);m.visitEnd();return null;
   }
  },0);
  if(count[0]!=(owner.endsWith("Vanish")?3:1))throw new IllegalStateException("Unexpected patch count "+count[0]);
  Files.write(Path.of(args[1]),writer.toByteArray());
 }
}
