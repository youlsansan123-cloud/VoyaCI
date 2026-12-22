package ci.esatic.agence.serveur;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Journal d'activité d'un serveur d'agence (console + abonnés, ex. moniteur graphique). */
public class Journal {
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final String agence;
    private final List<String> lignes = new CopyOnWriteArrayList<>();
    private final List<Consumer<String>> abonnes = new CopyOnWriteArrayList<>();
    private volatile boolean console = true;

    public Journal(String agence) { this.agence = agence; }

    public void setConsole(boolean c) { this.console = c; }

    public void info(String message) { ecrire("INFO ", message); }
    public void alerte(String message) { ecrire("ALERTE", message); }
    public void erreur(String message) { ecrire("ERREUR", message); }

    private void ecrire(String niveau, String message) {
        String ligne = "[" + LocalTime.now().format(HEURE) + "] [" + agence + "] " + niveau + " " + message;
        lignes.add(ligne);
        if (lignes.size() > 2000) lignes.remove(0);
        if (console) System.out.println(ligne);
        for (Consumer<String> a : abonnes) a.accept(ligne);
    }

    public void abonner(Consumer<String> c) { abonnes.add(c); }

    public List<String> dernieres(int n) {
        List<String> l = new ArrayList<>(lignes);
        return l.subList(Math.max(0, l.size() - n), l.size());
    }
}
