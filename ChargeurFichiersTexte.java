package snowride.donnees;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import snowride.exception.*;
import snowride.modele.charge.*;
import snowride.modele.domaine.*;
import snowride.modele.resultat.RapportValidation;

/**
 * Lecture des fichiers texte (UTF-8, ";" comme séparateur, ligne 1 = en-tête, lignes "#" ignorées).
 * Chaque anomalie est consignée avec le fichier et le numéro de ligne (V1 à V7, V10) ; on continue la lecture
 * pour les signaler toutes. Les contrôles qui demandent le graphe entier sont dans ValidateurDomaine.
 */
public class ChargeurFichiersTexte implements ChargeurDomaine {
    private final Parametres parametres;

    public ChargeurFichiersTexte(Parametres parametres) { this.parametres = parametres; }

    @Override
    public DomaineSkiable charger(Path dossier, RapportValidation rapport) throws DomaineIntrouvableException {
        if (!Files.isDirectory(dossier)) throw new DomaineIntrouvableException("Dossier introuvable : " + dossier);

        boolean complet = true;
        for (String f : new String[]{"domaine.txt", "points.txt", "pistes.txt", "remontees.txt"})
            if (!Files.isRegularFile(dossier.resolve(f))) { rapport.erreur(f + " : fichier obligatoire absent"); complet = false; }
        if (!complet) return null;

        DomaineSkiable d = lireDomaine(dossier.resolve("domaine.txt"), dossier, rapport);
        Set<String> rejetes = new HashSet<>();               // identifiants refusés : on évite les erreurs en cascade
        chargerPoints(d, dossier.resolve("points.txt"), rapport, rejetes);
        chargerPistes(d, dossier.resolve("pistes.txt"), rapport, rejetes);
        chargerRemontees(d, dossier.resolve("remontees.txt"), rapport, rejetes);
        if (Files.isRegularFile(dossier.resolve("services.txt"))) chargerServices(d, dossier.resolve("services.txt"), rapport, rejetes);
        if (Files.isRegularFile(dossier.resolve("etat.txt"))) chargerEtat(d, dossier.resolve("etat.txt"), rapport, rejetes);
        return d;
    }

    // ---------------------------------------------------------------- domaine.txt (nom=..., description=...)
    private DomaineSkiable lireDomaine(Path f, Path dossier, RapportValidation rapport) {
        String nom = null, desc = "";
        List<String> lignes = lireBrut(f, rapport);
        for (String l : lignes) {
            l = l.trim();
            if (l.isEmpty() || l.startsWith("#")) continue;
            int egal = l.indexOf('=');
            if (egal < 0) { rapport.erreur("domaine.txt : ligne illisible (« nom=... » attendu) : " + l); continue; }
            String cle = l.substring(0, egal).trim(), val = l.substring(egal + 1).trim();
            if (cle.equals("nom")) nom = val; else if (cle.equals("description")) desc = val;
        }
        if (nom == null || nom.isEmpty()) {
            rapport.erreur("domaine.txt : nom obligatoire absent");
            nom = dossier.getFileName().toString();
        }
        return new DomaineSkiable(nom, desc);
    }

    // ---------------------------------------------------------------- points.txt
    private void chargerPoints(DomaineSkiable d, Path f, RapportValidation r, Set<String> rejetes) {
        List<Ligne> lignes = lire(f, r);
        if (lignes.isEmpty()) r.erreur("points.txt : fichier vide");
        for (Ligne l : lignes) {
            try {
                l.colonnes(4, 4);
                d.ajouterPoint(new Point(l.texte(0, "identifiant"), l.c[1], l.entier(2, "altitude", 0), l.ouiNon(3, "basDeStation")));
            } catch (FormatFichierException | DonneesInvalidesException e) { erreur(d, r, l, e, rejetes); }
        }
    }

