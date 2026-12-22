package ci.esatic.agence.client;

import ci.esatic.agence.commun.Reservation;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;

/** Fiche du passager ayant réservé une place (affichée après authentification réussie). */
public class DialogueInfoPassager extends JDialog {

    public DialogueInfoPassager(Frame parent, Reservation r) {
        super(parent, "Passager du siège " + r.getSiege(), true);
        getContentPane().add(Theme.bandeau(r.nomPassager(), "Siège " + r.getSiege() + " · vol " + r.getCodeVol()
                + " · " + r.getClasse(), Theme.SUCCES, new Color(0x1F7A47)), BorderLayout.NORTH);

        JPanel grille = new JPanel(new GridLayout(0, 2, 18, 10));
        grille.setBackground(Color.WHITE);
        grille.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm");
        String[][] lignes = {
            {"N° de réservation", r.getId()}, {"Statut", r.getStatut()},
            {"Nom", r.getNom().toUpperCase()}, {"Prénom(s)", r.getPrenom()},
            {"Passeport", r.getPasseport()}, {"Nationalité", r.getNationalite()},
            {"E-mail", r.getEmail()}, {"Téléphone", r.getTelephone()},
            {"Tarif payé", Theme.fcfa(r.getPrix())}, {"Agence", r.getAgence() + " (créée par " + r.getCreePar() + ")"},
            {"Date de réservation", r.getDateCreation().format(f)}, {"Dernière modification", r.getDateModification().format(f)},
        };
        for (String[] l : lignes) {
            JPanel c = new JPanel(new BorderLayout(0, 2));
            c.setOpaque(false);
            c.add(Theme.libelle(l[0]), BorderLayout.NORTH);
            JLabel v = new JLabel(l[1] == null || l[1].isEmpty() ? "—" : l[1]);
            v.setFont(Theme.police(Font.PLAIN, 14));
            c.add(v, BorderLayout.CENTER);
            grille.add(c);
        }
        JPanel bas = new JPanel(new BorderLayout());
        bas.setBackground(new Color(0xF8FAFC));
        bas.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDURE),
                BorderFactory.createEmptyBorder(4, 16, 4, 6)));
        JLabel note = new JLabel("Donnée personnelle — consultation journalisée sur le serveur");
        note.setFont(Theme.police(Font.PLAIN, 11));
        note.setForeground(Theme.TEXTE_SECONDAIRE);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        boutons.setOpaque(false);
        JButton fermer = Theme.bouton("Fermer", Theme.PRIMAIRE);
        fermer.addActionListener(e -> dispose());
        boutons.add(fermer);
        bas.add(note, BorderLayout.WEST);
        bas.add(boutons, BorderLayout.EAST);
        getContentPane().add(grille, BorderLayout.CENTER);
        getContentPane().add(bas, BorderLayout.SOUTH);
        setSize(600, 470);
        setResizable(false);
        setLocationRelativeTo(parent);
    }
}
