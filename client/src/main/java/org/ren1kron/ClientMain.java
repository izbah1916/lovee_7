package org.ren1kron;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.StandardSocketOptions;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class ClientMain {
    private static final String SERVER_HOST      = "localhost";
    private static final int    SERVER_PORT      = 9876;
    private static final int    SCRIPT_MAX_DEPTH = 10;
    private static final int    HISTORY_LIMIT    = 11;
    private static final int    AUTH_TIMEOUT_MS  = 4000;
    private static final int    REQ_TIMEOUT_MS   = 15000; // ↑ для больших SHOW/фильтров

    public static void main(String[] args) throws Exception {
        DatagramChannel ch = DatagramChannel.open();
        ch.setOption(StandardSocketOptions.SO_RCVBUF, 1 << 20); // 1MB
        ch.setOption(StandardSocketOptions.SO_SNDBUF, 1 << 20); // 1MB
        ch.configureBlocking(false);
        Selector sel = Selector.open();
        ch.register(sel, SelectionKey.OP_READ);

        Scanner console = new Scanner(System.in, "UTF-8");
        AtomicLong idGen = new AtomicLong(1);

        while (true) {
            // ===== АУТЕНТИФИКАЦИЯ =====
            String login;
            String password;
            while (true) {
                System.out.println("Выберите действие:");
                System.out.println("  1) Войти (LOGIN)");
                System.out.println("  2) Зарегистрироваться (REGISTER)");
                System.out.print("Введите 1 или 2: ");
                String choice = console.nextLine().trim();
                if (!choice.equals("1") && !choice.equals("2")) {
                    System.out.println("Неверный выбор, попробуйте снова.\n");
                    continue;
                }

                System.out.print("Логин: ");
                login = console.nextLine().trim();
                System.out.print("Пароль: ");
                password = console.nextLine().trim();

                CommandType authType = choice.equals("1") ? CommandType.LOGIN : CommandType.REGISTER;
                long authReqId = idGen.getAndIncrement();
                CommandRequest authReq = new CommandRequest(
                        authReqId, login, password, authType, new String[0], null
                );

                ByteArrayOutputStream authBos = new ByteArrayOutputStream();
                try (ObjectOutputStream oos = new ObjectOutputStream(authBos)) {
                    oos.writeObject(authReq);
                }
                ch.send(ByteBuffer.wrap(authBos.toByteArray()), new InetSocketAddress(SERVER_HOST, SERVER_PORT));

                CommandResponse authResp = UdpResponseReader.read(sel, ch, authReqId, AUTH_TIMEOUT_MS);

                if (authResp == null) {
                    System.out.println("Сервер не ответил, попробуйте снова.\n");
                    continue;
                }

                System.out.println(authResp.getMessage() + "\n");
                if (authType == CommandType.LOGIN && authResp.isSuccess()) break;
                if (authType == CommandType.REGISTER && authResp.isSuccess()) {
                    System.out.println("Регистрация успешна. Пожалуйста, войдите.\n");
                }
            }

            // ===== СЕССИЯ =====
            System.out.println("=== Клиент запущен ===");
            System.out.printf("Подключено как '%s' к %s:%d%n", login, SERVER_HOST, SERVER_PORT);
            System.out.println("Введите 'help' для списка команд, 'logout' — для выхода из профиля.");

            Deque<Path>   scriptStack = new ArrayDeque<>();
            Deque<String> inputQueue  = new ArrayDeque<>();
            Deque<String> history     = new ArrayDeque<>();

            boolean inSession = true;
            while (inSession) {
                if (inputQueue.isEmpty()) {
                    System.out.print("> ");
                    String line = console.nextLine().trim();
                    if (line.isEmpty()) continue;
                    if (history.size() >= HISTORY_LIMIT) history.removeFirst();
                    history.addLast(line);
                    inputQueue.add(line);
                }

                String line = inputQueue.poll();
                String[] parts = line.trim().split("\\s+", 2);
                String cmdName = parts[0].toUpperCase();

                if ("HISTORY".equals(cmdName)) {
                    System.out.println("=== История последних команд ===");
                    int i = 1;
                    for (String h : history) System.out.printf("%2d: %s%n", i++, h);
                    continue;
                }

                CommandType type;
                try {
                    type = CommandType.valueOf(cmdName);
                } catch (IllegalArgumentException e) {
                    System.out.println("Неизвестная команда");
                    continue;
                }

                if (type == CommandType.EXIT) {
                    System.out.println("Клиент завершает работу");
                    System.exit(0);
                }

                if (type == CommandType.LOGOUT) {
                    long logoutReqId = idGen.getAndIncrement();
                    CommandRequest logoutReq = new CommandRequest(
                            logoutReqId, login, password, CommandType.LOGOUT, new String[0], null
                    );
                    ByteArrayOutputStream lbos = new ByteArrayOutputStream();
                    try (ObjectOutputStream oos = new ObjectOutputStream(lbos)) { oos.writeObject(logoutReq); }
                    ch.send(ByteBuffer.wrap(lbos.toByteArray()), new InetSocketAddress(SERVER_HOST, SERVER_PORT));

                    CommandResponse logoutResp = UdpResponseReader.read(sel, ch, logoutReqId, 3000);
                    System.out.println(logoutResp != null ? logoutResp.getMessage() : "Сервер не ответил на LOGOUT");
                    inSession = false;
                    break;
                }

                if (type == CommandType.REGISTER || type == CommandType.LOGIN) {
                    System.out.println("Вы уже авторизованы. Для выхода используйте 'logout'.");
                    continue;
                }

                // execute_script
                if (type == CommandType.EXECUTE_SCRIPT) {
                    if (parts.length < 2) { System.out.println("Использование: execute_script <путь>"); continue; }
                    Path raw = Paths.get(parts[1]);
                    Path scriptPath;
                    try {
                        scriptPath = raw.toRealPath().normalize();
                    } catch (IOException e) {
                        System.out.println("Невозможно прочитать скрипт: " + raw + " (" + e.getMessage() + ")");
                        continue;
                    }
                    if (!Files.isReadable(scriptPath)) { System.out.println("Невозможно прочитать: " + scriptPath); continue; }
                    if (scriptStack.contains(scriptPath)) { System.out.println("Зацикливание скрипта: " + scriptPath); continue; }
                    if (scriptStack.size() >= SCRIPT_MAX_DEPTH) { System.out.println("Превышена вложенность скриптов"); continue; }

                    List<String> lines;
                    try { lines = Files.readAllLines(scriptPath); }
                    catch (IOException e) { System.out.println("Ошибка чтения: " + e.getMessage()); continue; }

                    scriptStack.push(scriptPath);
                    try {
                        List<String> filtered = new ArrayList<>(lines.size());
                        for (String ln : lines) {
                            if (ln == null) continue;
                            String t = ln.trim();
                            if (t.isEmpty()) continue;
                            if (t.startsWith("#")) continue;
                            filtered.add(t);
                        }
                        for (int i = filtered.size() - 1; i >= 0; i--) inputQueue.addFirst(filtered.get(i));
                    } catch (Exception ex) {
                        System.out.println("Ошибка обработки скрипта: " + ex.getMessage());
                        scriptStack.pop();
                    }
                    continue;
                }

                // аргументы
                String[] cmdArgs = parts.length > 1 ? parts[1].trim().split("\\s+") : new String[0];
                if ((type == CommandType.UPDATE || type == CommandType.REMOVE_BY_ID)
                        && cmdArgs.length >= 1 && "id".equalsIgnoreCase(cmdArgs[0])) {
                    cmdArgs = Arrays.copyOfRange(cmdArgs, 1, cmdArgs.length);
                }

                switch (type) {
                    case UPDATE -> {
                        if (cmdArgs.length != 1) { System.out.println("Использование: update <id> {element}"); continue; }
                        try { int id = Integer.parseInt(cmdArgs[0]); if (id <= 0) { System.out.println("id должен быть > 0"); continue; } }
                        catch (NumberFormatException e) { System.out.println("Неверный id"); continue; }
                    }
                    case REMOVE_BY_ID -> {
                        if (cmdArgs.length != 1) { System.out.println("Использование: remove_by_id <id>"); continue; }
                        try { int id = Integer.parseInt(cmdArgs[0]); if (id <= 0) { System.out.println("id должен быть > 0"); continue; } }
                        catch (NumberFormatException e) { System.out.println("Неверный id"); continue; }
                    }
                    case REMOVE_ALL_BY_POPULATION_DENSITY, FILTER_LESS_THAN_POPULATION_DENSITY -> {
                        if (cmdArgs.length != 1) {
                            System.out.println("Использование: " + type.name().toLowerCase() + " <populationDensity>");
                            continue;
                        }
                        try { int d = Integer.parseInt(cmdArgs[0]); if (d <= 0) { System.out.println("populationDensity должен быть > 0"); continue; } }
                        catch (NumberFormatException e) { System.out.println("Неверное число"); continue; }
                    }
                    default -> { /* ok */ }
                }

                // payload (в т.ч. из скрипта)
                City payload = null;
                final int CITY_LINES = 11;
                if (type == CommandType.ADD || type == CommandType.UPDATE || type == CommandType.ADD_IF_MAX) {
                    boolean fromScript = !scriptStack.isEmpty() && !inputQueue.isEmpty();
                    Scanner sc;
                    if (fromScript) {
                        if (inputQueue.size() < CITY_LINES) {
                            System.out.println("Скрипт: недостаточно строк для City (ожидалось " + CITY_LINES + "). Команда пропущена.");
                            continue;
                        }
                        List<String> block = new ArrayList<>(CITY_LINES);
                        for (int i = 0; i < CITY_LINES; i++) block.add(inputQueue.removeFirst());
                        sc = new Scanner(String.join("\n", block));
                    } else {
                        sc = console;
                    }
                    payload = CityPrompter.prompt(sc);
                    if (payload == null) {
                        System.out.println("Операция отменена");
                        if (inputQueue.isEmpty() && !scriptStack.isEmpty()) scriptStack.pop();
                        continue;
                    }
                }

                long reqId = idGen.getAndIncrement();
                CommandRequest req = new CommandRequest(reqId, login, password, type, cmdArgs, payload);

                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                try (ObjectOutputStream oos = new ObjectOutputStream(bos)) { oos.writeObject(req); }
                ch.send(ByteBuffer.wrap(bos.toByteArray()), new InetSocketAddress(SERVER_HOST, SERVER_PORT));

                CommandResponse resp = UdpResponseReader.read(sel, ch, reqId, REQ_TIMEOUT_MS);

                if (resp == null) {
                    System.out.println("Сервер не ответил");
                } else if (resp.getData() != null && !resp.getData().isEmpty()) {
                    resp.getData().forEach(System.out::println);
                    if (resp.getMessage() != null && !resp.getMessage().isBlank()) System.out.println(resp.getMessage());
                } else {
                    System.out.println(resp.isSuccess() ? resp.getMessage() : "Ошибка: " + resp.getMessage());
                }

                if (inputQueue.isEmpty() && !scriptStack.isEmpty()) scriptStack.pop();
            }
            System.out.println();
        }
    }
}
