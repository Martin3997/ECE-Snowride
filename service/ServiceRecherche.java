package snowride.service;

import snowride.algo.*;
import snowride.modele.domaine.*;
import snowride.modele.recherche.*;
import snowride.modele.resultat.*;

/** Façade des recherches pour l'usager. */
public class ServiceRecherche {

    /** Plus court itinéraire ; null si aucun chemin. */
    public Itineraire itineraire(DomaineSkiable d, Point depart, Point arrivee, Preferences prefs) {
        return Dijkstra.depuis(d, depart, prefs.getCritere(), prefs.filtre()).itineraireVers(arrivee);
    }

    /** Service du type demandé le plus proche (un seul Dijkstra, puis on compare les services) ; null si aucun. */
    public Itineraire serviceLePlusProche(DomaineSkiable d, Point depart, TypeService type, Preferences prefs) {
        Dijkstra.Resultat res = Dijkstra.depuis(d, depart, prefs.getCritere(), prefs.filtre());
        Itineraire meilleur = null;
        for (Service s : d.services(type)) {
            Itineraire it = res.itineraireVers(s.getPoint());
            if (it != null && (meilleur == null || it.getCout() < meilleur.getCout())) meilleur = it;
        }
        return meilleur;
    }

    public ResultatParcours parcoursDeGlisse(DomaineSkiable d, Point depart, ParametresParcours param, Preferences prefs) {
        return RechercheParcours.chercher(d, depart, param, prefs);
    }
}
