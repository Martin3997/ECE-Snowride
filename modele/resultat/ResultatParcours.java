package snowride.modele.resultat;

import java.util.List;

/** Résultat d'une recherche de parcours de glisse. */
public class ResultatParcours {
    private final List<Itineraire> parcours;
    private final int nbTrouves, noeudsExplores;
    private final boolean tronque;

    public ResultatParcours(List<Itineraire> parcours, int nbTrouves, int noeudsExplores, boolean tronque) {
        this.parcours = parcours; this.nbTrouves = nbTrouves; this.noeudsExplores = noeudsExplores; this.tronque = tronque;
    }
    /** Les K meilleurs : plus de descentes d'abord, puis durée croissante. */
    public List<Itineraire> getParcours() { return parcours; }
    /** Nombre total de parcours admissibles rencontrés (pas seulement les K conservés). */
    public int getNbTrouves() { return nbTrouves; }
    public int getNoeudsExplores() { return noeudsExplores; }
    /** Vrai si le budget de nœuds est épuisé : le résultat n'est alors peut-être pas le meilleur (H46). */
    public boolean estTronque() { return tronque; }
}
