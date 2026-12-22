package ci.esatic.agence.client;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.OccupationSiege;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.serveur.MoniteurServeur;
import ci.esatic.agence.serveur.ServeurAgence;

import javax.imageio.ImageIO;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Génère automatiquement les captures d'écran du rapport : démarre les trois serveurs,
 * ouvre de vrais postes clients et enchaîne les scénarios d'utilisation.
 * Lancer avec -Dvoyaci.synchrone=true sous un affichage X (Xvfb).
 */
public class Captures {

    static File sortie;
    static List<ServeurAgence> serveurs = new ArrayList<>();

    interface Action { void run() throws Exception; }

    static void edt(Action a) throws Exception {
        Exception[] err = new Exception[1];
        SwingUtilities.invokeAndWait(() -> { try { a.run(); } catch (Exception e) { err[0] = e; } });
        if (err[0] != null) throw err[0];
    }

    static void pause(int ms) throws InterruptedException { Thread.sleep(ms); }

    // ----------------------------------------------------------------- rendu
    static BufferedImage rendu(Window w, boolean dialogue) {
        int barre = 34;
        BufferedImage img = new BufferedImage(w.getWidth() + 2, w.getHeight() + barre + 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0xA9B4C2));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.setColor(dialogue ? new Color(0xF3F5F8) : Color.WHITE);
        g.fillRect(1, 1, w.getWidth(), barre);
        // icône + titre
        g.setColor(Theme.PRIMAIRE);
        g.fillRoundRect(12, 9, 18, 18, 6, 6);
        g.setColor(Color.WHITE);
        g.setFont(new Font("DejaVu Sans", Font.BOLD, 11));
        g.drawString("✈", 15, 22);
        g.setColor(new Color(0x1E2A38));
        g.setFont(new Font("DejaVu Sans", Font.PLAIN, 12));
        String titre = w instanceof JFrame ? ((JFrame) w).getTitle() : w instanceof JDialog ? ((JDialog) w).getTitle() : "";
        g.drawString(titre, 40, 22);
        // boutons de fenêtre
        g.setFont(new Font("DejaVu Sans", Font.PLAIN, 13));
        int x = w.getWidth() + 1;
        g.setColor(new Color(0x3A4654));
        g.drawString("✕", x - 30, 23);
        if (!dialogue) {
            g.drawString("☐", x - 76, 23);
            g.drawLine(x - 125, 17, x - 113, 17);
        }
        Graphics2D gc = (Graphics2D) g.create(1, barre + 1, w.getWidth(), w.getHeight());
        ((RootPaneContainer) w).getRootPane().printAll(gc);
        gc.dispose();
        g.dispose();
        return img;
    }

    static void ombre(Graphics2D g, int x, int y, int w, int h) {
        for (int i = 14; i > 0; i--) {
            g.setColor(new Color(0, 0, 0, Math.max(2, 10 - i / 2)));
            g.fillRoundRect(x - i + 4, y - i + 8, w + 2 * i - 8, h + 2 * i - 8, 2 * i, 2 * i);
        }
    }

    /** Enregistre la fenêtre (et d'éventuels dialogues ouverts par-dessus) dans un PNG. */
    static void capturer(String nom, Window base, Window... dessus) throws Exception {
        pause(250);
        BufferedImage[] img = new BufferedImage[1];
        edt(() -> {
            BufferedImage b = rendu(base, base instanceof JDialog);
            int marge = 22;
            BufferedImage fin = new BufferedImage(b.getWidth() + 2 * marge, b.getHeight() + 2 * marge, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = fin.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0xE4E9EF));
            g.fillRect(0, 0, fin.getWidth(), fin.getHeight());
            ombre(g, marge, marge, b.getWidth(), b.getHeight());
            g.drawImage(b, marge, marge, null);
            if (dessus.length > 0) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.18f));
                g.setColor(Color.BLACK);
                g.fillRect(marge + 1, marge + 1, b.getWidth() - 2, b.getHeight() - 2);
                g.setComposite(AlphaComposite.SrcOver);
            }
            for (Window d : dessus) {
                BufferedImage di = rendu(d, true);
                int dx = marge + (base.getWidth() - d.getWidth()) / 2;
                int dy = marge + 34 + Math.max(40, (base.getHeight() - d.getHeight()) / 2 - 20);
                ombre(g, dx, dy, di.getWidth(), di.getHeight());
                g.drawImage(di, dx, dy, null);
            }
            g.dispose();
            img[0] = fin;
        });
        ImageIO.write(img[0], "png", new File(sortie, nom + ".png"));
        System.out.println("Capture : " + nom);
    }

    static JDialog message(Window parent, String texte, String titre, int type) {
        JOptionPane p = new JOptionPane(texte, type);
        JDialog d = p.createDialog(parent, titre);
        d.setModal(false);
        d.setVisible(true);
        return d;
    }

    static JDialog confirmation(Window parent, String texte) {
        JOptionPane p = new JOptionPane(texte, JOptionPane.WARNING_MESSAGE, JOptionPane.YES_NO_OPTION);
        JDialog d = p.createDialog(parent, "Confirmation");
        d.setModal(false);
        d.setVisible(true);
        return d;
    }

    static <T extends JDialog> T montrer(T d) {
        d.setModal(false);
        d.setVisible(true);
        return d;
    }

    static FenetreConnexion[] ecranConnexion = new FenetreConnexion[1];

    static FenetrePrincipale connecter(int agence, String login, String mdp) throws Exception {
        FenetrePrincipale[] f = new FenetrePrincipale[1];
        edt(() -> {
            FenetreConnexion c = new FenetreConnexion();
            c.choixAgence.setSelectedIndex(agence);
            c.champLogin.setText(login);
            c.champMdp.setText(mdp);
            c.connecter();
            f[0] = c.getPrincipale();
            if (f[0] == null) throw new IllegalStateException("Connexion impossible : " + c.message.getText());
        });
        pause(300);
        return f[0];
    }

    static String siegeLibre(PanneauPlanCabine p, String agence, String classe) {
        for (OccupationSiege o : p.cabine.getOccupation().values())
            if (o.getEtat() == OccupationSiege.Etat.LIBRE && o.getAgenceProprietaire().equals(agence) && o.getClasse().equals(classe)
                    && p.volSelectionne().configuration().estHublot(o.getSiege())) return o.getSiege();
        return null;
    }

    static String siegeOccupe(PanneauPlanCabine p, String agence) {
        String meilleur = null;
        for (OccupationSiege o : p.cabine.getOccupation().values())
            if (o.getEtat() == OccupationSiege.Etat.OCCUPE && !o.isReserveParMoi() && o.getAgenceProprietaire().equals(agence)) {
                if (meilleur == null || o.getSiege().compareTo(meilleur) < 0) meilleur = o.getSiege();
            }
        return meilleur;
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        sortie = new File(args[0]);
        sortie.mkdirs();
        File donnees = new File(args[1]);
        List<AgenceInfo> reseau = AgenceInfo.reseauParDefaut();
        for (AgenceInfo a : reseau) {
            ServeurAgence s = new ServeurAgence(a.getId(), reseau, donnees);
            s.journal().setConsole(false);
            s.demarrer();
            serveurs.add(s);
        }
        edt(Theme::installer);
        MoniteurServeur[] moniteur = new MoniteurServeur[1];
        edt(() -> { moniteur[0] = new MoniteurServeur(serveurs.get(0)); moniteur[0].setVisible(true); moniteur[0].setLocation(40, 40); });
        pause(1500);

        // ---------------------------------------------------------------- connexion
        FenetreConnexion[] fc = new FenetreConnexion[1];
        edt(() -> {
            fc[0] = new FenetreConnexion();
            fc[0].champLogin.setText("agent.plateau");
            fc[0].champMdp.setText("agent123");
            fc[0].setVisible(true);
        });
        capturer("02_connexion", fc[0]);
        edt(() -> { fc[0].champMdp.setText("motdepasse"); fc[0].connecter(); });
        capturer("03_connexion_erreur", fc[0]);
        edt(() -> fc[0].setVisible(false));

        // ---------------------------------------------------------------- agent Plateau
        FenetrePrincipale agent = connecter(0, "agent.plateau", "agent123");
        edt(() -> agent.afficher("vols"));
        capturer("05_liste_vols", agent);

        edt(() -> { agent.afficher("cabine"); agent.cabine.selectionnerVol("VC501"); });
        String[] s = new String[4];
        edt(() -> { s[0] = siegeLibre(agent.cabine, "PLT", "Économique"); agent.cabine.selectionner(s[0]); });
        capturer("06_plan_cabine_a320", agent);

        DialogueReservation[] dr = new DialogueReservation[1];
        edt(() -> {
            dr[0] = montrer(agent.cabine.creerDialogueReservation());
            dr[0].remplir("Kouassi", "Adjoua Marie", "CI0451287", "Ivoirienne", "adjoua.kouassi@mail.ci", "+225 07 48 21 33 90");
        });
        capturer("07_dialogue_reservation", agent, dr[0]);
        edt(() -> dr[0].enregistrer());
        edt(() -> { agent.cabine.chargerVol(); agent.cabine.selectionner(s[0]); });
        capturer("08_cabine_apres_reservation", agent);

        // Validation de formulaire
        edt(() -> {
            String libre = siegeLibre(agent.cabine, "PLT", "Économique");
            agent.cabine.selectionner(libre);
            dr[0] = montrer(agent.cabine.creerDialogueReservation());
            dr[0].remplir("Traoré", "", "", "Malienne", "seydou.traore@mail", "");
            dr[0].enregistrer();
        });
        capturer("09_validation_formulaire", agent, dr[0]);
        edt(() -> dr[0].dispose());

        // Accès restreint : authentification puis fiche passager
        DialogueAuthentification[] da = new DialogueAuthentification[1];
        edt(() -> {
            s[1] = siegeOccupe(agent.cabine, "PLT");
            agent.cabine.selectionner(s[1]);
            da[0] = montrer(agent.cabine.creerDialogueAuthentification());
            da[0].login.setText("agent.plateau");
            da[0].mdp.setText("agent123");
        });
        capturer("10_authentification", agent, da[0]);
        edt(() -> da[0].dispose());
        DialogueInfoPassager[] dip = new DialogueInfoPassager[1];
        edt(() -> {
            Reponse r = agent.cabine.demanderInfos("VC501", s[1], "agent.plateau", "agent123");
            dip[0] = montrer(new DialogueInfoPassager(agent, r.getDonnees()));
        });
        capturer("11_infos_passager", agent, dip[0]);
        edt(() -> dip[0].dispose());

        // A330 (gros-porteur)
        edt(() -> { agent.cabine.selectionnerVol("VC311"); agent.cabine.selectionner("2D"); });
        capturer("12_plan_cabine_a330", agent);

        // Liste des réservations, modification, suppression
        edt(() -> { agent.afficher("reservations"); });
        capturer("13_reservations_agent", agent);
        DialogueReservation[] dm = new DialogueReservation[1];
        edt(() -> {
            agent.reservations.filtrer("Kouassi");
            agent.reservations.selectionnerLigne(0);
            Reservation r = agent.reservations.selection();
            dm[0] = montrer(agent.reservations.creerDialogueModification(r));
            dm[0].telephone.setText("+225 05 55 12 34 56");
        });
        capturer("14_modification_reservation", agent, dm[0]);
        edt(() -> dm[0].enregistrer());
        JDialog[] conf = new JDialog[1];
        edt(() -> {
            agent.reservations.filtrer("");
            agent.reservations.selectionnerLigne(3);
            Reservation r = agent.reservations.selection();
            conf[0] = confirmation(agent, "Supprimer la réservation " + r.getId() + " de " + r.nomPassager() + " (vol "
                    + r.getCodeVol() + ", siège " + r.getSiege() + ") ?\nLe siège redeviendra disponible.");
        });
        capturer("15_confirmation_suppression", agent, conf[0]);
        edt(() -> { conf[0].dispose(); agent.reservations.supprimer(); });

        // ---------------------------------------------------------------- client
        FenetrePrincipale client = connecter(0, "kouame.yao", "client123");
        edt(() -> { client.afficher("cabine"); client.cabine.selectionnerVol("VC501"); });
        edt(() -> {
            s[2] = siegeLibre(client.cabine, "PLT", "Économique");
            client.cabine.selectionner(s[2]);
            DialogueReservation d = client.cabine.creerDialogueReservation();
            d.passeport.setText("CI0388412");
            d.telephone.setText("+225 07 07 45 12 98");
            d.enregistrer();
            String autre = siegeLibre(client.cabine, "YAM", "Économique");
            client.cabine.selectionner(autre);
            DialogueReservation d2 = client.cabine.creerDialogueReservation();
            d2.prenom.setText("Akissi");
            d2.nom.setText("Kouamé");
            d2.passeport.setText("CI0391177");
            d2.email.setText("akissi.kouame@mail.ci");
            d2.enregistrer();
            client.cabine.chargerVol();
        });
        capturer("17_client_plan_cabine", client);
        edt(() -> client.afficher("reservations"));
        capturer("16_client_mes_reservations", client);
        edt(() -> {
            client.afficher("cabine");
            client.cabine.selectionnerVol("VC501");
            String occ = siegeOccupe(client.cabine, "PLT");
            client.cabine.selectionner(occ);
            Reponse r = client.cabine.demanderInfos("VC501", occ, "kouame.yao", "client123");
            conf[0] = message(client, r.getMessage(), "Opération impossible", JOptionPane.ERROR_MESSAGE);
        });
        capturer("18_acces_refuse_client", client, conf[0]);
        edt(() -> conf[0].dispose());

        // Concurrence : un second client tente le même siège qu'un premier
        FenetrePrincipale client2 = connecter(1, "awa.diallo", "client123");
        edt(() -> {
            client2.afficher("cabine");
            client2.cabine.selectionnerVol("VC405");
            client.cabine.selectionnerVol("VC405");
            s[3] = siegeLibre(client.cabine, "COC", "Économique");
            client.cabine.selectionner(s[3]);
            client2.cabine.selectionner(s[3]);
            dr[0] = montrer(client2.cabine.creerDialogueReservation());
            dr[0].passeport.setText("SN0091273");
            DialogueReservation d1 = client.cabine.creerDialogueReservation();
            d1.passeport.setText("CI0388412");
            d1.enregistrer();
            dr[0].enregistrer();
        });
        capturer("19_conflit_concurrence", client2, dr[0]);
        edt(() -> { dr[0].dispose(); client2.setVisible(false); });

        // ---------------------------------------------------------------- plans de vol & planification
        edt(() -> { agent.afficher("plans"); agent.plans.selectionner("VC311"); });
        capturer("20_plans_de_vol_agent", agent);
        edt(() -> { agent.plans.selectionner("VC501"); });
        PanneauPlansDeVol.DialogueEquipage[] de = new PanneauPlansDeVol.DialogueEquipage[1];
        edt(() -> {
            de[0] = montrer(agent.plans.creerDialogueEquipage());
            de[0].cdt.setSelectedIndex(1);
            de[0].opl.setSelectedIndex(de[0].opl.getItemCount() - 1);
            de[0].remarques.setText("Orages prévus sur la côte sénégalaise en fin de matinée");
        });
        capturer("21_dialogue_equipage", agent, de[0]);
        edt(() -> de[0].dispose());

        edt(() -> agent.afficher("planification"));
        PanneauPlanification.DialogueIndisponibilite[] di = new PanneauPlanification.DialogueIndisponibilite[1];
        edt(() -> {
            di[0] = montrer(agent.planification.creerDialogueIndisponibilite());
            di[0].pilote.setSelectedIndex(6);
            di[0].debut.setText("17/12/2026");
            di[0].fin.setText("17/12/2026");
            di[0].motif.setSelectedItem("Formation (CRM)");
        });
        capturer("22_dialogue_indisponibilite", agent, di[0]);
        edt(() -> di[0].enregistrer());
        capturer("23_planification_avant", agent);
        edt(() -> agent.planification.optimiser());
        capturer("24_planification_resultat", agent);
        edt(() -> agent.planification.appliquer());
        edt(() -> { agent.afficher("plans"); agent.plans.selectionner("VC501"); });

        // ---------------------------------------------------------------- pilote
        String cdtVC501 = agent.planification.resultat().getAffectations().stream()
                .filter(a -> a.getCodeVol().equals("VC501")).findFirst().get().getCommandant();
        String loginPilote = cdtVC501.equals("P001") ? "pil.kone" : cdtVC501.equals("P002") ? "pil.assi"
                : cdtVC501.equals("P005") ? "pil.ouattara" : "pil.kouadio";
        FenetrePrincipale pilote = connecter(2, loginPilote, "pilote123");
        edt(() -> { pilote.afficher("plans"); pilote.plans.selectionner("VC501"); });
        capturer("25_pilote_plan_propose", pilote);
        edt(() -> pilote.plans.accepter());
        edt(() -> pilote.plans.selectionner("VC501"));
        capturer("26_pilote_plan_accepte", pilote);
        edt(() -> pilote.setVisible(false));

        // ---------------------------------------------------------------- réseau (Cocody)
        FenetrePrincipale cocody = connecter(1, "agent.cocody", "agent123");
        edt(() -> {
            cocody.afficher("reseau");
            cocody.reseau.selectionnerVol("VC311");
            cocody.reseau.classe.setSelectedItem("Affaires");
            cocody.reseau.chercher();
        });
        capturer("27_reseau_recherche_distribuee", cocody);
        edt(() -> cocody.afficher("tdb"));
        capturer("04_tableau_de_bord_cocody", cocody);

        // Tableau de bord du Plateau (après les opérations)
        edt(() -> agent.afficher("tdb"));
        capturer("04_tableau_de_bord", agent);

        // ---------------------------------------------------------------- panne d'une agence
        serveurs.get(2).arreter();
        pause(500);
        edt(() -> cocody.afficher("reseau"));
        capturer("28_reseau_panne", cocody);
        edt(() -> { cocody.afficher("cabine"); cocody.cabine.selectionnerVol("VC501"); });
        capturer("29_cabine_mode_degrade", cocody);

        edt(() -> moniteur[0].rafraichir());
        capturer("01_moniteur_serveur", moniteur[0]);
        System.out.println("Terminé.");
        System.exit(0);
    }
}
