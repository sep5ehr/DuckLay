/**
 * Runs Ducklay JNI logic on the Minecraft client thread (Lunar/MCP).
 */
public class DucklayClientPump implements Runnable {
    @Override
    public void run() {
        nativeClientPump();
    }

    private static native void nativeClientPump();
}
