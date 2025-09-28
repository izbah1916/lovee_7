package org.ren1kron.commands;

import org.ren1kron.*;

public class AddIfMaxCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) throws Exception {
        City c = req.getPayload();
        if (c == null) return new CommandResponse(req.getRequestId(), false, "Требуется City", null);
        c.setOwnerId(userId);
        boolean ok = CollectionManager.getInstance().addIfMax(c, userId);
        return new CommandResponse(req.getRequestId(), ok,
                ok ? "Добавлено (элемент больше текущего максимального)" :
                        "Не добавлено (элемент не больше максимального)", null);
    }
}
