/**
 * Hooks RenderGlobal.renderEntities — called while the world is still being drawn (correct GL state).
 * Obfuscated names: 1.8.9 MCP
 */
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.entity.Entity;

public class FrenchifyRenderGlobal extends RenderGlobal {
    public FrenchifyRenderGlobal(Minecraft mc) {
        super(mc);
    }

    @Override
    public void renderEntities(Entity entity, ICamera camera, float partialTicks) {
        super.renderEntities(entity, camera, partialTicks);
        nativeAfterRenderEntities();
    }

    private static native void nativeAfterRenderEntities();
}
