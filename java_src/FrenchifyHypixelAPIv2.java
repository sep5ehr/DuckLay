import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;

/**
 * Intercepts Hypixel ModAPI plugin messages (hypixel:hello / hyevent:location)
 * by injecting a ChannelInboundHandler into Minecraft's Netty pipeline.
 *
 * No compile-time Netty dependency: all Netty access is done via reflection.
 * Obfuscated names are for Minecraft 1.8.9 (MCP SRG):
 *   bcy  = NetHandlerPlayClient
 *   bcy.c = netManager  (NetworkManager = ek)
 *   ek.k  = channel     (Netty Channel)
 *   gg    = S3FPacketCustomPayload
 *   gg.a  = channel name (String)
 *   gg.b  = data (PacketBuffer extends ByteBuf)
 *   im    = C17PacketCustomPayload
 *   im.a  = channel name (String)
 *   im.b  = data (PacketBuffer)
 *   em    = PacketBuffer
 */
public class FrenchifyHypixelAPIv2 {

    // Static fields read by C++ via JNI (volatile for cross-thread visibility)
    public static volatile String  serverName  = "";
    public static volatile String  serverType  = "";
    public static volatile String  mode        = "";
    public static volatile String  map         = "";
    public static volatile boolean hasLocation = false;
    public static volatile int     seenHelloCount = 0;
    public static volatile int     sentRegisterCount = 0;
    public static volatile int     seenLocationCount = 0;
    public static volatile int     seenReadCount = 0;
    public static volatile int     seenS3FCount = 0;
    public static volatile String  lastChannelSeen = "";
    public static volatile String  lastMsgClassSeen = "";
    public static volatile String  installState = "idle";

    private static final String HANDLER_KEY = "frenchify_hypixel";
    private static final String CL_S3F = "gg";
    private static final String CL_C17 = "im";
    private static final String CL_EM  = "em";

    // Lazily-cached reflective handles
    private static Field  s_s3fChannelField = null;
    private static Field  s_s3fDataField    = null;
    private static Class<?> s_s3fClass      = null;
    private static Class<?> s_c17Class      = null;
    private static Class<?> s_emClass       = null;

    private static void ensureReflection() {
        if (s_s3fChannelField != null) return;
        try {
            Class<?> s3f = Class.forName(CL_S3F);
            Field fa = s3f.getDeclaredField("a");
            fa.setAccessible(true);
            Field fb = s3f.getDeclaredField("b");
            fb.setAccessible(true);
            s_s3fClass = s3f;
            s_s3fChannelField = fa;
            s_s3fDataField    = fb;
            s_c17Class = Class.forName(CL_C17);
            s_emClass  = Class.forName(CL_EM);
        } catch (Exception e) {
            installState = "reflect:default_failed:" + e.getClass().getSimpleName();
        }
    }

    private static void resolveFromNetHandler(Class<?> netHandlerClass) {
        if (s_s3fChannelField != null && s_s3fDataField != null && s_s3fClass != null) return;
        try {
            for (Method m : netHandlerClass.getDeclaredMethods()) {
                if (!"a".equals(m.getName())) continue;
                Class<?>[] params = m.getParameterTypes();
                if (params.length != 1) continue;
                Class<?> p = params[0];
                try {
                    Field fa = p.getDeclaredField("a");
                    Field fb = p.getDeclaredField("b");
                    if (fa.getType() == String.class) {
                        fa.setAccessible(true);
                        fb.setAccessible(true);
                        s_s3fClass = p;
                        s_s3fChannelField = fa;
                        s_s3fDataField = fb;
                        installState = "reflect:s3f_resolved:" + p.getName();
                        break;
                    }
                } catch (NoSuchFieldException ignored) {
                }
            }
        } catch (Exception e) {
            installState = "reflect:heuristic_failed:" + e.getClass().getSimpleName();
        }
    }

