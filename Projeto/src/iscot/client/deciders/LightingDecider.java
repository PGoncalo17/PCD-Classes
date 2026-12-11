package iscot.client.deciders;

import iscot.enums.Areas;
import iscot.events.AreaLightingOrderEvent;
import iscot.events.LightSensorEvent;
import iscot.events.SensorEvent;

// Class to lighting decider client
public class LightingDecider extends DeciderClient {

    public LightingDecider(String ip, int porto, Areas area) {
        super(ip, porto, area);
    }

    @Override 
    public void processSensorEvent(SensorEvent event) {
        if (event instanceof LightSensorEvent lightSensorEvent) {
            LightSensorEvent lightEvent = lightSensorEvent;
            double nivelLuz = lightEvent.getLightSensorValue();
            System.out.println("Received light sensor: " + nivelLuz + "lux");

            if (nivelLuz < 35) {
                sendEvent(new AreaLightingOrderEvent(getArea(), true));
            } else {
                sendEvent(new AreaLightingOrderEvent(getArea(), false));
            }
        }
    }



    public static void main(String[] args) throws NumberFormatException {
        if (args.length != 3){
            System.err.println("Invalid arguments! It should be: IP PORT AREA.");
            return;
        }
        
        String ip = args[0];
        int porto = Integer.parseInt(args[1]);
        Areas area = Areas.valueOf(args[2].toUpperCase());

        LightingDecider decider = new LightingDecider(ip, porto, area);

        decider.runClient();
        }
    
}
