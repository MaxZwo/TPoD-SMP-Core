import org.objectweb.asm.*;
import java.nio.file.*;
public class Patch35 {
 static final String P="de/maxzwo/tpodsmp/";
 public static void main(String[] args)throws Exception{
  var reader=new ClassReader(Files.readAllBytes(Path.of(args[0])));
  var writer=new ClassWriter(reader,ClassWriter.COMPUTE_MAXS);
  String owner=reader.getClassName();int[] count={0};
  reader.accept(new ClassVisitor(Opcodes.ASM9,writer){
   @Override public MethodVisitor visitMethod(int a,String n,String d,String sig,String[] ex){
    MethodVisitor m=super.visitMethod(a,n,d,sig,ex);
    if(owner.equals(P+"Ranks")&&n.equals("refresh")&&d.equals("(Lorg/bukkit/entity/Player;)V")){
     count[0]++;m.visitCode();m.visitVarInsn(Opcodes.ALOAD,0);m.visitVarInsn(Opcodes.ALOAD,1);m.visitMethodInsn(Opcodes.INVOKESTATIC,P+"SmpPresentation35","refresh","(L"+P+"Ranks;Lorg/bukkit/entity/Player;)V",false);m.visitInsn(Opcodes.RETURN);m.visitMaxs(0,0);m.visitEnd();return null;
    }
    if(owner.equals(P+"Ranks")&&n.equals("sharedGlyphs")&&d.equals("()Z")){
     count[0]++;m.visitCode();m.visitVarInsn(Opcodes.ALOAD,0);m.visitMethodInsn(Opcodes.INVOKESTATIC,P+"SmpPresentation35","stablePack","(L"+P+"Ranks;)Z",false);m.visitInsn(Opcodes.IRETURN);m.visitMaxs(0,0);m.visitEnd();return null;
    }
    if(owner.equals(P+"Ranks")&&n.equals("commandAllowed")&&d.equals("(Lorg/bukkit/command/CommandSender;Ljava/lang/String;)Z")){
     count[0]++;return new MethodVisitor(Opcodes.ASM9,m){@Override public void visitInsn(int op){if(op==Opcodes.IRETURN){super.visitVarInsn(Opcodes.ALOAD,1);super.visitVarInsn(Opcodes.ALOAD,2);super.visitMethodInsn(Opcodes.INVOKESTATIC,P+"SmpWorldTools35","gate","(ZLorg/bukkit/command/CommandSender;Ljava/lang/String;)Z",false);}super.visitInsn(op);}};
    }
    if(owner.equals(P+"Style")&&n.equals("color")&&d.equals("(Ljava/lang/String;)Ljava/lang/String;")){
     count[0]++;return new MethodVisitor(Opcodes.ASM9,m){@Override public void visitCode(){super.visitCode();super.visitVarInsn(Opcodes.ALOAD,0);super.visitMethodInsn(Opcodes.INVOKESTATIC,P+"SmpPresentation35","normalizeHex","(Ljava/lang/String;)Ljava/lang/String;",false);super.visitVarInsn(Opcodes.ASTORE,0);}};
    }
    if(owner.equals(P+"CommandBook")&&n.equals("entries")&&d.equals("(Lorg/bukkit/entity/Player;)Ljava/util/List;")){
     count[0]++;return new MethodVisitor(Opcodes.ASM9,m){@Override public void visitInsn(int op){if(op==Opcodes.ARETURN){super.visitVarInsn(Opcodes.ALOAD,0);super.visitVarInsn(Opcodes.ALOAD,1);super.visitMethodInsn(Opcodes.INVOKESTATIC,P+"SmpWorldTools35","entries","(Ljava/util/List;L"+P+"CommandBook;Lorg/bukkit/entity/Player;)Ljava/util/List;",false);}super.visitInsn(op);}};
    }
    return m;
   }
  },0);
  int expected=owner.endsWith("/Ranks")?3:1;if(count[0]!=expected)throw new IllegalStateException(owner+" patch count "+count[0]);
  Files.write(Path.of(args[1]),writer.toByteArray());
 }
}
