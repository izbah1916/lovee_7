package org.ren1kron.commands;

import org.ren1kron.*;

public class HistoryCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        return new CommandResponse(req.getRequestId(), true,
                "Команда HISTORY не поддерживается на сервере", null);
    }
}
