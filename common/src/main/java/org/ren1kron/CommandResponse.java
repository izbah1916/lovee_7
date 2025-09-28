package org.ren1kron;

import java.io.Serializable;
import java.util.List;

public class CommandResponse implements Serializable {
    private final long requestId;
    private final boolean success;
    private final String message;
    private final List<City> data;

    public CommandResponse(long requestId, boolean success, String message, List<City> data) {
        this.requestId = requestId;
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public long getRequestId() { return requestId; }
    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public List<City> getData() { return data; }
}
