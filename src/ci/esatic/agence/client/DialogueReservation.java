package ci.esatic.agence.client;

import ci.esatic.agence.commun.ConfigurationCabine;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Vol;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Formulaire de création ou de modification d'une réservation. */
public class DialogueReservation extends JDialog {

    private final FenetrePrincipale fenetre;
    private final Vol vol;
    private final Reservation existante;
    private final Runnable apres;
    final JTextField siege = new JTextField();
    final JTextField nom = new JTextField();
    final JTextField prenom = new JTextField();
    final JTextField passeport = new JTextField();
    final JComboBox<String> nationalite = new JComboBox<>(new String[]{"Ivoirienne", "Sénégalaise", "Burkinabè",
            "Malienne", "Ghanéenne", "Togolaise", "Béninoise", "Nigériane", "Camerounaise", "Française", "Autre"});
    final JTextField email = new JTextField();
    final JTextField telephone = new JTextField();
    final JLabel erreur = new JLabel(" ");
    private final JLabel tarif = new JLabel();
    private Reponse derniereReponse;

    public DialogueReservation(FenetrePrincipale f, Vol vol, String siegeInitial, Reservation existante, Runnable apres) {
        super(f, existante == null ? "Nouvelle réservation" : "Modifier la réservation " + existante.getId(), true);
        this.fenetre = f;
        this.vol = vol;
        this.existante = existante;
        this.apres = apres;
        nationalite.setEditable(true);

        JComponent bandeau = Theme.bandeau(existante == null ? "Nouvelle réservation" : "Modification — " + existante.getId(),
                vol.getCode() + " · " + vol.libelleTrajet() + " · " + vol.getDepart().format(PanneauVols.FORMAT),
                Theme.PRIMAIRE, Theme.PRIMAIRE_FONCE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 8, 22));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        siege.setText(siegeInitial);
        boolean siegeModifiable = existante != null && f.utilisateur().getRole() == Role.AGENT;
        siege.setEditable(siegeModifiable);
        siege.addCaretListener(e -> majTarif());
        ligne(form, c, 0, "Siège", siege, "Classe / tarif", tarif);
        ligne(form, c, 1, "Nom *", nom, "Prénom(s) *", prenom);
        ligne(form, c, 2, "N° de passeport *", passeport, "Nationalité", nationalite);
        ligne(form, c, 3, "E-mail *", email, "Téléphone", telephone);
        c.gridx = 0; c.gridy = 8; c.gridwidth = 2;
        erreur.setForeground(Theme.DANGER);
        erreur.setFont(Theme.police(Font.PLAIN, 12));
        form.add(erreur, c);

        if (existante != null) {
            nom.setText(existante.getNom());
            prenom.setText(existante.getPrenom());
            passeport.setText(existante.getPasseport());
            nationalite.setSelectedItem(existante.getNationalite());
            email.setText(existante.getEmail());
            telephone.setText(existante.getTelephone());
        } else if (f.utilisateur().getRole() == Role.CLIENT) {
            String[] n = f.utilisateur().getNomComplet().split(" ", 2);
            prenom.setText(n[0]);
            if (n.length > 1) nom.setText(n[1]);
            email.setText(f.utilisateur().getEmail());
        }
        majTarif();

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        boutons.setBackground(new Color(0xF8FAFC));
        boutons.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDURE));
        JButton annuler = Theme.boutonSecondaire("Annuler");
        annuler.addActionListener(e -> dispose());
        JButton valider = Theme.bouton(existante == null ? "Confirmer la réservation" : "Enregistrer les modifications", Theme.SUCCES);
        valider.addActionListener(e -> enregistrer());
        boutons.add(annuler);
        boutons.add(valider);

        getContentPane().add(bandeau, BorderLayout.NORTH);
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(boutons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(valider);
        setSize(640, 430);
        setResizable(false);
        setLocationRelativeTo(f);
    }

    private static void ligne(JPanel p, GridBagConstraints c, int l, String lib1, JComponent ch1, String lib2, JComponent ch2) {
        c.gridwidth = 1;
        c.weightx = 1;
        c.gridy = l * 2;
        c.gridx = 0; p.add(Theme.libelle(lib1), c);
        c.gridx = 1; p.add(Theme.libelle(lib2), c);
        c.gridy = l * 2 + 1;
        ch1.setPreferredSize(new Dimension(250, 34));
        ch2.setPreferredSize(new Dimension(250, 34));
        c.gridx = 0; p.add(ch1, c);
        c.gridx = 1; p.add(ch2, c);
    }

    private void majTarif() {
        String s = siege.getText().trim().toUpperCase();
        ConfigurationCabine cfg = vol.configuration();
        if (!cfg.siegeExiste(s)) { tarif.setText("—"); return; }
        String classe = cfg.classeDuRang(ConfigurationCabine.rangDe(s));
        tarif.setText("<html><b>" + classe + "</b> · " + Theme.fcfa(vol.prixPour(classe)) + "</html>");
    }

    public void remplir(String n, String p, String pass, String nat, String mail, String tel) {
        nom.setText(n);
        prenom.setText(p);
        passeport.setText(pass);
        nationalite.setSelectedItem(nat);
        email.setText(mail);
        telephone.setText(tel);
    }

    /** Validation côté client puis envoi au serveur (création ou modification). */
    public Reponse enregistrer() {
        if (nom.getText().trim().isEmpty() || prenom.getText().trim().isEmpty() || passeport.getText().trim().isEmpty()
                || email.getText().trim().isEmpty()) {
            erreur.setText("Les champs marqués d'un astérisque (*) sont obligatoires.");
            return null;
        }
        Requete r = new Requete(existante == null ? TypeRequete.CREER_RESERVATION : TypeRequete.MODIFIER_RESERVATION)
                .avec("codeVol", vol.getCode()).avec("siege", siege.getText().trim().toUpperCase())
                .avec("nom", nom.getText().trim()).avec("prenom", prenom.getText().trim())
                .avec("passeport", passeport.getText().trim()).avec("nationalite", String.valueOf(nationalite.getSelectedItem()))
                .avec("email", email.getText().trim()).avec("telephone", telephone.getText().trim());
        if (existante != null) r.avec("id", existante.getId());
        Taches.executer(() -> fenetre.connexion().envoyer(r), rep -> {
            derniereReponse = rep;
            if (!rep.isSucces()) { erreur.setText(rep.getMessage()); return; }
            fenetre.majBarreEtat(rep.getMessage());
            if (!Taches.synchrone) Taches.info(fenetre, rep.getMessage());
            dispose();
            if (apres != null) apres.run();
        });
        return derniereReponse;
    }
}
