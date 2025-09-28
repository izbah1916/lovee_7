package org.ren1kron.commands;

import org.ren1kron.*;

public class RemoveByIdCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) throws Exception {
        String[] args = req.getArgs();
        if (args.length < 1) return new CommandResponse(req.getRequestId(), false, "Нужен id", null);
        int id;
        try { id = Integer.parseInt(args[0]); }
        catch (NumberFormatException e) { return new CommandResponse(req.getRequestId(), false, "Неверный id", null); }

        City existing = CollectionManager.getInstance().getById(id);
        if (existing == null) return new CommandResponse(req.getRequestId(), false, "Не найдено", null);
        if (existing.getOwnerId() != userId) return new CommandResponse(req.getRequestId(), false, "Нет прав", null);

        boolean ok = CollectionManager.getInstance().removeById(id, userId);
        return new CommandResponse(req.getRequestId(), ok,
                ok ? "Удалено" : "Ошибка удаления", null);
    }
}
