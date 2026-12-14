package org.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatServer {

    private static final Logger logger =
            LoggerFactory.getLogger(ChatServer.class);

    private final ConcurrentMap<String, ClientHandler> clients =
            new ConcurrentHashMap<>();

    private final ExecutorService executor =
            Executors.newVirtualThreadPerTaskExecutor();

    public static void main(String[] args) {

        int port = args.length > 0
                ? Integer.parseInt(args[0])
                : ConfigReader.getInstance().getPort();

        new ChatServer().start(port);
    }

    public void start(int port) {

        try (ServerSocket serverSocket = new ServerSocket(port)) {

            logger.info("Сервер запущен на порту {}", port);

            System.out.println("Сервер запущен!");
            System.out.println("Порт: " + port);

            while (!serverSocket.isClosed()) {

                Socket socket = serverSocket.accept();

                logger.info("Новое подключение: {}",
                        socket.getRemoteSocketAddress());

                executor.submit(
                        new ClientHandler(socket, this)
                );
            }

        } catch (IOException e) {

            logger.error("Ошибка работы сервера", e);

        } finally {
            executor.shutdown();
        }
    }

    public boolean register(
            String nickname,
            ClientHandler handler
    ) {
        return clients.putIfAbsent(nickname, handler) == null;
    }

    public void remove(
            String nickname,
            ClientHandler handler
    ) {
        if (nickname != null) {
            clients.remove(nickname, handler);
        }
    }

    public String getUserList() {

        return String.join(",",
                clients.keySet()
                        .stream()
                        .sorted()
                        .toList()
        );
    }

    public void broadcastMessage(
            String sender,
            String message
    ) {

        String packet =
                "MESSAGE|" + sender + "|ALL|" + message;

        clients.values().forEach(
                client -> client.send(packet)
        );

        logger.info(
                "Сообщение: отправитель={}, получатель=ALL, текст={}",
                sender,
                message
        );
    }

    public void sendPrivateMessage(
            String sender,
            String recipient,
            String message
    ) {

        ClientHandler target = clients.get(recipient);

        if (target == null) {

            ClientHandler source = clients.get(sender);

            if (source != null) {
                source.send(
                        "ERROR|Пользователь не найден или отключился"
                );
            }

            logger.warn(
                    "Получатель не найден: {}",
                    recipient
            );

            return;
        }

        target.send(
                "MESSAGE|" + sender + "|" + recipient + "|" + message
        );

        logger.info(
                "Сообщение: отправитель={}, получатель={}, текст={}",
                sender,
                recipient,
                message
        );
    }

    public void sendToAll(String message) {

        clients.values().forEach(
                client -> client.send(message)
        );
    }
}
