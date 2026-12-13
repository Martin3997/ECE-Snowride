package snowride.controleur;

import java.io.IOException;
import java.util.*;
import snowride.exception.LiaisonInconnueException;
import snowride.modele.charge.*;
import snowride.modele.domaine.*;
import snowride.service.*;
import snowride.vue.Vue;

/** Menu du gestionnaire : fermetures, simulations, analyse de capacité. */
public class ControleurGestionnaire {
    private final Vue vue;
    private final Session session;
    private final ServiceGestion gestion = new ServiceGestion();
    private final ServiceCapacite capacite = new ServiceCapacite();

    public ControleurGestionnaire(Vue vue, Session session) { this.vue = vue; this.session = session; }

    public void executer() {
        DomaineSkiable d = session.getDomaine();
        d.ajouterEcouteur(l -> vue.afficher(">> " + l.getId() + (l.estOuverte() ? " rouverte" : " fermée (" + l.getMotifFermeture() + ")")));
        int c;
        do {
            c = vue.menu("Gestionnaire - " + d.getNom() + " (référence : " + session.getPosition() + ")",
                    "Fermer une liaison", "Rouvrir une liaison", "Simuler une fermeture", "Liaisons critiques",
                    "Composantes connexes", "Analyse de saturation", "Simuler une stratégie sur une remontée", "Sauvegarder l'état (etat.txt)");
            try {
                switch (c) {
                    case 1: if (!gestion.fermer(d, vue.demander("Identifiant :"), vue.demander("Motif :"))) vue.afficher("Déjà fermée."); break;
                    case 2: if (!gestion.ouvrir(d, vue.demander("Identifiant :"))) vue.afficher("Déjà ouverte."); break;
                    case 3: vue.afficherImpact(gestion.simulerFermeture(d, session.getPosition(), vue.demander("Identifiant :"))); break;
                    case 4: critiques(d); break;
                    case 5: composantes(d); break;
                    case 6: saturation(d); break;
                    case 7: strategie(d); break;
                    case 8: sauvegarder(d); break;
                    default: break;
                }
            } catch (LiaisonInconnueException e) { vue.afficher("Erreur : " + e.getMessage()); }
        } while (c != 0);
    }

    private void critiques(DomaineSkiable d) {
        List<Liaison> l = gestion.liaisonsCritiques(d, session.getPosition());
        if (l.isEmpty()) { vue.afficher("Aucune liaison critique."); return; }
        StringBuilder sb = new StringBuilder();
        for (Liaison x : l) sb.append(x.getId()).append(' ');
        vue.afficher("Liaisons dont la fermeture isole ou piège des points : " + sb);
    }

    private void composantes(DomaineSkiable d) {
        List<List<Point>> comps = gestion.composantes(d);
        vue.afficher(comps.size() + " composante(s) faiblement connexe(s) :");
        int i = 1;
        for (List<Point> comp : comps) {
            StringBuilder sb = new StringBuilder();
            for (Point p : comp) sb.append(p.getId()).append(' ');
            vue.afficher("  " + i++ + ". " + sb);
        }
    }

    private void sauvegarder(DomaineSkiable d) {
        try { gestion.sauvegarderEtat(d, session.getChargement().getDossier()); vue.afficher("etat.txt écrit dans " + session.getChargement().getDossier()); }
        catch (IOException e) { vue.afficher("Écriture impossible : " + e.getMessage()); }
    }

    /** Choix du scénario de demande (null s'il n'y en a pas). */
    private ScenarioDemande scenario() {
        List<ScenarioDemande> liste = new ArrayList<>(session.getScenarios().values());
        if (liste.isEmpty()) { vue.afficher("Pas de fichier demandes_*.txt pour ce domaine."); return null; }
        if (liste.size() == 1) return liste.get(0);
        String[] noms = new String[liste.size()];
        for (int i = 0; i < noms.length; i++) noms[i] = liste.get(i).getNom() + " (" + liste.get(i).total() + " skieurs/h)";
        int c = vue.menu("Scénario de demande", noms);
        return c == 0 ? null : liste.get(c - 1);
    }

    private void saturation(DomaineSkiable d) {
        ScenarioDemande s = scenario();
        if (s == null) return;
        vue.afficherSaturation("Scénario " + s.getNom() + " (" + s.total() + " skieurs/h)", capacite.analyser(d, s, new Situation()));
    }

    private void strategie(DomaineSkiable d) throws LiaisonInconnueException {
        ScenarioDemande s = scenario();
        if (s == null) return;
        Liaison l = d.getLiaison(vue.demander("Identifiant de la remontée :"));
        if (!(l instanceof Remontee)) { vue.afficher(l.getId() + " n'est pas une remontée."); return; }
        Remontee r = (Remontee) l;
        int c = vue.menu("Stratégie", "Augmenter de 20 %", "Remplacer (capacité à choisir)", "Doubler");
        StrategieAmelioration st;
        if (c == 1) st = new AugmenterCapacite(20);
        else if (c == 2) {
            try { st = new RemplacerEquipement(Integer.parseInt(vue.demander("Nouvelle capacité (skieurs/h) :"))); }
            catch (NumberFormatException e) { vue.afficher("Nombre invalide."); return; }
        } else if (c == 3) st = new DoublerRemontee();
        else return;
        vue.afficherSaturation("Avant", capacite.analyser(d, s, new Situation()));
        vue.afficherSaturation("Après : " + st.nom() + " sur " + r.getId(), capacite.simulerStrategie(d, s, r, st));
    }
}
