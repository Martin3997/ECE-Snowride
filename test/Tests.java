package snowride.test;

import java.nio.file.*;
import java.util.*;
import snowride.algo.*;
import snowride.donnees.Parametres;
import snowride.modele.charge.*;
import snowride.modele.domaine.*;
import snowride.modele.recherche.*;
import snowride.modele.resultat.*;
import snowride.service.*;
import snowride.service.ServiceDomaines.Chargement;

/**
 * Tests automatiques sans bibliothèque : on compare le code aux valeurs de référence calculées par
 * GenerateurDonneesReferences (outils/). Lancer : java -cp out snowride.test.Tests donnees
 * Facile à convertir en JUnit : chaque verifier(...) devient un assertEquals / assertTrue.
 */
public class Tests {
    private static int ok = 0, ko = 0;

    private static void verifier(String nom, boolean cond) {
        if (cond) ok++; else { ko++; System.out.println("  ECHEC : " + nom); }
    }
    private static void egal(String nom, Object attendu, Object obtenu) {
        boolean b = Objects.equals(String.valueOf(attendu), String.valueOf(obtenu));
        if (b) ok++; else { ko++; System.out.println("  ECHEC : " + nom + " attendu=" + attendu + " obtenu=" + obtenu); }
    }

    public static void main(String[] args) throws Exception {
        Path racine = Paths.get(args.length > 0 ? args[0] : "donnees");
        ServiceDomaines sd = new ServiceDomaines(new Parametres());
        sd.chargerTout(racine);
        Map<String, Chargement> par = new HashMap<>();
        for (Chargement c : sd.getChargements()) par.put(c.getNom(), c);

        chargement(par);
        d1(par.get("D1_station_du_lac"));
        capacite(par.get("D2_station_du_lac_pic"));
        d4(par.get("D4_limites"));
        gros(par.get("D5_val_blanc"), par.get("D6_volumineux"));
        etat();

        System.out.println("\n" + ok + " verifications reussies, " + ko + " echec(s).");
        if (ko > 0) System.exit(1);
    }

    // ---------------------------------------------------------------- D3 : validation
    private static void chargement(Map<String, Chargement> par) {
        System.out.println("[D3] validation des fichiers");
        int nbE = 0, nbW = 0;
        for (Map.Entry<String, Chargement> e : par.entrySet()) {
            String n = e.getKey();
            if (n.contains("/E")) { nbE++; verifier(n + " doit etre refuse", !e.getValue().estAccepte()); }
            if (n.contains("/W")) { nbW++; verifier(n + " doit etre accepte", e.getValue().estAccepte()); verifier(n + " doit avoir un avertissement", !e.getValue().getRapport().getAvertissements().isEmpty()); }
        }
        egal("15 cas E", 15, nbE); egal("8 cas W", 8, nbW);
        Chargement m0 = par.get("D3_invalides/M0_domaine_valide");
        verifier("M0 valide sans avertissement", m0.estAccepte() && m0.getRapport().getAvertissements().isEmpty());
        egal("E15 : 2 erreurs", 2, par.get("D3_invalides/E15_erreurs_multiples").getRapport().getErreurs().size());
        verifier("E15 cite points.txt ligne 5", par.get("D3_invalides/E15_erreurs_multiples").getRapport().getErreurs().get(0).startsWith("points.txt, ligne 5"));
        verifier("E15 cite pistes.txt ligne 3", par.get("D3_invalides/E15_erreurs_multiples").getRapport().getErreurs().get(1).startsWith("pistes.txt, ligne 3"));
        verifier("W07 : point pendant", contient(par.get("D3_invalides/W07_point_pendant"), "pendant"));
        verifier("W06 : point isole", contient(par.get("D3_invalides/W06_point_isole"), "isolé"));
        verifier("W05 : aucun bas de station", contient(par.get("D3_invalides/W05_aucun_bas_de_station"), "bas de station"));
        verifier("W03 : duree estimee", contient(par.get("D3_invalides/W03_duree_estimee"), "durée absente"));
        verifier("W04 : capacite hors plage", contient(par.get("D3_invalides/W04_capacite_hors_plage"), "intervalle"));
        verifier("W08 : plusieurs composantes", contient(par.get("D3_invalides/W08_plusieurs_composantes"), "composantes"));
    }
    private static boolean contient(Chargement c, String mot) {
        for (String a : c.getRapport().getAvertissements()) if (a.contains(mot)) return true;
        return false;
    }

