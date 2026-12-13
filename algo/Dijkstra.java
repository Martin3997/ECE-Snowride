package snowride.algo;

import java.util.*;
import java.util.function.Predicate;
import snowride.modele.domaine.*;
import snowride.modele.resultat.Itineraire;

/**
 * Plus courts chemins depuis un point (tas binaire : O((n+m) log n)).
 * On mémorise l'ARC utilisé pour atteindre chaque point (et non le prédécesseur) :
 * ainsi deux pistes parallèles entre les mêmes points restent distinguées (multigraphe).
 */
public class Dijkstra {

    public static class Resultat {
        private final Point source;
        private final double[] dist;
        private final Liaison[] arcPrec;
        Resultat(Point source, double[] dist, Liaison[] arcPrec) { this.source = source; this.dist = dist; this.arcPrec = arcPrec; }

        public double distance(Point p) { return dist[p.getIndice()]; }
        public boolean atteignable(Point p) { return dist[p.getIndice()] < Double.POSITIVE_INFINITY; }

        /** Reconstruit le chemin en remontant les arcs ; null si le point n'est pas atteignable. */
        public Itineraire itineraireVers(Point p) {
            if (!atteignable(p)) return null;
            LinkedList<Liaison> chemin = new LinkedList<>();
            Point courant = p;
            while (courant != source) {
                Liaison l = arcPrec[courant.getIndice()];
                chemin.addFirst(l);
                courant = l.getOrigine();
            }
            return new Itineraire(source, p, chemin, distance(p));
        }
    }

    public static Resultat depuis(DomaineSkiable d, Point source, Critere critere, Predicate<Liaison> filtre) {
        return calculer(d, source, critere, filtre, false);
    }

    /**
     * Distance de chaque point VERS la cible (Dijkstra sur les listes entrantes). Sert de borne de retour
     * pour l'élagage du parcours de glisse. Le résultat n'est utilisable que pour distance()/atteignable().
     */
    public static Resultat verscible(DomaineSkiable d, Point cible, Critere critere, Predicate<Liaison> filtre) {
        return calculer(d, cible, critere, filtre, true);
    }

    private static Resultat calculer(DomaineSkiable d, Point source, Critere critere, Predicate<Liaison> filtre, boolean inverse) {
        int n = d.getPoints().size();
        double[] dist = new double[n];
        Liaison[] arcPrec = new Liaison[n];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        dist[source.getIndice()] = 0;

        PriorityQueue<double[]> tas = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        tas.add(new double[]{0, source.getIndice()});
        while (!tas.isEmpty()) {
            double[] e = tas.poll();
            int u = (int) e[1];
            if (e[0] > dist[u]) continue;                       // entrée périmée
            Point pu = d.getPoints().get(u);
            for (Liaison l : inverse ? pu.getEntrantes() : pu.getSortantes()) {
                if (!filtre.test(l)) continue;
                int v = (inverse ? l.getOrigine() : l.getDestination()).getIndice();
                double nd = dist[u] + l.cout(critere);
                if (nd < dist[v]) { dist[v] = nd; arcPrec[v] = l; tas.add(new double[]{nd, v}); }
            }
        }
        return new Resultat(source, dist, arcPrec);
    }
}
