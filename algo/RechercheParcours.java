package snowride.algo;

import java.util.*;
import java.util.function.Predicate;
import snowride.modele.domaine.*;
import snowride.modele.recherche.*;
import snowride.modele.resultat.*;

/**
 * Parcours de glisse : DFS avec retour arrière (livrable 3, 6.5).
 * Chemin sans liaison répétée (H11), au moins une descente (H33), éventuellement fermé (retour au départ).
 * Trois bornes : durée maximale, borne de retour (Dijkstra sur les entrantes) et budget de nœuds (H46).
 */
public class RechercheParcours {
    private final Point depart;
    private final ParametresParcours param;
    private final Predicate<Liaison> filtre;
    private final double dureeMax;
    private final double[] retour;                        // durée minimale pour revenir au départ, depuis chaque point
    private final boolean[] utilisee;
    private final List<Liaison> chemin = new ArrayList<>();
    private final List<Itineraire> retenus = new ArrayList<>();
    private int noeuds = 0, nbTrouves = 0;
    private boolean tronque = false;

    private RechercheParcours(DomaineSkiable d, Point depart, ParametresParcours param, Predicate<Liaison> filtre) {
        this.depart = depart; this.param = param; this.filtre = filtre;
        this.dureeMax = param.getDureeMax() > 0 ? param.getDureeMax() : Double.POSITIVE_INFINITY;
        this.utilisee = new boolean[d.getLiaisons().size()];
        this.retour = new double[d.getPoints().size()];
        if (param.estBoucle()) {
            Dijkstra.Resultat r = Dijkstra.verscible(d, depart, Critere.DUREE, filtre);
            for (Point p : d.getPoints()) retour[p.getIndice()] = r.distance(p);        // infini si le retour est impossible
        }                                                                              // sinon 0 : aucun élagage de retour
    }

    public static ResultatParcours chercher(DomaineSkiable d, Point depart, ParametresParcours param, Preferences prefs) {
        return chercher(d, depart, param, prefs.filtre());
    }

    public static ResultatParcours chercher(DomaineSkiable d, Point depart, ParametresParcours param, Predicate<Liaison> filtre) {
        RechercheParcours r = new RechercheParcours(d, depart, param, filtre);
        r.explorer(depart, 0, 0);
        return new ResultatParcours(r.retenus, r.nbTrouves, r.noeuds, r.tronque);
    }

    private void explorer(Point u, double duree, int nbDescentes) {
        if (++noeuds > param.getMaxNoeuds()) { tronque = true; return; }
        if (!chemin.isEmpty() && nbDescentes >= param.getNbDescentesMin() && (!param.estBoucle() || u == depart)) retenir(u, duree);

        for (Liaison l : u.getSortantes()) {
            if (tronque) return;
            if (!filtre.test(l) || utilisee[l.getIndice()]) continue;
            double d2 = duree + l.cout(Critere.DUREE);
            if (d2 + retour[l.getDestination().getIndice()] > dureeMax) continue;      // élagage (aussi si le retour est impossible)
            utilisee[l.getIndice()] = true; chemin.add(l);
            explorer(l.getDestination(), d2, nbDescentes + (l.estRemontee() ? 0 : 1));
            chemin.remove(chemin.size() - 1); utilisee[l.getIndice()] = false;
        }
    }

    /** Garde les K meilleurs : plus de descentes d'abord, puis durée croissante. */
    private void retenir(Point fin, double duree) {
        nbTrouves++;
        retenus.add(new Itineraire(depart, fin, chemin, duree));
        retenus.sort(Comparator.comparingInt(Itineraire::nbDescentes).reversed().thenComparingDouble(Itineraire::getCout));
        if (retenus.size() > param.getNbSolutions()) retenus.remove(retenus.size() - 1);
    }
}
