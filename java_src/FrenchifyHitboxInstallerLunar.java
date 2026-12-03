import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.client.renderer.RenderGlobal;

public class FrenchifyHitboxInstaller implements Runnable {
    @Override
    public void run() {
        nativeInstallRenderGlobal();
    }

    static void copyRenderGlobalFields(RenderGlobal from, RenderGlobal to) throws IllegalAccessException {
        for (Class<?> c = RenderGlobal.class; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                f.set(to, f.get(from));
            }
        }
    }

    private static native void nativeInstallRenderGlobal();
}
