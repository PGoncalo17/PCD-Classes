package iscot.events;

import iscot.enums.Areas;

// Temperature sensor class to detect levels of temperature
public class TemperatureSensorEvent extends SensorEvent{
    private final double temperatureValue;
    private static final long serialVersionUID = 1L;

    public TemperatureSensorEvent(Areas area, double temperatureValue){
        super(area);
        this.temperatureValue = temperatureValue;
    }

    public double getTemperatureValue(){
        return temperatureValue;
    }

    @Override 
    public String toString(){
        return "[TEMPERATURE SENSOR] " + super.toString() + " | Temperature: " + getTemperatureValue() + "Cº";
    }
    
}