    // ---------------------------------------------------------------- D1 : itinéraires, filtres, fermetures, services, circuits
    private static void d1(Chargement c) throws Exception {
        System.out.println("[D1] itineraires, fermetures, services, circuits");
        DomaineSkiable d = c.getDomaine();
        verifier("D1 accepte sans avertissement", c.estAccepte() && c.getRapport().getAvertissements().isEmpty());
        ServiceRecherche sr = new ServiceRecherche();
        Preferences duree = new Preferences(Critere.DUREE);

        String[][] att = {{"A", "C", "21", "R1 R2"}, {"A", "D", "17", "R1 R3"}, {"A", "E", "23", "R1 R3 P5"}, {"C", "A", "14", "P2 P3"},
                {"D", "A", "20", "P5 P6 P3"}, {"E", "A", "14", "P6 P3"}, {"B", "A", "9", "P3"}, {"C", "B", "5", "P2"}};
        for (String[] a : att) {
            Itineraire it = sr.itineraire(d, d.getPoint(a[0]), d.getPoint(a[1]), duree);
            egal("duree " + a[0] + "->" + a[1], a[2], (int) it.dureeTotale());
            egal("chemin " + a[0] + "->" + a[1], a[3], ids(it));
        }
        Itineraire l = sr.itineraire(d, d.getPoint("C"), d.getPoint("A"), new Preferences(Critere.LONGUEUR));
        egal("longueur C->A", 4500, (int) l.getCout()); egal("chemin longueur C->A", "P2 P3", ids(l));
        egal("longueur A->C", 3700, (int) sr.itineraire(d, d.getPoint("A"), d.getPoint("C"), new Preferences(Critere.LONGUEUR)).getCout());
        egal("nb remontees A->C", 2, (int) sr.itineraire(d, d.getPoint("A"), d.getPoint("C"), new Preferences(Critere.NB_REMONTEES)).getCout());
        egal("denivele C->A", 1200, (int) sr.itineraire(d, d.getPoint("C"), d.getPoint("A"), new Preferences(Critere.DENIVELE)).getCout());
        egal("sans telesk A->D", 27, (int) sr.itineraire(d, d.getPoint("A"), d.getPoint("D"), new Preferences(Critere.DUREE).refuserType(TypeRemontee.TELESKI)).getCout());
        egal("sans noire C->B", 7, (int) sr.itineraire(d, d.getPoint("C"), d.getPoint("B"), new Preferences(Critere.DUREE).refuser(Niveau.NOIRE)).getCout());
        verifier("niveau max BLEUE : rien depuis C",
                sr.itineraire(d, d.getPoint("C"), d.getPoint("A"), new Preferences(Critere.DUREE).niveauMax(Niveau.BLEUE)) == null);

        // fermetures (référence A)
        Point a = d.getPoint("A");
        impact("R1", d, a, "B C D E", "");
        impact("P3 P4", d, a, "", "B C D E");
        impact("P6", d, a, "", "D E");
        impact("P2", d, a, "", "");
        impact("P1 P2", d, a, "", "");
        impact("R2", d, a, "C", "");
        impact("R3", d, a, "", "");
        impact("P5", d, a, "E", "D");
        impact("P7", d, a, "", "");
        StringBuilder crit = new StringBuilder();
        for (Liaison x : Accessibilite.liaisonsCritiques(d, a)) crit.append(x.getId()).append(' ');
        egal("liaisons critiques", "P5 P6 R1 R2", trier(crit.toString()));

        // services
        Itineraire s = sr.serviceLePlusProche(d, d.getPoint("C"), TypeService.SANITAIRES, duree);
        egal("sanitaires depuis C", 14, (int) s.getCout()); egal("sanitaires depuis C : point", "A", s.getDestination().getId());
        egal("restaurant depuis A", 23, (int) sr.serviceLePlusProche(d, a, TypeService.RESTAURANT, duree).getCout());
        egal("salle hors-sac depuis B", 0, (int) sr.serviceLePlusProche(d, d.getPoint("B"), TypeService.SALLE_HORS_SAC, duree).getCout());
        egal("salle hors-sac depuis A", 10, (int) sr.serviceLePlusProche(d, a, TypeService.SALLE_HORS_SAC, duree).getCout());
        verifier("pas de secours", sr.serviceLePlusProche(d, a, TypeService.SECOURS, duree) == null);

        // circuits (parcours de glisse) depuis A
        ParametresParcours tous = new ParametresParcours().nbSolutions(100000);
        ResultatParcours r = sr.parcoursDeGlisse(d, a, tous, duree);
        egal("18 circuits depuis A", 18, r.getNbTrouves());
        verifier("pas tronque", !r.estTronque());
        ResultatParcours plusCourt = sr.parcoursDeGlisse(d, a, new ParametresParcours().nbSolutions(100000).dureeMax(40), duree);
        egal("circuits <= 40 min", 6, plusCourt.getNbTrouves());
        egal("circuits >= 3 desc et <= 40 min", 1, sr.parcoursDeGlisse(d, a, new ParametresParcours().nbSolutions(100000).dureeMax(40).nbDescentesMin(3), duree).getNbTrouves());
        egal("circuits >= 4 descentes sans telesk", 2, sr.parcoursDeGlisse(d, a, new ParametresParcours().nbSolutions(100000).nbDescentesMin(4), new Preferences(Critere.DUREE).refuserType(TypeRemontee.TELESKI)).getNbTrouves());
        egal("circuits >= 4 descentes (avec telesk)", 10, sr.parcoursDeGlisse(d, a, new ParametresParcours().nbSolutions(100000).nbDescentesMin(4), duree).getNbTrouves());
        egal("circuits <= 15 min", 0, sr.parcoursDeGlisse(d, a, new ParametresParcours().dureeMax(15), duree).getNbTrouves());
        egal("meilleur circuit <= 40 min", "R1 R3 P5 P6 P3", ids(sr.parcoursDeGlisse(d, a, new ParametresParcours().dureeMax(40).nbDescentesMin(3), duree).getParcours().get(0)));
        ResultatParcours k = sr.parcoursDeGlisse(d, a, new ParametresParcours().nbSolutions(5), duree);
        egal("K = 5 solutions gardees", 5, k.getParcours().size());
        verifier("budget de noeuds : tronque", sr.parcoursDeGlisse(d, a, new ParametresParcours().maxNoeuds(5), duree).estTronque());
        d.fermerLiaison("P3", "test");
        egal("9 circuits sans P3", 9, sr.parcoursDeGlisse(d, a, tous, duree).getNbTrouves());
        d.ouvrirLiaison("P3");
        egal("composantes D1", 1, Accessibilite.composantesFaibles(d, Liaison::estOuverte).size());
    }

