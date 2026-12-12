package snowride.modele.charge;

import snowride.modele.domaine.Remontee;

/** Ajout d'une seconde remontée identique en parallèle : capacité x 2. */
public class DoublerRemontee implements StrategieAmelioration {
    @Override public String nom() { return "Doubler la remontée"; }
    @Override public Situation appliquer(Situation base, Remontee r) { return base.avecCapacite(r.getId(), base.capacite(r) * 2); }
}
