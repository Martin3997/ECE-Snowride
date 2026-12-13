package snowride.app;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import snowride.controleur.*;
import snowride.donnees.Parametres;
import snowride.service.ServiceDomaines;
import snowride.service.ServiceDomaines.Chargement;
import snowride.vue.*;

/** Point d'entrée : java -cp out snowride.app.Main [dossier_des_donnees] */
public class Main {
    public static void main(String[] args) throws IOException {
        Vue vue = new VueConsole();
        Path racine = Paths.get(args.length > 0 ? args[0] : "donnees");
        if (!Files.isDirectory(racine)) { vue.afficher("Dossier de données introuvable : " + racine); return; }

        ServiceDomaines domaines = new ServiceDomaines(Parametres.lire(Paths.get("parametres.properties")));
        domaines.chargerTout(racine);
        List<Chargement> acceptes = domaines.getAcceptes();
        vue.afficher("SnowRide - gestion d'un domaine skiable");
        vue.afficher(acceptes.size() + " domaine(s) chargé(s), " + (domaines.getChargements().size() - acceptes.size()) + " refusé(s).");

        int choix;
        do {
            String[] options = new String[acceptes.size() + 1];
            for (int i = 0; i < acceptes.size(); i++)
                options[i] = acceptes.get(i).getNom() + " - " + acceptes.get(i).getDomaine().getNom();
            options[acceptes.size()] = "Rapport de chargement (erreurs et avertissements de tous les dossiers)";
            choix = vue.menu("Choix du domaine", options);
            if (choix == acceptes.size() + 1) {
                for (Chargement c : domaines.getChargements()) vue.afficherRapport(c.getNom() + (c.estAccepte() ? " [ACCEPTÉ]" : " [REFUSÉ]"), c.getRapport());
            } else if (choix > 0) utiliser(vue, acceptes.get(choix - 1));
        } while (choix != 0);
        vue.afficher("Au revoir.");
    }

    private static void utiliser(Vue vue, Chargement c) {
        vue.afficherRapport(c.getNom(), c.getRapport());
        Session session = new Session();
        session.choisirDomaine(c);
        int role;
        do {
            role = vue.menu("Profil", "Skieur", "Gestionnaire");
            if (role == 1) new ControleurUsager(vue, session).executer();
            else if (role == 2) new ControleurGestionnaire(vue, session).executer();
        } while (role != 0);
    }
}
