package org.bernardomecabo.broker;

import org.bernardomecabo.broker.handlers.CertificateValidator;
import org.bernardomecabo.broker.handlers.ClientHandler;
import org.bernardomecabo.broker.handlers.ClientManager;

import java.net.ServerSocket;
import java.net.Socket;

public class Broker {
    public static void main(String[] args){
        int port = 12345;

        CertificateValidator validator = new CertificateValidator(
                "broker.jks",
                "broker123",
                "broker"
        );

        ClientManager clientManager = new ClientManager();

        // Opted to use virtual threads looking to accept multiple clients without creating a heavy thread to each client.
        try (ServerSocket serverSocket = new ServerSocket(port)){
            System.out.println("[BROKER] Listening on port " + port);

            while (true){
                Socket clientSocket = serverSocket.accept();
                System.out.println("[BROKER] Accepted connection from " + clientSocket.getInetAddress());

                Thread.ofVirtual().start(new ClientHandler(clientSocket, clientManager, validator));
            }
        }
        catch (Exception e) {
            System.out.println("Exception in Broker" + e.getMessage());
        }
    }
}
