package iscot.server;

import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.*;
import iscot.server.EventQueue;
import java.io.IOException;
import java.net.ServerSocket;
import java.util.Objects;
import java.net.Socket;
import java.util.List;
import java.util.ArrayList;
import java.lang.InterruptedException;

public class Server {
    public static int PORTO;
    private int nextClientId = 1;
    private final EventQueue eventQueue = new EventQueue(100);
    private final List<DealWithClients> connectedClients = new ArrayList<>();
    private final List<DealWithClients> currentEventClients = new ArrayList<>();
    private ModifiedCountdownLatch currentLatch = null;
    private static final int waitPeriod = 5000;
    private final List<DealWithClients> pendingConfirmations = new ArrayList<>();


    public static void main (String[] args) {
        System.out.println("Inicializing Server...");
        PORTO = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        try {
            new Server().startServing();
        } catch (IOException e) { 
            System.out.println("Erro ao iniciar o servidor no porto " + PORTO);
        }
    }


    public void startServing() throws IOException {

        // Dedicated Thread to each received event
        Thread processQueue = new Thread(() -> {
            try {
                routeEvents();
            } catch (InterruptedException e) { 
                Thread.currentThread().interrupt();
            }
        });
        processQueue.start();


        // Initializing the server
        ServerSocket ss = new ServerSocket(PORTO);
        try {
            while (true) {
                Socket socket = ss.accept();
                new DealWithClients(socket, this).start();
            }
        } catch (Exception e) { }
        finally {
            ss.close();
        }
    }



    public void routeEvents() throws InterruptedException {
        while(!Thread.currentThread().isInterrupted()) {
            Event event = eventQueue.peekNextEvent();
            ModifiedCountdownLatch latch;

            synchronized (this) {
                currentEventClients.clear();
                pendingConfirmations.clear();

                if (event instanceof SensorEvent) {
                    for (DealWithClients client : connectedClients) {
                        if (client.getClientType() == Type.DECIDER && Objects.equals(client.getClientArea(), event.getArea())) {
                            currentEventClients.add(client);
                        }
                    }
                }

                if (event instanceof HighLevelOrderEvent) {
                    for (DealWithClients client : connectedClients) {
                        if (client.getClientType() == Type.ACTUATOR && Objects.equals(client.getClientArea(), event.getArea())) {
                            currentEventClients.add(client);
                        }
                    }
                }

                if (currentEventClients.isEmpty()) {
                    eventQueue.removeCurrentEvent();
                    continue;
                }

                latch = new ModifiedCountdownLatch(currentEventClients.size());
                this.currentLatch = latch;
                notifyAll();
            }

            latch.await(waitPeriod);
            
            synchronized (this) {
                currentEventClients.clear();
                pendingConfirmations.clear();
                this.currentLatch = null;
                if (currentEventClients.isEmpty()) {
                    eventQueue.removeCurrentEvent();
                }
            }
        }
    }


    public synchronized int generateClientId() {
        return nextClientId ++;
    }


    public synchronized void addClient(DealWithClients client) {
        System.out.println("[CLIENTE REGISTADO] ID: " + client.getClientId());
        connectedClients.add(client);
    }

    public synchronized void removeClient(DealWithClients client) {
        System.out.println("[CLIENTE DESLIGADO] ID: " + client.getClientId());
        connectedClients.remove(client);
        if ((currentEventClients.remove(client) || pendingConfirmations.remove(client)) && currentLatch != null) {
            currentLatch.countdown();
        }
    }


    public void addEvent(Event event, DealWithClients client) throws InterruptedException {
        if ((client.getClientType() == Type.SENSOR && event instanceof SensorEvent) || (client.getClientType() == Type.DECIDER && event instanceof HighLevelOrderEvent)) {
            eventQueue.addEvent(event);
        } else {
            System.err.println("Cliente ID " + client.getClientId() + " não tem permissões para envar " + event.getClass().getSimpleName());
        }
    }


    public synchronized Event consumeEvent(DealWithClients client) throws InterruptedException {
        while (eventQueue.empty() || !currentEventClients.contains(client)) {
            wait();
        }
        currentEventClients.remove(client);
        Event event = eventQueue.peekNextEvent();

        if (event instanceof SensorEvent && currentLatch != null) {
            currentLatch.countdown();
        } else if (event instanceof HighLevelOrderEvent && currentLatch != null) {
            pendingConfirmations.add(client);
        }

        return event;
    }

    
    public synchronized void handleConfirmation(DealWithClients client, ReceptionConfirmationMessage msg) {
        if (pendingConfirmations.remove(client) && currentLatch != null) {
            currentLatch.countdown();
            System.out.println("[RECEIVED CONFIRMATION] Client ID: " + client.getClientId() + ": " + msg);
        }
    }
                
}