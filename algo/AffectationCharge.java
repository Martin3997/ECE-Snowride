package snowride.algo;

import java.util.*;
import snowride.modele.charge.*;
import snowride.modele.domaine.*;
import snowride.modele.resultat.Itineraire;

/**
 * Affectation "tout ou rien" (H38) : chaque demande suit son plus court chemin (en durée),
 * sa charge s'ajoute à chaque remontée traversée. Limite connue : les skieurs ne contournent pas les files.
 */
public class AffectationCharge {

    public static RapportSaturation calculer(DomaineSkiable d, ScenarioDemande scenario, Situation situation) {
        Map<Remontee, Double> charges = new LinkedHashMap<>();
        for (Remontee r : d.remontees()) charges.put(r, 0.0);
        RapportSaturation rapport = new RapportSaturation();

        for (Demande dem : scenario.getDemandes()) {
            Dijkstra.Resultat res = Dijkstra.depuis(d, dem.getOrigine(), Critere.DUREE, situation::ouverte);
            Itineraire it = res.itineraireVers(dem.getDestination());
            if (it == null) { rapport.getNonServies().add(dem); continue; }
            for (Liaison l : it.getLiaisons())
                if (l instanceof Remontee) charges.merge((Remontee) l, (double) dem.getDebit(), Double::sum);
        }
        for (Map.Entry<Remontee, Double> e : charges.entrySet())
            rapport.getIndicateurs().add(new IndicateurRemontee(e.getKey(), e.getValue(), situation.capacite(e.getKey())));
        return rapport;
    }
}
