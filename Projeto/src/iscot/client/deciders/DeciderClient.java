package iscot.client.deciders;

import iscot.client.Client;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.HighLevelOrderEvent;
import iscot.events.SensorEvent;
import java.io.IOException;

// Decider client class extended by all the deciders
public abstract class DeciderClient extends Client {

    protected DeciderClient(String ip, int porto, Areas area) {
        super(ip, porto, area, Type.DECIDER);
    }

    @Override 
    public void execute() throws IOException, ClassNotFoundException {
        System.out.println("Decider active in the area " + getArea() + ". Listening to events...");

        while (true) { 
            Event event = receiveEvent();

            if (event instanceof SensorEvent sensorEvent) {
                processSensorEvent(sensorEvent);
            }
        }
    }

    protected abstract void processSensorEvent(SensorEvent event);

    public void sendEvent(HighLevelOrderEvent order) {
        try {
            super.sendEvent(order);
            System.out.println("Event sent: " + order);
        } catch (IOException e) {
            System.err.println("Error sending event.");
        }
    }
    
}
