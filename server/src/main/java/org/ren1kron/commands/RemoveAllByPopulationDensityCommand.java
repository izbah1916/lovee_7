package org.ren1kron.commands;

import org.ren1kron.*;

public class RemoveAllByPopulationDensityCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) throws Exception {
        String[] args = req.getArgs();
        if (args.length != 1) {
            return new CommandResponse(req.getRequestId(), false,
                    "Использование: remove_all_by_population_density <populationDensity>", null);
        }
        int d;
        try {
            d = Integer.parseInt(args[0]);
            if (d <= 0) {
                return new CommandResponse(req.getRequestId(), false,
                        "populationDensity должен быть положительным целым числом", null);
            }
        } catch (NumberFormatException e) {
            return new CommandResponse(req.getRequestId(), false, "Неверное число", null);
        }

        int removed = CollectionManager.getInstance().removeAllByPopulationDensity(d, userId);
        String msg = (removed == 0)
                ? "Нет ваших элементов с указанной плотностью"
                : "Удалено объектов: " + removed;
        return new CommandResponse(req.getRequestId(), true, msg, null);
    }
}
