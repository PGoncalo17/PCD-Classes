package iscot.events;

import iscot.enums.Areas;

// event class to Irrigation decider
public class AreaIrrigationOrderEvent extends HighLevelOrderEvent {
    private final boolean active;
    private static final long serialVersionUID = 1L;

    public AreaIrrigationOrderEvent(Areas area, boolean active){
        super(area);
        this.active = active;
    }

    public boolean isActive(){
        return active;
    }

    @Override
    public String toString() {
        String state = active ? "TURN ON" : "TURN OFF";
        return "[IRRIGATION ORDER] " + super.toString() + " | ACTION: " + state;
    }
}
