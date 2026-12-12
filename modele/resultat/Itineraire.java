package snowride.modele.resultat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import snowride.modele.domaine.*;

/** Chemin trouvé entre deux points : suite de liaisons et totaux. */
public class Itineraire {
    private final Point origine, destination;
    private final List<Liaison> liaisons;
    private final double cout;

    public Itineraire(Point origine, Point destination, List<Liaison> liaisons, double cout) {
        this.origine = origine; this.destination = destination;
        this.liaisons = new ArrayList<>(liaisons); this.cout = cout;
    }
    public Point getOrigine() { return origine; }
    public Point getDestination() { return destination; }
    public List<Liaison> getLiaisons() { return Collections.unmodifiableList(liaisons); }
    public double getCout() { return cout; }

    public double dureeTotale() { double t = 0; for (Liaison l : liaisons) t += l.cout(Critere.DUREE); return t; }
    public int longueurTotale() { int t = 0; for (Liaison l : liaisons) t += l.getLongueur(); return t; }
    public int nbDescentes() { int n = 0; for (Liaison l : liaisons) if (!l.estRemontee()) n++; return n; }
    public int nbRemontees() { int n = 0; for (Liaison l : liaisons) if (l.estRemontee()) n++; return n; }
}
