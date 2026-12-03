import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Runs RenderGlobal hook install on the Minecraft client thread (required for bfr &lt;init&gt; / GL).
 */
public class FrenchifyHitboxInstaller implements Runnable {
    @Override
    public void run() {
        nativeInstallRenderGlobal();
    }

    static void copyBfrFields(bfr from, bfr to) throws IllegalAccessException {
        for (Class<?> c = bfr.class; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                f.set(to, f.get(from));
            }
        }
    }

    private static native void nativeInstallRenderGlobal();
}
