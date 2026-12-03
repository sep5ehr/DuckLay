import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Installs GuiIngame hook on the Minecraft client thread.
 */
public class FrenchifySessionHudInstaller implements Runnable {
    @Override
    public void run() {
        nativeInstallIngameGui();
    }

    static void copyAvoFields(avo from, avo to) throws IllegalAccessException {
        for (Class<?> c = avo.class; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                f.set(to, f.get(from));
            }
        }
    }

    private static native void nativeInstallIngameGui();
}
