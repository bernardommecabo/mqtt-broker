package org.bernardomecabo.client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import org.bernardomecabo.core.Message;
import org.bernardomecabo.core.MessageType;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.security.KeyStore;

public class ClientApp extends Application {

    private Socket socket;
    private ObjectOutputStream outputStream;
    private String userName;

    private TextField usernameField;
    private Button connectButton;
    private Button disconnectButton;

    private TextField topicField;
    private Button subscribeButton;
    private Button unsubscribeButton;
    private ListView<String> topicListView;

    private TextArea messageArea;

    private TextField pubTopicField;
    private TextField pubMessageField;
    private Button publishButton;

    private Button fetchButton;
    private Button bufferButton;

    @Override
    public void start(Stage stage) {
        stage.setTitle("MQTT Client");

        usernameField = new TextField();
        usernameField.setPromptText("Username");
        usernameField.setPrefWidth(180);

        connectButton = new Button("Conectar");
        connectButton.setOnAction(e -> handleConnect());

        disconnectButton = new Button("Desconectar");
        disconnectButton.setDisable(true);
        disconnectButton.setOnAction(e -> {
            disconnect();
            connectButton.setDisable(false);
            usernameField.setDisable(false);
            usernameField.clear();
            subscribeButton.setDisable(true);
            unsubscribeButton.setDisable(true);
            publishButton.setDisable(true);
            fetchButton.setDisable(true);
            bufferButton.setDisable(true);
            disconnectButton.setDisable(true);
            topicListView.getItems().clear();
        });

        HBox topBar = new HBox(8, new Label("Username:"), usernameField, connectButton, disconnectButton);
        topBar.setPadding(new Insets(10));
        topBar.setAlignment(Pos.CENTER_LEFT);

        //PAINEL ESQUERDO: gerenciar tópicos
        topicField = new TextField();
        topicField.setPromptText("Nome do tópico");

        subscribeButton   = new Button("Subscribe");
        unsubscribeButton = new Button("Unsubscribe");
        subscribeButton.setDisable(true);
        unsubscribeButton.setDisable(true);
        subscribeButton.setMaxWidth(Double.MAX_VALUE);
        unsubscribeButton.setMaxWidth(Double.MAX_VALUE);

        subscribeButton.setOnAction(e -> handleSubscribe());
        unsubscribeButton.setOnAction(e -> handleUnsubscribe());

        topicListView = new ListView<>();
        topicListView.setPrefHeight(200);
        VBox.setVgrow(topicListView, Priority.ALWAYS);

        fetchButton = new Button("Buscar pendentes");
        fetchButton.setMaxWidth(Double.MAX_VALUE);
        fetchButton.setDisable(true);
        fetchButton.setOnAction(e -> handleFetch());

        bufferButton = new Button("Ver buffer");
        bufferButton.setMaxWidth(Double.MAX_VALUE);
        bufferButton.setDisable(true);
        bufferButton.setOnAction(e -> send(Message.control(MessageType.BUFFER_STATUS, null, userName)));

        VBox leftPanel = new VBox(8,
                new Label("Tópicos inscritos:"),
                topicListView,
                new Separator(),
                topicField,
                subscribeButton,
                unsubscribeButton,
                new Separator(),
                fetchButton,
                bufferButton
        );
        leftPanel.setPadding(new Insets(10));
        leftPanel.setPrefWidth(200);

        //PAINEL DIREITO: mensagens recebidas + publicar
        messageArea = new TextArea();
        messageArea.setEditable(false);
        messageArea.setWrapText(true);
        VBox.setVgrow(messageArea, Priority.ALWAYS);

        pubTopicField   = new TextField();
        pubTopicField.setPromptText("Tópico");
        pubMessageField = new TextField();
        pubMessageField.setPromptText("Mensagem");
        HBox.setHgrow(pubMessageField, Priority.ALWAYS);

        publishButton = new Button("Publicar");
        publishButton.setDisable(true);
        publishButton.setOnAction(e -> handlePublish());

        HBox pubBar = new HBox(8, pubTopicField, pubMessageField, publishButton);
        pubBar.setAlignment(Pos.CENTER_LEFT);

        VBox rightPanel = new VBox(8,
                new Label("Mensagens:"),
                messageArea,
                new Separator(),
                pubBar
        );
        rightPanel.setPadding(new Insets(10));
        VBox.setVgrow(rightPanel, Priority.ALWAYS);

        // ── LAYOUT PRINCIPAL ─────────────────────────────────────────────────
        HBox centerPane = new HBox(leftPanel, new Separator(), rightPanel);
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        VBox root = new VBox(topBar, new Separator(), centerPane);
        VBox.setVgrow(centerPane, Priority.ALWAYS);

        Scene scene = new Scene(root, 720, 500);
        stage.setScene(scene);
        stage.show();

        // Fecha socket ao fechar janela
        stage.setOnCloseRequest(e -> disconnect());
    }

