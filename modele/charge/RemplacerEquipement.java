package snowride.modele.charge;

import snowride.modele.domaine.Remontee;

/** Remplacement par un équipement de capacité donnée (ex. télésiège -> télécabine). */
public class RemplacerEquipement implements StrategieAmelioration {
    private final int nouvelleCapacite;
    public RemplacerEquipement(int nouvelleCapacite) { this.nouvelleCapacite = nouvelleCapacite; }
    @Override public String nom() { return "Remplacer l'équipement (" + nouvelleCapacite + " skieurs/h)"; }
    @Override public Situation appliquer(Situation base, Remontee r) { return base.avecCapacite(r.getId(), nouvelleCapacite); }
}
