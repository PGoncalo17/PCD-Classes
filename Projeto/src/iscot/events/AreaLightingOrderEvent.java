package iscot.events;

import iscot.enums.Areas;

// event class to Lighting decider
public class AreaLightingOrderEvent extends HighLevelOrderEvent {
    private final boolean active;
    private static final long serialVersionUID = 1L;

    public AreaLightingOrderEvent(Areas area, boolean active) {
        super(area);
        this.active = active;
    }

    public boolean isActive(){
        return active;
    }

    @Override
    public String toString() {
        String state = active ? "TURN ON" : "TURN OFF";
        return "[LIGHTING ORDER] " + super.toString() + " | ACTION: " + state;
    }
}