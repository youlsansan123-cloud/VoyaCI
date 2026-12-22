package ci.esatic.agence.serveur;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.serveur.ServiceAuthentification.Session;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;

/** Fenêtre de supervision d'un serveur d'agence : journal, sessions, état du réseau. */
public class MoniteurServeur extends JFrame {

    private final ServeurAgence serveur;
    private final JTextArea zoneJournal = new JTextArea();
    private final DefaultTableModel modeleSessions = new DefaultTableModel(new String[]{"Utilisateur", "Rôle", "Adresse", "Ouverture"}, 0);
    private final DefaultTableModel modeleReseau = new DefaultTableModel(new String[]{"Agence", "Port", "État", "Latence", "Dernière vérif."}, 0);
    private final JLabel stats = new JLabel();

    public static MoniteurServeur ouvrir(ServeurAgence s) {
        MoniteurServeur m = new MoniteurServeur(s);
        m.setVisible(true);
        return m;
    }

    public MoniteurServeur(ServeurAgence s) {
        super("Moniteur — " + s.info().getNom() + " (port " + s.info().getPort() + ")");
        this.serveur = s;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Color fond = new Color(0x10, 0x18, 0x24);
        Font mono = new Font(Font.MONOSPACED, Font.PLAIN, 12);

        JPanel entete = new JPanel(new BorderLayout());
        entete.setBackground(new Color(0x0B, 0x6B, 0xB3));
        entete.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel titre = new JLabel("Serveur " + s.info().getNom() + " — " + s.id());
        titre.setForeground(Color.WHITE);
        titre.setFont(titre.getFont().deriveFont(Font.BOLD, 16f));
        stats.setForeground(new Color(0xDD, 0xEE, 0xFF));
        entete.add(titre, BorderLayout.WEST);
        entete.add(stats, BorderLayout.EAST);

        zoneJournal.setEditable(false);
        zoneJournal.setFont(mono);
        zoneJournal.setBackground(fond);
        zoneJournal.setForeground(new Color(0xC8, 0xE6, 0xC9));
        zoneJournal.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        for (String l : s.journal().dernieres(200)) zoneJournal.append(l + "\n");
        s.journal().abonner(l -> SwingUtilities.invokeLater(() -> {
            zoneJournal.append(l + "\n");
            zoneJournal.setCaretPosition(zoneJournal.getDocument().getLength());
        }));
        JScrollPane defil = new JScrollPane(zoneJournal);
        defil.setBorder(BorderFactory.createTitledBorder("Journal d'activité"));

        JPanel bas = new JPanel(new GridLayout(1, 2, 8, 0));
        JTable tSessions = new JTable(modeleSessions);
        JTable tReseau = new JTable(modeleReseau);
        JScrollPane p1 = new JScrollPane(tSessions);
        p1.setBorder(BorderFactory.createTitledBorder("Sessions ouvertes"));
        JScrollPane p2 = new JScrollPane(tReseau);
        p2.setBorder(BorderFactory.createTitledBorder("Réseau d'agences"));
        bas.add(p1);
        bas.add(p2);
        bas.setPreferredSize(new Dimension(100, 170));

        getContentPane().add(entete, BorderLayout.NORTH);
        getContentPane().add(defil, BorderLayout.CENTER);
        getContentPane().add(bas, BorderLayout.SOUTH);
        setSize(980, 600);
        setLocationByPlatform(true);
        new Timer(1000, e -> rafraichir()).start();
        rafraichir();
    }

    public void rafraichir() {
        stats.setText("Connexions actives : " + serveur.connexionsActives() + "   |   Requêtes traitées : "
                + serveur.requetesTraitees());
        modeleSessions.setRowCount(0);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("HH:mm:ss");
        for (Session s : serveur.auth().sessionsOuvertes()) {
            modeleSessions.addRow(new Object[]{s.getUtilisateur().getLogin(), s.getUtilisateur().getRole(),
                    s.getAdresse(), s.getOuverture().format(f)});
        }
        modeleReseau.setRowCount(0);
        for (AgenceInfo a : serveur.reseau().etat()) {
            boolean local = a.getId().equals(serveur.id());
            modeleReseau.addRow(new Object[]{a.getNom(), a.getPort(), local ? "Locale" : a.isEnLigne() ? "En ligne" : "Hors ligne",
                    local ? "—" : a.getLatenceMs() < 0 ? "—" : a.getLatenceMs() + " ms", local ? "—" : a.getDerniereVerification()});
        }
    }
}
