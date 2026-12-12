package snowride.modele.charge;

import snowride.modele.domaine.Remontee;

/** Patron Stratégie : une façon d'améliorer la capacité d'une remontée (livrable 3 § 8). */
public interface StrategieAmelioration {
    String nom();
    Situation appliquer(Situation base, Remontee r);
}
