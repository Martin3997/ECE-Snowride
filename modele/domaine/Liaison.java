package snowride.modele.domaine;

/** Arc orienté valué du graphe (classe abstraite : Piste ou Remontee). Les algorithmes ne dépendent que d'elle. */
public abstract class Liaison {
    /** Capacité des liaisons sans limite (pistes, H36). */
    public static final int INFINI = 1_000_000;

    private final String id, nom;
    private final Point origine, destination;
    private final int longueur, denivele, duree;          // mètres, mètres, minutes
    private boolean ouverte = true;
    private String motifFermeture = "";
    private int indice;

    protected Liaison(String id, String nom, Point origine, Point destination, int longueur, int denivele, int duree) {
        this.id = id; this.nom = nom; this.origine = origine; this.destination = destination;
        this.longueur = longueur; this.denivele = denivele; this.duree = duree;
    }
    void setIndice(int i) { indice = i; }

    /** Poids de la liaison selon le critère demandé. */
    public abstract double cout(Critere critere);
    /** Débit maximal en skieurs par heure (INFINI pour une piste). */
    public abstract int capaciteHoraire();
    public abstract boolean estRemontee();

    public boolean estOuverte() { return ouverte; }
    public void fermer(String motif) { ouverte = false; motifFermeture = motif == null ? "" : motif; }
    public void ouvrir() { ouverte = true; motifFermeture = ""; }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public Point getOrigine() { return origine; }
    public Point getDestination() { return destination; }
    public int getLongueur() { return longueur; }
    public int getDenivele() { return denivele; }
    public int getDuree() { return duree; }
    public String getMotifFermeture() { return motifFermeture; }
    public int getIndice() { return indice; }
    @Override public String toString() { return id; }
}
