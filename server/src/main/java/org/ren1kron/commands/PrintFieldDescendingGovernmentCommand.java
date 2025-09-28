package org.ren1kron.commands;

import org.ren1kron.*;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class PrintFieldDescendingGovernmentCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        List<String> values = CollectionManager.getInstance().getAll().stream()
                .map(City::getGovernment)
                .sorted(Comparator.<Government>naturalOrder().reversed())
                .map(Enum::name)
                .collect(Collectors.toList());
        String msg = "government по убыванию: " + String.join(", ", values);
        return new CommandResponse(req.getRequestId(), true, msg, null);
    }
}
