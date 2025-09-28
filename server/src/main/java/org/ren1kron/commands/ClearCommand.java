package org.ren1kron.commands;

import org.ren1kron.*;
import java.sql.*;
import java.util.List;
import java.util.stream.Collectors;

public class ClearCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) throws Exception {
        // удаляем все города, принадлежащие пользователю
        List<City> mine = CollectionManager.getInstance().getAll().stream()
                .filter(c -> c.getOwnerId() == userId).collect(Collectors.toList());
        int count = 0;
        for (City c : mine) {
            if (CollectionManager.getInstance().removeById(c.getId(), userId)) count++;
        }
        return new CommandResponse(req.getRequestId(), true, "Удалено ваших элементов: " + count, null);
    }
}
