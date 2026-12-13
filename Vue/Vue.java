package snowride.vue;

import snowride.modele.charge.RapportSaturation;
import snowride.modele.resultat.*;

/** Interface de vue : les contrôleurs ne connaissent que ça (on pourra brancher une interface Swing plus tard). */
public interface Vue {
    void afficher(String message);
    String demander(String question);
    /** Affiche un menu numéroté ; renvoie le choix (0 = retour / quitter). */
    int menu(String titre, String... options);

    void afficherItineraire(Itineraire it);
    void afficherParcours(ResultatParcours r);
    void afficherImpact(RapportImpact impact);
    void afficherSaturation(String titre, RapportSaturation r);
    void afficherRapport(String titre, RapportValidation r);
}