    /**
     * Called from C++ (JNI) every time a new connection is established.
     * netHandlerPlayClient is the bcy (NetHandlerPlayClient) instance.
     */
    public static void install(Object netHandlerPlayClient) {
        try {
            installState = "install:start";
            ensureReflection();
            resolveFromNetHandler(netHandlerPlayClient.getClass());

            // bcy.c = NetworkManager (ek)
            Field netMgrField = netHandlerPlayClient.getClass().getDeclaredField("c");
            netMgrField.setAccessible(true);
            final Object networkManager = netMgrField.get(netHandlerPlayClient);
            if (networkManager == null) {
                installState = "install:no_network_manager";
                return;
            }

            // ek.k = Netty Channel
            Field channelField = networkManager.getClass().getDeclaredField("k");
            channelField.setAccessible(true);
            Object channel = channelField.get(networkManager);
            if (channel == null) {
                installState = "install:no_channel";
                return;
            }

            // channel.pipeline()
            Method pipelineMethod = channel.getClass().getMethod("pipeline");
            pipelineMethod.setAccessible(true);
            Object pipeline = pipelineMethod.invoke(channel);
            if (pipeline == null) {
                installState = "install:no_pipeline";
                return;
            }

            // Remove existing handler if re-installing
            try {
                Method removeMethod = findMethodByName(pipeline.getClass(), "remove", String.class);
                if (removeMethod != null) {
                    removeMethod.setAccessible(true);
                    removeMethod.invoke(pipeline, HANDLER_KEY);
                }
            } catch (Exception ignored) {}

            // Create a ChannelInboundHandler proxy (no compile-time Netty needed)
            Class<?> channelInboundHandlerIface =
                Class.forName("io.netty.channel.ChannelInboundHandler");
            ClassLoader nettyLoader = channelInboundHandlerIface.getClassLoader();

            // Cache fire* methods lazily inside the lambda via a mutable holder
            final Method[] cachedFireRead    = {null};
            final Method[] cachedFireExc     = {null};
            final Method[] cachedFireOther   = new Method[8]; // indexed per-name

            final Object handler = Proxy.newProxyInstance(
                nettyLoader,
                new Class<?>[]{ channelInboundHandlerIface },
                (proxy, method, args) -> {
                    final String mname = method.getName();
                    final Object ctx   = (args != null && args.length > 0) ? args[0] : null;

                    switch (mname) {
                        case "channelRead": {
                            if (args != null && args.length >= 2) {
                                seenReadCount++;
                                if (args[1] != null) lastMsgClassSeen = args[1].getClass().getName();
                                interceptPacket(args[1], networkManager);
                                // Forward to next handler in pipeline
                                if (ctx != null) {
                                    if (cachedFireRead[0] == null) {
                                        cachedFireRead[0] = findMethodByName(
                                            ctx.getClass(), "fireChannelRead", Object.class);
                                    }
                                    if (cachedFireRead[0] != null)
                                        cachedFireRead[0].invoke(ctx, args[1]);
                                }
                            }
                            return null;
                        }
                        case "exceptionCaught": {
                            if (ctx != null && args != null && args.length >= 2) {
                                if (cachedFireExc[0] == null) {
                                    cachedFireExc[0] = findMethodByName(
                                        ctx.getClass(), "fireExceptionCaught", Throwable.class);
                                }
                                if (cachedFireExc[0] != null)
                                    cachedFireExc[0].invoke(ctx, args[1]);
                            }
                            return null;
                        }
                        case "channelRegistered": {
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelRegistered", cachedFireOther, 0);
                            return null;
                        }
                        case "channelUnregistered": {
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelUnregistered", cachedFireOther, 1);
                            return null;
                        }
                        case "channelActive": {
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelActive", cachedFireOther, 2);
                            return null;
                        }
                        case "channelInactive": {
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelInactive", cachedFireOther, 3);
                            return null;
                        }
                        case "channelReadComplete": {
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelReadComplete", cachedFireOther, 4);
                            return null;
                        }
                        case "userEventTriggered": {
                            if (ctx != null && args != null && args.length >= 2) {
                                if (cachedFireOther[5] == null) {
                                    cachedFireOther[5] = findMethodByName(
                                        ctx.getClass(), "fireUserEventTriggered", Object.class);
                                }
                                if (cachedFireOther[5] != null)
                                    cachedFireOther[5].invoke(ctx, args[1]);
                            }
                            return null;
                        }
                        case "channelWritabilityChanged": {
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelWritabilityChanged", cachedFireOther, 6);
                            return null;
                        }
                        case "handlerAdded":
                        case "handlerRemoved":
                            return null;
                        case "equals":
                            return (proxy == args[0]);
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        case "toString":
                            return "FrenchifyHypixelAPI$Handler";
                        default:
                            // isSharable and anything unknown: safe default
                            if (method.getReturnType() == boolean.class) return false;
                            if (method.getReturnType() == int.class)     return 0;
                            return null;
                    }
                }
            );

            // pipeline.addBefore("packet_handler", HANDLER_KEY, handler)
            Method addBefore = findAddBefore(pipeline.getClass());
            if (addBefore == null) {
                installState = "install:no_addBefore";
                System.out.println("[HypixelAPI] Could not find addBefore on pipeline");
                return;
            }
            addBefore.setAccessible(true);
            addBefore.invoke(pipeline, "packet_handler", HANDLER_KEY, handler);
            installState = "install:ok";
            System.out.println("[HypixelAPI] Netty handler installed");

            // Proactive subscription: on some joins, hypixel:hello may arrive before we install.
            // Sending register immediately avoids waiting for a hello we already missed.
            sendRegisterPacket(networkManager);
            installState = "install:ok+register";

        } catch (Exception e) {
            installState = "install:exception:" + e.getClass().getSimpleName();
            e.printStackTrace();
        }
    }

