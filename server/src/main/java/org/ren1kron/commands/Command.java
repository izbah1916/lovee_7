package org.ren1kron.commands;

import org.ren1kron.CommandRequest;
import org.ren1kron.CommandResponse;

public interface Command {
    CommandResponse execute(CommandRequest req, long userId) throws Exception;
}
