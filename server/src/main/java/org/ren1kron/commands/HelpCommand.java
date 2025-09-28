package org.ren1kron.commands;

import org.ren1kron.*;

public class HelpCommand implements Command {
    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        String msg = String.join("\n",
                "help : вывести справку по доступным командам",
                "info : вывести информацию о коллекции",
                "show : вывести все элементы коллекции",
                "add {element} : добавить новый элемент в коллекцию",
                "update id {element} : обновить элемент с указанным id",
                "remove_by_id id : удалить элемент по id",
                "clear : очистить коллекцию (только свои элементы)",
                "save : зафиксировать состояние коллекции (метка времени)",
                "execute_script file_name : исполнить команды из файла",
                "exit : завершить сервер",
                "head : вывести первый элемент коллекции",
                "remove_head : вывести и удалить первый элемент (если принадлежит вам)",
                "add_if_max {element} : добавить, если элемент больше максимального",
                "remove_all_by_population_density d : удалить все с density = d (свои)",
                "filter_less_than_population_density d : вывести элементы с density < d",
                "print_field_descending_government : вывести government по убыванию"
        );
        return new CommandResponse(req.getRequestId(), true, msg, null);
    }
}
