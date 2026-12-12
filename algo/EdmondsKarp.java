package snowride.algo;

import java.util.*;
import snowride.modele.charge.Situation;
import snowride.modele.domaine.*;

/**
 * Flot maximum (Edmonds-Karp : Ford-Fulkerson avec BFS) et coupe minimale.
 * Un puits fictif est relié aux points cibles par des arcs de capacité infinie.
 * Le flot max = nombre maximal de skieurs/heure que le réseau peut acheminer ; la coupe = les goulots.
 */
public class EdmondsKarp {

    public static class Resultat {
        public final int fluxMax;
        public final List<Liaison> coupe;
        Resultat(int f, List<Liaison> c) { fluxMax = f; coupe = c; }
    }

    private final List<int[]> aretes = new ArrayList<>();      // {de, vers, capacité résiduelle}
    private final List<Liaison> liaisonDe = new ArrayList<>();  // liaison correspondant à l'arête (null si fictive)
    private final List<List<Integer>> adj = new ArrayList<>();

    private void ajouter(int u, int v, int cap, Liaison l) {
        adj.get(u).add(aretes.size()); aretes.add(new int[]{u, v, cap}); liaisonDe.add(l);
        adj.get(v).add(aretes.size()); aretes.add(new int[]{v, u, 0});  liaisonDe.add(null);
    }

    public static Resultat calculer(DomaineSkiable d, Situation s, Point source, Collection<Point> cibles) {
        EdmondsKarp ek = new EdmondsKarp();
        return ek.executer(d, s, source, cibles);
    }

    private Resultat executer(DomaineSkiable d, Situation s, Point source, Collection<Point> cibles) {
        int n = d.getPoints().size() + 1, puits = n - 1;
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
        for (Liaison l : d.getLiaisons())
            if (s.ouverte(l)) ajouter(l.getOrigine().getIndice(), l.getDestination().getIndice(), s.capacite(l), l);
        for (Point c : cibles) ajouter(c.getIndice(), puits, Liaison.INFINI, null);

        int flux = 0, src = source.getIndice();
        while (true) {
            int[] arcVers = new int[n];
            Arrays.fill(arcVers, -1);
            boolean[] vu = new boolean[n];
            Deque<Integer> file = new ArrayDeque<>();
            vu[src] = true; file.add(src);
            while (!file.isEmpty() && !vu[puits]) {
                int u = file.poll();
                for (int e : adj.get(u)) {
                    int v = aretes.get(e)[1];
                    if (!vu[v] && aretes.get(e)[2] > 0) { vu[v] = true; arcVers[v] = e; file.add(v); }
                }
            }
            if (!vu[puits]) {                                    // plus de chemin : vu[] = côté source de la coupe
                List<Liaison> coupe = new ArrayList<>();
                for (int e = 0; e < aretes.size(); e += 2) {
                    int[] a = aretes.get(e);
                    if (liaisonDe.get(e) != null && vu[a[0]] && !vu[a[1]]) coupe.add(liaisonDe.get(e));
                }
                return new Resultat(flux, coupe);
            }
            int delta = Integer.MAX_VALUE;                      // goulot du chemin trouvé
            for (int v = puits; v != src; v = aretes.get(arcVers[v])[0]) delta = Math.min(delta, aretes.get(arcVers[v])[2]);
            for (int v = puits; v != src; v = aretes.get(arcVers[v])[0]) {
                aretes.get(arcVers[v])[2] -= delta;
                aretes.get(arcVers[v] ^ 1)[2] += delta;
            }
            flux += delta;
        }
    }
}
