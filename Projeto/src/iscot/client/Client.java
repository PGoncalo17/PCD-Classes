package iscot.client;

import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.RegistrationEvent;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ConnectException;
import java.net.Socket;
import java.net.SocketException;

// Abstract class Client extended by all the clients (sensors, deciders and actuators)
public abstract class Client {
    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private  final String ip;
    private final int porto;
    private final Areas area;
    private final Type type;
    private String deviceId;

    protected Client(String ip, int porto, Areas area, Type type) {
        this.ip = ip;
        this.porto = porto;
        this.area = area;
        this.type = type;
    }

    protected Areas getArea() {
        return area;
    }

    protected Type getType() {
        return type;
    }

    protected String getDeviceId() {
        return deviceId;
    }


    public void runClient() {
        try {
            connectToServer();
            execute();
        } catch (ConnectException e) {
            System.err.println("Error connecting to server.");
        }  catch (EOFException | SocketException e) {
            System.err.println("Shutting down connection to server..."); 
        } catch (Exception e) { }
        finally {
            try {
                closeConnection();
            } catch (Exception e) { }
        }
    }

    public void connectToServer() throws IOException, ClassNotFoundException {
        socket = new Socket(ip, porto);
        System.out.print("Socket: " + socket + "\n");
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());
        out.writeObject(new RegistrationEvent(area, type,null));
        out.flush();

        Object response = in.readObject();
        if (!(response instanceof RegistrationEvent reply)) {
            throw new IOException("Registration refused by server.");
        }
        this.deviceId = reply.getDeviceId();
        System.out.println("Registered with deviceId: " + deviceId);
    }

    protected synchronized void sendEvent(Event event) throws IOException {
      out.writeObject(event);
      out.flush(); 
    }

    protected synchronized void sendObject(Object obj) throws IOException {
        out.writeObject(obj);
        out.flush();
    }

    protected abstract void execute() throws IOException, ClassNotFoundException; 

    protected Event receiveEvent() throws IOException, ClassNotFoundException {
        return (Event) in.readObject();
    }

    protected synchronized void closeConnection() {
        try {
            if (in != null) { socket.close(); }
            if (out != null) { socket.close(); }
            if (socket != null && !socket.isClosed()){ socket.close(); } 
        } catch (IOException e) { }
    }


}