package iscot.client.actuators;

import iscot.client.gui.VentilatorIcon;
import iscot.enums.Areas;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.HighLevelOrderEvent;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

// Class to Ventilator client
public class Ventilator extends ActuatorClient {
	private static final JTextArea log = new JTextArea();
	private static final VentilatorIcon ventilatorIcon = new VentilatorIcon();

	public Ventilator(String ip, int porto, Areas area) {
		super(ip, porto, area);
	}


	@Override 
	public boolean processOrderEvent(HighLevelOrderEvent order) {
		if (order instanceof AreaVentilationOrderEvent areaVentilationOrderEvent) {
			AreaVentilationOrderEvent ventilators = areaVentilationOrderEvent;
			if(ventilators.isActive()) {
				AreaVentilationOrderEvent ordemLigar = new AreaVentilationOrderEvent(getArea(), true);
				System.out.println("[VENTILATOR] Order event received: " + ordemLigar);
				log.append("[VENTILATOR] Order event received: " + ordemLigar + "\n");
				ventilatorIcon.setAtivo(ordemLigar.isActive());
			} else {
				AreaVentilationOrderEvent ordemDesligar = new AreaVentilationOrderEvent(getArea(), false);
				System.out.println("[VENTILATOR] Order event received: " + ordemDesligar);
				log.append("[VENTILATOR] Order event received: " + ordemDesligar + "\n");
				ventilatorIcon.setAtivo(ordemDesligar.isActive());
			}
			return true;
		}
		return false;
	}


	public static void main(String[] args) throws NumberFormatException {
		if(args.length!=3) {
			System.err.println("Invalid arguments! It should be: IP PORT AREA.");
			return;
		}	

		String ip = args[0];
		int porto = Integer.parseInt(args[1]);
		Areas area = Areas.valueOf(args[2].toUpperCase());

		Ventilator ventilator = new Ventilator(ip, porto, area);

		JFrame janela = new JFrame("Ventilator in " + area);
		janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

		janela.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    ventilator.closeConnection();
                }
            });

		
		JPanel painel=new JPanel();
		painel.setLayout(new BorderLayout());

		log.setEditable(false);
		JScrollPane logPane = new JScrollPane(log);
		logPane.setPreferredSize(new Dimension(400, 100));
		painel.add(logPane, BorderLayout.SOUTH);

		painel.add(ventilatorIcon,BorderLayout.CENTER);
		janela.setContentPane(painel);
		janela.setLocation(600, 400);
		janela.setMinimumSize(janela.getSize());
		janela.pack();
		janela.setVisible(true);

		ventilator.runClient();
	}
}
