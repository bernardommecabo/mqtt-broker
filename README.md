# Mecabo MQTT Broker

A lightweight implementation of a Publish/Subscribe messaging system inspired by the MQTT protocol. This project was developed as a core component for distributed systems communication, focusing on high concurrency and thread safety.

## 🚀 Features

*   **Pub/Sub Architecture**: Efficient message routing between publishers and subscribers.
*   **Virtual Threads (Project Loom)**: Utilizes Java 25 Virtual Threads to handle thousands of simultaneous client connections with minimal memory overhead.
*   **Thread-Safe State Management**: Uses `ConcurrentHashMap` to manage topics and subscriptions without race conditions.
*   **Custom CLI**: Interactive Command Line Interface for real-time interaction (Create, Subscribe, Publish).
*   **TCP/IP Socket Communication**: Reliable data transfer using Java Object Serialization.

## 🛠️ Tech Stack

*   **Language**: Java 25
*   **Concurrency**: Virtual Threads
*   **Networking**: TCP/IP Sockets
*   **Design Patterns**: Command Pattern (for message handling), Observer-like routing.

## 🏗️ Architecture

The system is divided into three main components:
1. **Core**: Shared records and enums defining the communication contract.
2. **Broker**: The central server that manages topics and broadcasts messages.
3. **Client**: The interactive CLI tool to connect, subscribe, and talk to other clients.



## 🚦 Getting Started

### Prerequisites
*   JDK 25 or higher.

### Running the Broker
1. Navigate to the broker package.
2. Run the `Broker.java` main class.
3. The server will start listening on port `12345`.

### Running the Client
1. Run the `Client.java` main class.
2. Enter your username.
3. Use the menu to create topics, subscribe, or send messages.

## 🧪 Network Testing (Wireshark)
To analyze the traffic:
1. Open Wireshark and select your network interface.
2. Filter by `tcp.port == 12345`.
3. Observe the TCP Handshake and the serialized `Message` objects being transmitted.

## Tech
Java 25 Records: "I chose Records for the Message class to ensure data immutability and a clean, concise syntax for serialization."
Virtual Threads: "Standard threads are expensive. By using Virtual Threads, our broker can scale horizontally to handle a massive number of clients without exhausting system RAM."
ConcurrentHashMap: "Essential for preventing data corruption in a multi-threaded environment where multiple clients might subscribe to the same topic simultaneously."

---
Developed by [Bernardo Mecabo](https://github.com/bernardomecabo)