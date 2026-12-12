package snowride.donnees;

import java.util.*;
import snowride.algo.Accessibilite;
import snowride.modele.domaine.*;
import snowride.modele.resultat.RapportValidation;

/** Contrôles sur le graphe entier : V6 (erreur), V8, V9, V11 (avertissements). Les autres sont faits à la lecture. */
public class ValidateurDomaine {

    public void valider(DomaineSkiable d, RapportValidation r) {
        for (Liaison l : d.getLiaisons()) {
            int depart = l.getOrigine().getAltitude(), arrivee = l.getDestination().getAltitude();
            int ecart = arrivee - depart;
            if (!l.estRemontee() && ecart > 0)                                                            // V6
                r.erreur(l.getId() + " : la piste arrive plus haut qu'elle ne part (" + depart + " m -> " + arrivee + " m)");
            if (l.estRemontee() && ecart < 0)
                r.erreur(l.getId() + " : la remontée descend (" + depart + " m -> " + arrivee + " m)");
            if (ecart == 0) r.avertissement(l.getId() + " : altitudes égales aux deux extrémités (" + depart + " m)");   // V8
            else if (Math.abs(l.getDenivele() - ecart) > 0.10 * Math.abs(ecart))                          // V9
                r.avertissement(l.getId() + " : dénivelé " + l.getDenivele() + " m différent de l'écart d'altitudes " + ecart + " m (plus de 10 %)");
        }

        if (!r.estValide()) return;          // domaine déjà refusé : les avertissements seraient trompeurs (données incomplètes)

        boolean base = false;                                                                              // V11
        for (Point p : d.getPoints()) {
            base |= p.estBasDeStation();
            if (p.getSortantes().isEmpty() && p.getEntrantes().isEmpty()) r.avertissement(p.getId() + " : point isolé (aucune liaison)");
            else if (!p.estBasDeStation() && voisins(p).size() == 1) r.avertissement(p.getId() + " : point pendant (relié à un seul autre point)");
        }
        if (!d.getPoints().isEmpty() && !base) r.avertissement("aucun bas de station défini");
        int nb = Accessibilite.composantesFaibles(d, l -> true).size();
        if (nb > 1) r.avertissement("le domaine comporte " + nb + " composantes faiblement connexes");
    }

    private Set<Point> voisins(Point p) {
        Set<Point> v = new HashSet<>();
        for (Liaison l : p.getSortantes()) v.add(l.getDestination());
        for (Liaison l : p.getEntrantes()) v.add(l.getOrigine());
        v.remove(p);
        return v;
    }
}
Code test
