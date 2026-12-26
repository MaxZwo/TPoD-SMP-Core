import org.objectweb.asm.*;
import java.nio.file.*;
public class Patch37 {
 public static void main(String[] args)throws Exception{
  var r=new ClassReader(Files.readAllBytes(Path.of(args[0])));var w=new ClassWriter(r,ClassWriter.COMPUTE_MAXS);int[] n={0};
  r.accept(new ClassVisitor(Opcodes.ASM9,w){
   @Override public MethodVisitor visitMethod(int a,String name,String d,String sig,String[] ex){
    var m=super.visitMethod(a,name,d,sig,ex);
    if(!name.equals("deliver"))return m;
    return new MethodVisitor(Opcodes.ASM9,m){
     @Override public void visitJumpInsn(int op,Label target){
      if(op==Opcodes.IF_ICMPEQ){n[0]++;super.visitInsn(Opcodes.POP2);return;}
      super.visitJumpInsn(op,target);
     }
    };
   }
  },0);if(n[0]!=1)throw new IllegalStateException("Expected 30-second sound skip");Files.write(Path.of(args[1]),w.toByteArray());
 }
}
