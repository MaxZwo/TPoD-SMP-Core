package legacy.de.maxzwo.tpodsmp;
import org.objectweb.asm.*;
public final class GenTPoDPlugin$EnderChestSession implements Opcodes {
 private final ClassWriter classWriter=new ClassWriter(0);
 private MethodVisitor methodVisitor;
 private FieldVisitor fieldVisitor;
 private RecordComponentVisitor recordComponentVisitor;
 private AnnotationVisitor annotationVisitor0;
 private Label label0;
 private Label label1;
 private Label label2;
 private Label label3;
 private Label label4;
 public byte[] assemble(){
  part0();
  return classWriter.toByteArray();
 }
 private void part0(){
  classWriter.visit(V25, ACC_FINAL | ACC_SUPER, "de/maxzwo/tpodsmp/TPoDPlugin$EnderChestSession", null, "java/lang/Object", null);
  classWriter.visitSource("TPoDPlugin.java", null);
  classWriter.visitNestHost("de/maxzwo/tpodsmp/TPoDPlugin");
  classWriter.visitInnerClass("de/maxzwo/tpodsmp/TPoDPlugin$EnderChestSession", "de/maxzwo/tpodsmp/TPoDPlugin", "EnderChestSession", ACC_PRIVATE | ACC_FINAL | ACC_STATIC);
  fieldVisitor = classWriter.visitField(ACC_FINAL, "targetUuid", "Ljava/util/UUID;", null, null);
  fieldVisitor.visitEnd();
  fieldVisitor = classWriter.visitField(ACC_FINAL, "inventory", "Lorg/bukkit/inventory/Inventory;", null, null);
  fieldVisitor.visitEnd();
  fieldVisitor = classWriter.visitField(ACC_FINAL, "physicalChest", "Lorg/bukkit/block/EnderChest;", null, null);
  fieldVisitor.visitEnd();
  methodVisitor = classWriter.visitMethod(0, "<init>", "(Ljava/util/UUID;Lorg/bukkit/inventory/Inventory;Lorg/bukkit/block/EnderChest;)V", null, null);
  methodVisitor.visitCode();
  label0 = new Label();
  methodVisitor.visitLabel(label0);
  methodVisitor.visitLineNumber(1526, label0);
  methodVisitor.visitVarInsn(ALOAD, 0);
  methodVisitor.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
  label1 = new Label();
  methodVisitor.visitLabel(label1);
  methodVisitor.visitLineNumber(1527, label1);
  methodVisitor.visitVarInsn(ALOAD, 0);
  methodVisitor.visitVarInsn(ALOAD, 1);
  methodVisitor.visitFieldInsn(PUTFIELD, "de/maxzwo/tpodsmp/TPoDPlugin$EnderChestSession", "targetUuid", "Ljava/util/UUID;");
  label2 = new Label();
  methodVisitor.visitLabel(label2);
  methodVisitor.visitLineNumber(1528, label2);
  methodVisitor.visitVarInsn(ALOAD, 0);
  methodVisitor.visitVarInsn(ALOAD, 2);
  methodVisitor.visitFieldInsn(PUTFIELD, "de/maxzwo/tpodsmp/TPoDPlugin$EnderChestSession", "inventory", "Lorg/bukkit/inventory/Inventory;");
  label3 = new Label();
  methodVisitor.visitLabel(label3);
  methodVisitor.visitLineNumber(1529, label3);
  methodVisitor.visitVarInsn(ALOAD, 0);
  methodVisitor.visitVarInsn(ALOAD, 3);
  methodVisitor.visitFieldInsn(PUTFIELD, "de/maxzwo/tpodsmp/TPoDPlugin$EnderChestSession", "physicalChest", "Lorg/bukkit/block/EnderChest;");
  label4 = new Label();
  methodVisitor.visitLabel(label4);
  methodVisitor.visitLineNumber(1530, label4);
  methodVisitor.visitInsn(RETURN);
  methodVisitor.visitMaxs(2, 4);
  methodVisitor.visitEnd();
  classWriter.visitEnd();
 }
}
