package org.bernardomecabo.client;

import org.bernardomecabo.core.Message;
import org.bernardomecabo.core.MessageType;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Scanner;

public class Client {
    public static void main(String[] args) {
        String host = "127.0.0.1";
        int port = 12345;
        Scanner scanner = new Scanner(System.in);

        try (Socket socket = new Socket(host, port)){

            ObjectOutputStream outputStream = new ObjectOutputStream(socket.getOutputStream());
            outputStream.flush();
            ObjectInputStream inputStream = new ObjectInputStream(socket.getInputStream());

            System.out.println("===== Create your user =====");
            System.out.print("Write your username: ");
            String userName = scanner.nextLine();
            outputStream.writeObject(Message.of(MessageType.CONNECT, null, null, userName));
            outputStream.flush();

            startListeningThread(inputStream);

            boolean running = true;
            while (running) {
                printMenu();
                String option = scanner.nextLine();

                switch (option) {
                    case "1" -> {
                        System.out.println("===== Create Topic =====");
                        System.out.print("Topic name: ");
                        String topicName = scanner.nextLine();
                        outputStream.writeObject(Message.control(MessageType.CREATE, topicName, userName));
                    }
                    case "2" -> {
                        System.out.println("===== Subscribe Topic =====");
                        System.out.print("Topic name: ");
                        String topicName = scanner.nextLine();
                        outputStream.writeObject(Message.control(MessageType.SUBSCRIBE, topicName, userName));
                    }
                    case "3" -> {
                        System.out.println("===== Subscribe Topic =====");
                        System.out.print("Topic name: ");
                        String topicName = scanner.nextLine();
                        outputStream.writeObject(Message.control(MessageType.UNSUBSCRIBE, topicName, userName));
                    }
                    case "4" -> {
                        System.out.println("===== Publish Message =====");
                        System.out.print("Topic name: ");
                        String topicName = scanner.nextLine();
                        System.out.print("Message: ");
                        String message = scanner.nextLine();
                        outputStream.writeObject(Message.of(MessageType.PUBLISH, topicName, message, userName));
                    }
                    case "0" -> {
                        outputStream.writeObject(Message.control(MessageType.DISCONNECT, null, userName));
                        running = false;
                    }
                    default -> System.out.println("ERROR, INVALID OPTION!");
                }
                outputStream.flush();
            }
        } catch (Exception e) {
            System.err.println("Client error: " + e.getMessage());
        }
    }

    private static void printMenu() {
        System.out.println("===== MQTT Like Protocol CLI =====");
        System.out.println("1. Create topic");
        System.out.println("2. Subscribe topic");
        System.out.println("3. Unsubscribe topic");
        System.out.println("4. Publish message");
        System.out.println("0. Disconnect");
        System.out.println("==================================");
    }

    private static void startListeningThread(ObjectInputStream inputStream) {
        Thread.ofVirtual().start(() -> {
            try {
                while (true) {
                    Message msg = (Message) inputStream.readObject();
                    System.out.println("\n[NOTIFICATION] Topic: " + msg.topic() + " | Message: " + msg.payload() + " | Sender: " + msg.senderId());
                }
            } catch (Exception e) {
                System.out.println("Connection error!");
            }
        });
    }
}
