import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;

public class DucklayIngameGui extends GuiIngame {
    private final Minecraft mcInstance;

    public DucklayIngameGui(Minecraft mc) {
        super(mc);
        this.mcInstance = mc;
    }

    @Override
    public void renderGameOverlay(float partialTicks) {
        super.renderGameOverlay(partialTicks);
        nativeSessionStatsTick();
        DucklaySessionHud.draw(mcInstance);
    }

    private static native void nativeSessionStatsTick();
}
