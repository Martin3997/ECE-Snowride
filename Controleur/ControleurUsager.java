package snowride.controleur;

import snowride.exception.PointInconnuException;
import snowride.modele.domaine.*;
import snowride.modele.recherche.*;
import snowride.modele.resultat.Itineraire;
import snowride.service.ServiceRecherche;
import snowride.vue.Vue;

/** Menu du skieur : consultation et recherche d'itinéraires. */
public class ControleurUsager {
    private final Vue vue;
    private final Session session;
    private final ServiceRecherche recherche = new ServiceRecherche();

    public ControleurUsager(Vue vue, Session session) { this.vue = vue; this.session = session; }

    public void executer() {
        DomaineSkiable d = session.getDomaine();
        int c;
        do {
            c = vue.menu("Skieur - " + d.getNom() + " (position : " + session.getPosition() + ")",
                    "Lister les points", "Lister les pistes et remontées", "Itinéraire vers un point",
                    "Service le plus proche", "Parcours de glisse", "Changer de position");
            try {
                switch (c) {
                    case 1: for (Point p : d.getPoints()) vue.afficher("  " + p.getId() + "  " + p.getNom() + "  " + p.getAltitude() + " m"); break;
                    case 2: for (Liaison l : d.getLiaisons())
                                vue.afficher("  " + l.getId() + "  " + l.getNom() + "  " + l.getOrigine().getId() + "->" + l.getDestination().getId()
                                        + (l.estOuverte() ? "" : "  [FERMÉE : " + l.getMotifFermeture() + "]")); break;
                    case 3: itineraire(d); break;
                    case 4: serviceProche(d); break;
                    case 5: parcours(d); break;
                    case 6: session.setPosition(d.getPoint(vue.demander("Identifiant du point :"))); break;
                    default: break;
                }
            } catch (PointInconnuException e) { vue.afficher("Erreur : " + e.getMessage()); }
        } while (c != 0);
    }

    private void itineraire(DomaineSkiable d) throws PointInconnuException {
        Point arrivee = d.getPoint(vue.demander("Point d'arrivée :"));
        vue.afficherItineraire(recherche.itineraire(d, session.getPosition(), arrivee, choisirPreferences()));
    }

    private void serviceProche(DomaineSkiable d) {
        int t = vue.menu("Type de service", "Sanitaires", "Salle hors-sac", "Restaurant", "Secours");
        if (t == 0) return;
        Itineraire it = recherche.serviceLePlusProche(d, session.getPosition(), TypeService.values()[t - 1], choisirPreferences());
        if (it == null) vue.afficher("Aucun service de ce type n'est accessible."); else vue.afficherItineraire(it);
    }

    private void parcours(DomaineSkiable d) {
        ParametresParcours p = new ParametresParcours();
        p.dureeMax(lireEntier("Durée maximale en minutes (0 = illimitée) :", 0));
        p.nbDescentesMin(lireEntier("Nombre minimal de descentes :", 1));
        p.boucle(!vue.demander("Revenir au point de départ ? (o/n)").equalsIgnoreCase("n"));
        vue.afficherParcours(recherche.parcoursDeGlisse(d, session.getPosition(), p, choisirPreferences()));
    }

    private int lireEntier(String question, int defaut) {
        try { return Integer.parseInt(vue.demander(question)); } catch (NumberFormatException e) { return defaut; }
    }

    /** Un critère à minimiser + des filtres (niveau maximal, sans téléski). */
    private Preferences choisirPreferences() {
        int c = vue.menu("Critère à minimiser", "Durée", "Longueur", "Dénivelé", "Nombre de remontées");
        Preferences p = new Preferences(c == 0 ? Critere.DUREE : Critere.values()[c - 1]);
        int n = vue.menu("Niveau maximal des pistes", "Verte", "Bleue", "Rouge", "Noire");
        if (n >= 1 && n <= 3) p.niveauMax(Niveau.values()[n - 1]);
        if (vue.demander("Éviter les téléskis ? (o/n)").equalsIgnoreCase("o")) p.refuserType(TypeRemontee.TELESKI);
        return p;
    }
}
