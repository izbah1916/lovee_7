package org.ren1kron.commands;

import org.ren1kron.*;
import java.util.List;

public class ShowCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        List<City> all = CollectionManager.getInstance().getAll();
        return new CommandResponse(req.getRequestId(), true, "OK", all);
    }
}
