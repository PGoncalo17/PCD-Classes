package iscot.events;

import iscot.enums.Areas;

// GroundMoisture sensor class to detect levels of ground moisture
public class GroundMoistureSensorEvent extends SensorEvent {
    private final double groundMoistureValue;
    private static final long serialVersionUID = 1L;

    public GroundMoistureSensorEvent(Areas area, double groundMoistureValue){
        super(area);
        this.groundMoistureValue = groundMoistureValue;
    }

    public double getGroundMoistureValue(){
        return groundMoistureValue;
    }

    @Override 
    public String toString(){
        return "[GROUND MOISTURE SENSOR] " + super.toString() + " | Ground Moisture: " + getGroundMoistureValue() + "%";
    }

}