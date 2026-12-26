import org.objectweb.asm.*;
import java.nio.file.*;
public class Patch34 {
 static final String P="de/maxzwo/tpodsmp/";
 public static void main(String[] args)throws Exception{
  var reader=new ClassReader(Files.readAllBytes(Path.of(args[0])));
  var writer=new ClassWriter(reader,ClassWriter.COMPUTE_MAXS);
  String owner=reader.getClassName();int[] count={0};
  reader.accept(new ClassVisitor(Opcodes.ASM9,writer){
   @Override public MethodVisitor visitMethod(int a,String n,String d,String sig,String[] ex){
    MethodVisitor m=super.visitMethod(a,n,d,sig,ex);
    boolean vanish=owner.equals(P+"Vanish")&&n.equals("updateLabel")&&d.equals("(Lorg/bukkit/entity/Player;)V");
    boolean stream=owner.equals(P+"Streamer")&&n.equals("refresh")&&d.equals("()V");
    if(!vanish&&!stream)return m;
    count[0]++;m.visitCode();
    if(stream){m.visitVarInsn(Opcodes.ALOAD,0);m.visitMethodInsn(Opcodes.INVOKESTATIC,P+"SmpModeLabels34","streamRefresh","(L"+owner+";)V",false);}
    m.visitInsn(Opcodes.RETURN);m.visitMaxs(0,0);m.visitEnd();return null;
   }
  },0);
  if(count[0]!=1)throw new IllegalStateException("Unexpected patch count "+count[0]);
  Files.write(Path.of(args[1]),writer.toByteArray());
 }
}
