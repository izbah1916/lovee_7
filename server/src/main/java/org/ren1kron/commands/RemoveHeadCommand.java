package org.ren1kron.commands;

import org.ren1kron.*;

import java.util.List;

public class RemoveHeadCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) throws Exception {
        City removed = CollectionManager.getInstance().removeHead(userId);
        if (removed == null) return new CommandResponse(req.getRequestId(), false,
                "Либо коллекция пуста, либо первый элемент вам не принадлежит", null);
        return new CommandResponse(req.getRequestId(), true, "Удалён первый элемент:", List.of(removed));
    }
}
