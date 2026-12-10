package com.example.examplemod.client.friends;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** RFC 5389 binding request sent on the punch socket. The mapped port is the port peers must hit. */
public final class StunDiscovery {

    private static final int BINDING_SUCCESS = 0x0101;
    private static final int MAPPED_ADDRESS = 0x0001;
    private static final int XOR_MAPPED_ADDRESS = 0x0020;
    private static final int MAGIC_COOKIE = 0x2112A442;
    private static final String[] HOSTS = {
        "stun.l.google.com",
        "stun1.l.google.com",
        "stunserver.org"
    };
    private static final int[] PORTS = {19302, 19302, 3478};

    private static final AtomicReference<Endpoint> CACHED = new AtomicReference<>();
    private static final AtomicReference<byte[]> PENDING_ID = new AtomicReference<>();
    private static volatile CompletableFuture<Endpoint> pending;

    private StunDiscovery() {
    }

    public record Endpoint(String ip, int port, long discoveredAt) {
    }

    public static Endpoint cached() {
        return CACHED.get();
    }

    public static Endpoint discover(DatagramSocket socket) {
        Endpoint cached = CACHED.get();
        if (cached != null && System.currentTimeMillis() - cached.discoveredAt < 120_000L) {
            return cached;
        }
        byte[] transactionId = new byte[12];
        new SecureRandom().nextBytes(transactionId);
        byte[] request = bindingRequest(transactionId);
        for (int index = 0; index < HOSTS.length; index++) {
            CompletableFuture<Endpoint> future = new CompletableFuture<>();
            pending = future;
            PENDING_ID.set(transactionId);
            try {
                InetAddress address = InetAddress.getByName(HOSTS[index]);
                socket.send(new DatagramPacket(request, request.length, address, PORTS[index]));
                Endpoint endpoint = future.get(3, TimeUnit.SECONDS);
                if (endpoint != null) {
                    CACHED.set(endpoint);
                    PENDING_ID.set(null);
                    return endpoint;
                }
            } catch (Exception ignored) {
                // Try the next public STUN server.
            }
        }
        PENDING_ID.set(null);
        return CACHED.get();
    }

    public static boolean accept(byte[] data, int length) {
        if (data == null || length < 20) {
            return false;
        }
        int type = ((data[0] & 0xFF) << 8) | (data[1] & 0xFF);
        int cookie = ((data[4] & 0xFF) << 24) | ((data[5] & 0xFF) << 16) | ((data[6] & 0xFF) << 8) | (data[7] & 0xFF);
        if (cookie != MAGIC_COOKIE) {
            return false;
        }
        byte[] expected = PENDING_ID.get();
        if (expected == null || !Arrays.equals(expected, 0, 12, data, 8, 20)) {
            return true;
        }
        if (type == BINDING_SUCCESS) {
            Endpoint endpoint = parseAttributes(data, length);
            CompletableFuture<Endpoint> future = pending;
            if (endpoint != null && future != null) {
                CACHED.set(endpoint);
                future.complete(endpoint);
            }
        }
        return true;
    }

    private static byte[] bindingRequest(byte[] transactionId) {
        byte[] packet = new byte[20];
        packet[0] = 0x00;
        packet[1] = 0x01;
        packet[4] = (byte) ((MAGIC_COOKIE >>> 24) & 0xFF);
        packet[5] = (byte) ((MAGIC_COOKIE >>> 16) & 0xFF);
        packet[6] = (byte) ((MAGIC_COOKIE >>> 8) & 0xFF);
        packet[7] = (byte) (MAGIC_COOKIE & 0xFF);
        System.arraycopy(transactionId, 0, packet, 8, 12);
        return packet;
    }

    private static Endpoint parseAttributes(byte[] data, int length) {
        int offset = 20;
        while (offset + 4 <= length) {
            int type = ((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF);
            int attributeLength = ((data[offset + 2] & 0xFF) << 8) | (data[offset + 3] & 0xFF);
            int value = offset + 4;
            if (value + attributeLength > length) {
                break;
            }
            if ((type == XOR_MAPPED_ADDRESS || type == MAPPED_ADDRESS) && attributeLength >= 8) {
                Endpoint endpoint = readAddress(data, value, type == XOR_MAPPED_ADDRESS);
                if (endpoint != null) {
                    return endpoint;
                }
            }
            offset = value + ((attributeLength + 3) & ~3);
        }
        return null;
    }

    private static Endpoint readAddress(byte[] data, int value, boolean xor) {
        int family = data[value + 1] & 0xFF;
        int port = ((data[value + 2] & 0xFF) << 8) | (data[value + 3] & 0xFF);
        if (xor) {
            port ^= (MAGIC_COOKIE >>> 16) & 0xFFFF;
        }
        if (family != 0x01) {
            return null;
        }
        int raw = ((data[value + 4] & 0xFF) << 24) | ((data[value + 5] & 0xFF) << 16)
            | ((data[value + 6] & 0xFF) << 8) | (data[value + 7] & 0xFF);
        if (xor) {
            raw ^= MAGIC_COOKIE;
        }
        String ip = ((raw >>> 24) & 0xFF) + "." + ((raw >>> 16) & 0xFF) + "."
            + ((raw >>> 8) & 0xFF) + "." + (raw & 0xFF);
        return new Endpoint(ip, port, System.currentTimeMillis());
    }
}
