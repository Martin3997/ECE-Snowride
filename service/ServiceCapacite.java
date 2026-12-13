package snowride.service;

import java.util.ArrayList;
import java.util.List;
import snowride.algo.*;
import snowride.modele.charge.*;
import snowride.modele.domaine.*;

/** Façade du changement de besoin : saturation des remontées, goulots, comparaison de stratégies. */
public class ServiceCapacite {

    /** Affectation des demandes + flot maximum (source = origine des demandes, cibles = leurs destinations). */
    public RapportSaturation analyser(DomaineSkiable d, ScenarioDemande scenario, Situation situation) {
        RapportSaturation r = AffectationCharge.calculer(d, scenario, situation);
        if (!scenario.getDemandes().isEmpty()) {
            Point source = scenario.getDemandes().get(0).getOrigine();   // H37 : une seule origine
            List<Point> cibles = new ArrayList<>();
            for (Demande dem : scenario.getDemandes()) cibles.add(dem.getDestination());
            EdmondsKarp.Resultat ek = EdmondsKarp.calculer(d, situation, source, cibles);
            r.setFlux(ek.fluxMax, ek.coupe);
        }
        return r;
    }

    /** Applique une stratégie à une remontée et renvoie la nouvelle analyse (le domaine n'est pas modifié). */
    public RapportSaturation simulerStrategie(DomaineSkiable d, ScenarioDemande scenario, Remontee r, StrategieAmelioration s) {
        return analyser(d, scenario, s.appliquer(new Situation(), r));
    }
}
