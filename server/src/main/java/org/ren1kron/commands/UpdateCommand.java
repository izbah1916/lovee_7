package org.ren1kron.commands;

import org.ren1kron.*;

public class UpdateCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) throws Exception {
        String[] args = req.getArgs();
        if (args.length != 1 || req.getPayload() == null) {
            return new CommandResponse(req.getRequestId(), false,
                    "Использование: update <id> {element}", null);
        }

        int id;
        try {
            id = Integer.parseInt(args[0]);
            if (id <= 0) {
                return new CommandResponse(req.getRequestId(), false,
                        "id должен быть положительным целым", null);
            }
        } catch (NumberFormatException e) {
            return new CommandResponse(req.getRequestId(), false, "Неверный id", null);
        }

        City existing = CollectionManager.getInstance().getById(id);
        if (existing == null) {
            return new CommandResponse(req.getRequestId(), false, "Объект с таким id не найден", null);
        }
        if (existing.getOwnerId() != userId) {
            return new CommandResponse(req.getRequestId(), false, "Нет прав на изменение этого объекта", null);
        }

        City payload = req.getPayload();
        payload.setId(id);
        payload.setOwnerId(userId);
        payload.setCreationDate(existing.getCreationDate());

        boolean ok = CollectionManager.getInstance().update(id, payload, userId);
        return new CommandResponse(req.getRequestId(), ok,
                ok ? "Обновлено" : "Ошибка при обновлении", null);
    }
}
