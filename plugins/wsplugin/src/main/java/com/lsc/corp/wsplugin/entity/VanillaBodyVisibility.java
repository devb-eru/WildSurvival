package com.lsc.corp.wsplugin.entity;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/** Paper 26.2 packet adapter. The server actor stays visible and targetable to the game logic. */
final class VanillaBodyVisibility {
    private final Logger logger;
    private final Method getHandle;
    private final Method getData;
    private final Method getValue;
    private final Method dataValue;
    private final Object sharedFlags;
    private final int invisible;
    private final Constructor<?> metadata;
    private final Field connection;
    private final Method send;
    private boolean warned;

    static VanillaBodyVisibility create(Logger logger) {
        try {
            return new VanillaBodyVisibility(logger);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError problem) {
            logger.log(Level.WARNING, "Vanilla body replacement is unavailable on this Paper build.", problem);
            return null;
        }
    }

    private VanillaBodyVisibility(Logger logger) throws ReflectiveOperationException {
        this.logger = logger;
        var craftEntity = Class.forName("org.bukkit.craftbukkit.entity.CraftEntity");
        var entity = Class.forName("net.minecraft.world.entity.Entity");
        var accessor = Class.forName("net.minecraft.network.syncher.EntityDataAccessor");
        var value = Class.forName("net.minecraft.network.syncher.SynchedEntityData$DataValue");
        var dataPacket = Class.forName("net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket");
        getHandle = craftEntity.getMethod("getHandle");
        getData = entity.getMethod("getEntityData");
        getValue = getData.getReturnType().getMethod("get", accessor);
        dataValue = value.getMethod("create", accessor, Object.class);
        var flags = entity.getDeclaredField("DATA_SHARED_FLAGS_ID");
        flags.setAccessible(true);
        sharedFlags = flags.get(null);
        invisible = 1 << entity.getField("FLAG_INVISIBLE").getInt(null);
        metadata = dataPacket.getConstructor(int.class, List.class);
        connection = Class.forName("net.minecraft.server.level.ServerPlayer").getField("connection");
        send = connection.getType().getMethod("send", Class.forName("net.minecraft.network.protocol.Packet"));
    }

    Byte flags(Entity owner) {
        try {
            Object data = getData.invoke(getHandle.invoke(owner));
            return (Byte) getValue.invoke(data, sharedFlags);
        } catch (ReflectiveOperationException | RuntimeException problem) {
            warn(problem);
            return null;
        }
    }

    boolean send(Entity owner, Collection<Player> viewers, byte flags, boolean hide) {
        if (viewers.isEmpty()) return true;
        try {
            byte outgoing = hide ? (byte) (flags | invisible) : flags;
            Object value = dataValue.invoke(null, sharedFlags, outgoing);
            Object packet = metadata.newInstance(owner.getEntityId(), List.of(value));
            for (Player viewer : viewers) send.invoke(connection.get(getHandle.invoke(viewer)), packet);
            return true;
        } catch (ReflectiveOperationException | RuntimeException problem) {
            warn(problem);
            return false;
        }
    }

    private void warn(Exception problem) {
        if (warned) return;
        warned = true;
        logger.log(Level.WARNING, "Could not send vanilla body visibility for an entity.", problem);
    }
}
