import org.objectweb.asm.*;
import java.nio.file.*;
public class Patch36{
 static final String P="de/maxzwo/tpodsmp/";
 public static void main(String[] args)throws Exception{
  var r=new ClassReader(Files.readAllBytes(Path.of(args[0])));var w=new ClassWriter(r,ClassWriter.COMPUTE_MAXS);int[] n={0};boolean report=r.getClassName().equals(P+"Reports");
  r.accept(new ClassVisitor(Opcodes.ASM9,w){
    @Override public MethodVisitor visitMethod(int a,String name,String d,String sig,String[] ex){
      MethodVisitor m=super.visitMethod(a,name,d,sig,ex);
      if(report&&name.equals("aligned")&&d.equals("(Ljava/lang/String;)Ljava/lang/String;")){
       n[0]++;m.visitCode();m.visitVarInsn(Opcodes.ALOAD,1);m.visitInsn(Opcodes.ARETURN);m.visitMaxs(0,0);m.visitEnd();return null;
      }
      if(report&&name.equals("form"))return new MethodVisitor(Opcodes.ASM9,m){
       boolean label=true;
       @Override public void visitMethodInsn(int op,String owner,String name,String d,boolean itf){
        if(label&&owner.equals(P+"Style")&&name.equals("text")){label=false;n[0]++;super.visitMethodInsn(Opcodes.INVOKESTATIC,P+"SmpReport36","label",d,false);return;}
        super.visitMethodInsn(op,owner,name,d,itf);
       }
       @Override public void visitIntInsn(int op,int v){
        if(op==Opcodes.SIPUSH&&v==240){n[0]++;super.visitMethodInsn(Opcodes.INVOKESTATIC,P+"SmpReport36","inputWidth","()I",false);return;}
        super.visitIntInsn(op,v);
       }
      };
      return new MethodVisitor(Opcodes.ASM9,m){
        @Override public void visitInvokeDynamicInsn(String name,String d,Handle h,Object... b){
          if(!report&&name.equals("makeConcatWithConstants")&&b.length==1&&"&o\u0001&r".equals(b[0])){b=b.clone();b[0]="&f\u0001&r";n[0]++;}
          super.visitInvokeDynamicInsn(name,d,h,b);
        }
      };
    }
  },0);if(n[0]!=(report?3:1))throw new IllegalStateException("Unexpected patch count "+r.getClassName()+": "+n[0]);Files.write(Path.of(args[1]),w.toByteArray());
 }
}
