package org.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {

    private static final Logger logger =
            LoggerFactory.getLogger(ClientHandler.class);

    private final Socket socket;
    private final ChatServer server;

    private volatile PrintWriter writer;
    private volatile String nickname;

    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {

        try (
                socket;

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                socket.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                );

                PrintWriter output = new PrintWriter(
                        socket.getOutputStream(),
                        true,
                        StandardCharsets.UTF_8
                )
        ) {

            writer = output;

            // Получение никнейма
            String registration = reader.readLine();

            if (registration == null ||
                    !registration.startsWith("NICK|")) {

                send("ERROR|Некорректная регистрация");
                return;
            }

            String requestedNickname =
                    registration.substring(5).trim();

            if (!requestedNickname.matches(
                    "[\\p{L}\\p{N}_-]{2,20}")) {

                send("ERROR|Некорректный никнейм");
                return;
            }

            if (!server.register(requestedNickname, this)) {

                send("ERROR|Этот никнейм уже занят");
                return;
            }

            nickname = requestedNickname;

            send("OK|Вы успешно подключились!");

            logger.info(
                    "Пользователь подключился: {}",
                    nickname
            );

            server.sendToAll(
                    "INFO|" + nickname + " подключился к чату"
            );

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.equals("QUIT")) {
                    break;
                }

                handleMessage(line);
            }

        } catch (IOException e) {

            logger.warn(
                    "Ошибка соединения с пользователем {}: {}",
                    nickname,
                    e.getMessage()
            );

        } finally {

            if (nickname != null) {

                server.remove(nickname, this);

                server.sendToAll(
                        "INFO|" + nickname + " покинул чат"
                );

                logger.info(
                        "Пользователь отключился: {}",
                        nickname
                );
            }
        }
    }

    private void handleMessage(String line) {

        String[] parts = line.split("\\|", 3);

        switch (parts[0]) {

            case "LIST" -> {

                send("USERS|" + server.getUserList());
            }

            case "ALL" -> {

                if (parts.length < 2 ||
                        parts[1].isBlank()) {

                    send("ERROR|Пустое сообщение");
                    return;
                }

                server.broadcastMessage(
                        nickname,
                        parts[1]
                );
            }

            case "DM" -> {

                if (parts.length < 3 ||
                        parts[1].isBlank() ||
                        parts[2].isBlank()) {

                    send("ERROR|Некорректное личное сообщение");
                    return;
                }

                if (parts[1].equals(nickname)) {
                    send("ERROR|Нельзя отправить сообщение самому себе");
                    return;
                }

                server.sendPrivateMessage(
                        nickname,
                        parts[1],
                        parts[2]
                );
            }

            default -> {

                logger.warn(
                        "Неизвестная команда от {}",
                        nickname
                );

                send("ERROR|Неизвестная команда");
            }
        }
    }

    public void send(String message) {

        PrintWriter currentWriter = writer;

        if (currentWriter != null) {

            synchronized (currentWriter) {
                currentWriter.println(message);

                if (currentWriter.checkError()) {
                    logger.warn(
                            "Ошибка отправки сообщения пользователю {}",
                            nickname
                    );
                }
            }
        }
    }
}
