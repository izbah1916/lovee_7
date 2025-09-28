package org.ren1kron.commands;

import org.ren1kron.*;

public class SaveCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        CollectionManager.getInstance().save();
        return new CommandResponse(req.getRequestId(), true, "Состояние коллекции зафиксировано", null);
    }
}
