package ci.esatic.agence.serveur;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.ConfigurationCabine;
import ci.esatic.agence.commun.Indisponibilite;
import ci.esatic.agence.commun.OccupationSiege;
import ci.esatic.agence.commun.Pilote;
import ci.esatic.agence.commun.PlanDeVol;
import ci.esatic.agence.commun.PlanDeVol.PointRoute;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.ResultatPlanning;
import ci.esatic.agence.commun.ResultatPlanning.Affectation;
import ci.esatic.agence.commun.ResultatRecherche;
import ci.esatic.agence.commun.ResultatRecherche.TableauDeBord;
import ci.esatic.agence.commun.Utilisateur;
import ci.esatic.agence.commun.Vol;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sérialiseur et parseur JSON minimaliste sans dépendance externe pour la passerelle HTTP.
 */
public final class Json {
    private Json() {}

    public static String ecrire(Object o) {
        StringBuilder sb = new StringBuilder();
        ecrire(o, sb);
        return sb.toString();
    }

    private static void ecrire(Object o, StringBuilder sb) {
        if (o == null) { sb.append("null"); return; }
        if (o instanceof Boolean || o instanceof Integer || o instanceof Long) { sb.append(o); return; }
        if (o instanceof Double) {
            double d = (Double) o;
            sb.append(Double.isFinite(d) ? d : "0");
            return;
        }
        if (o instanceof Number) { sb.append(o); return; }
        if (o instanceof String) { chaine((String) o, sb); return; }
        if (o instanceof Enum<?>) { chaine(((Enum<?>) o).name(), sb); return; }
        if (o instanceof LocalDate || o instanceof LocalDateTime) { chaine(o.toString(), sb); return; }
        if (o instanceof Collection<?>) {
            sb.append('[');
            boolean premier = true;
            for (Object x : (Collection<?>) o) {
                if (!premier) sb.append(',');
                premier = false;
                ecrire(x, sb);
            }
            sb.append(']');
            return;
        }
        if (o instanceof Map<?, ?>) {
            sb.append('{');
            boolean premier = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                if (!premier) sb.append(',');
                premier = false;
                chaine(String.valueOf(e.getKey()), sb);
                sb.append(':');
                ecrire(e.getValue(), sb);
            }
            sb.append('}');
            return;
        }
        ecrire(versMap(o), sb);
    }

    private static Map<String, Object> versMap(Object o) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (o instanceof AgenceInfo) {
            AgenceInfo a = (AgenceInfo) o;
            m.put("id", a.getId());
            m.put("nom", a.getNom());
            m.put("hote", a.getHote());
            m.put("port", a.getPort());
            m.put("enLigne", a.isEnLigne());
            m.put("latenceMs", a.getLatenceMs());
            m.put("nbReservations", a.getNbReservations());
            m.put("derniereVerification", a.getDerniereVerification());
        } else if (o instanceof Utilisateur) {
            Utilisateur u = (Utilisateur) o;
            m.put("login", u.getLogin());
            m.put("nomComplet", u.getNomComplet());
            m.put("role", u.getRole().name());
            m.put("roleLibelle", u.getRole().getLibelle());
            m.put("agence", u.getAgence());
            m.put("matriculePilote", u.getMatriculePilote());
            m.put("email", u.getEmail());
        } else if (o instanceof Vol) {
            Vol v = (Vol) o;
            m.put("code", v.getCode());
            m.put("origine", v.getOrigine());
            m.put("destination", v.getDestination());
            m.put("libelleTrajet", v.libelleTrajet());
            m.put("depart", v.getDepart());
            m.put("arrivee", v.getArrivee());
            m.put("dureeMinutes", v.dureeMinutes());
            m.put("typeAvion", v.getTypeAvion());
            m.put("prixEco", v.getPrixEco());
            m.put("prixAffaires", v.getPrixAffaires());
            m.put("statut", v.getStatut());
            m.put("placesTotales", v.getPlacesTotales());
            m.put("placesOccupees", v.getPlacesOccupees());
        } else if (o instanceof ConfigurationCabine) {
            ConfigurationCabine c = (ConfigurationCabine) o;
            m.put("typeAvion", c.getTypeAvion());
            m.put("rangsAffaires", c.getRangsAffaires());
            m.put("rangsEco", c.getRangsEco());
            m.put("totalRangs", c.totalRangs());
            m.put("dispositionAffaires", c.getDispositionAffaires());
            m.put("dispositionEco", c.getDispositionEco());
            m.put("nombreSieges", c.nombreSieges());
            m.put("vitesseCroisiereKmh", c.getVitesseCroisiereKmh());
            m.put("consommationKgH", c.getConsommationKgH());
        } else if (o instanceof OccupationSiege) {
            OccupationSiege s = (OccupationSiege) o;
            m.put("siege", s.getSiege());
            m.put("etat", s.getEtat().name());
            m.put("agenceProprietaire", s.getAgenceProprietaire());
            m.put("classe", s.getClasse());
            m.put("reserveParMoi", s.isReserveParMoi());
        } else if (o instanceof Reservation) {
            Reservation r = (Reservation) o;
            m.put("id", r.getId());
            m.put("codeVol", r.getCodeVol());
            m.put("siege", r.getSiege());
            m.put("nom", r.getNom());
            m.put("prenom", r.getPrenom());
            m.put("nomPassager", r.nomPassager());
            m.put("passeport", r.getPasseport());
            m.put("nationalite", r.getNationalite());
            m.put("email", r.getEmail());
            m.put("telephone", r.getTelephone());
            m.put("classe", r.getClasse());
            m.put("prix", r.getPrix());
            m.put("dateCreation", r.getDateCreation());
            m.put("dateModification", r.getDateModification());
            m.put("agence", r.getAgence());
            m.put("creePar", r.getCreePar());
            m.put("statut", r.getStatut());
        } else if (o instanceof ResultatRecherche) {
            ResultatRecherche r = (ResultatRecherche) o;
            m.put("trouve", r.trouve());
            m.put("siege", r.getSiege());
            m.put("agence", r.getAgence());
            m.put("classe", r.getClasse());
            m.put("prix", r.getPrix());
            m.put("trace", r.getTrace());
        } else if (o instanceof TableauDeBord) {
            TableauDeBord t = (TableauDeBord) o;
            m.put("nbVols", t.nbVols);
            m.put("nbReservationsLocales", t.nbReservationsLocales);
            m.put("nbReservationsReseau", t.nbReservationsReseau);
            m.put("placesTotales", t.placesTotales);
            m.put("placesOccupees", t.placesOccupees);
            m.put("chiffreAffairesLocal", t.chiffreAffairesLocal);
            m.put("agencesEnLigne", t.agencesEnLigne);
            m.put("agencesTotal", t.agencesTotal);
            m.put("plansAcceptes", t.plansAcceptes);
            m.put("plansTotal", t.plansTotal);
            m.put("tauxRemplissageParVol", t.tauxRemplissageParVol);
            m.put("dernieresOperations", t.dernieresOperations);
        } else if (o instanceof PlanDeVol) {
            PlanDeVol p = (PlanDeVol) o;
            m.put("codeVol", p.getCodeVol());
            m.put("commandant", p.getCommandant());
            m.put("copilote", p.getCopilote());
            m.put("route", p.getRoute());
            m.put("niveauVol", p.getNiveauVol());
            m.put("distanceKm", p.getDistanceKm());
            m.put("dureeMinutes", p.getDureeMinutes());
            m.put("carburantKg", p.getCarburantKg());
            m.put("statut", p.getStatut());
            m.put("remarques", p.getRemarques());
            m.put("dateMaj", p.getDateMaj());
        } else if (o instanceof PointRoute) {
            PointRoute pt = (PointRoute) o;
            m.put("nom", pt.getNom());
            m.put("latitude", pt.getLatitude());
            m.put("longitude", pt.getLongitude());
            m.put("aeroport", pt.isAeroport());
        } else if (o instanceof Pilote) {
            Pilote p = (Pilote) o;
            m.put("matricule", p.getMatricule());
            m.put("nom", p.getNom());
            m.put("prenom", p.getPrenom());
            m.put("nomComplet", p.nomComplet());
            m.put("grade", p.getGrade());
            m.put("qualifications", p.getQualifications());
            m.put("heuresVolTotal", p.getHeuresVolTotal());
        } else if (o instanceof Indisponibilite) {
            Indisponibilite i = (Indisponibilite) o;
            m.put("id", i.getId());
            m.put("matricule", i.getMatricule());
            m.put("debut", i.getDebut());
            m.put("fin", i.getFin());
            m.put("motif", i.getMotif());
            m.put("agence", i.getAgence());
        } else if (o instanceof ResultatPlanning) {
            ResultatPlanning r = (ResultatPlanning) o;
            m.put("affectations", r.getAffectations());
            m.put("volsNonCouverts", r.getVolsNonCouverts());
            m.put("heuresParPilote", r.getHeuresParPilote());
            m.put("nomsPilotes", r.getNomsPilotes());
            m.put("journal", r.getJournal());
            m.put("agencesConsultees", r.getAgencesConsultees());
            m.put("ecartTypeHeures", r.getEcartTypeHeures());
            m.put("dureeCalculMs", r.getDureeCalculMs());
            m.put("noeudsExplores", r.getNoeudsExplores());
            m.put("indisponibilitesPrises", r.getIndisponibilitesPrises());
        } else if (o instanceof Affectation) {
            Affectation a = (Affectation) o;
            m.put("codeVol", a.getCodeVol());
            m.put("trajet", a.getTrajet());
            m.put("typeAvion", a.getTypeAvion());
            m.put("debutService", a.getDebutService());
            m.put("finService", a.getFinService());
            m.put("commandant", a.getCommandant());
            m.put("copilote", a.getCopilote());
        } else {
            m.put("valeur", o.toString());
        }
        return m;
    }

    private static void chaine(String s, StringBuilder sb) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        sb.append('"');
    }

    // ============================================================ Parseur JSON
    @SuppressWarnings("unchecked")
    public static Map<String, Object> lireObjet(String texte) {
        if (texte == null || texte.trim().isEmpty()) return new LinkedHashMap<>();
        Object val = new Parseur(texte).valeur();
        return val instanceof Map ? (Map<String, Object>) val : new LinkedHashMap<>();
    }

    private static final class Parseur {
        private final String s;
        private int pos;

        Parseur(String s) { this.s = s; }

        private void espaces() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        Object valeur() {
            espaces();
            if (pos >= s.length()) return null;
            char c = s.charAt(pos);
            if (c == '{') return objet();
            if (c == '[') return tableau();
            if (c == '"') return chaine();
            if (c == 't' && s.startsWith("true", pos)) { pos += 4; return Boolean.TRUE; }
            if (c == 'f' && s.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
            if (c == 'n' && s.startsWith("null", pos)) { pos += 4; return null; }
            return nombre();
        }

        private Map<String, Object> objet() {
            Map<String, Object> m = new LinkedHashMap<>();
            pos++; // {
            espaces();
            if (pos < s.length() && s.charAt(pos) == '}') { pos++; return m; }
            while (pos < s.length()) {
                espaces();
                String cle = chaine();
                espaces();
                if (pos < s.length() && s.charAt(pos) == ':') pos++;
                m.put(cle, valeur());
                espaces();
                if (pos < s.length() && s.charAt(pos) == ',') { pos++; continue; }
                if (pos < s.length() && s.charAt(pos) == '}') { pos++; break; }
                break;
            }
            return m;
        }

        private List<Object> tableau() {
            List<Object> l = new ArrayList<>();
            pos++; // [
            espaces();
            if (pos < s.length() && s.charAt(pos) == ']') { pos++; return l; }
            while (pos < s.length()) {
                l.add(valeur());
                espaces();
                if (pos < s.length() && s.charAt(pos) == ',') { pos++; continue; }
                if (pos < s.length() && s.charAt(pos) == ']') { pos++; break; }
                break;
            }
            return l;
        }

        private String chaine() {
            StringBuilder sb = new StringBuilder();
            pos++; // "
            while (pos < s.length()) {
                char c = s.charAt(pos++);
                if (c == '"') return sb.toString();
                if (c == '\\' && pos < s.length()) {
                    char e = s.charAt(pos++);
                    switch (e) {
                        case '"': case '\\': case '/': sb.append(e); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            if (pos + 4 <= s.length()) {
                                sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                                pos += 4;
                            }
                            break;
                        default: sb.append(e);
                    }
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }

        private Number nombre() {
            int debut = pos;
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if ((c >= '0' && c <= '9') || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') pos++;
                else break;
            }
            String txt = s.substring(debut, pos);
            if (txt.isEmpty()) return 0;
            if (txt.contains(".") || txt.contains("e") || txt.contains("E")) return Double.parseDouble(txt);
            try { return Integer.parseInt(txt); } catch (NumberFormatException e) { return Long.parseLong(txt); }
        }
    }
}