    // ---------------------------------------------------------------- pistes.txt
    private void chargerPistes(DomaineSkiable d, Path f, RapportValidation r, Set<String> rejetes) {
        List<Ligne> lignes = lire(f, r);
        if (lignes.isEmpty()) r.erreur("pistes.txt : fichier vide");
        for (Ligne l : lignes) {
            try {
                l.colonnes(9, 9);
                if (reference(l, rejetes, 2, 3)) continue;
                Point o = d.getPoint(l.texte(2, "origine")), dest = d.getPoint(l.texte(3, "destination"));
                if (o == dest) throw new DonneesInvalidesException("origine et destination identiques (" + o.getId() + ")");
                Niveau niveau = l.enumeration(4, "niveau", Niveau.class);
                TypePiste type = l.enumeration(5, "type de piste", TypePiste.class);
                int longueur = l.entier(6, "longueur", 0), denivele = l.entierSigne(7, "dénivelé");
                int duree;
                if (l.c[8].isEmpty()) {
                    duree = parametres.estimerDuree(niveau, longueur);
                    r.avertissement(l.lieu() + " : durée absente, estimée à " + duree + " min");              // V10
                } else duree = l.entier(8, "durée", 0);
                d.ajouterLiaison(new Piste(l.texte(0, "identifiant"), l.c[1], o, dest, niveau, type, longueur, denivele, duree));
            } catch (FormatFichierException | DonneesInvalidesException | PointInconnuException e) { erreur(d, r, l, e, rejetes); }
        }
    }

    // ---------------------------------------------------------------- remontees.txt
    private void chargerRemontees(DomaineSkiable d, Path f, RapportValidation r, Set<String> rejetes) {
        List<Ligne> lignes = lire(f, r);
        if (lignes.isEmpty()) r.erreur("remontees.txt : fichier vide");
        for (Ligne l : lignes) {
            try {
                l.colonnes(10, 10);
                if (reference(l, rejetes, 2, 3)) continue;
                Point o = d.getPoint(l.texte(2, "origine")), dest = d.getPoint(l.texte(3, "destination"));
                if (o == dest) throw new DonneesInvalidesException("origine et destination identiques (" + o.getId() + ")");
                TypeRemontee type = l.enumeration(4, "type de remontée", TypeRemontee.class);
                int longueur = l.entier(5, "longueur", 0), denivele = l.entierSigne(6, "dénivelé");
                int duree = l.entier(7, "durée", 0), attente = l.entier(8, "attente", 0);
                if (l.c[9].isEmpty()) throw new FormatFichierException("capacité absente");                   // V7
                int capacite = l.entier(9, "capacité", Integer.MIN_VALUE);
                if (capacite == 0) throw new FormatFichierException("capacité nulle");                         // V7
                if (capacite < 0) throw new FormatFichierException("capacité négative (" + capacite + ")");
                if (capacite < 100 || capacite > 5000)
                    r.avertissement(l.lieu() + " : capacité " + capacite + " hors de l'intervalle plausible (100 à 5000 skieurs/h)");   // V10
                d.ajouterLiaison(new Remontee(l.texte(0, "identifiant"), l.c[1], o, dest, type, longueur, denivele, duree, attente, capacite));
            } catch (FormatFichierException | DonneesInvalidesException | PointInconnuException e) { erreur(d, r, l, e, rejetes); }
        }
    }

    // ---------------------------------------------------------------- services.txt
    private void chargerServices(DomaineSkiable d, Path f, RapportValidation r, Set<String> rejetes) {
        Set<String> vus = new HashSet<>();
        for (Ligne l : lire(f, r)) {
            try {
                l.colonnes(4, 4);
                if (reference(l, rejetes, 3)) continue;
                String id = l.texte(0, "identifiant");
                if (!vus.add(id)) throw new DonneesInvalidesException("identifiant de service en double : " + id);
                d.ajouterService(new Service(id, l.c[1], l.enumeration(2, "type de service", TypeService.class), d.getPoint(l.texte(3, "point"))));
            } catch (FormatFichierException | DonneesInvalidesException | PointInconnuException e) { erreur(d, r, l, e, rejetes); }
        }
    }

