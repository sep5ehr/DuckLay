import java.lang.reflect.*;
import java.util.UUID;

/**
 * Logs inbound S0CPacketSpawnPlayer (play clientbound 0x0C / class fp) via JNI.
 * Installs a Netty ChannelInboundHandler on the Minecraft pipeline (reflection only).
 */
public class FrenchifyPacketLog {

    public static volatile int seenSpawnPlayerCount = 0;
    public static volatile String installState = "idle";
    public static volatile String lastSpawnLine = "";

    private static final String HANDLER_KEY = "frenchify_packet_log";
    private static final String CL_SPAWN_OBF = "fp";
    private static final String CL_SPAWN_MCP =
        "net.minecraft.network.play.server.S0CPacketSpawnPlayer";

    private static Class<?> s_spawnPlayerClass = null;

    private static void ensureSpawnPlayerClass(Object netHandlerPlayClient) {
        if (s_spawnPlayerClass != null) return;
        try {
            s_spawnPlayerClass = Class.forName(CL_SPAWN_OBF);
            installState = "reflect:spawn_obf";
            return;
        } catch (Exception ignored) {
        }
        try {
            s_spawnPlayerClass = Class.forName(CL_SPAWN_MCP);
            installState = "reflect:spawn_mcp";
            return;
        } catch (Exception ignored) {
        }
        try {
            for (Method m : netHandlerPlayClient.getClass().getDeclaredMethods()) {
                Class<?>[] params = m.getParameterTypes();
                if (params.length != 1) continue;
                String name = params[0].getName();
                if (name.contains("SpawnPlayer") || CL_SPAWN_OBF.equals(name)) {
                    s_spawnPlayerClass = params[0];
                    installState = "reflect:spawn_nethandler:" + name;
                    return;
                }
            }
        } catch (Exception e) {
            installState = "reflect:spawn_failed:" + e.getClass().getSimpleName();
        }
    }

