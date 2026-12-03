/**
 * Hooks GuiIngame.renderGameOverlay — session HUD on scoreboard layer via Java draw.
 */
public class DucklayIngameGui extends avo {
    private final ave mcInstance;

    public DucklayIngameGui(ave mc) {
        super(mc);
        this.mcInstance = mc;
    }

    @Override
    public void a(float partialTicks) {
        super.a(partialTicks);
        nativeSessionStatsTick();
        DucklaySessionHud.draw(mcInstance);
    }

    private static native void nativeSessionStatsTick();
}
