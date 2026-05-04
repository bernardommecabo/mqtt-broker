package org.bernardomecabo.broker.handlers;

import org.bernardomecabo.core.Message;
import org.bernardomecabo.core.MessageType;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Map;
import java.util.function.Consumer;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ClientManager clientManager;
    private ObjectOutputStream outputStream;
    private String clientId;
    private final Map<MessageType, Consumer<Message>> commandMap;

    public ClientHandler(Socket socket, ClientManager manager) {
        this.socket = socket;
        this.clientManager = manager;

        this.commandMap = Map.of(
                MessageType.CONNECT, message -> {
                    this.clientId = message.senderId();
                },
                MessageType.CREATE, message -> clientManager.createTopic(message.topic()),
                MessageType.PUBLISH, message -> clientManager.publish(message),
                MessageType.SUBSCRIBE, message -> clientManager.subscribe(message.topic(), this),
                MessageType.UNSUBSCRIBE, message -> clientManager.unsubscribe(message.topic(), this)
        );
    }

    @Override
    public void run() {
        try {
            this.outputStream = new ObjectOutputStream(socket.getOutputStream());
            this.outputStream.flush();
            ObjectInputStream inputStream = new ObjectInputStream(socket.getInputStream());

            while (true) {
                Message message = (Message) inputStream.readObject();
                commandMap.getOrDefault(message.type(), msg -> System.out.println("Successfully Disconnected!"))
                        .accept(message);


                if (message.type() == MessageType.DISCONNECT) {
                    break;
                }
            }
        } catch (Exception e) {
            System.out.println("[BROKER] Client " + this.clientId + " is closed");
        }
    }

    public void sendMessage(Message msg) {
        try {
            outputStream.writeObject(msg);
            outputStream.flush();
        } catch (Exception e){
            System.out.println("[BROKER] Error sending message");
        }
    }

    public String getClientId() {
        return clientId;
    }
}
