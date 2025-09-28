package org.ren1kron.commands;

import org.ren1kron.*;
import java.util.List;
import java.util.stream.Collectors;

public class FilterLessThanPopulationDensityCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        String[] args = req.getArgs();
        if (args.length != 1) {
            return new CommandResponse(req.getRequestId(), false,
                    "Использование: filter_less_than_population_density <populationDensity>", null);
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

        List<City> result = CollectionManager.getInstance().getAll()
                .stream()
                .filter(c -> c.getPopulationDensity() < d)
                .collect(Collectors.toList());

        return new CommandResponse(req.getRequestId(), true,
                "Элементы с populationDensity < " + d, result);
    }
}
