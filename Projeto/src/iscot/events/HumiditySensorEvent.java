package iscot.events;

import iscot.enums.Areas;

// Humidity sensor class to detect levels of Humidity
public class HumiditySensorEvent extends SensorEvent{
    private final double humidityValue;
    private static final long serialVersionUID = 1L;

    public HumiditySensorEvent(Areas area, double humidityValue){
        super(area);
        this.humidityValue = humidityValue;
    }

    public double getHumidityValue(){
        return humidityValue;
    }

    @Override 
    public String toString(){
        return "[HUMIDITY SENSOR] " + super.toString() + " | Humidity: " + getHumidityValue() + "%";
    }
    
}