package iscot.server;

import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.ReceptionConfirmationMessage;
import iscot.events.RegistrationEvent;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;

// Handle clients. Thread senderThread sends events to the client (through socket)
public class DealWithClients extends Thread{
    private final Socket socket;
    private final Server server;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private int clientId;
    private Type clientType;
    private Areas clientArea;
    private Thread senderThread;

    public DealWithClients(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
    }

    public int getClientId() {
        return clientId;
    }

    public Type getClientType() {
        return clientType;
    }

    public Areas getClientArea() {
        return clientArea;
    }

    @Override
    public void run() {
        try {
            doConnections(socket);
            if(!handleRegistration()) {
                System.err.println("Invalid Register. Refusing connection...");
                return;
            }
            server.addClient(this);
            serve();
        } catch (EOFException | SocketException e) { 
            System.out.println("Connection ended by Client (ID: " + clientId + ").");
        } catch (IOException | ClassNotFoundException | InterruptedException e) {
            System.out.println("Error connecting to Client (ID: " + clientId + ").");
        }
        finally {
            if (senderThread != null) {
                senderThread.interrupt();
            }
            if (clientId != 0) {
                server.removeClient(this);
            }
            closeResources();
        }
    }


    public void doConnections(Socket socket) throws IOException {
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());
    }

    public boolean handleRegistration() throws IOException, ClassNotFoundException {
        Object firstMsg = in.readObject();

        if (!(firstMsg instanceof RegistrationEvent clientEvent)) {
            System.err.println("[SERVER] Ligação não estabelecida. Objeto da mensagem inválido.");
            return false;
        }

        if (clientEvent.getArea() == null || clientEvent.getType() == null) {
            System.err.println("[SERVER] Ligação não estabelecida. O Cliente não tem Type nem Area.");
            out.writeObject(null);
            out.flush();
            return false;
        }

        this.clientArea = clientEvent.getArea();
        this.clientType = clientEvent.getType();
        this.clientId = server.generateClientId();

        String deviceId = clientType + "_" + clientArea + "_" + clientId;
        out.writeObject(new RegistrationEvent(clientArea, clientType, deviceId));
        out.flush();
        return true;
    }

    public void serve() throws IOException, ClassNotFoundException, InterruptedException {
        if (this.getClientType() == Type.DECIDER || this.getClientType() == Type.ACTUATOR) {
            senderThread = new Thread(() -> {
                try {
                    while(!Thread.currentThread().isInterrupted()) {
                        Event event = server.consumeEvent(this);
                        synchronized (out) {
                            out.reset();
                            out.writeObject(event);
                            out.flush();
                        }
                    }   
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (IOException e) {
                    if (!socket.isClosed()) {
                        System.err.println("[SERVER] Error in Client: " + clientId);
                    }
                }
            });
            senderThread.start();
        }

        while (!Thread.currentThread().isInterrupted()) {
            Object obj = in.readObject();
            if (obj instanceof Event event) {
                if (clientType == Type.SENSOR) {
                    System.out.println("[CLIENT " + clientId + " | " + event.getArea() + "] Reading Received: " + event);
                } else if (clientType == Type.DECIDER) {
                    System.out.println("[CLIENT " + clientId + " | " + event.getArea() + "] Order Received: " + event);
                }
                server.addEvent(event, this);
            } else if (obj instanceof ReceptionConfirmationMessage msg) {
                server.handleConfirmation(this, msg);
            } 
            else {
                System.err.println("[CLIENT] Error Sending Object.");
            }
        }
    }
    
    private void closeResources() {
        try {
            if (in != null) { in.close(); }
            if (out != null) { out.close(); }
            if (socket != null && !socket.isClosed()) { socket.close(); }
        } catch (IOException e) { }
    }
}