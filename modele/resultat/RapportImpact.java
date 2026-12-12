package snowride.modele.resultat;

import java.util.ArrayList;
import java.util.List;
import snowride.modele.domaine.Liaison;
import snowride.modele.domaine.Point;

/** Conséquences de la fermeture simulée d'une liaison. */
public class RapportImpact {
    private final Liaison fermee;
    private final List<Point> zonesInaccessibles = new ArrayList<>();   // plus atteignables depuis la référence
    private final List<Point> pointsPieges = new ArrayList<>();         // atteignables mais plus de retour possible
    // TODO : liaisons critiques (dont la fermeture isole une zone), voir livrable 3 § 6.

    public RapportImpact(Liaison fermee) { this.fermee = fermee; }
    public Liaison getFermee() { return fermee; }
    public List<Point> getZonesInaccessibles() { return zonesInaccessibles; }
    public List<Point> getPointsPieges() { return pointsPieges; }
    public boolean aucunImpact() { return zonesInaccessibles.isEmpty() && pointsPieges.isEmpty(); }
}
