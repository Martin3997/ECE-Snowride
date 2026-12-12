package snowride.modele.domaine;

/** Arc de descente. */
public class Piste extends Liaison {
    private final Niveau niveau;
    private final TypePiste type;

    public Piste(String id, String nom, Point o, Point d, Niveau niveau, TypePiste type, int longueur, int denivele, int duree) {
        super(id, nom, o, d, longueur, denivele, duree);
        this.niveau = niveau; this.type = type;
    }
    public Niveau getNiveau() { return niveau; }
    public TypePiste getType() { return type; }
    @Override public boolean estRemontee() { return false; }
    @Override public int capaciteHoraire() { return INFINI; }

    @Override public double cout(Critere c) {
        switch (c) {
            case LONGUEUR: return getLongueur();
            case DENIVELE: return Math.abs(getDenivele());
            case NB_REMONTEES: return 0;
            default: return getDuree();
        }
    }
}
