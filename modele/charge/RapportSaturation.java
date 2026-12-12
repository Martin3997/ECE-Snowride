package snowride.modele.charge;

import java.util.ArrayList;
import java.util.List;
import snowride.modele.domaine.Liaison;

/** Résultat complet d'une analyse de capacité. */
public class RapportSaturation {
    private final List<IndicateurRemontee> indicateurs = new ArrayList<>();
    private final List<Demande> nonServies = new ArrayList<>();
    private int fluxMax = -1;                                   // -1 : non calculé
    private final List<Liaison> coupeMinimale = new ArrayList<>();

    public List<IndicateurRemontee> getIndicateurs() { return indicateurs; }
    public List<Demande> getNonServies() { return nonServies; }
    public int getFluxMax() { return fluxMax; }
    public List<Liaison> getCoupeMinimale() { return coupeMinimale; }
    public void setFlux(int fluxMax, List<Liaison> coupe) { this.fluxMax = fluxMax; coupeMinimale.clear(); coupeMinimale.addAll(coupe); }

    /** Remontée au taux le plus élevé (le goulot), ou null s'il n'y a aucune charge. */
    public IndicateurRemontee goulot() {
        IndicateurRemontee best = null;
        for (IndicateurRemontee i : indicateurs)
            if (i.getCharge() > 0 && (best == null || i.getTaux() > best.getTaux())) best = i;
        return best;
    }
}
