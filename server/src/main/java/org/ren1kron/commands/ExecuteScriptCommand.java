package org.ren1kron.commands;

import org.ren1kron.*;
import static org.ren1kron.ServerMain.getCommands;

import java.io.*;
import java.sql.Timestamp;
import java.util.*;

/**
 * Серверный execute_script:
 * - читает файл на сервере;
 * - для команд ADD/UPDATE/ADD_IF_MAX парсит City из следующих строк (11 полей);
 * - поддерживает вложенные execute_script с защитой от рекурсии.
 *
 * Формат блока City (ровно в этом порядке, одна строка = одно поле):
 * 1)  name (String, !empty)
 * 2)  coord_x (Long <= 579)
 * 3)  coord_y (Double)
 * 4)  area (Integer > 0)
 * 5)  population (Long > 0)
 * 6)  metersAboveSeaLevel (Float, nullable: пустая строка)
 * 7)  populationDensity (int > 0)
 * 8)  agglomeration (float)
 * 9)  government (enum name, регистр не важен: ARISTOCRACY/ANARCHY/MONARCHY/OLIGARCHY/TOTALITARIANISM)
 * 10) governor.height (Long > 0)
 * 11) governor.birthday (millis since epoch, nullable: пустая строка)
 */
public class ExecuteScriptCommand implements Command {
    private static final int MAX_DEPTH = 50;
    private static final Deque<File> callStack = new ArrayDeque<>();

    @Override
    public CommandResponse execute(CommandRequest req, long userId) {
        String[] args = req.getArgs();
        if (args.length != 1) {
            return new CommandResponse(req.getRequestId(), false,
                    "Использование: execute_script <server_file_path>", null);
        }

        File file = new File(args[0]);
        if (!file.canRead()) {
            return new CommandResponse(req.getRequestId(), false,
                    "Невозможно прочитать файл: " + file.getAbsolutePath(), null);
        }
        if (callStack.contains(file)) {
            return new CommandResponse(req.getRequestId(), false,
                    "Обнаружено зацикливание скриптов: " + file.getAbsolutePath(), null);
        }
        if (callStack.size() >= MAX_DEPTH) {
            return new CommandResponse(req.getRequestId(), false,
                    "Превышена допустимая глубина вложенности скриптов", null);
        }

        callStack.push(file);
        List<String> report = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String raw;
            int lineNo = 0;

            while ((raw = br.readLine()) != null) {
                lineNo++;
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                String[] parts = line.split("\\s+", 2);
                CommandType type;
                try {
                    type = CommandType.valueOf(parts[0].toUpperCase());
                } catch (IllegalArgumentException e) {
                    report.add(err(lineNo, "Неизвестная команда: " + parts[0]));
                    continue;
                }

                // normalize args and special syntaxes (update id 5 → update 5)
                String[] cmdArgs = parts.length > 1 ? parts[1].trim().split("\\s+") : new String[0];
                if ((type == CommandType.UPDATE || type == CommandType.REMOVE_BY_ID)
                        && cmdArgs.length >= 1 && "id".equalsIgnoreCase(cmdArgs[0])) {
                    cmdArgs = Arrays.copyOfRange(cmdArgs, 1, cmdArgs.length);
                }

                // вложенный execute_script
                if (type == CommandType.EXECUTE_SCRIPT) {
                    if (cmdArgs.length != 1) {
                        report.add(err(lineNo, "EXECUTE_SCRIPT требует ровно один аргумент — путь к файлу"));
                        continue;
                    }
                    CommandResponse nested = execute(
                            new CommandRequest(
                                    req.getRequestId(), req.getLogin(), req.getPassword(),
                                    CommandType.EXECUTE_SCRIPT, cmdArgs, null
                            ),
                            userId
                    );
                    report.add((nested.isSuccess() ? ok(lineNo) : err(lineNo, "Ошибка вложенного скрипта"))
                            + "\n" + nested.getMessage());
                    // продолжаем, даже если вложенный скрипт вернул ошибку (по желанию можно прерывать)
                    continue;
                }

                City payload = null;
                if (type == CommandType.ADD || type == CommandType.UPDATE || type == CommandType.ADD_IF_MAX) {
                    // читаем 11 строк полей для City
                    try {
                        payload = readCityBlock(br, lineNo);
                        // lineNo мы не двигаем вручную, т.к. br.readLine() уже сдвинуло курсор;
                        // для сообщений будем печатать "после строки N" при ошибке парсинга
                    } catch (IllegalArgumentException ex) {
                        report.add(err(lineNo, "Некорректный блок City: " + ex.getMessage()));
                        continue;
                    } catch (IOException ioEx) {
                        report.add(err(lineNo, "Ошибка чтения блока City: " + ioEx.getMessage()));
                        continue;
                    }
                }

                org.ren1kron.commands.Command cmd = getCommands().get(type);
                if (cmd == null) {
                    report.add(err(lineNo, "Команда не зарегистрирована на сервере: " + type));
                    continue;
                }

                CommandRequest innerReq = new CommandRequest(
                        req.getRequestId(),
                        req.getLogin(),
                        req.getPassword(),
                        type,
                        cmdArgs,
                        payload
                );

                try {
                    CommandResponse innerResp = cmd.execute(innerReq, userId);
                    report.add((innerResp.isSuccess() ? ok(lineNo) : err(lineNo, "Ошибка"))
                            + " " + type + " " + Arrays.toString(cmdArgs)
                            + (innerResp.getMessage() == null ? "" : " — " + innerResp.getMessage()));
                } catch (Exception ex) {
                    report.add(err(lineNo, "Исключение при выполнении " + type + ": " + ex.getMessage()));
                }
            }

        } catch (IOException e) {
            callStack.pop();
            return new CommandResponse(req.getRequestId(), false,
                    "Ошибка чтения скрипта: " + e.getMessage(), null);
        }

