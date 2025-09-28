package org.ren1kron;

import java.io.ByteArrayInputStream;
import java.io.ObjectInputStream;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.util.HashMap;
import java.util.Map;

/** Чтение CommandResponse по UDP с поддержкой чанков (ResponseChunk). */
public final class UdpResponseReader {

    private UdpResponseReader() {}

    public static CommandResponse read(Selector sel,
                                       DatagramChannel ch,
                                       long expectedRequestId,
                                       int timeoutMs) throws Exception {
        long start = System.currentTimeMillis();
        ByteBuffer buf = ByteBuffer.allocate(64 * 1024);

        Map<Integer, byte[]> parts = new HashMap<>();
        int total = -1;

        while (System.currentTimeMillis() - start < timeoutMs) {
            sel.select(Math.min(600, Math.max(1, timeoutMs)));
            for (SelectionKey key : sel.selectedKeys()) {
                if (!key.isReadable()) continue;
                buf.clear();
                ch.receive(buf);
                buf.flip();

                try (ObjectInputStream ois = new ObjectInputStream(
                        new ByteArrayInputStream(buf.array(), 0, buf.limit()))) {
                    Object obj = ois.readObject();

                    if (obj instanceof CommandResponse r) {
                        if (r.getRequestId() == expectedRequestId) {
                            sel.selectedKeys().clear();
                            return r;
                        }
                    } else if (obj instanceof ResponseChunk rc) {
                        if (rc.getRequestId() != expectedRequestId) continue;
                        parts.put(rc.getPart(), rc.getData());
                        if (total < 0) total = rc.getTotal();

                        // как только собрали все — склеиваем
                        if (parts.size() == total) {
                            int totalLen = 0;
                            for (int i = 0; i < total; i++) totalLen += parts.get(i).length;
                            byte[] all = new byte[totalLen];
                            int off = 0;
                            for (int i = 0; i < total; i++) {
                                byte[] b = parts.get(i);
                                System.arraycopy(b, 0, all, off, b.length);
                                off += b.length;
                            }
                            try (ObjectInputStream ois2 = new ObjectInputStream(new ByteArrayInputStream(all))) {
                                CommandResponse r = (CommandResponse) ois2.readObject();
                                if (r.getRequestId() == expectedRequestId) {
                                    sel.selectedKeys().clear();
                                    return r;
                                }
                            }
                        }
                    }
                }
            }
            sel.selectedKeys().clear();
        }
        return null; // таймаут
    }
}
