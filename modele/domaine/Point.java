package snowride.modele.domaine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Sommet du graphe. Porte ses listes de liaisons sortantes et entrantes (liste d'adjacence). */
public class Point {
    private final String id, nom;
    private final int altitude;
    private final boolean basDeStation;
    private int indice;                                   // indice interne (tableaux des algorithmes)
    private final List<Liaison> sortantes = new ArrayList<>();
    private final List<Liaison> entrantes = new ArrayList<>();

    public Point(String id, String nom, int altitude, boolean basDeStation) {
        this.id = id; this.nom = nom; this.altitude = altitude; this.basDeStation = basDeStation;
    }
    void setIndice(int i) { indice = i; }
    void ajouterSortante(Liaison l) { sortantes.add(l); }
    void ajouterEntrante(Liaison l) { entrantes.add(l); }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public int getAltitude() { return altitude; }
    public boolean estBasDeStation() { return basDeStation; }
    public int getIndice() { return indice; }
    public List<Liaison> getSortantes() { return Collections.unmodifiableList(sortantes); }
    public List<Liaison> getEntrantes() { return Collections.unmodifiableList(entrantes); }
    @Override public String toString() { return id + " (" + nom + ")"; }
}
