package org.ren1kron;

import org.ren1kron.commands.*;

import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.spi.SelectorProvider;
import java.nio.channels.spi.AbstractSelectableChannel;
import java.nio.channels.spi.AbstractSelector;
import java.nio.channels.spi.SelectorProvider;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ForkJoinPool;
import java.nio.channels.*;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.channels.spi.*;
import java.nio.channels.spi.*;
import java.nio.*;
import java.util.concurrent.*;

import java.net.StandardSocketOptions;

public class ServerMain {
    private static final int PORT = 9876;

    private static final Map<CommandType, org.ren1kron.commands.Command> COMMANDS =
            new EnumMap<>(CommandType.class);
    private static final Map<SocketAddress, SessionInfo> SESSIONS =
            Collections.synchronizedMap(new HashMap<>());

    // Отправка — ForkJoinPool по ТЗ
    private static final ForkJoinPool SEND_POOL = new ForkJoinPool();

    // безопасный верхний предел для UDP-датаграммы (байт)
    private static final int MAX_DATAGRAM = 60_000;
    // стартовый размер «сырого» куска полезной нагрузки; будет уменьшен при необходимости
    private static final int START_SLICE = 48_000;
    // микрозадержка между чанками (мс) для снижения дропа
    private static final int INTER_CHUNK_SLEEP_MS = 1;

    static {
        // CRUD и специализированные команды из ТЗ под City
        COMMANDS.put(CommandType.HELP, new HelpCommand());
        COMMANDS.put(CommandType.INFO, new InfoCommand());
        COMMANDS.put(CommandType.SHOW, new ShowCommand());
        COMMANDS.put(CommandType.ADD, new AddCommand());
        COMMANDS.put(CommandType.UPDATE, new UpdateCommand());
        COMMANDS.put(CommandType.REMOVE_BY_ID, new RemoveByIdCommand());
        COMMANDS.put(CommandType.CLEAR, new ClearCommand());
        COMMANDS.put(CommandType.SAVE, new SaveCommand());
        COMMANDS.put(CommandType.EXIT, new ExitCommand());
        COMMANDS.put(CommandType.EXECUTE_SCRIPT, new ExecuteScriptCommand());

        COMMANDS.put(CommandType.FILTER_LESS_THAN_POPULATION_DENSITY, new FilterLessThanPopulationDensityCommand());
        COMMANDS.put(CommandType.HEAD, new HeadCommand());
        COMMANDS.put(CommandType.REMOVE_HEAD, new RemoveHeadCommand());
        COMMANDS.put(CommandType.ADD_IF_MAX, new AddIfMaxCommand());
        COMMANDS.put(CommandType.REMOVE_ALL_BY_POPULATION_DENSITY, new RemoveAllByPopulationDensityCommand());
        COMMANDS.put(CommandType.PRINT_FIELD_DESCENDING_GOVERNMENT, new PrintFieldDescendingGovernmentCommand());
    }

    public static void main(String[] args) throws Exception {
        DatabaseManager.init();
        CollectionManager.init();
        UserManager userMgr = new UserManager(); // MD2

        DatagramChannel channel = DatagramChannel.open();
        channel.setOption(StandardSocketOptions.SO_RCVBUF, 1 << 20); // 1MB
        channel.setOption(StandardSocketOptions.SO_SNDBUF, 1 << 20); // 1MB
        channel.bind(new InetSocketAddress(PORT));
        channel.configureBlocking(true); // блокирующий приём

        System.out.println("Сервер запущен на порту " + PORT);

        ByteBuffer buf;
        while (true) {
            buf = ByteBuffer.allocate(64 * 1024);
            SocketAddress clientAddr = channel.receive(buf);
            if (clientAddr == null) continue;
            buf.flip();
            byte[] data = new byte[buf.remaining()];
            buf.get(data);

            new Thread(() -> handleRequest(data, clientAddr, channel, userMgr),
                    "process-" + System.nanoTime()).start();
        }
    }

