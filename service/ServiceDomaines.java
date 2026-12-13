package snowride.service;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import snowride.donnees.*;
import snowride.exception.DomaineIntrouvableException;
import snowride.modele.charge.ScenarioDemande;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.resultat.RapportValidation;

/** Façade : chargement et validation des domaines. Un dossier invalide est refusé sans bloquer les autres. */
public class ServiceDomaines {

    /** Résultat du chargement d'un dossier. */
    public static class Chargement {
        private final String nom;
        private final Path dossier;
        private DomaineSkiable domaine;
        private final RapportValidation rapport = new RapportValidation();
        private final Map<String, ScenarioDemande> scenarios = new LinkedHashMap<>();
        Chargement(String nom, Path dossier) { this.nom = nom; this.dossier = dossier; }

        public String getNom() { return nom; }
        public Path getDossier() { return dossier; }
        public DomaineSkiable getDomaine() { return domaine; }
        public RapportValidation getRapport() { return rapport; }
        public Map<String, ScenarioDemande> getScenarios() { return scenarios; }
        /** Domaine utilisable : chargé et aucune erreur bloquante (H43). */
        public boolean estAccepte() { return domaine != null && rapport.estValide(); }
    }

    private final List<Chargement> chargements = new ArrayList<>();
    private final Parametres parametres;

    public ServiceDomaines(Parametres parametres) { this.parametres = parametres; }

    /** Parcourt récursivement "racine" : tout dossier contenant domaine.txt est un domaine. */
    public void chargerTout(Path racine) throws IOException {
        explorer(racine, racine);
    }

    private void explorer(Path racine, Path dossier) throws IOException {
        if (Files.isRegularFile(dossier.resolve("domaine.txt")) || Files.isRegularFile(dossier.resolve("points.txt"))) {
            chargements.add(charger(racine.relativize(dossier).toString().replace('\\', '/'), dossier));
            return;
        }
        List<Path> enfants = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dossier)) { for (Path p : ds) if (Files.isDirectory(p)) enfants.add(p); }
        Collections.sort(enfants);
        for (Path p : enfants) explorer(racine, p);
    }

    public Chargement charger(String nom, Path dossier) throws IOException {
        Chargement c = new Chargement(nom, dossier);
        ChargeurFichiersTexte chargeur = new ChargeurFichiersTexte(parametres);
        try {
            c.domaine = chargeur.charger(dossier, c.rapport);
            if (c.domaine != null) {
                new ValidateurDomaine().valider(c.domaine, c.rapport);
                if (c.rapport.estValide()) {
                    try (DirectoryStream<Path> ds = Files.newDirectoryStream(dossier, "demandes_*.txt")) {
                        List<Path> fichiers = new ArrayList<>();
                        for (Path p : ds) fichiers.add(p);
                        Collections.sort(fichiers);
                        for (Path p : fichiers) {
                            ScenarioDemande s = chargeur.chargerDemandes(c.domaine, p, c.rapport);
                            if (s != null) c.scenarios.put(s.getNom(), s);
                        }
                    }
                }
            }
        } catch (DomaineIntrouvableException e) { c.rapport.erreur(e.getMessage()); }
        return c;
    }

    public List<Chargement> getChargements() { return chargements; }
    public List<Chargement> getAcceptes() {
        List<Chargement> r = new ArrayList<>();
        for (Chargement c : chargements) if (c.estAccepte()) r.add(c);
        return r;
    }
}
