package snowride.modele.domaine;

/** Arc de montée : porte un temps d'attente moyen et une capacité (nouvelle demande du client). */
public class Remontee extends Liaison {
    private final TypeRemontee type;
    private final int attente;      // minutes
    private final int capacite;     // skieurs par heure

    public Remontee(String id, String nom, Point o, Point d, TypeRemontee type, int longueur, int denivele,
                    int duree, int attente, int capacite) {
        super(id, nom, o, d, longueur, denivele, duree);
        this.type = type; this.attente = attente; this.capacite = capacite;
    }
    public TypeRemontee getType() { return type; }
    public int getTempsAttenteMoyen() { return attente; }
    public int getCapacite() { return capacite; }
    @Override public boolean estRemontee() { return true; }
    @Override public int capaciteHoraire() { return capacite; }

    @Override public double cout(Critere c) {
        switch (c) {
            case LONGUEUR: return getLongueur();
            case DENIVELE: return Math.abs(getDenivele());
            case NB_REMONTEES: return 1;
            default: return getDuree() + attente;       // durée = trajet + attente
        }
    }
}