    private static void impact(String fermees, DomaineSkiable d, Point ref, String inacc, String pieges) throws Exception {
        List<Liaison> ls = new ArrayList<>();
        for (String id : fermees.split(" ")) ls.add(d.getLiaison(id));
        RapportImpact r = Accessibilite.impactFermeture(d, ref, ls);
        egal("inaccessibles apres " + fermees, inacc, trier(noms(r.getZonesInaccessibles())));
        egal("pieges apres " + fermees, pieges, trier(noms(r.getPointsPieges())));
    }

    // ---------------------------------------------------------------- D2 : capacité (E1..E4)
    private static void capacite(Chargement c) throws Exception {
        System.out.println("[D2] capacite : E1 a E4 et strategies");
        DomaineSkiable d = c.getDomaine();
        ScenarioDemande pic = c.getScenarios().get("pic");
        verifier("scenario pic charge", pic != null);
        ServiceCapacite sc = new ServiceCapacite();

        RapportSaturation e1 = sc.analyser(d, pic, new Situation());
        indicateur("E1 R1", e1, "R1", 2000, 2000, 100.0, IndicateurRemontee.Statut.TENDUE, 0);
        indicateur("E1 R2", e1, "R2", 1200, 1800, 66.7, IndicateurRemontee.Statut.FLUIDE, 0);
        indicateur("E1 R3", e1, "R3", 800, 700, 114.3, IndicateurRemontee.Statut.SATUREE, 8.6);
        egal("E1 flux max", 2000, e1.getFluxMax()); egal("E1 coupe", "R1", coupe(e1)); egal("E1 goulot", "R3", e1.goulot().getRemontee().getId());

        ScenarioDemande ac = new ScenarioDemande("A->C");
        ac.ajouter(new Demande(d.getPoint("A"), d.getPoint("C"), 1200));
        RapportSaturation seul = sc.analyser(d, ac, new Situation());
        egal("A->C seul : flux", 1800, seul.getFluxMax()); egal("A->C seul : coupe", "R2", coupe(seul));

        RapportSaturation e2 = sc.analyser(d, pic, new Situation().avecFermee("R3"));
        indicateur("E2 R2", e2, "R2", 2000, 1800, 111.1, IndicateurRemontee.Statut.SATUREE, 6.7);
        egal("E2 flux max", 1800, e2.getFluxMax()); egal("E2 coupe", "R2", coupe(e2));

        Remontee r1 = (Remontee) d.getLiaison("R1"), r3 = (Remontee) d.getLiaison("R3");
        RapportSaturation s1 = sc.simulerStrategie(d, pic, r3, new AugmenterCapacite(20));
        egal("S1 R3 +20 % : goulot", "R1", s1.goulot().getRemontee().getId()); egal("S1 flux", 2000, s1.getFluxMax());
        RapportSaturation s2 = sc.simulerStrategie(d, pic, r3, new RemplacerEquipement(1200));
        egal("S2 R3=1200 : flux", 2000, s2.getFluxMax());
        RapportSaturation s3 = sc.simulerStrategie(d, pic, r3, new DoublerRemontee());
        egal("S3 R3 doublee : flux", 2000, s3.getFluxMax());
        RapportSaturation s4 = sc.simulerStrategie(d, pic, r1, new AugmenterCapacite(20));
        indicateur("S4 R3", s4, "R3", 800, 700, 114.3, IndicateurRemontee.Statut.SATUREE, 8.6);
        egal("S4 R1 +20 % : flux", 2400, s4.getFluxMax());
        Situation s5 = new AugmenterCapacite(20).appliquer(new AugmenterCapacite(20).appliquer(new Situation(), r1), r3);
        RapportSaturation rs5 = sc.analyser(d, pic, s5);
        indicateur("S5 R3", rs5, "R3", 800, 840, 95.2, IndicateurRemontee.Statut.TENDUE, 0);
        egal("S5 flux", 2400, rs5.getFluxMax());

        // E4 : R3 fermée puis améliorations de R2 / R1
        Remontee r2 = (Remontee) d.getLiaison("R2");
        Situation ferme = new Situation().avecFermee("R3");
        RapportSaturation e4a = sc.analyser(d, pic, new AugmenterCapacite(20).appliquer(ferme, r2));
        egal("E4 R2 +20 % : goulot", "R1", e4a.goulot().getRemontee().getId()); egal("E4 R2 +20 % : flux", 2000, e4a.getFluxMax());
        Situation e4c = new AugmenterCapacite(20).appliquer(new AugmenterCapacite(20).appliquer(ferme, r1), r2);
        RapportSaturation e4r = sc.analyser(d, pic, e4c);
        egal("E4 R1,R2 +20 % : flux", 2160, e4r.getFluxMax()); egal("E4 R1,R2 +20 % : goulot", "R2", e4r.goulot().getRemontee().getId());
        indicateur("E4 R2", e4r, "R2", 2000, 2160, 92.6, IndicateurRemontee.Statut.TENDUE, 0);
        verifier("le domaine n'est pas modifie par les simulations", r3.getCapacite() == 700 && r3.estOuverte());
    }

