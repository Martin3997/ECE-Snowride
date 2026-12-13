package snowride.algo;

import java.util.*;
import java.util.function.Predicate;
import snowride.modele.domaine.*;

/** Parcours en largeur : ensemble des points atteignables (descendants) ou qui atteignent (ascendants). */
public class Bfs {
    public static Set<Point> descendants(Point depart, Predicate<Liaison> filtre) { return parcourir(depart, filtre, true); }
    public static Set<Point> ascendants(Point depart, Predicate<Liaison> filtre) { return parcourir(depart, filtre, false); }

    private static Set<Point> parcourir(Point depart, Predicate<Liaison> filtre, boolean avant) {
        Set<Point> vus = new LinkedHashSet<>();
        Deque<Point> file = new ArrayDeque<>();
        vus.add(depart); file.add(depart);
        while (!file.isEmpty()) {
            Point u = file.poll();
            for (Liaison l : avant ? u.getSortantes() : u.getEntrantes()) {
                if (!filtre.test(l)) continue;
                Point v = avant ? l.getDestination() : l.getOrigine();
                if (vus.add(v)) file.add(v);
            }
        }
        return vus;
    }
}
