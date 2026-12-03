import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.client.gui.GuiIngame;

public class FrenchifySessionHudInstaller implements Runnable {
    @Override
    public void run() {
        nativeInstallIngameGui();
    }

    static void copyGuiIngameFields(GuiIngame from, GuiIngame to) throws IllegalAccessException {
        for (Class<?> c = GuiIngame.class; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                f.set(to, f.get(from));
            }
        }
    }

    private static native void nativeInstallIngameGui();
}
