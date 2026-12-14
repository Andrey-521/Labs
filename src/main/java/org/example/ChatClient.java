package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class ChatClient {

    private static final ConfigReader CONFIG =
            ConfigReader.getInstance();

    public static void main(String[] args) {

        try (BufferedReader console = new BufferedReader(
                new InputStreamReader(
                        System.in,
                        StandardCharsets.UTF_8
                )
        )) {

            System.out.print("Введите никнейм: ");

            String nickname = console.readLine();

            if (nickname == null ||
                    !nickname.matches("[\\p{L}\\p{N}_-]{2,20}")) {

                System.out.println("Некорректный никнейм.");
                return;
            }

            connectAndChat(console, nickname);

        } catch (IOException e) {

            System.out.println(
                    "Ошибка ввода: " + e.getMessage()
            );
        }
    }

    private static void connectAndChat(
            BufferedReader console,
            String nickname
    ) {

        try (
                Socket socket = new Socket(
                        CONFIG.getHost(),
                        CONFIG.getPort()
                );

                PrintWriter writer = new PrintWriter(
                        socket.getOutputStream(),
                        true,
                        StandardCharsets.UTF_8
                );

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                socket.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                )
        ) {

            BlockingQueue<String> userLists =
                    new LinkedBlockingQueue<>();

            CountDownLatch registrationFinished =
                    new CountDownLatch(1);

            AtomicBoolean registrationAccepted =
                    new AtomicBoolean(false);

            Thread receiver = Thread.ofVirtual().start(() ->
                    receiveMessages(
                            reader,
                            userLists,
                            registrationFinished,
                            registrationAccepted
                    )
            );

            writer.println("NICK|" + nickname);

            if (!registrationFinished.await(
                    5, TimeUnit.SECONDS)) {

                System.out.println(
                        "Сервер не ответил на регистрацию."
                );

                return;
            }

            if (!registrationAccepted.get()) {
                return;
            }

            chatLoop(console, writer, userLists);

            writer.println("QUIT");

            socket.shutdownOutput();

            receiver.join(1000);

        } catch (IOException e) {

            System.out.println(
                    "Ошибка подключения: " + e.getMessage()
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            System.out.println("Клиент остановлен.");
        }
    }

    private static void chatLoop(
            BufferedReader console,
            PrintWriter writer,
            BlockingQueue<String> userLists
    ) throws IOException, InterruptedException {

        while (true) {

            System.out.println();
            System.out.println("========== МЕНЮ ==========");
            System.out.println("1. Личное сообщение");
            System.out.println("2. Всем пользователям");
            System.out.println("0. Выход");
            System.out.println("==========================");

            System.out.print("Выберите действие: ");

            String choice = console.readLine();

            if (choice == null || choice.equals("0")) {
                break;
            }

            switch (choice) {

                case "1" -> sendPrivateMessage(
                        console,
                        writer,
                        userLists
                );

                case "2" -> sendBroadcastMessage(
                        console,
                        writer
                );

                default -> System.out.println(
                        "Неверный выбор."
                );
            }
        }
    }

    private static void sendBroadcastMessage(
            BufferedReader console,
            PrintWriter writer
    ) throws IOException {

        System.out.print("Введите сообщение: ");

        String message = console.readLine();

        if (message != null && !message.isBlank()) {

            writer.println("ALL|" + message.trim());

        } else {

            System.out.println("Сообщение пустое.");
        }
    }

    private static void sendPrivateMessage(
            BufferedReader console,
            PrintWriter writer,
            BlockingQueue<String> userLists
    ) throws IOException, InterruptedException {

        // Запрашиваем актуальный список пользователей.
        userLists.clear();

        writer.println("LIST");

        String response = userLists.poll(
                5,
                TimeUnit.SECONDS
        );

        if (response == null) {

            System.out.println(
                    "Не удалось получить список пользователей."
            );

            return;
        }

        List<String> users = response.isBlank()
                ? List.of()
                : List.of(response.split(","));

        if (users.isEmpty()) {

            System.out.println(
                    "Нет подключённых пользователей."
            );

            return;
        }

        System.out.println();
        System.out.println("Список пользователей:");

        for (int i = 0; i < users.size(); i++) {

            System.out.println(
                    (i + 1) + ". " + users.get(i)
            );
        }

        System.out.print("Выберите номер получателя: ");

        String selected = console.readLine();

        if (selected == null || selected.equals("0")) {
            return;
        }

        try {

            int index = Integer.parseInt(selected) - 1;

            if (index < 0 || index >= users.size()) {

                System.out.println(
                        "Неверный номер пользователя."
                );

                return;
            }

            String recipient = users.get(index);

            System.out.print("Введите сообщение: ");

            String message = console.readLine();

            if (message != null && !message.isBlank()) {

                writer.println(
                        "DM|" + recipient + "|" + message.trim()
                );

            } else {

                System.out.println(
                        "Сообщение не может быть пустым."
                );
            }

        } catch (NumberFormatException e) {

            System.out.println(
                    "Введите корректный номер."
            );
        }
    }

    private static void receiveMessages(
            BufferedReader reader,
            BlockingQueue<String> userLists,
            CountDownLatch registrationFinished,
            AtomicBoolean registrationAccepted
    ) {

        try {

            String line;

            while ((line = reader.readLine()) != null) {

                String[] parts = line.split("\\|", 4);

                switch (parts[0]) {

                    case "OK" -> {

                        registrationAccepted.set(true);

                        registrationFinished.countDown();

                        System.out.println(
                                "\n" + parts[1]
                        );
                    }

                    case "ERROR" -> {

                        registrationFinished.countDown();

                        System.out.println(
                                "\nОшибка: " + parts[1]
                        );
                    }

                    case "INFO" -> {

                        System.out.println(
                                "\n[СЕРВЕР]: " + parts[1]
                        );
                    }

                    case "USERS" -> {

                        userLists.offer(
                                parts.length > 1 ? parts[1] : ""
                        );
                    }

                    case "MESSAGE" -> {

                        if (parts.length == 4) {

                            System.out.printf(
                                    "%n[%s -> %s]: %s%n",
                                    parts[1],
                                    parts[2],
                                    parts[3]
                            );
                        }
                    }

                    default -> System.out.println(line);
                }
            }

        } catch (IOException e) {

            System.out.println(
                    "Соединение прервано: " + e.getMessage()
            );

        } finally {

            registrationFinished.countDown();

            System.out.println(
                    "\nСоединение с сервером закрыто."
            );
        }
    }
}
