import java.nio.file.*;
import org.objectweb.asm.ClassReader;

/** Assemble the legacy instruction sources. No plugin binaries are loaded. */
public class BuildLegacy {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(BuildLegacy.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        try (var files = Files.walk(root.resolve("legacy"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                String type = root.relativize(file).toString().replace(java.io.File.separatorChar, '.');
                Class<?> source = Class.forName(type.substring(0, type.length()-6));
                byte[] bytes = (byte[])source.getMethod("assemble").invoke(source.getConstructor().newInstance());
                String name = new ClassReader(bytes).getClassName();
                Path dest = Path.of(args[0], name + ".class");
                Files.createDirectories(dest.getParent());
                Files.write(dest, bytes, StandardOpenOption.CREATE_NEW);
            }
        }
    }
}