        callStack.pop();
        return new CommandResponse(req.getRequestId(), true, String.join("\n", report), null);
    }

    // --------- вспомогательные ---------

    private static String ok(int lineNo)  { return "[OK@" + lineNo + "]"; }
    private static String err(int lineNo, String msg) { return "[ERR@" + lineNo + "] " + msg; }

    /**
     * Читает 11 строк блока City и собирает объект. Бросает IllegalArgumentException при некорректных данных.
     */
    private static City readCityBlock(BufferedReader br, int prevLineNo) throws IOException {
        // читаем строго 11 строк
        String name            = requireString(br, "name", true);
        long   cx              = requireLongMax(br, "coord_x", 579L);
        double cy              = requireDouble(br, "coord_y");
        int    area            = requireIntMin(br, "area", 1);
        long   population      = requireLongMin(br, "population", 1L);
        Float  masl            = optionalFloat(br, "metersAboveSeaLevel");
        int    density         = requireIntMin(br, "populationDensity", 1);
        float  agglom          = requireFloat(br, "agglomeration");
        Government government  = requireGovernment(br, "government");
        long   govHeight       = requireLongMin(br, "governor.height", 1L);
        Date   govBirthday     = optionalMillisDate(br, "governor.birthday");

        City c = new City();
        c.setName(name);
        c.setCoordinates(new Coordinates(cx, cy));
        // creationDate назначит БД; можем поставить временно — не критично
        c.setCreationDate(new Date(System.currentTimeMillis()));
        c.setArea(area);
        c.setPopulation(population);
        c.setMetersAboveSeaLevel(masl);
        c.setPopulationDensity(density);
        c.setAgglomeration(agglom);
        c.setGovernment(government);
        c.setGovernor(new Human(govHeight, govBirthday));
        return c;
    }

    // --- парсеры полей (одна строка = одно значение) ---

    private static String requireString(BufferedReader br, String field, boolean nonEmpty) throws IOException {
        String s = nextLineOrThrow(br, field);
        if (nonEmpty && (s == null || s.isEmpty())) throw new IllegalArgumentException("Поле " + field + " пустое");
        return s;
    }

    private static long requireLongMax(BufferedReader br, String field, long max) throws IOException {
        String s = nextLineOrThrow(br, field);
        try {
            long v = Long.parseLong(s);
            if (v > max) throw new IllegalArgumentException("Поле " + field + " > " + max);
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Поле " + field + " должно быть Long");
        }
    }

    private static long requireLongMin(BufferedReader br, String field, long min) throws IOException {
        String s = nextLineOrThrow(br, field);
        try {
            long v = Long.parseLong(s);
            if (v < min) throw new IllegalArgumentException("Поле " + field + " должно быть >= " + min);
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Поле " + field + " должно быть Long");
        }
    }

    private static int requireIntMin(BufferedReader br, String field, int min) throws IOException {
        String s = nextLineOrThrow(br, field);
        try {
            int v = Integer.parseInt(s);
            if (v < min) throw new IllegalArgumentException("Поле " + field + " должно быть >= " + min);
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Поле " + field + " должно быть Integer");
        }
    }

    private static double requireDouble(BufferedReader br, String field) throws IOException {
        String s = nextLineOrThrow(br, field);
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Поле " + field + " должно быть Double");
        }
    }

    private static float requireFloat(BufferedReader br, String field) throws IOException {
        String s = nextLineOrThrow(br, field);
        try {
            return Float.parseFloat(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Поле " + field + " должно быть float");
        }
    }

    private static Float optionalFloat(BufferedReader br, String field) throws IOException {
        String s = nextLineOrThrow(br, field);
        if (s.isEmpty()) return null;
        try {
            return Float.parseFloat(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Поле " + field + " должно быть Float или пустым");
        }
    }

    private static Date optionalMillisDate(BufferedReader br, String field) throws IOException {
        String s = nextLineOrThrow(br, field);
        if (s.isEmpty()) return null;
        try {
            long ms = Long.parseLong(s);
            return new Date(ms);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Поле " + field + " — миллисекунды или пусто");
        }
    }

    private static Government requireGovernment(BufferedReader br, String field) throws IOException {
        String s = nextLineOrThrow(br, field);
        try {
            return Government.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Поле " + field + " — одно из: " + Arrays.toString(Government.values()));
        }
    }

    private static String nextLineOrThrow(BufferedReader br, String field) throws IOException {
        String s = br.readLine();
        if (s == null) throw new IllegalArgumentException("Ожидалось поле " + field + ", но файл закончился");
        return s.trim();
    }
}
