package org.ren1kron;

import java.io.Serializable;

public class CommandRequest implements Serializable {
    private final long requestId;
    private final String login;
    private final String password;
    private final CommandType type;
    private final String[] args;
    private final City payload;

    public CommandRequest(long requestId,
                          String login,
                          String password,
                          CommandType type,
                          String[] args,
                          City payload) {
        this.requestId = requestId;
        this.login = login;
        this.password = password;
        this.type = type;
        this.args = args;
        this.payload = payload;
    }

    public long getRequestId() { return requestId; }
    public String getLogin() { return login; }
    public String getPassword() { return password; }
    public CommandType getType() { return type; }
    public String[] getArgs() { return args; }
    public City getPayload() { return payload; }
}
