package iscot.server;
import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.ReceptionConfirmationMessage;
import java.util.ArrayList;
import java.util.List;

// A Topic of the broker (Sensor or Order). Each topic has its own event queue
public class Topic extends Thread {
    private static final int capacity = 100;
    private static final int waitPeriod = 5000;

    private final boolean requiresConfirmation;
    private final EventQueue queue = new EventQueue(capacity);
    private final List<DealWithClients> subscribers = new ArrayList<>();
    private final List<DealWithClients> currentEventClients = new ArrayList<>();
    private final List<DealWithClients> pendingConfirmations = new ArrayList<>();
    private ModifiedCountdownLatch currentLatch = null;

    public Topic(String name, Type subscriberType) {
        super("routing-" + name);
        this.requiresConfirmation = (subscriberType == Type.ACTUATOR);
    }

     // Single Thread that processes de EventQueue, routing one event at a time (for each topic)
    @Override
    public void run() {
        try {
            routeEvents();
        } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }


    public void addEvent(Event event) throws InterruptedException {
        queue.addEvent(event);
    }


    public synchronized void addSubscriber(DealWithClients client) {
        subscribers.add(client);
    }

    public synchronized void removeSubscriber(DealWithClients client) {
        subscribers.remove(client);
        if ((currentEventClients.remove(client) || pendingConfirmations.remove(client)) && currentLatch != null) {
            currentLatch.countdown();
        }
    }

    
    public void routeEvents() throws InterruptedException {
        while (!Thread.currentThread().isInterrupted()) {
            Event event = queue.peekNextEvent();
            ModifiedCountdownLatch latch;

            synchronized (this) {
                currentEventClients.clear();
                pendingConfirmations.clear();
                for (DealWithClients client : subscribers) {
                    if (client.getClientArea() == event.getArea()) {
                        currentEventClients.add(client);
                    }
                }
                if (currentEventClients.isEmpty()) {
                    queue.removeCurrentEvent();
                    continue;
                }
                latch = new ModifiedCountdownLatch(currentEventClients.size());
                currentLatch = latch;
                notifyAll();
            }
            
            latch.await(waitPeriod);

            synchronized (this) {
                currentEventClients.clear();
                pendingConfirmations.clear();
                currentLatch = null;
                queue.removeCurrentEvent();
            }
        }
    }


    public synchronized Event consumeEvent(DealWithClients client) throws InterruptedException {
        while (!currentEventClients.contains(client)) {
            wait();
        }
        currentEventClients.remove(client);
        Event event = queue.peekNextEvent();

        if (currentLatch != null) {
            if (requiresConfirmation) {
                pendingConfirmations.add(client);
            } else {
                currentLatch.countdown();
            }
        }
        return event;
    }


    public synchronized void handleConfirmation(DealWithClients client, ReceptionConfirmationMessage msg) {
        if (pendingConfirmations.remove(client) && currentLatch != null) {
            currentLatch.countdown();
            System.out.println("[RECEIVED CONFIRMATION] Client Id: " + client.getClientId() + ": " + msg);
        }
    }
}