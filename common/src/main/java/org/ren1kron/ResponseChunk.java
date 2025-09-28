package org.ren1kron;

import java.io.Serializable;

/** Фрагмент большого ответа по UDP. */
public class ResponseChunk implements Serializable {
    private final long requestId;
    private final int part;     // 0..total-1
    private final int total;
    private final byte[] data;  // кусок сериализованного CommandResponse

    public ResponseChunk(long requestId, int part, int total, byte[] data) {
        this.requestId = requestId;
        this.part = part;
        this.total = total;
        this.data = data;
    }
    public long getRequestId() { return requestId; }
    public int getPart() { return part; }
    public int getTotal() { return total; }
    public byte[] getData() { return data; }
}
