package iscot.events;

import iscot.enums.Areas;
import iscot.enums.Type;

// RegistrationEvent class to clients that are registering into the server
public class RegistrationEvent extends Event {
    private final Type type;
    private static final long serialVersionUID = 1L;

    public RegistrationEvent(Areas area, Type type){
        super(area);
        this.type = type;
    }

    public Type getType(){
        return type;
    }

    @Override
    public String toString() {
        return "[REGISTERED] Client type: " + type + " registered in: " + getArea();
    }
}


