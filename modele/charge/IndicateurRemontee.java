package snowride.modele.charge;

import snowride.modele.domaine.Remontee;

/** Indicateur de saturation d'une remontée pour un scénario donné. */
public class IndicateurRemontee {
    public enum Statut { FLUIDE, TENDUE, SATUREE }

    private final Remontee remontee;
    private final double charge;
    private final int capacite;

    public IndicateurRemontee(Remontee remontee, double charge, int capacite) {
        this.remontee = remontee; this.charge = charge; this.capacite = capacite;
    }
    public Remontee getRemontee() { return remontee; }
    public double getCharge() { return charge; }
    public int getCapacite() { return capacite; }
    public double getTaux() { return charge / capacite; }

    /** Seuils H39 : fluide < 80 %, tendue 80-100 %, saturée > 100 %. */
    public Statut getStatut() {
        double t = getTaux();
        if (t < 0.8) return Statut.FLUIDE;
        return t <= 1.0 ? Statut.TENDUE : Statut.SATUREE;
    }
    /** Attente supplémentaire estimée (H40) : (taux - 1) x 60 min si saturée. */
    public double getAttenteSupplementaire() { return getTaux() > 1.0 ? (getTaux() - 1.0) * 60.0 : 0.0; }
}
