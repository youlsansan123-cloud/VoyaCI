package ci.esatic.agence.commun;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Résultat de l'algorithme d'optimisation des plans de vol (N vols, P pilotes). */
public class ResultatPlanning implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Affectation d'un équipage (commandant + copilote) à un vol. */
    public static class Affectation implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String codeVol;
        private final String trajet;
        private final String typeAvion;
        private final LocalDateTime debutService;
        private final LocalDateTime finService;
        private final String commandant;
        private final String copilote;

        public Affectation(String codeVol, String trajet, String typeAvion,
                           LocalDateTime debutService, LocalDateTime finService,
                           String commandant, String copilote) {
            this.codeVol = codeVol;
            this.trajet = trajet;
            this.typeAvion = typeAvion;
            this.debutService = debutService;
            this.finService = finService;
            this.commandant = commandant;
            this.copilote = copilote;
        }

        public String getCodeVol() { return codeVol; }
        public String getTrajet() { return trajet; }
        public String getTypeAvion() { return typeAvion; }
        public LocalDateTime getDebutService() { return debutService; }
        public LocalDateTime getFinService() { return finService; }
        public String getCommandant() { return commandant; }
        public String getCopilote() { return copilote; }
    }

    private final List<Affectation> affectations = new ArrayList<>();
    private final List<String> volsNonCouverts = new ArrayList<>();
    private final Map<String, Double> heuresParPilote = new LinkedHashMap<>();
    private final Map<String, String> nomsPilotes = new LinkedHashMap<>();
    private final List<String> journal = new ArrayList<>();
    private final List<String> agencesConsultees = new ArrayList<>();
    private double ecartTypeHeures;
    private long dureeCalculMs;
    private long noeudsExplores;
    private int indisponibilitesPrises;

    public List<Affectation> getAffectations() { return affectations; }
    public List<String> getVolsNonCouverts() { return volsNonCouverts; }
    public Map<String, Double> getHeuresParPilote() { return heuresParPilote; }
    public Map<String, String> getNomsPilotes() { return nomsPilotes; }
    public List<String> getJournal() { return journal; }
    public List<String> getAgencesConsultees() { return agencesConsultees; }
    public double getEcartTypeHeures() { return ecartTypeHeures; }
    public void setEcartTypeHeures(double e) { this.ecartTypeHeures = e; }
    public long getDureeCalculMs() { return dureeCalculMs; }
    public void setDureeCalculMs(long d) { this.dureeCalculMs = d; }
    public long getNoeudsExplores() { return noeudsExplores; }
    public void setNoeudsExplores(long n) { this.noeudsExplores = n; }
    public int getIndisponibilitesPrises() { return indisponibilitesPrises; }
    public void setIndisponibilitesPrises(int n) { this.indisponibilitesPrises = n; }
}
