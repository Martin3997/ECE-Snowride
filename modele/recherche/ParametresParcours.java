package snowride.modele.recherche;

/** Paramètres de la recherche d'un parcours de glisse (F9). */
public class ParametresParcours {
    private int dureeMax = 0;              // minutes ; 0 = pas de limite
    private int nbDescentesMin = 1;        // H33 : au moins une descente
    private boolean boucle = true;         // true : on doit revenir au point de départ
    private int nbSolutions = 5;           // K meilleures solutions conservées
    private int maxNoeuds = 200_000;       // budget d'exploration (H46)

    public ParametresParcours dureeMax(int m) { dureeMax = m; return this; }
    public ParametresParcours nbDescentesMin(int n) { nbDescentesMin = Math.max(1, n); return this; }
    public ParametresParcours boucle(boolean b) { boucle = b; return this; }
    public ParametresParcours nbSolutions(int k) { nbSolutions = Math.max(1, k); return this; }
    public ParametresParcours maxNoeuds(int n) { maxNoeuds = n; return this; }

    public int getDureeMax() { return dureeMax; }
    public int getNbDescentesMin() { return nbDescentesMin; }
    public boolean estBoucle() { return boucle; }
    public int getNbSolutions() { return nbSolutions; }
    public int getMaxNoeuds() { return maxNoeuds; }
}
