package snowride.vue;

import java.util.Scanner;
import snowride.modele.charge.*;
import snowride.modele.domaine.*;
import snowride.modele.resultat.*;

/** Vue en mode texte. Si l'entrée est épuisée (démo scriptée), renvoie "0" pour quitter proprement. */
public class VueConsole implements Vue {
    private final Scanner in = new Scanner(System.in, "UTF-8");

    @Override public void afficher(String m) { System.out.println(m); }

    @Override public String demander(String q) {
        System.out.print(q + " ");
        return in.hasNextLine() ? in.nextLine().trim() : "0";
    }

    @Override public int menu(String titre, String... options) {
        System.out.println("\n=== " + titre + " ===");
        for (int i = 0; i < options.length; i++) System.out.println("  " + (i + 1) + ". " + options[i]);
        System.out.println("  0. Retour / quitter");
        while (true) {
            String s = demander("Choix :");
            try {
                int c = Integer.parseInt(s);
                if (c >= 0 && c <= options.length) return c;
            } catch (NumberFormatException e) { /* on redemande */ }
            System.out.println("Choix invalide.");
        }
    }

    @Override public void afficherItineraire(Itineraire it) {
        if (it == null) { System.out.println("Aucun itinéraire possible (liaisons fermées ou niveaux refusés)."); return; }
        System.out.println("Itinéraire " + it.getOrigine().getNom() + " -> " + it.getDestination().getNom() + " :");
        for (Liaison l : it.getLiaisons())
            System.out.printf("  %-4s %-10s %s -> %s  (%d min)%n", l.getId(), l.estRemontee() ? "remontée" : "piste",
                    l.getOrigine().getNom(), l.getDestination().getNom(), (int) l.cout(Critere.DUREE));
        System.out.printf("Total : %.0f min, %d m, %d remontée(s)%n", it.dureeTotale(), it.longueurTotale(), it.nbRemontees());
    }

    @Override public void afficherParcours(ResultatParcours r) {
        if (r.getParcours().isEmpty()) System.out.println("Aucun parcours ne correspond à ces critères.");
        int i = 1;
        for (Itineraire it : r.getParcours()) {
            StringBuilder sb = new StringBuilder();
            for (Liaison l : it.getLiaisons()) sb.append(l.getId()).append(' ');
            System.out.printf("  %d. %d descente(s), %.0f min : %s%n", i++, it.nbDescentes(), it.dureeTotale(), sb);
        }
        System.out.println(r.getNbTrouves() + " parcours admissible(s) trouvé(s), " + r.getNoeudsExplores() + " nœuds explorés.");
        if (r.estTronque()) System.out.println("ATTENTION : recherche tronquée (budget de nœuds épuisé), ce n'est peut-être pas le meilleur résultat.");
    }

    @Override public void afficherRapport(String titre, RapportValidation r) {
        System.out.println("--- " + titre + " : " + r.getErreurs().size() + " erreur(s), " + r.getAvertissements().size() + " avertissement(s) ---");
        for (String e : r.getErreurs()) System.out.println("  ERREUR       " + e);
        for (String a : r.getAvertissements()) System.out.println("  avertissement " + a);
    }

    @Override public void afficherImpact(RapportImpact r) {
        System.out.println("Impact de la fermeture de " + r.getFermee().getId() + " :");
        if (r.aucunImpact()) { System.out.println("  aucun point devient inaccessible ou piégé."); return; }
        for (Point p : r.getZonesInaccessibles()) System.out.println("  inaccessible : " + p);
        for (Point p : r.getPointsPieges()) System.out.println("  piégé (aller sans retour) : " + p);
    }

    @Override public void afficherSaturation(String titre, RapportSaturation r) {
        System.out.println("--- " + titre + " ---");
        System.out.printf("  %-5s %8s %10s %8s  %-8s %s%n", "Rem.", "Charge", "Capacité", "Taux", "Statut", "Attente supp.");
        for (IndicateurRemontee i : r.getIndicateurs())
            System.out.printf("  %-5s %8.0f %10d %7.1f%%  %-8s %.1f min%n", i.getRemontee().getId(), i.getCharge(), i.getCapacite(),
                    i.getTaux() * 100, i.getStatut(), i.getAttenteSupplementaire());
        IndicateurRemontee g = r.goulot();
        if (g != null) System.out.println("  Goulot principal : " + g.getRemontee().getId());
        if (r.getFluxMax() >= 0) {
            StringBuilder sb = new StringBuilder();
            for (Liaison l : r.getCoupeMinimale()) sb.append(l.getId()).append(' ');
            System.out.println("  Flux max : " + r.getFluxMax() + " skieurs/h, coupe minimale : { " + sb + "}");
        }
        for (Demande d : r.getNonServies())
            System.out.println("  Demande non servie : " + d.getOrigine().getId() + " -> " + d.getDestination().getId());
    }
}
