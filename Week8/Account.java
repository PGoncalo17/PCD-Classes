import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;


public class Account implements Comparable<Account> {
	double balance;
	private final int accountNumber;
	Lock lock= new ReentrantLock();


	protected Account(int accountNumber, double balance) {
		super();
		this.accountNumber = accountNumber;
		this.balance = balance;
	}

	@Override
	public int compareTo(Account other) {
		return Integer.compare(this.accountNumber, other.accountNumber);
	}


	private void withdraw(double amount){
		lock.lock();
		try {
			balance -= amount;
		} finally {
			lock.unlock();
		}
	} 


	private void deposit(double amount){
		lock.lock();
		try {
			balance += amount;	
		} finally {
			lock.unlock();
		}
	}
	
	
	public void transfer(Account to, double amount){
		if (this == to) {
			return;
		}

		Account first = this.compareTo(to) < 0 ? this : to;
		Account second = this.compareTo(to) < 0 ? to: this;

		first.lock.lock();
		try {
			second.lock.lock();
			try {
				withdraw(amount);
				to.deposit(amount);
			} finally {
				second.lock.unlock();;
			}
		} finally {
			first.lock.unlock();
		}
	}

	private class Transferer extends Thread{
		private Account to;

		public Transferer(Account to) {
			this.to = to;
		}

		@Override
		public void run() {
			for(int i=0; i!=NUM_TRANSFERENCIAS;i++) {
				transfer(to, 1);
			}
		}
	}

	private static final int NUM_TRANSFERENCIAS = 1000;

	public static void main(String[] args) throws InterruptedException{
		Account a1=new Account(1, NUM_TRANSFERENCIAS + 1);
		Account a2=new Account(2, NUM_TRANSFERENCIAS + 1);

		Thread t1=a1.new Transferer(a2);
		Thread t2=a2.new Transferer(a1);

		t1.start();
		t2.start();

		t1.join();
		t2.join();

		System.out.println("Saldos: " + a1.balance + " : " + a2.balance);
	}
}
