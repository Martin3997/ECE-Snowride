package snowride.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import snowride.algo.Accessibilite;
import snowride.donnees.*;
import snowride.exception.LiaisonInconnueException;
import snowride.modele.domaine.*;
import snowride.modele.resultat.RapportImpact;

/** Façade des actions du gestionnaire : fermer, ouvrir, simuler, sauvegarder. */
public class ServiceGestion {

    public boolean fermer(DomaineSkiable d, String idLiaison, String motif) throws LiaisonInconnueException {
        return d.fermerLiaison(idLiaison, motif);
    }
    public boolean ouvrir(DomaineSkiable d, String idLiaison) throws LiaisonInconnueException {
        return d.ouvrirLiaison(idLiaison);
    }

    /** Simule la fermeture SANS la faire : rien n'est modifié dans le domaine. */
    public RapportImpact simulerFermeture(DomaineSkiable d, Point reference, String idLiaison) throws LiaisonInconnueException {
        return Accessibilite.impactFermeture(d, reference, d.getLiaison(idLiaison));
    }

    public List<Liaison> liaisonsCritiques(DomaineSkiable d, Point reference) { return Accessibilite.liaisonsCritiques(d, reference); }

    public List<List<Point>> composantes(DomaineSkiable d) { return Accessibilite.composantesFaibles(d, Liaison::estOuverte); }

    /** Écrit etat.txt dans le dossier du domaine (les liaisons fermées seront refermées au prochain chargement). */
    public void sauvegarderEtat(DomaineSkiable d, Path dossier) throws IOException {
        new ChargeurFichiersTexte(new Parametres()).sauvegarderEtat(d, dossier);
    }
}
