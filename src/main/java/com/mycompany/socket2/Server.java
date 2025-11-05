/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.mycompany.socket2;



import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Многопоточный сервер для обработки клиентских подключений
 * Команда "bye" от клиента полностью завершает работу сервера
 */
public class Server {
    private static final int PORT = 1777;
    private ServerSocket serverSocket;
    private volatile boolean isRunning;

    public static void main(String[] args) {
        Server server = new Server();
        server.start();
    }

    public void start() {
        try {
            serverSocket = new ServerSocket(PORT);
            isRunning = true;
            
            System.out.println("Сервер запущен на порту " + PORT);
            System.out.println("Ожидание подключений...");
            System.out.println("Для завершения работы сервера отправьте команду: bye");

            while (isRunning) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Новое подключение: " + clientSocket.getInetAddress());
                
                // Запускаем обработку клиента в отдельном потоке
                ClientHandler clientHandler = new ClientHandler(clientSocket);
                new Thread(clientHandler).start();
            }
            
        } catch (IOException ex) {
            if (isRunning) {
                System.err.println("Ошибка сервера: " + ex.getMessage());
            }
        } finally {
            stop();
        }
    }

    public void stop() {
        isRunning = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
                System.out.println("Серверный сокет закрыт");
            }
        } catch (IOException ex) {
            System.err.println("Ошибка при закрытии серверного сокета: " + ex.getMessage());
        }
        System.out.println("Сервер полностью остановлен");
        
        // Завершаем работу JVM
        System.exit(0);
    }

    /**
     * Внутренний класс для обработки каждого клиента в отдельном потоке
     */
    private class ClientHandler implements Runnable {
        private final Socket clientSocket;

        public ClientHandler(Socket socket) {
            this.clientSocket = socket;
        }

        @Override
        public void run() {
            // Используем try-with-resources для автоматического закрытия ресурсов
            try (Socket socket = clientSocket;
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                String clientAddress = socket.getInetAddress().toString();
                System.out.println("Обработка клиента: " + clientAddress);

                String inputLine;
                // Читаем сообщения от клиента пока соединение активно
                while ((inputLine = in.readLine()) != null && isRunning) {
                    System.out.println("Получено от " + clientAddress + ": " + inputLine);

                    // Если клиент прислал "bye" - полностью завершаем работу сервера
                    if ("bye".equalsIgnoreCase(inputLine)) {
                        out.println("Сервер получает команду на выключение...");
                        System.out.println("Получена команда на выключение от " + clientAddress);
                        stop(); // Полностью останавливаем сервер и завершаем JVM
                        break;
                    } else {
                        // Возвращаем клиенту его же сообщение с префиксом
                        String response = "Server returns: " + inputLine;
                        out.println(response);
                        System.out.println("Отправлено " + clientAddress + ": " + response);
                    }
                }

            } catch (IOException ex) {
                if (isRunning) {
                    System.err.println("Ошибка обработки клиента: " + ex.getMessage());
                }
            } finally {
                System.out.println("Соединение с клиентом закрыто: " + clientSocket.getInetAddress());
            }
        }
    }
}