    private static Object readFieldByNames(Object obj, String... names) throws Exception {
        for (String name : names) {
            try {
                Field f = obj.getClass().getDeclaredField(name);
                f.setAccessible(true);
                return f.get(obj);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(java.util.Arrays.toString(names));
    }

    private static int readIntNoArg(Object obj, String... names) {
        for (String name : names) {
            try {
                Method m = obj.getClass().getMethod(name);
                m.setAccessible(true);
                return ((Number) m.invoke(obj)).intValue();
            } catch (Exception ignored) {
            }
            try {
                Field f = obj.getClass().getDeclaredField(name);
                f.setAccessible(true);
                return f.getInt(obj);
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    private static int readByteAsInt(Object obj, String... names) {
        for (String name : names) {
            try {
                Method m = obj.getClass().getMethod(name);
                m.setAccessible(true);
                Object v = m.invoke(obj);
                if (v instanceof Number) return ((Number) v).intValue();
            } catch (Exception ignored) {
            }
            try {
                Field f = obj.getClass().getDeclaredField(name);
                f.setAccessible(true);
                return f.getByte(obj) & 0xFF;
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    private static UUID readUuidNoArg(Object obj, String... names) {
        for (String name : names) {
            try {
                Method m = obj.getClass().getMethod(name);
                m.setAccessible(true);
                Object v = m.invoke(obj);
                if (v instanceof UUID) return (UUID) v;
            } catch (Exception ignored) {
            }
            try {
                Field f = obj.getClass().getDeclaredField(name);
                f.setAccessible(true);
                Object v = f.get(obj);
                if (v instanceof UUID) return (UUID) v;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static void logSpawnPlayerIfNeeded(Object msg) {
        if (msg == null || s_spawnPlayerClass == null) return;
        if (!s_spawnPlayerClass.isInstance(msg)) return;
        try {
            seenSpawnPlayerCount++;

            int entityId = readIntNoArg(msg, "b", "getEntityID", "func_148943_d");
            UUID uuid = readUuidNoArg(msg, "c", "getPlayerUUID", "func_179819_c");
            int x = readIntNoArg(msg, "d", "getX", "func_148942_f");
            int y = readIntNoArg(msg, "e", "getY", "func_148949_g");
            int z = readIntNoArg(msg, "f", "getZ", "func_148946_h");
            int yaw = readByteAsInt(msg, "g", "getYaw", "func_148941_i");
            int pitch = readByteAsInt(msg, "h", "getPitch", "func_148938_j");
            int item = readIntNoArg(msg, "i", "getCurrentItemID", "func_149009_m");

            String line = "S0CPacketSpawnPlayer entityId=" + entityId
                + " uuid=" + (uuid != null ? uuid.toString() : "")
                + " x=" + x + " y=" + y + " z=" + z
                + " yaw=" + yaw + " pitch=" + pitch + " item=" + item;
            lastSpawnLine = line;
            nativeOnSpawnPlayerEntity(entityId);
        } catch (Exception e) {
            // ignore malformed spawn packets
        }
    }

    public static void install(Object netHandlerPlayClient) {
        try {
            installState = "install:start";
            ensureSpawnPlayerClass(netHandlerPlayClient);
            if (s_spawnPlayerClass == null) {
                installState = "install:no_spawn_class";
                return;
            }

            Object networkManager = readFieldByNames(netHandlerPlayClient, "c", "netManager", "networkManager");
            if (networkManager == null) {
                installState = "install:no_network_manager";
                return;
            }

            Object channel = readFieldByNames(networkManager, "k", "channel");
            if (channel == null) {
                installState = "install:no_channel";
                return;
            }

            Method pipelineMethod = channel.getClass().getMethod("pipeline");
            pipelineMethod.setAccessible(true);
            Object pipeline = pipelineMethod.invoke(channel);
            if (pipeline == null) {
                installState = "install:no_pipeline";
                return;
            }

            try {
                Method removeMethod = findMethodByName(pipeline.getClass(), "remove", String.class);
                if (removeMethod != null) {
                    removeMethod.setAccessible(true);
                    removeMethod.invoke(pipeline, HANDLER_KEY);
                }
            } catch (Exception ignored) {
            }

            Class<?> channelInboundHandlerIface =
                Class.forName("io.netty.channel.ChannelInboundHandler");
            ClassLoader nettyLoader = channelInboundHandlerIface.getClassLoader();

            final Method[] cachedFireRead = {null};
            final Method[] cachedFireExc = {null};
            final Method[] cachedFireOther = new Method[8];

            final Object handler = Proxy.newProxyInstance(
                nettyLoader,
                new Class<?>[]{channelInboundHandlerIface},
                (proxy, method, args) -> {
                    final String mname = method.getName();
                    final Object ctx = (args != null && args.length > 0) ? args[0] : null;

                    switch (mname) {
                        case "channelRead": {
                            if (args != null && args.length >= 2) {
                                logSpawnPlayerIfNeeded(args[1]);
                                if (ctx != null) {
                                    if (cachedFireRead[0] == null) {
                                        cachedFireRead[0] = findMethodByName(
                                            ctx.getClass(), "fireChannelRead", Object.class);
                                    }
                                    if (cachedFireRead[0] != null) {
                                        cachedFireRead[0].invoke(ctx, args[1]);
                                    }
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
                                if (cachedFireExc[0] != null) {
                                    cachedFireExc[0].invoke(ctx, args[1]);
                                }
                            }
                            return null;
                        }
                        case "channelRegistered":
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelRegistered", cachedFireOther, 0);
                            return null;
                        case "channelUnregistered":
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelUnregistered", cachedFireOther, 1);
                            return null;
                        case "channelActive":
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelActive", cachedFireOther, 2);
                            return null;
                        case "channelInactive":
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelInactive", cachedFireOther, 3);
                            return null;
                        case "channelReadComplete":
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelReadComplete", cachedFireOther, 4);
                            return null;
                        case "userEventTriggered":
                            if (ctx != null && args != null && args.length >= 2) {
                                if (cachedFireOther[5] == null) {
                                    cachedFireOther[5] = findMethodByName(
                                        ctx.getClass(), "fireUserEventTriggered", Object.class);
                                }
                                if (cachedFireOther[5] != null) {
                                    cachedFireOther[5].invoke(ctx, args[1]);
                                }
                            }
                            return null;
                        case "channelWritabilityChanged":
                            if (ctx != null) invokeFireNoArg(ctx, "fireChannelWritabilityChanged", cachedFireOther, 6);
                            return null;
                        case "handlerAdded":
                        case "handlerRemoved":
                            return null;
                        case "equals":
                            return proxy == args[0];
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        case "toString":
                            return "FrenchifyPacketLog$Handler";
                        default:
                            if (method.getReturnType() == boolean.class) return false;
                            if (method.getReturnType() == int.class) return 0;
                            return null;
                    }
                }
            );

            Method addBefore = findAddBefore(pipeline.getClass());
            if (addBefore != null) {
                addBefore.setAccessible(true);
                final String[] anchors = {
                    "packet_handler", "decoder", "inbound_handler", "splitter", "encoder"
                };
                for (String anchor : anchors) {
                    try {
                        addBefore.invoke(pipeline, anchor, HANDLER_KEY, handler);
                        installState = "install:ok:" + anchor;
                        return;
                    } catch (Exception ignored) {
                    }
                }
            }

            Method addLast = findMethodByName(pipeline.getClass(), "addLast", String.class,
                Class.forName("io.netty.channel.ChannelHandler"));
            if (addLast == null) {
                for (Method m : pipeline.getClass().getMethods()) {
                    if (!"addLast".equals(m.getName())) continue;
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 2 && p[0] == String.class) {
                        addLast = m;
                        addLast.setAccessible(true);
                        break;
                    }
                }
            }
            if (addLast != null) {
                addLast.setAccessible(true);
                addLast.invoke(pipeline, HANDLER_KEY, handler);
                installState = "install:ok:addLast";
                return;
            }

            installState = "install:no_addBefore";
        } catch (Exception e) {
            installState = "install:exception:" + e.getClass().getSimpleName();
        }
    }

    private static Method findMethodByName(Class<?> cls, String name, Class<?>... params) {
        try {
            Method m = cls.getMethod(name, params);
            m.setAccessible(true);
            return m;
        } catch (NoSuchMethodException ignored) {
        }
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

    private static void invokeFireNoArg(Object ctx, String methodName, Method[] cache, int idx) {
        try {
            if (cache[idx] == null) {
                cache[idx] = findMethodByName(ctx.getClass(), methodName);
            }
            if (cache[idx] != null) cache[idx].invoke(ctx);
        } catch (Exception ignored) {
        }
    }

    private static native void nativeOnSpawnPlayerEntity(int entityId);
}
