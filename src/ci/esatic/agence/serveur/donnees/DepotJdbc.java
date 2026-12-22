package ci.esatic.agence.serveur.donnees;

import ci.esatic.agence.commun.Indisponibilite;
import ci.esatic.agence.commun.Pilote;
import ci.esatic.agence.commun.PlanDeVol;
import ci.esatic.agence.commun.PlanDeVol.PointRoute;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Utilisateur;
import ci.esatic.agence.commun.Vol;

import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Persistance JDBC sur SQLite. Une connexion partagée par agence, toutes les opérations sont
 * synchronisées et utilisent des requêtes préparées ainsi que des transactions explicites pour
 * les compteurs et les plans de vol.
 */
public class DepotJdbc implements Depot {

    private final Connection cnx;
    private final String url;

    public DepotJdbc(String url) throws SQLException {
        this.url = url;
        this.cnx = DriverManager.getConnection(url);
        creerSchema();
    }

    private void creerSchema() throws SQLException {
        try (Statement st = cnx.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS vol ("
                    + "code VARCHAR(10) PRIMARY KEY, origine CHAR(3) NOT NULL, destination CHAR(3) NOT NULL, "
                    + "depart TIMESTAMP NOT NULL, arrivee TIMESTAMP NOT NULL, type_avion VARCHAR(12) NOT NULL, "
                    + "prix_eco DOUBLE, prix_affaires DOUBLE, statut VARCHAR(20))");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS reservation ("
                    + "id VARCHAR(16) PRIMARY KEY, code_vol VARCHAR(10) NOT NULL REFERENCES vol(code), "
                    + "siege VARCHAR(4) NOT NULL, nom VARCHAR(60) NOT NULL, prenom VARCHAR(60) NOT NULL, "
                    + "passeport VARCHAR(20), nationalite VARCHAR(40), email VARCHAR(80), telephone VARCHAR(20), "
                    + "classe VARCHAR(20), prix DOUBLE, date_creation TIMESTAMP, date_modification TIMESTAMP, "
                    + "agence CHAR(3), cree_par VARCHAR(40), statut VARCHAR(20), UNIQUE(code_vol, siege))");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS utilisateur ("
                    + "login VARCHAR(40) PRIMARY KEY, nom_complet VARCHAR(80), role VARCHAR(10) NOT NULL, "
                    + "agence CHAR(3), matricule_pilote VARCHAR(8), email VARCHAR(80), "
                    + "empreinte_mdp CHAR(64) NOT NULL, sel CHAR(32) NOT NULL)");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS pilote ("
                    + "matricule VARCHAR(8) PRIMARY KEY, nom VARCHAR(60), prenom VARCHAR(60), grade CHAR(3), "
                    + "qualifications VARCHAR(80), heures_vol INTEGER)");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS indisponibilite ("
                    + "id VARCHAR(16) PRIMARY KEY, matricule VARCHAR(8) REFERENCES pilote(matricule), "
                    + "debut DATE, fin DATE, motif VARCHAR(120), agence CHAR(3))");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS plan_de_vol ("
                    + "code_vol VARCHAR(10) PRIMARY KEY REFERENCES vol(code), commandant VARCHAR(8), "
                    + "copilote VARCHAR(8), route TEXT, niveau_vol INTEGER, distance_km INTEGER, "
                    + "duree_min INTEGER, carburant_kg INTEGER, statut VARCHAR(40), remarques TEXT, "
                    + "date_maj TIMESTAMP)");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS compteur ("
                    + "prefixe VARCHAR(10) PRIMARY KEY, valeur INTEGER)");
        }
    }

    @Override public String description() { return "JDBC — " + url; }

