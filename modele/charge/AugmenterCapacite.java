package snowride.modele.charge;

import snowride.modele.domaine.Remontee;

/** Augmentation de x % de la capacité (ex. plus de cabines). */
public class AugmenterCapacite implements StrategieAmelioration {
    private final int pourcent;
    public AugmenterCapacite(int pourcent) { this.pourcent = pourcent; }
    @Override public String nom() { return "Augmenter la capacité de " + pourcent + " %"; }
    @Override public Situation appliquer(Situation base, Remontee r) {
        return base.avecCapacite(r.getId(), (int) Math.round(base.capacite(r) * (1 + pourcent / 100.0)));
    }
}
