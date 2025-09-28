package org.ren1kron.commands;

import org.ren1kron.*;

public class AddCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) throws Exception {
        City city = req.getPayload();
        if (city == null) {
            return new CommandResponse(req.getRequestId(), false, "Требуется объект City", null);
        }
        city.setOwnerId(userId);
        city.setCreationDate(new java.util.Date()); // окончательно установит БД/insert
        boolean ok = CollectionManager.getInstance().add(city, userId);
        return new CommandResponse(req.getRequestId(), ok,
                ok ? "Город добавлен" : "Ошибка при добавлении", null);
    }
}
