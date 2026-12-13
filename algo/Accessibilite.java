package snowride.algo;

import java.util.*;
import java.util.function.Predicate;
import snowride.modele.domaine.*;
import snowride.modele.resultat.RapportImpact;

/** Accessibilité : impact d'une fermeture, liaisons critiques, composantes faiblement connexes (BFS). */
public class Accessibilite {

    /** Impact de la fermeture (simulée) d'une liaison, par comparaison avant / après. */
    public static RapportImpact impactFermeture(DomaineSkiable d, Point reference, Liaison fermee) {
        return impactFermeture(d, reference, Collections.singleton(fermee));
    }

    /**
     * Impact de la fermeture simulée de plusieurs liaisons (le domaine n'est pas modifié, H32).
     * Inaccessible : atteignable avant, plus après. Piégé : on peut y aller mais plus en revenir (nouveau cas).
     */
    public static RapportImpact impactFermeture(DomaineSkiable d, Point reference, Collection<Liaison> fermees) {
        Predicate<Liaison> avant = Liaison::estOuverte;
        Predicate<Liaison> apres = l -> l.estOuverte() && !fermees.contains(l);

        Set<Point> descAvant = Bfs.descendants(reference, avant), descApres = Bfs.descendants(reference, apres);
        Set<Point> ascAvant = Bfs.ascendants(reference, avant), ascApres = Bfs.ascendants(reference, apres);

        RapportImpact r = new RapportImpact(fermees.iterator().next());
        for (Point p : d.getPoints()) {
            if (descAvant.contains(p) && !descApres.contains(p)) r.getZonesInaccessibles().add(p);
            boolean piegeAvant = descAvant.contains(p) && !ascAvant.contains(p);
            boolean piegeApres = descApres.contains(p) && !ascApres.contains(p);
            if (piegeApres && !piegeAvant) r.getPointsPieges().add(p);
        }
        return r;
    }

    /**
     * Liaisons ouvertes dont la fermeture réduit Desc(ref) ou Asc(ref) (livrable 3, 6.4).
     * Deux BFS par liaison : O(m (n + m)).
     */
    public static List<Liaison> liaisonsCritiques(DomaineSkiable d, Point reference) {
        List<Liaison> res = new ArrayList<>();
        for (Liaison l : d.getLiaisons()) {
            if (!l.estOuverte()) continue;
            if (!impactFermeture(d, reference, l).aucunImpact()) res.add(l);
        }
        return res;
    }

    /** Composantes faiblement connexes : BFS en ignorant le sens des arcs. Chaque composante est triée par indice. */
    public static List<List<Point>> composantesFaibles(DomaineSkiable d, Predicate<Liaison> filtre) {
        boolean[] vu = new boolean[d.getPoints().size()];
        List<List<Point>> res = new ArrayList<>();
        for (Point depart : d.getPoints()) {
            if (vu[depart.getIndice()]) continue;
            List<Point> comp = new ArrayList<>();
            Deque<Point> file = new ArrayDeque<>();
            vu[depart.getIndice()] = true; file.add(depart);
            while (!file.isEmpty()) {
                Point u = file.poll();
                comp.add(u);
                for (Liaison l : u.getSortantes()) if (filtre.test(l) && !vu[l.getDestination().getIndice()]) { vu[l.getDestination().getIndice()] = true; file.add(l.getDestination()); }
                for (Liaison l : u.getEntrantes()) if (filtre.test(l) && !vu[l.getOrigine().getIndice()]) { vu[l.getOrigine().getIndice()] = true; file.add(l.getOrigine()); }
            }
            comp.sort(Comparator.comparingInt(Point::getIndice));
            res.add(comp);
        }
        return res;
    }
}
