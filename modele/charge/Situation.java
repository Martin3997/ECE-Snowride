package snowride.modele.charge;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import snowride.modele.domaine.*;

/**
 * Hypothèses d'une simulation (liaisons fermées en plus, capacités modifiées) SANS toucher au domaine :
 * on peut ainsi comparer "avant / après" sans modifier la vraie station.
 */
public class Situation {
    private final Set<String> fermees = new HashSet<>();
    private final Map<String, Integer> capacites = new HashMap<>();

    public Situation copie() {
        Situation s = new Situation();
        s.fermees.addAll(fermees); s.capacites.putAll(capacites);
        return s;
    }
    public Situation avecFermee(String idLiaison) { Situation s = copie(); s.fermees.add(idLiaison); return s; }
    public Situation avecCapacite(String idRemontee, int cap) { Situation s = copie(); s.capacites.put(idRemontee, cap); return s; }

    public boolean ouverte(Liaison l) { return l.estOuverte() && !fermees.contains(l.getId()); }
    public int capacite(Liaison l) {
        Integer c = capacites.get(l.getId());
        return c != null ? c : l.capaciteHoraire();
    }
}