    /** Intercepts an inbound packet object: detects channel and dispatches. */
    private static void interceptPacket(Object msg, Object networkManager) {
        if (s_s3fChannelField == null || s_s3fDataField == null || msg == null) return;
        if (s_s3fClass != null && !s_s3fClass.isInstance(msg)) return;
        try {
            seenS3FCount++;
            String channelName = (String) s_s3fChannelField.get(msg);
            lastChannelSeen = channelName != null ? channelName : "";
            if ("hypixel:hello".equals(channelName)) {
                seenHelloCount++;
                sendRegisterPacket(networkManager);
            } else if ("hyevent:location".equals(channelName)) {
                seenLocationCount++;
                Object dataBuf = s_s3fDataField.get(msg);
                if (dataBuf != null) parseLocation(dataBuf);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Sends hypixel:register subscribing to hyevent:location. */
    private static void sendRegisterPacket(Object networkManager) {
        if (s_c17Class == null || s_emClass == null) return;
        try {
            // Payload: VarInt(1) version + VarInt(1) count + String("hyevent:location") + VarInt(1) event-version
            byte[] identifier = "hyevent:location".getBytes(StandardCharsets.UTF_8);
            byte[] payload = new byte[3 + identifier.length + 1];
            int pos = 0;
            pos = writeVarInt(payload, pos, 1);               // protocol version = 1
            pos = writeVarInt(payload, pos, 1);               // count = 1
            pos = writeVarInt(payload, pos, identifier.length); // string length
            System.arraycopy(identifier, 0, payload, pos, identifier.length);
            pos += identifier.length;
            pos = writeVarInt(payload, pos, 1);               // event version = 1

            // Create PacketBuffer (em) wrapping the raw bytes via Unpooled
            Class<?> unpooledClass = Class.forName("io.netty.buffer.Unpooled");
            Method wrappedBuffer = unpooledClass.getMethod("wrappedBuffer", byte[].class);
            Object rawBuf = wrappedBuffer.invoke(null, (Object) java.util.Arrays.copyOf(payload, pos));

            Constructor<?> emCtor = null;
            for (Constructor<?> ctor : s_emClass.getDeclaredConstructors()) {
                Class<?>[] params = ctor.getParameterTypes();
                if (params.length == 1 && params[0].isInstance(rawBuf)) {
                    ctor.setAccessible(true);
                    emCtor = ctor;
                    break;
                }
            }

            Object packetBuffer;
            if (emCtor != null) {
                emCtor.setAccessible(true);
                packetBuffer = emCtor.newInstance(rawBuf);
            } else {
                // If PacketBuffer wrapping fails, use rawBuf directly (best effort)
                packetBuffer = rawBuf;
            }

            // Create C17PacketCustomPayload (im) with (String, PacketBuffer)
            Object c17 = null;
            for (Constructor<?> ctor : s_c17Class.getDeclaredConstructors()) {
                Class<?>[] params = ctor.getParameterTypes();
                if (params.length == 2 && params[0] == String.class) {
                    ctor.setAccessible(true);
                    c17 = ctor.newInstance("hypixel:register", packetBuffer);
                    break;
                }
            }
            if (c17 == null) {
                // Fallback: empty constructor + set fields a and b
                Constructor<?> emptyCtor = s_c17Class.getDeclaredConstructor();
                emptyCtor.setAccessible(true);
                c17 = emptyCtor.newInstance();
                Field fa = s_c17Class.getDeclaredField("a");
                fa.setAccessible(true);
                fa.set(c17, "hypixel:register");
                Field fb = s_c17Class.getDeclaredField("b");
                fb.setAccessible(true);
                fb.set(c17, packetBuffer);
            }

            // Send via NetworkManager.a(Packet)
            final Object finalC17 = c17;
            Method sendMethod = findSendPacketMethod(networkManager, finalC17.getClass());
            if (sendMethod != null) {
                sendMethod.invoke(networkManager, finalC17);
                sentRegisterCount++;
                System.out.println("[HypixelAPI] Sent hypixel:register");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Parses hyevent:location payload. dataBuf is the PacketBuffer (em). */
    private static void parseLocation(Object dataBuf) {
        try {
            // Read via ByteBuf methods (em extends ByteBuf)
            Method readBooleanM = dataBuf.getClass().getMethod("readBoolean");
            boolean success = (boolean) readBooleanM.invoke(dataBuf);
            if (!success) return;

            // Read VarInt version via PacketBuffer's readVarIntFromBuffer
            int version = readVarIntFromPacketBuffer(dataBuf);
            if (version != 1) return;

            serverName = readStringFromPacketBuffer(dataBuf);
            serverType = ((boolean) readBooleanM.invoke(dataBuf)) ? readStringFromPacketBuffer(dataBuf) : "";
            if ((boolean) readBooleanM.invoke(dataBuf)) readStringFromPacketBuffer(dataBuf); // lobbyName, discard
            mode = ((boolean) readBooleanM.invoke(dataBuf)) ? readStringFromPacketBuffer(dataBuf) : "";
            map  = ((boolean) readBooleanM.invoke(dataBuf)) ? readStringFromPacketBuffer(dataBuf) : "";
            hasLocation = true;
            System.out.println("[HypixelAPI] Location: server=" + serverName
                + " type=" + serverType + " mode=" + mode + " map=" + map);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Reads a VarInt using PacketBuffer's own method (more reliable than manual). */
    private static int readVarIntFromPacketBuffer(Object buf) throws Exception {
        // Try PacketBuffer method: readVarIntFromBuffer() = func_150792_a = em.e()
        try {
            Method m = buf.getClass().getMethod("e");
            return (int) m.invoke(buf);
        } catch (NoSuchMethodException ignored) {}
        // Fallback: read manually using readByte()
        Method readByte = buf.getClass().getMethod("readByte");
        int i = 0, j = 0;
        byte b;
        do {
            b = ((Number) readByte.invoke(buf)).byteValue();
            i |= (b & 0x7F) << (j++ * 7);
            if (j > 5) throw new RuntimeException("VarInt too big");
        } while ((b & 0x80) != 0);
        return i;
    }

    /** Reads a String using PacketBuffer's own method or manual VarInt+bytes. */
    private static String readStringFromPacketBuffer(Object buf) throws Exception {
        // Try PacketBuffer method: readStringFromBuffer(maxLen) = func_150789_c = em.c(I)
        try {
            Method m = buf.getClass().getMethod("c", int.class);
            return (String) m.invoke(buf, 256);
        } catch (NoSuchMethodException ignored) {}
        // Fallback: manual VarInt length + bytes
        int len = readVarIntFromPacketBuffer(buf);
        Method readBytes = buf.getClass().getMethod("readBytes", int.class);
        Object slice = readBytes.invoke(buf, len);
        // Convert ByteBuf to byte[]
        Method toBytes = slice.getClass().getMethod("array");
        try {
            byte[] arr = (byte[]) toBytes.invoke(slice);
            return new String(arr, StandardCharsets.UTF_8);
        } catch (Exception e2) {
            // No backing array: read via readByte loop
            Method readByte = slice.getClass().getMethod("readByte");
            byte[] arr = new byte[len];
            for (int i = 0; i < len; i++) arr[i] = ((Number) readByte.invoke(slice)).byteValue();
            return new String(arr, StandardCharsets.UTF_8);
        }
    }

    // ==================== Utility helpers ====================

    private static Method findMethodByName(Class<?> cls, String name, Class<?>... params) {
        try {
            Method m = cls.getMethod(name, params);
            m.setAccessible(true);
            return m;
        } catch (NoSuchMethodException ignored) {}
        // Walk up declared methods for non-public
        Class<?> c = cls;
        while (c != null && c != Object.class) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && java.util.Arrays.equals(m.getParameterTypes(), params)) {
                    m.setAccessible(true);
                    return m;
                }
            }
            c = c.getSuperclass();
        }
        return null;
    }

    private static Method findAddBefore(Class<?> pipelineClass) {
        // ChannelPipeline.addBefore(String baseName, String name, ChannelHandler handler)
        for (Method m : pipelineClass.getMethods()) {
            if (!"addBefore".equals(m.getName())) continue;
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 3 && p[0] == String.class && p[1] == String.class) {
                m.setAccessible(true);
                return m;
            }
        }
        return null;
    }

    private static Method findSendPacketMethod(Object nm, Class<?> packetClass) {
        // Find method named 'a' on NetworkManager that accepts packetClass (or its interface)
        for (Method m : nm.getClass().getMethods()) {
            if (!"a".equals(m.getName())) continue;
            Class<?>[] p = m.getParameterTypes();
            if (p.length != 1 || m.getReturnType() != void.class) continue;
            if (p[0].isAssignableFrom(packetClass)) {
                return m;
            }
        }
        return null;
    }

    private static void invokeFireNoArg(Object ctx, String methodName, Method[] cache, int idx) {
        try {
            if (cache[idx] == null) {
                cache[idx] = findMethodByName(ctx.getClass(), methodName);
            }
            if (cache[idx] != null) cache[idx].invoke(ctx);
        } catch (Exception ignored) {}
    }

    private static int writeVarInt(byte[] buf, int pos, int value) {
        while ((value & ~0x7F) != 0) {
            buf[pos++] = (byte)((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        buf[pos++] = (byte) value;
        return pos;
    }
}