    // ---------------------------------------------------------------- etat.txt (idLiaison;etat;motif)
    private void chargerEtat(DomaineSkiable d, Path f, RapportValidation r, Set<String> rejetes) {
        for (Ligne l : lire(f, r)) {
            try {
                l.colonnes(2, 3);
                Liaison liaison = d.getLiaison(l.texte(0, "idLiaison"));
                String etat = l.texte(1, "état").toUpperCase();
                if (etat.equals("FERMEE")) liaison.fermer(l.c.length > 2 ? l.c[2] : "");
                else if (!etat.equals("OUVERTE")) throw new FormatFichierException("état inconnu : « " + l.c[1] + " » (OUVERTE ou FERMEE attendu)");
            } catch (FormatFichierException | LiaisonInconnueException e) { erreur(d, r, l, e, rejetes); }
        }
    }

    /** Écrit etat.txt avec les liaisons fermées (sauvegarde de l'état courant). */
    public void sauvegarderEtat(DomaineSkiable d, Path dossier) throws IOException {
        List<String> lignes = new ArrayList<>();
        lignes.add("idLiaison;etat;motif");
        for (Liaison l : d.getLiaisons()) if (!l.estOuverte()) lignes.add(l.getId() + ";FERMEE;" + l.getMotifFermeture());
        Files.write(dossier.resolve("etat.txt"), lignes, StandardCharsets.UTF_8);
    }

    // ---------------------------------------------------------------- scénarios de demande
    /** demandes_*.txt (origine;destination;debit). Une erreur => avertissement et scénario ignoré (null). */
    public ScenarioDemande chargerDemandes(DomaineSkiable d, Path fichier, RapportValidation rapport) {
        String nom = fichier.getFileName().toString().replaceFirst("^demandes_", "").replaceFirst("\\.txt$", "");
        ScenarioDemande s = new ScenarioDemande(nom);
        boolean ok = true;
        for (Ligne l : lire(fichier, rapport)) {
            try {
                l.colonnes(3, 3);
                s.ajouter(new Demande(d.getPoint(l.texte(0, "origine")), d.getPoint(l.texte(1, "destination")), l.entier(2, "débit", 1)));
            } catch (FormatFichierException | PointInconnuException e) {
                rapport.avertissement(l.lieu() + " : " + e.getMessage() + " (scénario " + nom + " ignoré)"); ok = false;
            }
        }
        return ok && !s.getDemandes().isEmpty() ? s : null;
    }

    // ---------------------------------------------------------------- outils
    /** Consigne l'erreur ; l'identifiant n'est "rejeté" que s'il n'existe pas déjà (un doublon ne rejette pas l'original). */
    private void erreur(DomaineSkiable d, RapportValidation r, Ligne l, Exception e, Set<String> rejetes) {
        r.erreur(l.lieu() + " : " + e.getMessage());
        boolean existe = true;
        try { d.getPoint(l.id()); } catch (PointInconnuException x) {
            try { d.getLiaison(l.id()); } catch (LiaisonInconnueException y) { existe = false; }
        }
        if (!existe) rejetes.add(l.id());
    }

    /** Vrai si la ligne cite un identifiant déjà rejeté : elle est alors ignorée sans nouvelle erreur. */
    private boolean reference(Ligne l, Set<String> rejetes, int... colonnes) {
        for (int i : colonnes) if (rejetes.contains(l.c[i])) { rejetes.add(l.id()); return true; }
        return false;
    }

    private List<String> lireBrut(Path f, RapportValidation r) {
        try { return Files.readAllLines(f, StandardCharsets.UTF_8); }
        catch (IOException e) { r.erreur(f.getFileName() + " : fichier illisible (" + e.getMessage() + ")"); return new ArrayList<>(); }
    }

    private List<Ligne> lire(Path f, RapportValidation r) {
        List<Ligne> res = new ArrayList<>();
        List<String> lignes = lireBrut(f, r);
        for (int i = 1; i < lignes.size(); i++) {               // i = 0 : en-tête (ligne 1)
            String t = lignes.get(i).trim();
            if (t.isEmpty() || t.startsWith("#")) continue;
            res.add(new Ligne(f.getFileName().toString(), i + 1, t.split(";", -1)));
        }
        for (Ligne l : res) for (int j = 0; j < l.c.length; j++) l.c[j] = l.c[j].trim();
        return res;
    }
}