    @Override public synchronized boolean estVide() {
        try (Statement st = cnx.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM vol")) {
            return !rs.next() || rs.getInt(1) == 0;
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    private Vol lireVol(ResultSet rs) throws SQLException {
        Vol v = new Vol(rs.getString("code"), rs.getString("origine"), rs.getString("destination"),
                rs.getTimestamp("depart").toLocalDateTime(), rs.getTimestamp("arrivee").toLocalDateTime(),
                rs.getString("type_avion"), rs.getDouble("prix_eco"), rs.getDouble("prix_affaires"));
        v.setStatut(rs.getString("statut"));
        return v;
    }

    @Override public synchronized List<Vol> vols() {
        List<Vol> l = new ArrayList<>();
        try (Statement st = cnx.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM vol ORDER BY depart")) {
            while (rs.next()) l.add(lireVol(rs));
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
        return l;
    }

    @Override public synchronized Vol vol(String code) {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM vol WHERE code = ?")) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lireVol(rs) : null;
            }
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    @Override public synchronized void insererVol(Vol v) {
        try (PreparedStatement ps = cnx.prepareStatement("INSERT INTO vol VALUES (?,?,?,?,?,?,?,?,?)")) {
            ps.setString(1, v.getCode());
            ps.setString(2, v.getOrigine());
            ps.setString(3, v.getDestination());
            ps.setTimestamp(4, Timestamp.valueOf(v.getDepart()));
            ps.setTimestamp(5, Timestamp.valueOf(v.getArrivee()));
            ps.setString(6, v.getTypeAvion());
            ps.setDouble(7, v.getPrixEco());
            ps.setDouble(8, v.getPrixAffaires());
            ps.setString(9, v.getStatut());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    private Reservation lireReservation(ResultSet rs) throws SQLException {
        Reservation r = new Reservation(rs.getString("id"), rs.getString("code_vol"), rs.getString("siege"),
                rs.getString("nom"), rs.getString("prenom"), rs.getString("passeport"),
                rs.getString("nationalite"), rs.getString("email"), rs.getString("telephone"),
                rs.getString("classe"), rs.getDouble("prix"),
                rs.getTimestamp("date_creation").toLocalDateTime(),
                rs.getString("agence"), rs.getString("cree_par"));
        Timestamp mod = rs.getTimestamp("date_modification");
        if (mod != null) r.setDateModification(mod.toLocalDateTime());
        r.setStatut(rs.getString("statut"));
        return r;
    }

    private List<Reservation> requeteReservations(String sql, String... params) {
        List<Reservation> l = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setString(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(lireReservation(rs));
            }
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
        return l;
    }

    @Override public synchronized List<Reservation> reservations() {
        return requeteReservations("SELECT * FROM reservation ORDER BY date_creation DESC");
    }

    @Override public synchronized List<Reservation> reservationsDuVol(String codeVol) {
        return requeteReservations("SELECT * FROM reservation WHERE code_vol = ?", codeVol);
    }

    @Override public synchronized Reservation reservation(String id) {
        List<Reservation> l = requeteReservations("SELECT * FROM reservation WHERE id = ?", id);
        return l.isEmpty() ? null : l.get(0);
    }

    @Override public synchronized Reservation reservationDuSiege(String codeVol, String siege) {
        List<Reservation> l = requeteReservations("SELECT * FROM reservation WHERE code_vol = ? AND siege = ?", codeVol, siege);
        return l.isEmpty() ? null : l.get(0);
    }

    private void remplir(PreparedStatement ps, Reservation r, int depart) throws SQLException {
        ps.setString(depart, r.getCodeVol());
        ps.setString(depart + 1, r.getSiege());
        ps.setString(depart + 2, r.getNom());
        ps.setString(depart + 3, r.getPrenom());
        ps.setString(depart + 4, r.getPasseport());
        ps.setString(depart + 5, r.getNationalite());
        ps.setString(depart + 6, r.getEmail());
        ps.setString(depart + 7, r.getTelephone());
        ps.setString(depart + 8, r.getClasse());
        ps.setDouble(depart + 9, r.getPrix());
        ps.setTimestamp(depart + 10, Timestamp.valueOf(r.getDateCreation()));
        ps.setTimestamp(depart + 11, Timestamp.valueOf(r.getDateModification()));
        ps.setString(depart + 12, r.getAgence());
        ps.setString(depart + 13, r.getCreePar());
        ps.setString(depart + 14, r.getStatut());
    }

    @Override public synchronized void insererReservation(Reservation r) {
        try (PreparedStatement ps = cnx.prepareStatement(
                "INSERT INTO reservation (code_vol, siege, nom, prenom, passeport, nationalite, email, telephone, "
                        + "classe, prix, date_creation, date_modification, agence, cree_par, statut, id) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
            remplir(ps, r, 1);
            ps.setString(16, r.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    @Override public synchronized void modifierReservation(Reservation r) {
        try (PreparedStatement ps = cnx.prepareStatement(
                "UPDATE reservation SET code_vol=?, siege=?, nom=?, prenom=?, passeport=?, nationalite=?, "
                        + "email=?, telephone=?, classe=?, prix=?, date_creation=?, date_modification=?, "
                        + "agence=?, cree_par=?, statut=? WHERE id=?")) {
            remplir(ps, r, 1);
            ps.setString(16, r.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    @Override public synchronized void supprimerReservation(String id) {
        try (PreparedStatement ps = cnx.prepareStatement("DELETE FROM reservation WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    @Override public synchronized String prochainIdentifiant(String prefixe) {
        try {
            cnx.setAutoCommit(false);
            int val = 0;
            try (PreparedStatement ps = cnx.prepareStatement("SELECT valeur FROM compteur WHERE prefixe = ?")) {
                ps.setString(1, prefixe);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) val = rs.getInt(1);
                }
            }
            val++;
            String sql = val == 1
                    ? "INSERT INTO compteur (valeur, prefixe) VALUES (?, ?)"
                    : "UPDATE compteur SET valeur = ? WHERE prefixe = ?";
            try (PreparedStatement ps = cnx.prepareStatement(sql)) {
                ps.setInt(1, val);
                ps.setString(2, prefixe);
                ps.executeUpdate();
            }
            cnx.commit();
            return String.format("%s-%04d", prefixe, val);
        } catch (SQLException e) {
            try { cnx.rollback(); } catch (SQLException ignore) { }
            throw new ErreurDepot(e);
        } finally {
            try { cnx.setAutoCommit(true); } catch (SQLException ignore) { }
        }
    }

    @Override public synchronized Utilisateur utilisateur(String login) {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM utilisateur WHERE login = ?")) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Utilisateur u = new Utilisateur(rs.getString("login"), rs.getString("nom_complet"),
                        Role.valueOf(rs.getString("role")), rs.getString("agence"),
                        rs.getString("matricule_pilote"), rs.getString("email"));
                u.setEmpreinteMdp(rs.getString("empreinte_mdp"));
                u.setSel(rs.getString("sel"));
                return u;
            }
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    @Override public synchronized void insererUtilisateur(Utilisateur u) {
        try (PreparedStatement ps = cnx.prepareStatement("INSERT INTO utilisateur VALUES (?,?,?,?,?,?,?,?)")) {
            ps.setString(1, u.getLogin());
            ps.setString(2, u.getNomComplet());
            ps.setString(3, u.getRole().name());
            ps.setString(4, u.getAgence());
            ps.setString(5, u.getMatriculePilote());
            ps.setString(6, u.getEmail());
            ps.setString(7, u.getEmpreinteMdp());
            ps.setString(8, u.getSel());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    @Override public synchronized List<Pilote> pilotes() {
        List<Pilote> l = new ArrayList<>();
        try (Statement st = cnx.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM pilote ORDER BY matricule")) {
            while (rs.next()) {
                l.add(new Pilote(rs.getString("matricule"), rs.getString("nom"), rs.getString("prenom"),
                        rs.getString("grade"),
                        new LinkedHashSet<>(Arrays.asList(rs.getString("qualifications").split(","))),
                        rs.getInt("heures_vol")));
            }
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
        return l;
    }

    @Override public synchronized void insererPilote(Pilote p) {
        try (PreparedStatement ps = cnx.prepareStatement("INSERT INTO pilote VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, p.getMatricule());
            ps.setString(2, p.getNom());
            ps.setString(3, p.getPrenom());
            ps.setString(4, p.getGrade());
            ps.setString(5, String.join(",", p.getQualifications()));
            ps.setInt(6, p.getHeuresVolTotal());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    @Override public synchronized List<Indisponibilite> indisponibilites() {
        List<Indisponibilite> l = new ArrayList<>();
        try (Statement st = cnx.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM indisponibilite ORDER BY debut")) {
            while (rs.next()) {
                l.add(new Indisponibilite(rs.getString("id"), rs.getString("matricule"),
                        rs.getDate("debut").toLocalDate(), rs.getDate("fin").toLocalDate(),
                        rs.getString("motif"), rs.getString("agence")));
            }
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
        return l;
    }

    @Override public synchronized void insererIndisponibilite(Indisponibilite i) {
        try (PreparedStatement ps = cnx.prepareStatement("INSERT INTO indisponibilite VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, i.getId());
            ps.setString(2, i.getMatricule());
            ps.setDate(3, Date.valueOf(i.getDebut()));
            ps.setDate(4, Date.valueOf(i.getFin()));
            ps.setString(5, i.getMotif());
            ps.setString(6, i.getAgence());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    @Override public synchronized void supprimerIndisponibilite(String id) {
        try (PreparedStatement ps = cnx.prepareStatement("DELETE FROM indisponibilite WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    private static String routeEnTexte(List<PointRoute> route) {
        StringBuilder sb = new StringBuilder();
        for (PointRoute pt : route) {
            if (sb.length() > 0) sb.append(';');
            sb.append(pt.getNom()).append(':')
                    .append(pt.getLatitude()).append(':')
                    .append(pt.getLongitude()).append(':')
                    .append(pt.isAeroport() ? 1 : 0);
        }
        return sb.toString();
    }

    private static List<PointRoute> texteEnRoute(String texte) {
        List<PointRoute> l = new ArrayList<>();
        if (texte == null || texte.isEmpty()) return l;
        for (String s : texte.split(";")) {
            String[] p = s.split(":");
            l.add(new PointRoute(p[0], Double.parseDouble(p[1]), Double.parseDouble(p[2]), "1".equals(p[3])));
        }
        return l;
    }

    private PlanDeVol lirePlan(ResultSet rs) throws SQLException {
        PlanDeVol p = new PlanDeVol(rs.getString("code_vol"));
        p.setCommandant(rs.getString("commandant"));
        p.setCopilote(rs.getString("copilote"));
        p.setRoute(texteEnRoute(rs.getString("route")));
        p.setNiveauVol(rs.getInt("niveau_vol"));
        p.setDistanceKm(rs.getInt("distance_km"));
        p.setDureeMinutes(rs.getInt("duree_min"));
        p.setCarburantKg(rs.getInt("carburant_kg"));
        p.setStatut(rs.getString("statut"));
        p.setRemarques(rs.getString("remarques"));
        Timestamp maj = rs.getTimestamp("date_maj");
        p.setDateMaj(maj == null ? null : maj.toLocalDateTime());
        return p;
    }

    @Override public synchronized PlanDeVol planDeVol(String codeVol) {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM plan_de_vol WHERE code_vol = ?")) {
            ps.setString(1, codeVol);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? lirePlan(rs) : null;
            }
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
    }

    @Override public synchronized List<PlanDeVol> plansDeVol() {
        List<PlanDeVol> l = new ArrayList<>();
        try (Statement st = cnx.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM plan_de_vol")) {
            while (rs.next()) l.add(lirePlan(rs));
        } catch (SQLException e) {
            throw new ErreurDepot(e);
        }
        return l;
    }

    @Override public synchronized void enregistrerPlanDeVol(PlanDeVol p) {
        try {
            try (PreparedStatement del = cnx.prepareStatement("DELETE FROM plan_de_vol WHERE code_vol = ?");
                 PreparedStatement ins = cnx.prepareStatement("INSERT INTO plan_de_vol VALUES (?,?,?,?,?,?,?,?,?,?,?)")) {
                cnx.setAutoCommit(false);
                del.setString(1, p.getCodeVol());
                del.executeUpdate();
                ins.setString(1, p.getCodeVol());
                ins.setString(2, p.getCommandant());
                ins.setString(3, p.getCopilote());
                ins.setString(4, routeEnTexte(p.getRoute()));
                ins.setInt(5, p.getNiveauVol());
                ins.setInt(6, p.getDistanceKm());
                ins.setInt(7, p.getDureeMinutes());
                ins.setInt(8, p.getCarburantKg());
                ins.setString(9, p.getStatut());
                ins.setString(10, p.getRemarques());
                ins.setTimestamp(11, Timestamp.valueOf(p.getDateMaj() == null ? LocalDateTime.now() : p.getDateMaj()));
                ins.executeUpdate();
                cnx.commit();
            }
        } catch (SQLException e) {
            try { cnx.rollback(); } catch (SQLException ignore) { }
            throw new ErreurDepot(e);
        } finally {
            try { cnx.setAutoCommit(true); } catch (SQLException ignore) { }
        }
    }

    @Override public synchronized void fermer() {
        try { cnx.close(); } catch (SQLException ignore) { }
    }
}
