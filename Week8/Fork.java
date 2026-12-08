import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class Fork {
	private int id; 
	private Lock lock = new ReentrantLock();
	
	public Fork(int id){
		this.id=id; 
	}
	
	public void up() {
		lock.lock();
	}

	public void down() {
		lock.unlock();
	}
	
}