    private static void handleRequest(byte[] data,
                                      SocketAddress clientAddr,
                                      DatagramChannel channel,
                                      UserManager userMgr) {
        long requestId = -1L;
        CommandResponse resp;
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(data))) {
            CommandRequest req = (CommandRequest) ois.readObject();
            requestId = req.getRequestId();
            CommandType type = req.getType();

            // REGISTER
            if (type == CommandType.REGISTER) {
                if (SESSIONS.containsKey(clientAddr)) {
                    resp = new CommandResponse(requestId, false,
                            "Вы уже авторизованы как " + SESSIONS.get(clientAddr).login +
                                    ". Для выхода используйте LOGOUT.", null);
                    sendResponseAsync(resp, clientAddr, channel);
                    return;
                }
                try {
                    boolean ok = userMgr.register(req.getLogin(), req.getPassword());
                    resp = new CommandResponse(requestId, ok,
                            ok ? "Регистрация успешна" : "Ошибка регистрации", null);
                } catch (Exception e) {
                    String msg = e.getMessage();
                    if (msg != null && msg.toLowerCase().contains("duplicate")) {
                        resp = new CommandResponse(requestId, false,
                                "Пользователь с таким логином уже существует", null);
                    } else {
                        resp = new CommandResponse(requestId, false,
                                "Ошибка регистрации: " + e.getMessage(), null);
                    }
                }
                sendResponseAsync(resp, clientAddr, channel);
                return;
            }

            // LOGIN
            if (type == CommandType.LOGIN) {
                if (SESSIONS.containsKey(clientAddr)) {
                    resp = new CommandResponse(requestId, false,
                            "Вы уже авторизованы как " + SESSIONS.get(clientAddr).login +
                                    ". Для выхода используйте LOGOUT.", null);
                } else {
                    Optional<Long> uid = userMgr.authenticate(req.getLogin(), req.getPassword());
                    if (uid.isPresent()) {
                        SESSIONS.put(clientAddr, new SessionInfo(uid.get(), req.getLogin()));
                        System.out.println("Пользователь '" + req.getLogin() + "' подключился с " + clientAddr);
                        resp = new CommandResponse(requestId, true, "Авторизация успешна", null);
                    } else {
                        resp = new CommandResponse(requestId, false, "Неверные учётные данные", null);
                    }
                }
                sendResponseAsync(resp, clientAddr, channel);
                return;
            }

            // LOGOUT
            if (type == CommandType.LOGOUT) {
                SessionInfo s = SESSIONS.remove(clientAddr);
                if (s != null) {
                    System.out.println("Пользователь '" + s.login + "' отключился");
                    resp = new CommandResponse(requestId, true, "Вы вышли из профиля", null);
                } else {
                    resp = new CommandResponse(requestId, false, "Вы не были авторизованы", null);
                }
                sendResponseAsync(resp, clientAddr, channel);
                return;
            }

            // EXIT
            if (type == CommandType.EXIT) {
                resp = new CommandResponse(requestId, true, "Сервер завершает работу", null);
                sendResponseAsync(resp, clientAddr, channel);
                new Thread(() -> {
                    try { Thread.sleep(200); } catch (InterruptedException ignored) {}
                    System.exit(0);
                }, "shutdown").start();
                return;
            }

            // Прочие — требуют авторизации
            SessionInfo s = SESSIONS.get(clientAddr);
            if (s == null) {
                resp = new CommandResponse(requestId, false, "Неавторизованный пользователь", null);
                sendResponseAsync(resp, clientAddr, channel);
                return;
            }

            org.ren1kron.commands.Command cmd = COMMANDS.get(type);
            if (cmd == null) {
                resp = new CommandResponse(requestId, false, "Неизвестная команда: " + type, null);
            } else {
                resp = cmd.execute(req, s.userId);
            }
            sendResponseAsync(resp, clientAddr, channel);

        } catch (Exception e) {
            e.printStackTrace();
            resp = new CommandResponse(requestId, false,
                    "Внутренняя ошибка сервера: " + e.getMessage(), null);
            sendResponseAsync(resp, clientAddr, channel);
        }
    }

    /** Отправка ответа. Если сериализованный ответ > MAX_DATAGRAM, режем на чанки гарантированного размера. */
    private static void sendResponseAsync(CommandResponse resp,
                                          SocketAddress clientAddr,
                                          DatagramChannel channel) {
        SEND_POOL.submit(() -> {
            try {
                // сериализуем итоговый CommandResponse один раз
                byte[] payload;
                try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
                     ObjectOutputStream oos = new ObjectOutputStream(bos)) {
                    oos.writeObject(resp);
                    payload = bos.toByteArray();
                }

                // маленький ответ — одним UDP-пакетом
                if (payload.length <= MAX_DATAGRAM) {
                    synchronized (channel) {
                        channel.send(ByteBuffer.wrap(payload), clientAddr);
                    }
                    return;
                }

                // большой ответ — нарезаем на части так, чтобы САМИ пакеты ResponseChunk укладывались в MAX_DATAGRAM
                int slice = START_SLICE;
                while (true) {
                    // пробно сериализуем один чанк и проверим размер
                    byte[] sampleChunkBytes;
                    ResponseChunk sample = new ResponseChunk(resp.getRequestId(), 0, 1,
                            Arrays.copyOfRange(payload, 0, Math.min(slice, payload.length)));
                    try (ByteArrayOutputStream cbos = new ByteArrayOutputStream();
                         ObjectOutputStream coos = new ObjectOutputStream(cbos)) {
                        coos.writeObject(sample);
                        sampleChunkBytes = cbos.toByteArray();
                    }
                    if (sampleChunkBytes.length <= MAX_DATAGRAM) break;
                    slice = slice * 2 / 3; // уменьшаем
                    if (slice < 8_000) { // нижняя граница
                        slice = 8_000;
                        break;
                    }
                }

                int total = (payload.length + slice - 1) / slice;
                for (int i = 0; i < total; i++) {
                    int from = i * slice;
                    int to   = Math.min(payload.length, from + slice);
                    byte[] part = Arrays.copyOfRange(payload, from, to);

                    ResponseChunk chunk = new ResponseChunk(resp.getRequestId(), i, total, part);
                    byte[] packet;
                    try (ByteArrayOutputStream cbos = new ByteArrayOutputStream();
                         ObjectOutputStream coos = new ObjectOutputStream(cbos)) {
                        coos.writeObject(chunk);
                        packet = cbos.toByteArray();
                    }

                    synchronized (channel) {
                        channel.send(ByteBuffer.wrap(packet), clientAddr);
                    }
                    if (INTER_CHUNK_SLEEP_MS > 0) {
                        try { Thread.sleep(INTER_CHUNK_SLEEP_MS); } catch (InterruptedException ignored) {}
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    public static Map<CommandType, org.ren1kron.commands.Command> getCommands() {
        return COMMANDS;
    }

    /** Данные сессии. */
    private static final class SessionInfo {
        final long userId;
        final String login;
        SessionInfo(long userId, String login) {
            this.userId = userId;
            this.login = login;
        }
    }
}
