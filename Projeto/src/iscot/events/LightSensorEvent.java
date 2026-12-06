package iscot.events;

import iscot.enums.Areas;

// Light sensor class to detect levels of Light
public class LightSensorEvent extends SensorEvent{
    private final double lightSensorValue;
    private static final long serialVersionUID = 1L;

    public LightSensorEvent(Areas area, double lightSensorValue){
        super(area);
        this.lightSensorValue = lightSensorValue;
    }

    public double getLightSensorValue(){
        return lightSensorValue;
    }

    @Override 
    public String toString(){
        return "[LIGHT SENSOR] " + super.toString() + " | Light: " + getLightSensorValue() + "lux";
    }
    
}