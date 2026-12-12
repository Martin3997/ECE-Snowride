package snowride.modele.charge;

import snowride.modele.domaine.Point;

/** Flux de skieurs : "débit" skieurs par heure veulent aller de origine à destination. */
public class Demande {
    private final Point origine, destination;
    private final int debit;
    public Demande(Point origine, Point destination, int debit) { this.origine = origine; this.destination = destination; this.debit = debit; }
    public Point getOrigine() { return origine; }
    public Point getDestination() { return destination; }
    public int getDebit() { return debit; }
}
