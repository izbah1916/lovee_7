package org.ren1kron.commands;

import org.ren1kron.CommandRequest;
import org.ren1kron.CommandResponse;
import org.ren1kron.CollectionManager;

public class SaveServerCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        // сохраняем метку времени, без IOException
        CollectionManager.getInstance().save();
        return new CommandResponse(
                req.getRequestId(),
                true,
                "Коллекция успешно сохранена на сервере",
                null
        );
    }
}