    private static void indicateur(String nom, RapportSaturation r, String id, double charge, int cap, double taux, IndicateurRemontee.Statut st, double attente) {
        for (IndicateurRemontee i : r.getIndicateurs()) if (i.getRemontee().getId().equals(id)) {
            egal(nom + " charge", (int) charge, (int) i.getCharge()); egal(nom + " capacite", cap, i.getCapacite());
            egal(nom + " taux", taux, Math.round(i.getTaux() * 1000) / 10.0); egal(nom + " statut", st, i.getStatut());
            egal(nom + " attente", attente, Math.round(i.getAttenteSupplementaire() * 10) / 10.0);
            return;
        }
        verifier(nom + " : remontee introuvable", false);
    }
    private static String coupe(RapportSaturation r) { StringBuilder sb = new StringBuilder(); for (Liaison l : r.getCoupeMinimale()) sb.append(l.getId()).append(' '); return trier(sb.toString()); }

    // ---------------------------------------------------------------- D4 : limites
    private static void d4(Chargement c) throws Exception {
        System.out.println("[D4] domaine limites");
        DomaineSkiable d = c.getDomaine();
        egal("3 composantes", 3, Accessibilite.composantesFaibles(d, l -> true).size());
        Dijkstra.Resultat r = Dijkstra.depuis(d, d.getPoint("B1"), Critere.DUREE, Liaison::estOuverte);
        egal("B1->PL", 10, (int) r.distance(d.getPoint("PL"))); egal("B1->CU", 13, (int) r.distance(d.getPoint("CU")));
        egal("B1->CR", 20, (int) r.distance(d.getPoint("CR"))); egal("B1->B2", 32, (int) r.distance(d.getPoint("B2")));
        verifier("B1->IS inatteignable", !r.atteignable(d.getPoint("IS")));
        Itineraire resto = new ServiceRecherche().serviceLePlusProche(d, d.getPoint("B1"), TypeService.RESTAURANT, new Preferences(Critere.DUREE));
        egal("restaurant depuis B1", 20, (int) resto.getCout()); egal("restaurant depuis B1 : point", "CR", resto.getDestination().getId());
        verifier("pas de salle hors-sac depuis B1", new ServiceRecherche().serviceLePlusProche(d, d.getPoint("B1"), TypeService.SALLE_HORS_SAC, new Preferences(Critere.DUREE)) == null);
        verifier("P1 et P2 paralleles distinguees", d.getLiaison("P1") != d.getLiaison("P2")
                && d.getLiaison("P1").getOrigine() == d.getLiaison("P2").getOrigine() && d.getLiaison("P1").getDestination() == d.getLiaison("P2").getDestination());
        RapportImpact ri = Accessibilite.impactFermeture(d, d.getPoint("B1"), d.getLiaison("R1"));
        verifier("fermer R1 isole PL et CR depuis B1", noms(ri.getZonesInaccessibles()).contains("PL") && noms(ri.getZonesInaccessibles()).contains("CR"));
        egal("circuits depuis CU", 0, RechercheParcours.chercher(d, d.getPoint("CU"), new ParametresParcours().nbSolutions(1000), new Preferences(Critere.DUREE)).getNbTrouves());
    }