    // ── HANDLERS ─────────────────────────────────────────────────────────────

    private void handleConnect() {
        userName = usernameField.getText().trim();
        if (userName.isEmpty()) {
            showAlert("Informe um username.");
            return;
        }
        try {
            byte[] certBytes = loadCertificate("client.jks", "client123", "client");

            socket = new Socket("127.0.0.1", 12345);
            outputStream = new ObjectOutputStream(socket.getOutputStream());
            outputStream.flush();

            send(Message.connect(userName, certBytes));
            startListenerThread();

            connectButton.setDisable(true);
            usernameField.setDisable(true);
            subscribeButton.setDisable(false);
            unsubscribeButton.setDisable(false);
            publishButton.setDisable(false);
            fetchButton.setDisable(false);
            bufferButton.setDisable(false);
            disconnectButton.setDisable(false);

            log("✅ Conectado como: " + userName);
        } catch (Exception ex) {
            showAlert("Erro ao conectar: " + ex.getMessage());
        }
    }

    private void handleSubscribe() {
        String topic = topicField.getText().trim();
        if (topic.isEmpty()) return;

        send(Message.control(MessageType.SUBSCRIBE, topic, userName));

        // Adiciona na lista local se ainda não estiver
        if (!topicListView.getItems().contains(topic)) {
            topicListView.getItems().add(topic);
        }
        topicField.clear();
        log("📌 Inscrito em: " + topic);
    }

    private void handleUnsubscribe() {
        String topic = topicField.getText().trim();
        if (topic.isEmpty()) return;

        send(Message.control(MessageType.UNSUBSCRIBE, topic, userName));
        topicListView.getItems().remove(topic);
        topicField.clear();
        log("❌ Desinscrito de: " + topic);
    }

    private void handlePublish() {
        String topic   = pubTopicField.getText().trim();
        String payload = pubMessageField.getText().trim();
        if (topic.isEmpty() || payload.isEmpty()) return;

        send(Message.of(MessageType.PUBLISH, topic, payload, userName));
        pubMessageField.clear();
    }

    private void handleFetch() {
        send(Message.control(MessageType.FETCH, null, userName));
        log("🔄 Solicitando mensagens pendentes...");
    }

    private void disconnect() {
        try {
            if (outputStream != null)
                send(Message.control(MessageType.DISCONNECT, null, userName));
            if (socket != null && !socket.isClosed())
                socket.close();
        } catch (Exception ignored) {}
    }

    // Roda em background; usa Platform.runLater para atualizar a UI na thread certa
    private void startListenerThread() {
        Thread.ofVirtual().start(() -> {
            try {
                ObjectInputStream inputStream = new ObjectInputStream(socket.getInputStream());
                while (true) {
                    Message msg = (Message) inputStream.readObject();

                    Platform.runLater(() -> {
                        switch (msg.type()) {
                            case AUTH_OK ->
                                    log("✅ Autenticado com sucesso! Conectado como: " + userName);
                            case AUTH_FAILED -> {
                                log("❌ Autenticação recusada. Certificado inválido.");
                                disconnect();
                                connectButton.setDisable(false);
                                usernameField.setDisable(false);
                            }
                            default ->
                                    log("[" + msg.senderId() + " @ " + msg.topic() + "] " + msg.payload());
                        }
                    });
                }
            } catch (Exception e) {
                Platform.runLater(() -> log("🔌 Conexão encerrada."));
            }
        });
    }

    private byte[] loadCertificate(String keystorePath, String password, String alias) throws Exception {
        KeyStore ks = KeyStore.getInstance("JKS");
        try (var stream = ClientApp.class.getClassLoader().getResourceAsStream(keystorePath)) {
            if (stream == null) throw new RuntimeException("Arquivo não encontrado no classpath: " + keystorePath);
            ks.load(stream, password.toCharArray());
        }
        return ks.getCertificate(alias).getEncoded();
    }

    private void send(Message msg) {
        try {
            outputStream.writeObject(msg);
            outputStream.flush();
        } catch (Exception e) {
            log("⚠️ Erro ao enviar mensagem.");
        }
    }

    private void log(String text) {
        messageArea.appendText(text + "\n");
    }

    private void showAlert(String msg) {
        new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK).showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

