import java.nio.file.*;
import java.util.zip.*;
import org.objectweb.asm.*;
public class Patch implements Opcodes{
 public static void main(String[] args)throws Exception{
  String pkg="de/maxzwo/tpodsmp/";
  try(ZipFile jar=new ZipFile(args[0])){
   for(String type:new String[]{"CommandBook","Ranks"}){
    String name=pkg+type+".class";
    var cr=new ClassReader(jar.getInputStream(jar.getEntry(name)));
    var cw=new ClassWriter(cr,ClassWriter.COMPUTE_MAXS);
    cr.accept(new ClassVisitor(ASM9,cw){
     @Override public MethodVisitor visitMethod(int access,String m,String desc,String sig,String[] ex){
      MethodVisitor mv=super.visitMethod(access,m,desc,sig,ex);
      if(type.equals("CommandBook")&&m.equals("<clinit>"))return new MethodVisitor(ASM9,mv){
       @Override public void visitFieldInsn(int opcode,String owner,String field,String d){
        if(opcode==PUTSTATIC&&field.equals("HELP"))super.visitMethodInsn(INVOKESTATIC,pkg+"CommandBookSupplement30","complete","(Ljava/util/Map;)Ljava/util/Map;",false);
        super.visitFieldInsn(opcode,owner,field,d);
       }
      };
      if(type.equals("Ranks")&&m.equals("minimum"))return new MethodVisitor(ASM9,mv){
       @Override public void visitInsn(int opcode){
        if(opcode==IRETURN){super.visitVarInsn(ALOAD,0);super.visitInsn(SWAP);super.visitMethodInsn(INVOKESTATIC,pkg+"CommandBookSupplement30","minimum","(Ljava/lang/String;I)I",false);}
        super.visitInsn(opcode);
       }
      };
      return mv;
     }
    },0);
    Files.write(Path.of(args[1],name),cw.toByteArray());
   }
  }
 }
}
