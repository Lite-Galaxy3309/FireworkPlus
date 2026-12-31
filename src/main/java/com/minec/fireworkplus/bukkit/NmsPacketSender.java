package com.minec.fireworkplus.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sends 1.12.2 particle packets using the server's NMS classes.
 *
 * <p>The 1.12.2 protocol lets us send one exact particle at a time by using
 * {@code count = 0}. For REDSTONE the packet's offset fields are the RGB colour
 * and {@code speed} is 1.0; for FIREWORKS_SPARK the offset fields are the
 * initial velocity and {@code speed} is 1.0. This is what makes server-side
 * coloured firework simulation possible without any client mod.</p>
 */
public final class NmsPacketSender {

    private static final int[] NO_DATA = new int[0];

    private final Logger logger;
    private final Object redstoneParticle;
    private final Object sparkParticle;
    private final Object critParticle;
    private final Constructor<?> packetConstructor;
    private final Class<?> packetBase;
    private final Map<Player, Object> connections = new IdentityHashMap<Player, Object>();
    private final Map<Class<?>, Method> getHandleMethods = new HashMap<Class<?>, Method>();
    private final Map<Class<?>, Field> connectionFields = new HashMap<Class<?>, Field>();
    private final Map<Class<?>, Method> sendPacketMethods = new HashMap<Class<?>, Method>();
    private boolean warned;

    private NmsPacketSender(Logger logger, Object redstoneParticle, Object sparkParticle, Object critParticle,
                            Constructor<?> packetConstructor, Class<?> packetBase, Class<?> packetClass) {
        this.logger = logger;
        this.redstoneParticle = redstoneParticle;
        this.sparkParticle = sparkParticle;
        this.critParticle = critParticle;
        this.packetConstructor = packetConstructor;
        this.packetBase = packetBase;
        // Force the class to be loaded now so a version mismatch fails early.
        this.getClass();
        if (!packetBase.isAssignableFrom(packetClass)) {
            throw new IllegalStateException("PacketPlayOutWorldParticles 不是 Packet 的子类");
        }
    }

    public static NmsPacketSender create(Logger logger) throws Exception {
        String version = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
        String nms = "net.minecraft.server." + version + ".";
        Class<?> enumParticle = Class.forName(nms + "EnumParticle");
        Object redstone = enumParticle.getField("REDSTONE").get(null);
        Object spark = enumParticle.getField("FIREWORKS_SPARK").get(null);
        Object crit = enumParticle.getField("CRIT").get(null);
        Class<?> packetClass = Class.forName(nms + "PacketPlayOutWorldParticles");
        Constructor<?> constructor = packetClass.getConstructor(
                enumParticle, boolean.class, float.class, float.class, float.class, float.class,
                float.class, float.class, float.class, int.class, int[].class);
        Class<?> packetBase = Class.forName(nms + "Packet");
        return new NmsPacketSender(logger, redstone, spark, crit, constructor, packetBase, packetClass);
    }

    public void sendRedstone(List<Viewer> viewers, double x, double y, double z,
                             float red, float green, float blue, double maxDistanceSquared) {
        if (viewers.isEmpty()) {
            return;
        }
        Object packet = this.packet(this.redstoneParticle, x, y, z,
                clamp(red), clamp(green), clamp(blue), 1.0F, 0);
        this.sendTo(viewers, packet, x, y, z, maxDistanceSquared);
    }

    public void sendSpark(List<Viewer> viewers, double x, double y, double z,
                          double vx, double vy, double vz, double maxDistanceSquared) {
        if (viewers.isEmpty()) {
            return;
        }
        Object packet = this.packet(this.sparkParticle, x, y, z,
                (float) vx, (float) vy, (float) vz, 1.0F, 0);
        this.sendTo(viewers, packet, x, y, z, maxDistanceSquared);
    }

    public void sendCrit(List<Viewer> viewers, double x, double y, double z,
                         int count, double spread, double speed, double maxDistanceSquared) {
        if (viewers.isEmpty() || count <= 0) {
            return;
        }
        Object packet = this.packet(this.critParticle, x, y, z,
                (float) spread, (float) spread, (float) spread, (float) speed, count);
        this.sendTo(viewers, packet, x, y, z, maxDistanceSquared);
    }

    private Object packet(Object particle, double x, double y, double z,
                          float offsetX, float offsetY, float offsetZ, float speed, int count) {
        try {
            return this.packetConstructor.newInstance(particle, Boolean.FALSE,
                    (float) x, (float) y, (float) z, offsetX, offsetY, offsetZ, speed, count, NO_DATA);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("无法构造 1.12.2 粒子包", ex);
        }
    }

    private void sendTo(List<Viewer> viewers, Object packet, double x, double y, double z,
                        double maxDistanceSquared) {
        for (Viewer viewer : viewers) {
            if (!viewer.player.isOnline()) {
                continue;
            }
            double dx = viewer.x - x;
            double dy = viewer.y - y;
            double dz = viewer.z - z;
            if (dx * dx + dy * dy + dz * dz > maxDistanceSquared) {
                continue;
            }
            try {
                Object connection = this.connection(viewer.player);
                Method method = this.sendPacketMethod(connection.getClass());
                method.invoke(connection, packet);
            } catch (Throwable throwable) {
                this.warnOnce("向玩家 " + viewer.player.getName() + " 发送粒子包失败", throwable);
            }
        }
    }

    private Object connection(Player player) throws ReflectiveOperationException {
        Object cached = this.connections.get(player);
        if (cached != null) {
            return cached;
        }
        Method getHandle = this.getHandleMethod(player.getClass());
        Object handle = getHandle.invoke(player);
        Field field = this.connectionField(handle.getClass());
        Object connection = field.get(handle);
        this.connections.put(player, connection);
        return connection;
    }

    private Method getHandleMethod(Class<?> playerClass) throws NoSuchMethodException {
        Method method = this.getHandleMethods.get(playerClass);
        if (method == null) {
            method = playerClass.getMethod("getHandle");
            method.setAccessible(true);
            this.getHandleMethods.put(playerClass, method);
        }
        return method;
    }

    private Field connectionField(Class<?> handleClass) throws NoSuchFieldException {
        Field field = this.connectionFields.get(handleClass);
        if (field != null) {
            return field;
        }
        Class<?> current = handleClass;
        while (current != null) {
            try {
                field = current.getDeclaredField("playerConnection");
                field.setAccessible(true);
                this.connectionFields.put(handleClass, field);
                return field;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException("playerConnection");
    }

    private Method sendPacketMethod(Class<?> connectionClass) throws NoSuchMethodException {
        Method method = this.sendPacketMethods.get(connectionClass);
        if (method != null) {
            return method;
        }
        for (Method candidate : connectionClass.getMethods()) {
            if ("sendPacket".equals(candidate.getName())
                    && candidate.getParameterTypes().length == 1
                    && candidate.getParameterTypes()[0].isAssignableFrom(this.packetBase)) {
                candidate.setAccessible(true);
                this.sendPacketMethods.put(connectionClass, candidate);
                return candidate;
            }
        }
        throw new NoSuchMethodException("sendPacket");
    }

    private void warnOnce(String message, Throwable throwable) {
        if (!this.warned) {
            this.warned = true;
            this.logger.log(Level.SEVERE, message + "（后续同类错误不再重复输出）", throwable);
        }
    }

    private static float clamp(float value) {
        if (value < 0.0F) {
            return 0.0F;
        }
        if (value > 1.0F) {
            return 1.0F;
        }
        return value;
    }
}
