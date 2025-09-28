package org.ren1kron.commands;

import org.ren1kron.*;
import java.util.List;

public class InfoCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        List<City> list = CollectionManager.getInstance().getAll();
        String msg = String.format(
                "Тип: %s | Размер: %d | Инициализировано: %s | Сохранено: %s",
                list.getClass().getSimpleName(),
                list.size(),
                CollectionManager.getInstance().getLastInitTime(),
                CollectionManager.getInstance().getLastSaveTime()
        );
        return new CommandResponse(req.getRequestId(), true, msg, null);
    }
}
