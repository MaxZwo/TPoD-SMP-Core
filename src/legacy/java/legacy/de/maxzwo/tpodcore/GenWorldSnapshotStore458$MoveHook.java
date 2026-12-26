package legacy.de.maxzwo.tpodcore;
import org.objectweb.asm.*;
public final class GenWorldSnapshotStore458$MoveHook implements Opcodes {
 private final ClassWriter classWriter=new ClassWriter(0);
 private MethodVisitor methodVisitor;
 private FieldVisitor fieldVisitor;
 private RecordComponentVisitor recordComponentVisitor;
 private AnnotationVisitor annotationVisitor0;
 public byte[] assemble(){
  part0();
  return classWriter.toByteArray();
 }
 private void part0(){
  classWriter.visit(V17, ACC_ABSTRACT | ACC_INTERFACE, "de/maxzwo/tpodcore/WorldSnapshotStore458$MoveHook", null, "java/lang/Object", null);
  classWriter.visitSource("WorldSnapshotStore458.java", null);
  classWriter.visitNestHost("de/maxzwo/tpodcore/WorldSnapshotStore458");
  classWriter.visitInnerClass("de/maxzwo/tpodcore/WorldSnapshotStore458$MoveHook", "de/maxzwo/tpodcore/WorldSnapshotStore458", "MoveHook", ACC_STATIC | ACC_ABSTRACT | ACC_INTERFACE);
  methodVisitor = classWriter.visitMethod(ACC_PUBLIC | ACC_ABSTRACT, "before", "(Ljava/nio/file/Path;Ljava/nio/file/Path;)V", null, new String[] { "java/io/IOException" });
  methodVisitor.visitEnd();
  classWriter.visitEnd();
 }
}
