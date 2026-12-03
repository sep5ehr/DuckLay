import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;

public class FrenchifyIngameGui extends GuiIngame {
    private final Minecraft mcInstance;

    public FrenchifyIngameGui(Minecraft mc) {
        super(mc);
        this.mcInstance = mc;
    }

    @Override
    public void renderGameOverlay(float partialTicks) {
        super.renderGameOverlay(partialTicks);
        nativeSessionStatsTick();
        FrenchifySessionHud.draw(mcInstance);
    }

    private static native void nativeSessionStatsTick();
}
