/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.mycompany.socket2;





import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

/**
 * Клиент для подключения к серверу и обмена сообщениями
 * Команда "bye" полностью выключает сервер
 */
public class Client {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 1777;

    public static void main(String[] args) {
        Client client = new Client();
        client.start();
    }

    public void start() {
        System.out.println("Клиент запущен");
        System.out.println("Подключение к серверу " + SERVER_HOST + ":" + SERVER_PORT);
        System.out.println("Команды:");
        System.out.println("  любое сообщение - отправить серверу");
        System.out.println("  'bye' - полностью выключить сервер");

        // Используем try-with-resources для автоматического закрытия ресурсов
        try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             Scanner scanner = new Scanner(System.in)) {

            System.out.println("Успешно подключено к серверу!");
            System.out.println("Введите сообщение:");

            boolean running = true;
            final boolean[] serverShutdown = {false};
            
            // Поток для чтения сообщений от сервера
            Thread readerThread = new Thread(() -> {
                try {
                    String serverResponse;
                    while ((serverResponse = in.readLine()) != null) {
                        System.out.println("Сервер: " + serverResponse);
                        
                        // Проверяем, не сообщает ли сервер о выключении
                        if (serverResponse.contains("выключение")) {
                            serverShutdown[0] = true;
                            System.out.println("Сервер завершает работу...");
                            break;
                        }
                    }
                } catch (Exception e) {
                    if (!serverShutdown[0]) {
                        System.err.println("Ошибка чтения от сервера: " + e.getMessage());
                    }
                }
            });
            readerThread.start();

            // Основной цикл отправки сообщений
            while (running && !serverShutdown[0] && scanner.hasNextLine()) {
                String userInput = scanner.nextLine();
                
                if (userInput != null && !userInput.trim().isEmpty()) {
                    out.println(userInput);
                    
                    // Если пользователь ввел "bye" - выходим из цикла
                    if ("bye".equalsIgnoreCase(userInput)) {
                        System.out.println("Отправлена команда выключения сервера...");
                        running = false;
                    }
                }
            }

            // Ждем завершения потока чтения
            try {
                readerThread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

        } catch (Exception ex) {
            System.err.println("Ошибка клиента: " + ex.getMessage());
        } finally {
            System.out.println("Клиент завершил работу");
        }
    }
}