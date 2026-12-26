package legacy.de.maxzwo.tpodsmp;
import org.objectweb.asm.*;
public final class GenTPoDPlugin$ShulkerSession implements Opcodes {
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
  classWriter.visit(V25, ACC_FINAL | ACC_SUPER, "de/maxzwo/tpodsmp/TPoDPlugin$ShulkerSession", null, "java/lang/Object", null);
  classWriter.visitSource("TPoDPlugin.java", null);
  classWriter.visitNestHost("de/maxzwo/tpodsmp/TPoDPlugin");
  classWriter.visitInnerClass("de/maxzwo/tpodsmp/TPoDPlugin$ShulkerSession", "de/maxzwo/tpodsmp/TPoDPlugin", "ShulkerSession", ACC_PRIVATE | ACC_FINAL | ACC_STATIC);
  fieldVisitor = classWriter.visitField(ACC_FINAL, "item", "Lorg/bukkit/inventory/ItemStack;", null, null);
  fieldVisitor.visitEnd();
  fieldVisitor = classWriter.visitField(ACC_FINAL, "inventory", "Lorg/bukkit/inventory/Inventory;", null, null);
  fieldVisitor.visitEnd();
  fieldVisitor = classWriter.visitField(ACC_FINAL, "hand", "Lorg/bukkit/inventory/EquipmentSlot;", null, null);
  fieldVisitor.visitEnd();
  methodVisitor = classWriter.visitMethod(0, "<init>", "(Lorg/bukkit/inventory/ItemStack;Lorg/bukkit/inventory/Inventory;Lorg/bukkit/inventory/EquipmentSlot;)V", null, null);
  methodVisitor.visitCode();
  label0 = new Label();
  methodVisitor.visitLabel(label0);
  methodVisitor.visitLineNumber(1538, label0);
  methodVisitor.visitVarInsn(ALOAD, 0);
  methodVisitor.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
  label1 = new Label();
  methodVisitor.visitLabel(label1);
  methodVisitor.visitLineNumber(1539, label1);
  methodVisitor.visitVarInsn(ALOAD, 0);
  methodVisitor.visitVarInsn(ALOAD, 1);
  methodVisitor.visitFieldInsn(PUTFIELD, "de/maxzwo/tpodsmp/TPoDPlugin$ShulkerSession", "item", "Lorg/bukkit/inventory/ItemStack;");
  label2 = new Label();
  methodVisitor.visitLabel(label2);
  methodVisitor.visitLineNumber(1540, label2);
  methodVisitor.visitVarInsn(ALOAD, 0);
  methodVisitor.visitVarInsn(ALOAD, 2);
  methodVisitor.visitFieldInsn(PUTFIELD, "de/maxzwo/tpodsmp/TPoDPlugin$ShulkerSession", "inventory", "Lorg/bukkit/inventory/Inventory;");
  label3 = new Label();
  methodVisitor.visitLabel(label3);
  methodVisitor.visitLineNumber(1541, label3);
  methodVisitor.visitVarInsn(ALOAD, 0);
  methodVisitor.visitVarInsn(ALOAD, 3);
  methodVisitor.visitFieldInsn(PUTFIELD, "de/maxzwo/tpodsmp/TPoDPlugin$ShulkerSession", "hand", "Lorg/bukkit/inventory/EquipmentSlot;");
  label4 = new Label();
  methodVisitor.visitLabel(label4);
  methodVisitor.visitLineNumber(1542, label4);
  methodVisitor.visitInsn(RETURN);
  methodVisitor.visitMaxs(2, 4);
  methodVisitor.visitEnd();
  classWriter.visitEnd();
 }
}
