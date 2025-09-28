package org.ren1kron.commands;

import org.ren1kron.*;

public class ExitCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        CollectionManager.getInstance().save();
        new Thread(() -> System.exit(0)).start();
        return new CommandResponse(req.getRequestId(), true, "Сервер завершает работу", null);
    }
}
