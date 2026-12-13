package iscot.server;

import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.SensorEvent;
import iscot.events.HighLevelOrderEvent;
import iscot.events.ReceptionConfirmationMessage;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;


// Server (and Broker)
public class Server {
    public static int PORTO;
    private int nextClientId = 1;
    private final Topic sensorTopic = new Topic("SENSOR", Type.DECIDER);
    private final Topic orderTopic = new Topic("ORDER", Type.ACTUATOR);


    public static void main (String[] args) {
        System.out.println("Inicializing Server...");
        PORTO = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        try {
            new Server().startServing();
        } catch (IOException e) { 
            System.out.println("Error initializing server in port " + PORTO);
        }
    }


    public void startServing() throws IOException {
        ServerSocket ss = new ServerSocket(PORTO);
        
        sensorTopic.start();
        orderTopic.start();
        
        try {
            while (true) {
                Socket socket = ss.accept();
                new DealWithClients(socket, this).start();
            }
        } catch (Exception e) { 
            System.err.println("[SERVER] Error accepting connections: " + e.getMessage());
        }
        finally {
            ss.close();
        }
    }

    public synchronized int generateClientId() {
        return nextClientId ++;
    }

    private Topic getEventTopic(Event event) {
        if (event instanceof SensorEvent) {
            return sensorTopic;
        } else if (event instanceof HighLevelOrderEvent) {
            return orderTopic;
        }
        else {
            return null;
        }
    }

    private Topic getClientTopic(DealWithClients client) {
        if (client.getClientType() == Type.DECIDER) {
            return sensorTopic; 
        } else if (client.getClientType() == Type.ACTUATOR) {
            return orderTopic;  
        } else {
            return null;  
        }
    }

    public void addClient(DealWithClients client) {
        System.out.println("[CLIENT REGISTERED] ID: " + client.getClientId());
        Topic topic = getClientTopic(client);
        if (topic != null) {
            topic.addSubscriber(client);
        }
    }


    public void removeClient(DealWithClients client) {
        System.out.println("[CLIENT DISCONNECTED] ID: " + client.getClientId());
        Topic topic = getClientTopic(client);
        if (topic != null) {
            topic.removeSubscriber(client);
        }
    }


    public void addEvent(Event event, DealWithClients client) throws InterruptedException {
        if ((client.getClientType() == Type.SENSOR && event instanceof SensorEvent) || (client.getClientType() == Type.DECIDER && event instanceof HighLevelOrderEvent)) {
            getEventTopic(event).addEvent(event);
        } else {
            System.err.println("Client ID " + client.getClientId() + " don't have permissions to send " + event.getClass().getSimpleName());
        }
    }


    public Event consumeEvent(DealWithClients client) throws InterruptedException {
        return getClientTopic(client).consumeEvent(client);
    }

    
    public void handleConfirmation(DealWithClients client, ReceptionConfirmationMessage msg) {
        Topic topic = getClientTopic(client);
        if (topic != null) {
            topic.handleConfirmation(client, msg);
        }
    }
                
}