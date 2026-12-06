package iscot.events;

import iscot.enums.AirConditioningMode;
import iscot.enums.Areas;

// event class to Temperature decider
public class AreaTemperatureOrderEvent extends HighLevelOrderEvent {
    private final AirConditioningMode mode;
    private static final long serialVersionUID = 1L;

    public AreaTemperatureOrderEvent(Areas area, AirConditioningMode mode) {
        super(area);
        this.mode = mode;
    }

    public AirConditioningMode getMode(){
        return mode;
    }

    @Override
    public String toString() {
        String state = (mode == AirConditioningMode.Desligado) ? "TURN OFF" : "TURN ON (" + mode + ")";
        return "[TEMPERATURE ORDER] " + super.toString() + " | ACTION: " + state;
    }
    
}
