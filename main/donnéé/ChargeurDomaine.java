package snowride.donnees;

import java.nio.file.Path;
import snowride.exception.DomaineIntrouvableException;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.resultat.RapportValidation;

/** Interface de chargement : permet d'ajouter plus tard un autre format sans toucher au reste. */
public interface ChargeurDomaine {
    /**
     * Charge un domaine. Toutes les anomalies sont consignées dans le rapport (pas d'arrêt à la première).
     * Renvoie null si le domaine est inutilisable (fichier obligatoire absent) ; sinon l'appelant doit
     * vérifier rapport.estValide() avant d'utiliser le domaine (H43 : une erreur = rejet total).
     */
    DomaineSkiable charger(Path dossier, RapportValidation rapport) throws DomaineIntrouvableException;
}
