package iscot.events;

import iscot.enums.Areas;
import iscot.enums.Type;

// RegistrationEvent class to clients that are registering into the server
public class RegistrationEvent extends Event {
    private final Type type;
    private final String deviceId;
    private static final long serialVersionUID = 1L;

    public RegistrationEvent(Areas area, Type type, String deviceId) {
        super(area);
        this.type = type;
        this.deviceId = deviceId;
    }

    public Type getType(){
        return type;
    }

    public String getDeviceId() {
        return deviceId;
    }

    @Override
    public String toString() {
        return "[REGISTERED] Client type: " + type + " registered in: " + getArea();
    }
}