    // ---------------------------------------------------------------- D5, D6 : volumétrie
    private static void gros(Chargement d5, Chargement d6) throws Exception {
        System.out.println("[D5/D6] volumetrie");
        verifier("D5 accepte", d5.estAccepte()); verifier("D6 accepte", d6.estAccepte());
        DomaineSkiable d = d6.getDomaine();
        verifier("D6 : environ 500 points", d.getPoints().size() >= 500);
        long t = System.nanoTime();
        Dijkstra.depuis(d, d.getPoints().get(0), Critere.DUREE, Liaison::estOuverte);
        Accessibilite.liaisonsCritiques(d, d.getPoints().get(0));
        long ms = (System.nanoTime() - t) / 1_000_000;
        System.out.println("  D6 : Dijkstra + liaisons critiques en " + ms + " ms");
        verifier("D6 : calculs en moins de 5 s", ms < 5000);
        ResultatParcours r = RechercheParcours.chercher(d, d.getPoints().get(0), new ParametresParcours().dureeMax(180).maxNoeuds(100000), new Preferences(Critere.DUREE));
        verifier("D6 : DFS borne par le budget", r.getNoeudsExplores() <= 100001);
    }

    // ---------------------------------------------------------------- etat.txt : sauvegarde puis rechargement
    private static void etat() throws Exception {
        System.out.println("[etat.txt] sauvegarde / rechargement");
        Path tmp = Files.createTempDirectory("snowride");
        Path src = Paths.get("donnees/D1_station_du_lac");
        try (java.util.stream.Stream<Path> s = Files.list(src)) { for (Path p : (Iterable<Path>) s::iterator) Files.copy(p, tmp.resolve(p.getFileName())); }
        ServiceDomaines sd = new ServiceDomaines(new Parametres());
        Chargement c = sd.charger("tmp", tmp);
        c.getDomaine().fermerLiaison("P6", "verglas");
        new ServiceGestion().sauvegarderEtat(c.getDomaine(), tmp);
        Chargement c2 = sd.charger("tmp2", tmp);
        verifier("etat recharge : accepte", c2.estAccepte());
        verifier("etat recharge : P6 fermee", !c2.getDomaine().getLiaison("P6").estOuverte());
        egal("etat recharge : motif", "verglas", c2.getDomaine().getLiaison("P6").getMotifFermeture());
        verifier("etat recharge : P1 ouverte", c2.getDomaine().getLiaison("P1").estOuverte());
    }

    // ---------------------------------------------------------------- outils
    private static String ids(Itineraire it) { StringBuilder sb = new StringBuilder(); for (Liaison l : it.getLiaisons()) sb.append(sb.length() > 0 ? " " : "").append(l.getId()); return sb.toString(); }
    private static String noms(List<Point> ps) { StringBuilder sb = new StringBuilder(); for (Point p : ps) sb.append(p.getId()).append(' '); return sb.toString(); }
    private static String trier(String s) { String[] t = s.trim().isEmpty() ? new String[0] : s.trim().split("\\s+"); Arrays.sort(t, Comparator.comparing((String x) -> x.length()).thenComparing(x -> x)); return String.join(" ", t); }
}
