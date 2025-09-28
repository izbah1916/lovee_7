package org.ren1kron.commands;

import org.ren1kron.*;

import java.util.List;

public class HeadCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        City head = CollectionManager.getInstance().head();
        if (head == null) return new CommandResponse(req.getRequestId(), false, "Коллекция пуста", null);
        return new CommandResponse(req.getRequestId(), true, "Первый элемент:", List.of(head));
    }
}
