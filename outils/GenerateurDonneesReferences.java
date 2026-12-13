import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Génère les jeux de données SnowRide au format du livrable 3 et calcule les
 * résultats de référence du plan de tests.
 *
 * <p>Programme autonome, indépendant de l'application SnowRide : il sert uniquement
 * à produire les fichiers de test (D1 à D6) et les résultats attendus. Traduction
 * fidèle du script Python {@code generer_donnees_et_references.py}.</p>
 *
 * <p>Utilisation (Java 11 ou plus) :</p>
 * <pre>
 *   java GenerateurDonneesReferences.java [dossier_de_sortie]
 * </pre>
 * <p>Sans argument, les fichiers sont écrits dans {@code ./jeux_de_donnees/}.
 * Attention : ce dossier est supprimé puis recréé à chaque exécution.</p>
 *
 * <p>Les domaines D5 et D6 sont tirés au sort avec une graine fixe. Pour obtenir
 * exactement les mêmes fichiers que la version Python, la classe {@link PyRandom}
 * reproduit le générateur de nombres pseudo-aléatoires de Python
 * (Mersenne Twister, {@code seed}, {@code randrange}, {@code randint}).</p>
 */
public final class GenerateurDonneesReferences {

    private GenerateurDonneesReferences() { }

    /** Capacité « infinie » d'une piste (une piste n'a pas de limite de débit). */
    static final long INF = Long.MAX_VALUE;
    /** Capacité utilisée dans le réseau de flot à la place de l'infini. */
    private static final long CAP_FLOT_INFINIE = 1_000_000_000L;
    /** Nom du sommet puits ajouté au réseau de flot. */
    private static final String PUITS = "SINK";

    private static final String[] NIVS = {"VERTE", "BLEUE", "ROUGE", "NOIRE"};
    private static final String[] RTYPES = {"TELESKI", "TELESIEGE", "TELECABINE", "TELEPHERIQUE"};
    private static final Map<String, Integer> NV = new HashMap<>();
    static {
        NV.put("VERTE", 1);
        NV.put("BLEUE", 2);
        NV.put("ROUGE", 3);
        NV.put("NOIRE", 4);
    }

    /** Dossier racine des jeux de données générés. */
    private static Path racine = Paths.get("jeux_de_donnees");

    // =====================================================================
    //  Outils de construction des lignes de fichiers
    // =====================================================================

    /** Construit une ligne de données (équivalent d'un tuple Python). */
    static Object[] row(Object... valeurs) {
        return valeurs;
    }

    /** Construit une liste modifiable de lignes. */
    static List<Object[]> rows(Object[]... lignes) {
        return new ArrayList<>(Arrays.asList(lignes));
    }

    /** Copie profonde d'une liste de lignes. */
    static List<Object[]> copie(List<Object[]> source) {
        List<Object[]> res = new ArrayList<>();
        for (Object[] r : source) {
            res.add(r.clone());
        }
        return res;
    }

    // =====================================================================
    //  Écriture des fichiers
    // =====================================================================

    /** Écrit un fichier texte UTF-8 en créant les dossiers manquants. */
    static void ecrire(Path chemin, String texte) throws IOException {
        Files.createDirectories(chemin.getParent());
        Files.write(chemin, texte.getBytes(StandardCharsets.UTF_8));
    }

    /** Assemble des lignes au format « champ;champ;... » (une ligne par enregistrement). */
    static String assembler(String entete, List<Object[]> lignes) {
        StringBuilder sb = new StringBuilder(entete).append('\n');
        for (Object[] r : lignes) {
            for (int i = 0; i < r.length; i++) {
                if (i > 0) {
                    sb.append(';');
                }
                sb.append(r[i]);
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * Écrit les fichiers d'un domaine dans {@code racine/name/}.
     *
     * @param svc      services (null : pas de fichier services.txt)
     * @param etat     états des liaisons (null : pas de fichier etat.txt)
     * @param demandes fichiers de demandes à écrire, par nom de fichier (peut être null)
     */
    static void ecrireDomaine(String name, String nom, String desc,
                              List<Object[]> pts, List<Object[]> pis, List<Object[]> rem,
                              List<Object[]> svc, List<Object[]> etat,
                              Map<String, List<Object[]>> demandes) throws IOException {
        Path d = racine.resolve(name);
        ecrire(d.resolve("domaine.txt"), "nom=" + nom + "\ndescription=" + desc + "\n");
        ecrire(d.resolve("points.txt"), assembler("id;nom;altitude;basDeStation", pts));
        ecrire(d.resolve("pistes.txt"), assembler("id;nom;origine;destination;niveau;type;longueur;denivele;duree", pis));
        ecrire(d.resolve("remontees.txt"), assembler("id;nom;origine;destination;type;longueur;denivele;duree;attente;capacite", rem));
        if (svc != null) {
            ecrire(d.resolve("services.txt"), assembler("id;nom;type;point", svc));
        }
        if (etat != null) {
            ecrire(d.resolve("etat.txt"), assembler("idLiaison;etat;motif", etat));
        }
        if (demandes != null) {
            for (Map.Entry<String, List<Object[]>> e : demandes.entrySet()) {
                ecrire(d.resolve(e.getKey()), assembler("origine;destination;debit", e.getValue()));
            }
        }
    }

    /** Supprime un dossier et son contenu. */
    static void supprimerRecursivement(Path dossier) throws IOException {
        try (Stream<Path> s = Files.walk(dossier)) {
            List<Path> chemins = s.sorted(Comparator.reverseOrder()).collect(Collectors.toList());
            for (Path p : chemins) {
                Files.delete(p);
            }
        }
    }

    // =====================================================================
    //  Générateur pseudo-aléatoire compatible Python
    // =====================================================================

    /**
     * Reproduction du module {@code random} de Python (CPython) pour les entiers :
     * Mersenne Twister MT19937 initialisé par {@code random.seed(int)}, avec
     * {@code randrange} et {@code randint}. Garantit les mêmes tirages que Python.
     */
    static final class PyRandom {
        private static final int N = 624;
        private static final int M = 397;
        private final int[] mt = new int[N];
        private int index;

        /** Équivalent de {@code random.seed(graine)} pour un entier positif. */
        PyRandom(long graine) {
            long a = Math.abs(graine);
            int[] cle = (a >>> 32) == 0
                    ? new int[]{(int) a}
                    : new int[]{(int) a, (int) (a >>> 32)};
            initGenrand(19650218);
            int i = 1;
            int j = 0;
            for (int k = Math.max(N, cle.length); k > 0; k--) {
                mt[i] = (mt[i] ^ ((mt[i - 1] ^ (mt[i - 1] >>> 30)) * 1664525)) + cle[j] + j;
                i++;
                j++;
                if (i >= N) {
                    mt[0] = mt[N - 1];
                    i = 1;
                }
                if (j >= cle.length) {
                    j = 0;
                }
            }
            for (int k = N - 1; k > 0; k--) {
                mt[i] = (mt[i] ^ ((mt[i - 1] ^ (mt[i - 1] >>> 30)) * 1566083941)) - i;
                i++;
                if (i >= N) {
                    mt[0] = mt[N - 1];
                    i = 1;
                }
            }
            mt[0] = 0x80000000;
            index = N;
        }

        private void initGenrand(int s) {
            mt[0] = s;
            for (int i = 1; i < N; i++) {
                mt[i] = 1812433253 * (mt[i - 1] ^ (mt[i - 1] >>> 30)) + i;
            }
            index = N;
        }

        private void regenerer() {
            int kk;
            int y;
            for (kk = 0; kk < N - M; kk++) {
                y = (mt[kk] & 0x80000000) | (mt[kk + 1] & 0x7fffffff);
                mt[kk] = mt[kk + M] ^ (y >>> 1) ^ ((y & 1) != 0 ? 0x9908b0df : 0);
            }
            for (; kk < N - 1; kk++) {
                y = (mt[kk] & 0x80000000) | (mt[kk + 1] & 0x7fffffff);
                mt[kk] = mt[kk + (M - N)] ^ (y >>> 1) ^ ((y & 1) != 0 ? 0x9908b0df : 0);
            }
            y = (mt[N - 1] & 0x80000000) | (mt[0] & 0x7fffffff);
            mt[N - 1] = mt[M - 1] ^ (y >>> 1) ^ ((y & 1) != 0 ? 0x9908b0df : 0);
            index = 0;
        }

        /** Prochain entier 32 bits (non signé, stocké dans un int). */
        private int suivant() {
            if (index >= N) {
                regenerer();
            }
            int y = mt[index++];
            y ^= (y >>> 11);
            y ^= (y << 7) & 0x9d2c5680;
            y ^= (y << 15) & 0xefc60000;
            y ^= (y >>> 18);
            return y;
        }

        /** Équivalent de {@code _randbelow(n)} : entier uniforme dans [0, n[. */
        private int sousBorne(int n) {
            int k = 32 - Integer.numberOfLeadingZeros(n);
            int r = suivant() >>> (32 - k);
            while (r >= n) {
                r = suivant() >>> (32 - k);
            }
            return r;
        }

        /** Équivalent de {@code random.randrange(stop)}. */
        int randrange(int stop) {
            return sousBorne(stop);
        }

        /** Équivalent de {@code random.randrange(start, stop, step)} (step &gt; 0). */
        int randrange(int start, int stop, int step) {
            int n = (stop - start + step - 1) / step;
            return start + step * sousBorne(n);
        }

        /** Équivalent de {@code random.randint(a, b)} (bornes incluses). */
        int randint(int a, int b) {
            return a + sousBorne(b - a + 1);
        }
    }

    // =====================================================================
    //  Jeux de données D1 à D6
    // =====================================================================

    static final List<Object[]> D1_PTS = rows(
            row("A", "Village", 1000, "oui"), row("B", "Mi-pente", 1600, "non"),
            row("C", "Sommet Nord", 2200, "non"), row("D", "Col", 2000, "non"),
            row("E", "Refuge du Lac", 1700, "non"));
    static final List<Object[]> D1_REM = rows(
            row("R1", "Télécabine du Village", "A", "B", "TELECABINE", 2000, 600, 6, 4, 2000),
            row("R2", "Télésiège Nord", "B", "C", "TELESIEGE", 1700, 600, 8, 3, 1800),
            row("R3", "Téléski du Col", "B", "D", "TELESKI", 1000, 400, 5, 2, 700));
    static final List<Object[]> D1_PIS = rows(
            row("P1", "Combe Rouge", "C", "B", "ROUGE", "ALPINE", 2300, -600, 7),
            row("P2", "Couloir Noir", "C", "B", "NOIRE", "ALPINE", 1900, -600, 5),
            row("P3", "Grande Bleue", "B", "A", "BLEUE", "ALPINE", 2600, -600, 9),
            row("P4", "Retour Vert", "B", "A", "VERTE", "ALPINE", 3200, -600, 14),
            row("P5", "Bleue du Col", "D", "E", "BLEUE", "ALPINE", 1500, -300, 6),
            row("P6", "Verte du Refuge", "E", "B", "VERTE", "ALPINE", 900, -100, 5),
            row("P7", "Rouge du Col", "C", "D", "ROUGE", "ALPINE", 1200, -200, 6));
    static final List<Object[]> D1_SVC = rows(
            row("SV1", "Sanitaires du Village", "SANITAIRES", "A"),
            row("SV2", "Restaurant du Refuge", "RESTAURANT", "E"),
            row("SV3", "Salle hors-sac de Mi-pente", "SALLE_HORS_SAC", "B"));
    /** Demandes du scénario de pointe : (origine, destination, débit). */
    static final List<Object[]> PIC = rows(row("A", "C", 1200), row("A", "D", 500), row("A", "E", 300));

    // ---- D3 : mini-domaine valide servant de base aux dossiers invalides
    static final List<Object[]> M_PTS = rows(
            row("A", "Bas", 1000, "oui"), row("B", "Milieu", 1500, "non"), row("C", "Haut", 1800, "non"));
    static final List<Object[]> M_REM = rows(
            row("R1", "Télésiège", "A", "B", "TELESIEGE", 1000, 500, 5, 2, 1500),
            row("R2", "Télécabine", "B", "C", "TELECABINE", 800, 300, 4, 2, 1200));
    static final List<Object[]> M_PIS = rows(
            row("P1", "Piste Rouge", "C", "A", "ROUGE", "ALPINE", 2500, -800, 9),
            row("P2", "Piste Bleue", "B", "A", "BLEUE", "ALPINE", 1500, -500, 6));

    // ---- D4 : domaine « Limites »
    static final List<Object[]> D4_PTS = rows(
            row("B1", "Gare Ouest", 1000, "oui"), row("B2", "Gare Est", 1000, "oui"),
            row("PL", "Plateau", 1500, "non"), row("CR", "Crête", 1800, "non"),
            row("CU", "Cuvette", 1300, "non"), row("IS", "Chalet isolé", 1400, "non"),
            row("C1", "Col haut", 1900, "non"), row("C2", "Col bas", 1900, "non"));
    static final List<Object[]> D4_REM = rows(
            row("R1", "Télésiège Ouest", "B1", "PL", "TELESIEGE", 2000, 500, 7, 3, 1500),
            row("R2", "Télécabine Est", "B2", "CR", "TELECABINE", 2200, 800, 6, 4, 1800),
            row("R3", "Téléphérique du Plateau", "PL", "CR", "TELEPHERIQUE", 1500, 300, 5, 5, 800));
    static final List<Object[]> D4_PIS = rows(
            row("P1", "Bleue du Plateau", "PL", "B1", "BLEUE", "ALPINE", 2600, -500, 8),
            row("P2", "Bleue du Plateau bis", "PL", "B1", "BLEUE", "ALPINE", 2600, -500, 8),
            row("P3", "Verte de la Crête", "CR", "B2", "VERTE", "ALPINE", 4200, -800, 12),
            row("P4", "Noire de la Crête", "CR", "PL", "NOIRE", "ALPINE", 1400, -300, 4),
            row("P5", "Verte de la Cuvette", "PL", "CU", "VERTE", "ALPINE", 900, -200, 3),
            row("P6", "Plate du Col", "C1", "C2", "ROUGE", "ALPINE", 800, 0, 5));
    static final List<Object[]> D4_SVC = rows(
            row("S1", "Sanitaires du Chalet", "SANITAIRES", "IS"),
            row("S2", "Restaurant du Chalet", "RESTAURANT", "IS"),
            row("S3", "Restaurant de la Crête", "RESTAURANT", "CR"));

    // ---- D5 et D6 : domaines générés (remplis par genererDonnees)
    static final int LV = 5;
    static final int PW = 8;
    static final int L6 = 10;
    static final int W6 = 50;
    static List<Object[]> d5pts = new ArrayList<>();
    static List<Object[]> d5pis = new ArrayList<>();
    static List<Object[]> d5rem = new ArrayList<>();
    static List<Object[]> d5svc = new ArrayList<>();
    static List<Object[]> d6pts = new ArrayList<>();
    static List<Object[]> d6pis = new ArrayList<>();
    static List<Object[]> d6rem = new ArrayList<>();

    /** Un dossier de test D3 : copie modifiable du mini-domaine valide. */
    static final class Cas {
        List<Object[]> pts = copie(M_PTS);
        List<Object[]> pis = copie(M_PIS);
        List<Object[]> rem = copie(M_REM);
        List<Object[]> svc = new ArrayList<>();
        List<Object[]> etat = null;
    }

    private static void cas(Map<String, Cas> cases, String nom, Consumer<Cas> modification) {
        Cas c = new Cas();
        modification.accept(c);
        cases.put(nom, c);
    }

    /** Construit les dossiers invalides (E..) et les avertissements (W..) de D3. */
    static Map<String, Cas> construireCasD3() {
        Map<String, Cas> cases = new LinkedHashMap<>();
        cases.put("M0_domaine_valide", new Cas());
        cas(cases, "E02_colonnes_manquantes", c -> c.pis.set(0, row("P1", "Piste Rouge", "C", "A", "ROUGE", "ALPINE", 2500, -800)));
        cas(cases, "E03_valeur_non_numerique", c -> c.pts.set(1, row("B", "Milieu", "abc", "non")));
        cas(cases, "E04_valeur_negative", c -> c.pis.set(1, row("P2", "Piste Bleue", "B", "A", "BLEUE", "ALPINE", 1500, -500, -6)));
        cas(cases, "E05_niveau_inconnu", c -> c.pis.set(1, row("P2", "Piste Bleue", "B", "A", "VIOLETTE", "ALPINE", 1500, -500, 6)));
        cas(cases, "E06_etat_inconnu", c -> c.etat = rows(row("P2", "CASSEE", "")));
        cas(cases, "E07_capacite_absente", c -> c.rem.set(0, row("R1", "Télésiège", "A", "B", "TELESIEGE", 1000, 500, 5, 2, "")));
        cas(cases, "E08_capacite_nulle", c -> c.rem.set(0, row("R1", "Télésiège", "A", "B", "TELESIEGE", 1000, 500, 5, 2, 0)));
        cas(cases, "E09_identifiant_double", c -> c.pts.add(row("B", "Doublon", 1500, "non")));
        cas(cases, "E10_point_inexistant", c -> c.pis.set(1, row("P2", "Piste Bleue", "B", "Z", "BLEUE", "ALPINE", 1500, -500, 6)));
        cas(cases, "E11_origine_egale_destination", c -> c.pis.set(1, row("P2", "Piste Bleue", "B", "B", "BLEUE", "ALPINE", 1500, -500, 6)));
        cas(cases, "E12_piste_qui_monte", c -> c.pis.set(1, row("P2", "Piste Bleue", "A", "B", "BLEUE", "ALPINE", 1500, 500, 6)));
        cas(cases, "E13_remontee_qui_descend", c -> c.rem.set(0, row("R1", "Télésiège", "B", "A", "TELESIEGE", 1000, -500, 5, 2, 1500)));
        cas(cases, "E14_etat_liaison_inconnue", c -> c.etat = rows(row("P99", "FERMEE", "Neige")));
        cas(cases, "E15_erreurs_multiples", c -> {
            c.pts.add(row("B", "Doublon", 1500, "non"));                                              // identifiant en double (points.txt ligne 5)
            c.pis.set(1, row("P2", "Piste Bleue", "B", "Z", "BLEUE", "ALPINE", 1500, -500, 6));       // point inexistant (ligne 3)
        });
        cas(cases, "W01_altitudes_egales", c -> {
            c.pts.set(2, row("C", "Haut", 1500, "non"));
            c.rem.set(1, row("R2", "Télécabine", "B", "C", "TELECABINE", 800, 0, 4, 2, 1200));
            c.pis.set(0, row("P1", "Piste Rouge", "C", "A", "ROUGE", "ALPINE", 2500, -500, 9));
        });
        cas(cases, "W02_denivele_incoherent", c -> c.pis.set(1, row("P2", "Piste Bleue", "B", "A", "BLEUE", "ALPINE", 1500, -300, 6)));
        cas(cases, "W03_duree_estimee", c -> c.pis.set(1, row("P2", "Piste Bleue", "B", "A", "BLEUE", "ALPINE", 1500, -500, "")));
        cas(cases, "W04_capacite_hors_plage", c -> c.rem.set(0, row("R1", "Télésiège", "A", "B", "TELESIEGE", 1000, 500, 5, 2, 50)));
        cas(cases, "W05_aucun_bas_de_station", c -> c.pts.set(0, row("A", "Bas", 1000, "non")));
        cas(cases, "W06_point_isole", c -> c.pts.add(row("D", "Chalet isolé", 1400, "non")));
        cas(cases, "W07_point_pendant", c -> {
            c.pts.add(row("D", "Replat", 1200, "non"));
            c.pis.add(row("P3", "Piste du Replat", "B", "D", "VERTE", "ALPINE", 800, -300, 4));
        });
        cas(cases, "W08_plusieurs_composantes", c -> {
            c.pts.addAll(Arrays.asList(row("D", "Cime", 1500, "non"), row("E", "Combe", 1300, "non"), row("F", "Fond", 1100, "non")));
            c.pis.addAll(Arrays.asList(row("P3", "Piste Cime", "D", "E", "BLEUE", "ALPINE", 900, -200, 4),
                    row("P4", "Piste Combe", "E", "F", "BLEUE", "ALPINE", 900, -200, 4)));
            c.rem.add(row("R3", "Remontée Fond", "F", "D", "TELESKI", 1100, 400, 5, 2, 900));
        });
        return cases;
    }

    /** Génère tous les fichiers de données (D1 à D6) dans le dossier {@link #racine}. */
    static void genererDonnees() throws IOException {
        if (Files.isDirectory(racine)) {
            supprimerRecursivement(racine);
        }

        // ---- D1 / D2 (livrable 3, section 4.4)
        ecrireDomaine("D1_station_du_lac", "Station du Lac", "Domaine fictif nominal (5 points, 10 liaisons)",
                D1_PTS, D1_PIS, D1_REM, D1_SVC, null, null);
        Map<String, List<Object[]>> demandes = new LinkedHashMap<>();
        demandes.put("demandes_pic.txt", PIC);
        ecrireDomaine("D2_station_du_lac_pic", "Station du Lac (scénario de pointe)", "D1 et demandes_pic.txt",
                D1_PTS, D1_PIS, D1_REM, D1_SVC, null, demandes);

        // ---- D3 : dossiers invalides
        for (Map.Entry<String, Cas> e : construireCasD3().entrySet()) {
            Cas c = e.getValue();
            ecrireDomaine("D3_invalides/" + e.getKey(), "Mini " + e.getKey(), "Domaine de test : " + e.getKey(),
                    c.pts, c.pis, c.rem, c.svc, c.etat, null);
        }
        // E01 : fichier points.txt absent
        ecrireDomaine("D3_invalides/E01_fichier_absent", "Mini E01", "points.txt absent",
                M_PTS, M_PIS, M_REM, new ArrayList<>(), null, null);
        Files.delete(racine.resolve("D3_invalides/E01_fichier_absent/points.txt"));

        // ---- D4 : domaine « Limites »
        ecrireDomaine("D4_limites", "Domaine Limites",
                "Cas limites : multigraphe, 2 bas de station, puits, composantes, point isolé, piste plate",
                D4_PTS, D4_PIS, D4_REM, D4_SVC, rows(row("P4", "FERMEE", "Avalanche")), null);

        // ---- D5 : Val Blanc (40 points)
        PyRandom rnd = new PyRandom(5);
        d5pts = new ArrayList<>();
        d5pis = new ArrayList<>();
        d5rem = new ArrayList<>();
        for (int k = 0; k < LV; k++) {
            for (int j = 0; j < PW; j++) {
                d5pts.add(row("V" + k + "_" + j, "Point " + k + "-" + j, 1000 + 250 * k, (k == 0 && j < 2) ? "oui" : "non"));
            }
        }
        int n = 0;
        for (int k = 1; k < LV; k++) {
            for (int j = 0; j < PW; j++) {
                n++;
                int dst = rnd.randrange(PW);
                d5pis.add(row("P" + n, "Piste " + n, "V" + k + "_" + j, "V" + (k - 1) + "_" + dst, NIVS[n % 4], "ALPINE",
                        rnd.randrange(900, 3500, 100), -250, rnd.randint(3, 14)));
            }
        }
        for (int e = 0; e < 6; e++) {
            n++;
            int k = rnd.randrange(1, LV, 1);
            int j = rnd.randrange(PW);
            int dst = (j + 3) % PW;
            d5pis.add(row("P" + n, "Piste " + n, "V" + k + "_" + j, "V" + (k - 1) + "_" + dst, NIVS[n % 4], "ALPINE",
                    rnd.randrange(900, 3500, 100), -250, rnd.randint(3, 14)));
        }
        int r = 0;
        for (int k = 0; k < LV - 1; k++) {
            for (int j = 0; j < PW; j++) {
                r++;
                int dst = rnd.randrange(PW);
                d5rem.add(row("R" + r, "Remontée " + r, "V" + k + "_" + j, "V" + (k + 1) + "_" + dst, RTYPES[r % 4],
                        rnd.randrange(800, 2600, 100), 250, rnd.randint(3, 9), rnd.randint(1, 6), rnd.randrange(600, 2500, 100)));
            }
        }
        d5svc = rows(row("S1", "Sanitaires bas", "SANITAIRES", "V0_0"), row("S2", "Restaurant mi-pente", "RESTAURANT", "V2_3"),
                row("S3", "Restaurant sommet", "RESTAURANT", "V4_5"), row("S4", "Salle hors-sac", "SALLE_HORS_SAC", "V2_6"),
                row("S5", "Sanitaires sommet", "SANITAIRES", "V4_1"), row("S6", "Poste de secours", "SECOURS", "V3_2"));
        ecrireDomaine("D5_val_blanc", "Val Blanc", "Domaine moyen généré (40 points)", d5pts, d5pis, d5rem, d5svc, null, null);

        // ---- D6 : volumineux (500 points, 1000 liaisons)
        rnd = new PyRandom(2026);
        d6pts = new ArrayList<>();
        d6pis = new ArrayList<>();
        d6rem = new ArrayList<>();
        for (int k = 0; k < L6; k++) {
            for (int j = 0; j < W6; j++) {
                d6pts.add(row("N" + k + "_" + j, "Point " + k + "-" + j, 1000 + 200 * k, (k == 0 && j < 3) ? "oui" : "non"));
            }
        }
        n = 0;
        for (int k = 1; k < L6; k++) {
            for (int j = 0; j < W6; j++) {
                n++;
                d6pis.add(row("P" + n, "Piste " + n, "N" + k + "_" + j, "N" + (k - 1) + "_" + rnd.randrange(W6), NIVS[n % 4], "ALPINE",
                        rnd.randrange(800, 4000, 100), -200, rnd.randint(3, 15)));
            }
        }
        for (int e = 0; e < 100; e++) {
            n++;
            int k = rnd.randrange(1, L6, 1);
            int j = rnd.randrange(W6);
            d6pis.add(row("P" + n, "Piste " + n, "N" + k + "_" + j, "N" + (k - 1) + "_" + rnd.randrange(W6), NIVS[n % 4], "ALPINE",
                    rnd.randrange(800, 4000, 100), -200, rnd.randint(3, 15)));
        }
        r = 0;
        for (int k = 0; k < L6 - 1; k++) {
            for (int j = 0; j < W6; j++) {
                r++;
                d6rem.add(row("R" + r, "Remontée " + r, "N" + k + "_" + j, "N" + (k + 1) + "_" + rnd.randrange(W6), RTYPES[r % 4],
                        rnd.randrange(800, 3000, 100), 200, rnd.randint(3, 9), rnd.randint(1, 6), rnd.randrange(500, 3000, 100)));
            }
        }
        ecrireDomaine("D6_volumineux", "Domaine Volumineux",
                "Domaine généré (500 points, 1000 liaisons) pour la performance",
                d6pts, d6pis, d6rem, new ArrayList<>(), null, null);
    }

    // =====================================================================
    //  Modèle : domaine skiable (graphe orienté, multigraphe)
    // =====================================================================

    /** Critère de coût d'une liaison pour la recherche de plus court chemin. */
    enum Critere { DUREE, LONGUEUR, NB_REMONTEES, DENIVELE }

    /** Point du domaine (sommet du graphe). */
    static final class Point {
        final String nom;
        final int altitude;
        final boolean basDeStation;

        Point(String nom, int altitude, boolean basDeStation) {
            this.nom = nom;
            this.altitude = altitude;
            this.basDeStation = basDeStation;
        }
    }

    /** Liaison orientée du domaine : une piste ou une remontée (arc du graphe). */
    static final class Lien {
        final String id;
        final boolean remontee;
        final String origine;
        final String destination;
        final String niveau;     // null pour une remontée
        final String type;
        final int longueur;
        final int denivele;
        final int duree;
        final int attente;
        final long capacite;     // INF pour une piste
        boolean ouvert = true;

        Lien(String id, boolean remontee, String origine, String destination, String niveau, String type,
             int longueur, int denivele, int duree, int attente, long capacite) {
            this.id = id;
            this.remontee = remontee;
            this.origine = origine;
            this.destination = destination;
            this.niveau = niveau;
            this.type = type;
            this.longueur = longueur;
            this.denivele = denivele;
            this.duree = duree;
            this.attente = attente;
            this.capacite = capacite;
        }

        /** Coût de la liaison selon le critère choisi. */
        long cout(Critere crit) {
            switch (crit) {
                case DUREE:
                    return duree + attente;
                case LONGUEUR:
                    return longueur;
                case NB_REMONTEES:
                    return remontee ? 1 : 0;
                case DENIVELE:
                    return Math.abs(denivele);
                default:
                    throw new IllegalArgumentException("Critère inconnu : " + crit);
            }
        }
    }

    /** Service du domaine (sanitaires, restaurant, poste de secours...) situé en un point. */
    static final class Service {
        final String id;
        final String nom;
        final String type;
        final String point;

        Service(String id, String nom, String type, String point) {
            this.id = id;
            this.nom = nom;
            this.type = type;
            this.point = point;
        }
    }

    /** Domaine skiable : points, liaisons (insertion ordonnée) et services. */
    static final class Domaine {
        final Map<String, Point> pts = new LinkedHashMap<>();
        final Map<String, Lien> liens = new LinkedHashMap<>();
        final List<Service> services = new ArrayList<>();

        Domaine(List<Object[]> pts, List<Object[]> pis, List<Object[]> rem, List<Object[]> svc, List<Object[]> etat) {
            for (Object[] p : pts) {
                this.pts.put((String) p[0], new Point((String) p[1], entier(p[2]), "oui".equals(p[3])));
            }
            for (Object[] p : pis) {
                String du = String.valueOf(p[8]);
                liens.put((String) p[0], new Lien((String) p[0], false, (String) p[2], (String) p[3], (String) p[4], (String) p[5],
                        entier(p[6]), entier(p[7]), du.isEmpty() ? 0 : entier(p[8]), 0, INF));
            }
            for (Object[] q : rem) {
                liens.put((String) q[0], new Lien((String) q[0], true, (String) q[2], (String) q[3], null, (String) q[4],
                        entier(q[5]), entier(q[6]), entier(q[7]), entier(q[8]), entier(q[9])));
            }
            for (Object[] x : svc) {
                services.add(new Service((String) x[0], (String) x[1], (String) x[2], (String) x[3]));
            }
            if (etat != null) {
                for (Object[] e : etat) {
                    if ("FERMEE".equals(e[1])) {
                        liens.get((String) e[0]).ouvert = false;
                    }
                }
            }
        }

        private static int entier(Object o) {
            return Integer.parseInt(String.valueOf(o));
        }

        long nbPistes() {
            return liens.values().stream().filter(l -> !l.remontee).count();
        }

        long nbRemontees() {
            return liens.values().stream().filter(l -> l.remontee).count();
        }
    }

    /** Filtre de recherche : liaisons fermées en plus de l'état, niveau maximal, types de remontées exclus. */
    static final class Filtre {
        static final Filtre AUCUN = new Filtre(Collections.<String>emptySet(), null, Collections.<String>emptySet());
        final Set<String> fermes;
        final String niveauMax;
        final Set<String> exclus;

        Filtre(Set<String> fermes, String niveauMax, Set<String> exclus) {
            this.fermes = fermes;
            this.niveauMax = niveauMax;
            this.exclus = exclus;
        }

        static Filtre fermes(String... ids) {
            return new Filtre(new HashSet<>(Arrays.asList(ids)), null, Collections.<String>emptySet());
        }

        static Filtre fermes(Collection<String> ids) {
            return new Filtre(new HashSet<>(ids), null, Collections.<String>emptySet());
        }

        static Filtre niveauMax(String niveau) {
            return new Filtre(Collections.<String>emptySet(), niveau, Collections.<String>emptySet());
        }

        static Filtre sansTypes(String... types) {
            return new Filtre(Collections.<String>emptySet(), null, new HashSet<>(Arrays.asList(types)));
        }

        /** Vrai si la liaison est utilisable compte tenu de son état et du filtre. */
        boolean accepte(Lien l) {
            if (!l.ouvert || fermes.contains(l.id)) {
                return false;
            }
            if (!l.remontee && niveauMax != null && NV.get(l.niveau) > NV.get(niveauMax)) {
                return false;
            }
            return !(l.remontee && exclus.contains(l.type));
        }
    }

    // =====================================================================
    //  Algorithmes de référence
    // =====================================================================

    /** Résultat de Dijkstra : distances (ordre de découverte) et dernière liaison empruntée. */
    static final class Resultat {
        final Map<String, Long> dist = new LinkedHashMap<>();
        final Map<String, Lien> pred = new HashMap<>();
    }

    private static final class Entree {
        final long d;
        final String n;

        Entree(long d, String n) {
            this.d = d;
            this.n = n;
        }
    }

    /** Dijkstra depuis {@code s} (tas binaire ; départage les égalités par nom de sommet). */
    static Resultat dijkstra(Domaine dom, String s, Critere crit, Filtre f) {
        Map<String, List<Lien>> sortants = new HashMap<>();
        for (Lien l : dom.liens.values()) {
            if (f.accepte(l)) {
                sortants.computeIfAbsent(l.origine, x -> new ArrayList<>()).add(l);
            }
        }
        Resultat res = new Resultat();
        res.dist.put(s, 0L);
        PriorityQueue<Entree> pq = new PriorityQueue<>(
                Comparator.<Entree>comparingLong(e -> e.d).thenComparing(e -> e.n));
        pq.add(new Entree(0, s));
        Set<String> fait = new HashSet<>();
        while (!pq.isEmpty()) {
            Entree e = pq.poll();
            if (!fait.add(e.n)) {
                continue;
            }
            for (Lien l : sortants.getOrDefault(e.n, Collections.<Lien>emptyList())) {
                long nd = e.d + l.cout(crit);
                Long actuel = res.dist.get(l.destination);
                if (actuel == null || nd < actuel) {
                    res.dist.put(l.destination, nd);
                    res.pred.put(l.destination, l);
                    pq.add(new Entree(nd, l.destination));
                }
            }
        }
        return res;
    }

    static Resultat dijkstra(Domaine dom, String s) {
        return dijkstra(dom, s, Critere.DUREE, Filtre.AUCUN);
    }

    /** Reconstruit la liste des identifiants de liaisons de {@code s} à {@code t}. */
    static List<String> chemin(Resultat r, String s, String t) {
        List<String> res = new ArrayList<>();
        String courant = t;
        while (!courant.equals(s)) {
            Lien l = r.pred.get(courant);
            if (l == null) {
                throw new IllegalArgumentException("Aucun chemin de " + s + " à " + t);
            }
            res.add(l.id);
            courant = l.origine;
        }
        Collections.reverse(res);
        return res;
    }

    /** Chemin, ou null si {@code t} n'est pas atteignable. */
    static List<String> cheminOuNull(Resultat r, String s, String t) {
        return r.pred.containsKey(t) ? chemin(r, s, t) : null;
    }

    /** Parcours en largeur : sommets atteignables depuis {@code s} (ou qui atteignent {@code s} si {@code inverse}). */
    static Set<String> atteignables(Domaine dom, String s, boolean inverse, Filtre f) {
        Map<String, List<String>> adj = new HashMap<>();
        for (Lien l : dom.liens.values()) {
            if (f.accepte(l)) {
                String a = inverse ? l.destination : l.origine;
                String b = inverse ? l.origine : l.destination;
                adj.computeIfAbsent(a, x -> new ArrayList<>()).add(b);
            }
        }
        Set<String> vus = new HashSet<>();
        vus.add(s);
        ArrayDeque<String> file = new ArrayDeque<>();
        file.add(s);
        while (!file.isEmpty()) {
            String u = file.poll();
            for (String v : adj.getOrDefault(u, Collections.<String>emptyList())) {
                if (vus.add(v)) {
                    file.add(v);
                }
            }
        }
        return vus;
    }

    /** Composantes connexes (graphe non orienté), chacune triée ; ordre de découverte des points. */
    static List<List<String>> composantes(Domaine dom, Filtre f) {
        Map<String, Set<String>> adj = new LinkedHashMap<>();
        for (String p : dom.pts.keySet()) {
            adj.put(p, new LinkedHashSet<>());
        }
        for (Lien l : dom.liens.values()) {
            if (f.accepte(l)) {
                adj.get(l.origine).add(l.destination);
                adj.get(l.destination).add(l.origine);
            }
        }
        Set<String> vus = new HashSet<>();
        List<List<String>> res = new ArrayList<>();
        for (String p : dom.pts.keySet()) {
            if (vus.contains(p)) {
                continue;
            }
            Set<String> c = new HashSet<>();
            c.add(p);
            ArrayDeque<String> file = new ArrayDeque<>();
            file.add(p);
            while (!file.isEmpty()) {
                String u = file.poll();
                for (String v : adj.get(u)) {
                    if (c.add(v)) {
                        file.add(v);
                    }
                }
            }
            vus.addAll(c);
            res.add(trie(c));
        }
        return res;
    }

    /** Résultat de l'étude d'impact d'une fermeture. */
    static final class Impact {
        final List<String> inaccessibles;
        final List<String> pieges;

        Impact(List<String> inaccessibles, List<String> pieges) {
            this.inaccessibles = inaccessibles;
            this.pieges = pieges;
        }

        Object[] tuple() {
            return new Object[]{inaccessibles, pieges};
        }
    }

    /**
     * Points inaccessibles depuis {@code ref} et points « pièges » (atteignables mais
     * dont on ne peut pas revenir à {@code ref}).
     */
    static Impact impact(Domaine dom, String ref, Filtre f) {
        Set<String> desc = atteignables(dom, ref, false, f);
        Set<String> asc = atteignables(dom, ref, true, f);
        Set<String> inacc = new HashSet<>(dom.pts.keySet());
        inacc.removeAll(desc);
        Set<String> pieges = new HashSet<>(desc);
        pieges.removeAll(asc);
        return new Impact(trie(inacc), trie(pieges));
    }

    /** Liaisons ouvertes dont la fermeture isole ou piège au moins un point. */
    static List<String> critiques(Domaine dom, String ref) {
        List<String> res = new ArrayList<>();
        for (Lien l : dom.liens.values()) {
            if (l.ouvert) {
                Impact i = impact(dom, ref, Filtre.fermes(l.id));
                if (!i.inaccessibles.isEmpty() || !i.pieges.isEmpty()) {
                    res.add(l.id);
                }
            }
        }
        return res;
    }

    /** Les deux services de ce type les plus proches de {@code s} : liste de (durée, idService). */
    static List<Object[]> plusProche(Domaine dom, String s, String type) {
        Resultat r = dijkstra(dom, s);
        List<Object[]> c = new ArrayList<>();
        for (Service x : dom.services) {
            if (x.type.equals(type) && r.dist.containsKey(x.point)) {
                c.add(new Object[]{r.dist.get(x.point), x.id});
            }
        }
        c.sort((a, b) -> {
            int cmp = Long.compare((Long) a[0], (Long) b[0]);
            return cmp != 0 ? cmp : ((String) a[1]).compareTo((String) b[1]);
        });
        return new ArrayList<>(c.subList(0, Math.min(2, c.size())));
    }

    /** Circuit de glisse : nombre de descentes, durée, liaisons empruntées. */
    static final class Circuit {
        final int nbDescentes;
        final long duree;
        final List<String> liaisons;

        Circuit(int nbDescentes, long duree, List<String> liaisons) {
            this.nbDescentes = nbDescentes;
            this.duree = duree;
            this.liaisons = liaisons;
        }

        Object[] tuple() {
            return new Object[]{nbDescentes, duree, liaisons};
        }
    }

    /**
     * Énumère par DFS tous les circuits partant de {@code s} et y revenant, sans reprendre
     * deux fois la même liaison et avec au moins une descente.
     */
    static List<Circuit> circuits(Domaine dom, String s, Filtre f) {
        Map<String, List<Lien>> sortants = new HashMap<>();
        for (Lien l : dom.liens.values()) {
            if (f.accepte(l)) {
                sortants.computeIfAbsent(l.origine, x -> new ArrayList<>()).add(l);
            }
        }
        List<Circuit> res = new ArrayList<>();
        dfs(s, s, sortants, new HashSet<>(), new ArrayList<>(), 0, 0, res);
        return res;
    }

    private static void dfs(String s, String u, Map<String, List<Lien>> sortants, Set<String> utilises,
                            List<String> chemin, long duree, int nbDesc, List<Circuit> res) {
        for (Lien l : sortants.getOrDefault(u, Collections.<Lien>emptyList())) {
            if (utilises.contains(l.id)) {
                continue;
            }
            long d2 = duree + l.cout(Critere.DUREE);
            int n2 = nbDesc + (l.remontee ? 0 : 1);
            chemin.add(l.id);
            if (l.destination.equals(s) && n2 >= 1) {
                res.add(new Circuit(n2, d2, new ArrayList<>(chemin)));
            }
            utilises.add(l.id);
            dfs(s, l.destination, sortants, utilises, chemin, d2, n2, res);
            utilises.remove(l.id);
            chemin.remove(chemin.size() - 1);
        }
    }

    // ---- capacité : affectation tout-ou-rien et Edmonds-Karp

    /**
     * Charge des remontées pour des demandes (origine, destination, débit), chaque demande
     * suivant son plus court chemin en durée. Résultat par remontée :
     * (charge, capacité, taux en %, état, attente estimée).
     */
    static Map<String, Object[]> charge(Domaine dom, List<Object[]> demandes, Filtre f, Map<String, Long> capov) {
        Map<String, Long> load = new LinkedHashMap<>();
        for (Object[] q : demandes) {
            String o = (String) q[0];
            String t = (String) q[1];
            long debit = ((Number) q[2]).longValue();
            Resultat r = dijkstra(dom, o, Critere.DUREE, f);
            if (!r.pred.containsKey(t)) {
                continue;
            }
            for (String lid : chemin(r, o, t)) {
                if (dom.liens.get(lid).remontee) {
                    load.merge(lid, debit, Long::sum);
                }
            }
        }
        Map<String, Object[]> res = new LinkedHashMap<>();
        for (Map.Entry<String, Long> e : load.entrySet()) {
            String lid = e.getKey();
            long ch = e.getValue();
            long cap = (capov != null && capov.containsKey(lid)) ? capov.get(lid) : dom.liens.get(lid).capacite;
            double tau = (double) ch / cap;
            String st = tau < 0.8 ? "FLUIDE" : (tau <= 1 ? "TENDUE" : "SATUREE");
            // En Python, max(0, x) renvoie l'entier 0 si x <= 0 : on conserve cette distinction d'affichage.
            Number attente = (tau - 1 > 0) ? (Number) arrondi1((tau - 1) * 60) : (Number) Integer.valueOf(0);
            res.put(lid, new Object[]{ch, cap, arrondi1(tau * 100), st, attente});
        }
        return res;
    }

    /** Résultat d'un flot maximum : valeur et coupe minimale (remontées saturées). */
    static final class Flot {
        final long valeur;
        final List<String> coupe;

        Flot(long valeur, List<String> coupe) {
            this.valeur = valeur;
            this.coupe = coupe;
        }

        Object[] tuple() {
            return new Object[]{valeur, coupe};
        }
    }

    /** Flot maximum (Edmonds-Karp) de {@code src} vers un ensemble de cibles reliées à un puits fictif. */
    static Flot fluxMax(Domaine dom, String src, List<String> cibles, Filtre f, Map<String, Long> capov) {
        Map<String, Map<String, Long>> cap = new HashMap<>();
        for (Lien l : dom.liens.values()) {
            if (f.accepte(l)) {
                long c = (capov != null && capov.containsKey(l.id)) ? capov.get(l.id) : l.capacite;
                ajouterArc(cap, l.origine, l.destination, c != INF ? c : CAP_FLOT_INFINIE);
            }
        }
        for (String t : cibles) {
            ajouterArc(cap, t, PUITS, CAP_FLOT_INFINIE);
        }
        long flow = 0;
        Map<String, String> par;
        while (true) {
            par = new LinkedHashMap<>();
            par.put(src, null);
            ArrayDeque<String> file = new ArrayDeque<>();
            file.add(src);
            while (!file.isEmpty() && !par.containsKey(PUITS)) {
                String u = file.poll();
                for (Map.Entry<String, Long> e : cap.getOrDefault(u, Collections.<String, Long>emptyMap()).entrySet()) {
                    String v = e.getKey();
                    if (!par.containsKey(v) && e.getValue() > 0) {
                        par.put(v, u);
                        file.add(v);
                    }
                }
            }
            if (!par.containsKey(PUITS)) {
                break;
            }
            long b = 1_000_000_000_000L;
            String v = PUITS;
            while (par.get(v) != null) {
                b = Math.min(b, cap.get(par.get(v)).get(v));
                v = par.get(v);
            }
            v = PUITS;
            while (par.get(v) != null) {
                String u = par.get(v);
                cap.get(u).merge(v, -b, Long::sum);
                cap.get(v).merge(u, b, Long::sum);
                v = u;
            }
            flow += b;
        }
        Set<String> x = par.keySet();
        List<String> coupe = new ArrayList<>();
        for (Lien l : dom.liens.values()) {
            if (f.accepte(l) && x.contains(l.origine) && !x.contains(l.destination) && l.remontee) {
                coupe.add(l.id);
            }
        }
        Collections.sort(coupe);
        return new Flot(flow, coupe);
    }

    private static void ajouterArc(Map<String, Map<String, Long>> cap, String u, String v, long c) {
        // cap[(u,v)] += c ; cap.setdefault((v,u), 0) ; les clés de cap.get(u) tiennent lieu d'adjacence
        cap.computeIfAbsent(u, k -> new LinkedHashMap<>()).merge(v, c, Long::sum);
        cap.computeIfAbsent(v, k -> new LinkedHashMap<>()).putIfAbsent(u, 0L);
    }

    /** Synthèse d'un scénario de demandes : taux max, remontées saturées, attente max, flot et coupe. */
    static Map<String, Object> bilan(Domaine dom, List<Object[]> demandes, Filtre f, Map<String, Long> capov,
                                     String src, List<String> cibles) {
        Map<String, Object[]> ch = charge(dom, demandes, f, capov);
        Map.Entry<String, Object[]> mx = null;
        long nsat = 0;
        Number att = 0;
        boolean premier = true;
        for (Map.Entry<String, Object[]> e : ch.entrySet()) {
            if (mx == null || (Double) e.getValue()[2] > (Double) mx.getValue()[2]) {
                mx = e;
            }
            if ("SATUREE".equals(e.getValue()[3])) {
                nsat++;
            }
            Number a = (Number) e.getValue()[4];
            if (premier || a.doubleValue() > att.doubleValue()) {
                att = a;
                premier = false;
            }
        }
        Flot fl = fluxMax(dom, src, cibles, f, capov);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("taux_max", mx == null ? null : new Object[]{mx.getKey(), mx.getValue()[2]});
        res.put("saturees", nsat);
        res.put("att_max", att);
        res.put("phi", fl.valeur);
        res.put("coupe", fl.coupe);
        return res;
    }

    static Map<String, Object> bilan(Domaine dom, List<Object[]> demandes, Filtre f, Map<String, Long> capov) {
        return bilan(dom, demandes, f, capov, "A", Arrays.asList("C", "D", "E"));
    }

    // =====================================================================
    //  Affichage « à la Python » (pour comparer facilement avec le script d'origine)
    // =====================================================================

    private static PrintStream sortie;

    /** Arrondi à une décimale, identique à {@code round(x, 1)} de Python. */
    static double arrondi1(double x) {
        return new BigDecimal(x).setScale(1, RoundingMode.HALF_EVEN).doubleValue();
    }

    /** Représentation d'un nombre flottant comme {@code repr(float)} de Python. */
    static String reprFlottant(double d) {
        String s = new BigDecimal(Double.toString(d)).toPlainString();
        return s.contains(".") ? s : s + ".0";
    }

    /** Représentation d'un objet au format de {@code repr()} de Python (tuples, listes, dictionnaires). */
    static String repr(Object o) {
        if (o == null) {
            return "None";
        }
        if (o instanceof String) {
            return "'" + ((String) o).replace("\\", "\\\\").replace("'", "\\'") + "'";
        }
        if (o instanceof Double) {
            return reprFlottant((Double) o);
        }
        if (o instanceof Object[]) {
            Object[] t = (Object[]) o;
            StringBuilder sb = new StringBuilder("(");
            for (int i = 0; i < t.length; i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(repr(t[i]));
            }
            return sb.append(t.length == 1 ? ",)" : ")").toString();
        }
        if (o instanceof List) {
            StringBuilder sb = new StringBuilder("[");
            boolean debut = true;
            for (Object x : (List<?>) o) {
                if (!debut) {
                    sb.append(", ");
                }
                debut = false;
                sb.append(repr(x));
            }
            return sb.append("]").toString();
        }
        if (o instanceof Map) {
            StringBuilder sb = new StringBuilder("{");
            boolean debut = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                if (!debut) {
                    sb.append(", ");
                }
                debut = false;
                sb.append(repr(e.getKey())).append(": ").append(repr(e.getValue()));
            }
            return sb.append("}").toString();
        }
        return String.valueOf(o);
    }

    /** Équivalent de {@code print(a, b, c...)} : chaînes brutes au premier niveau, repr() sinon. */
    static void P(Object... args) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < args.length; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(args[i] instanceof String ? (String) args[i] : repr(args[i]));
        }
        sortie.println(sb);
    }

    static List<String> trie(Collection<String> c) {
        List<String> l = new ArrayList<>(c);
        Collections.sort(l);
        return l;
    }

    private static Map<String, Long> mp(Object... kv) {
        Map<String, Long> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], ((Number) kv[i + 1]).longValue());
        }
        return m;
    }

    private static List<Object[]> tuples(List<Circuit> cs) {
        List<Object[]> res = new ArrayList<>();
        for (Circuit c : cs) {
            res.add(c.tuple());
        }
        return res;
    }

    private static List<Circuit> filtrer(List<Circuit> cs, java.util.function.Predicate<Circuit> p) {
        return cs.stream().filter(p).collect(Collectors.toList());
    }

    private static List<Circuit> triesParDuree(List<Circuit> cs) {
        List<Circuit> l = new ArrayList<>(cs);
        l.sort(Comparator.comparingLong(c -> c.duree));   // tri stable, comme sorted() de Python
        return l;
    }

    /** Circuit de durée minimale (le premier en cas d'égalité). */
    private static Circuit plusCourt(List<Circuit> cs) {
        Circuit best = null;
        for (Circuit c : cs) {
            if (best == null || c.duree < best.duree) {
                best = c;
            }
        }
        return best;
    }

    /** Circuit avec le plus de descentes, puis la plus courte durée (le premier en cas d'égalité). */
    private static Circuit plusDeDescentes(List<Circuit> cs) {
        Circuit best = null;
        for (Circuit c : cs) {
            if (best == null || c.nbDescentes > best.nbDescentes
                    || (c.nbDescentes == best.nbDescentes && c.duree < best.duree)) {
                best = c;
            }
        }
        return best;
    }

    private static long compte(Domaine d, boolean remontees) {
        return remontees ? d.nbRemontees() : d.nbPistes();
    }

    /** Calcule et affiche les résultats de référence du plan de tests. */
    static void afficherReferences() {
        Domaine d1 = new Domaine(D1_PTS, D1_PIS, D1_REM, D1_SVC, null);
        P("== D1 itinéraires durée");
        String[][] paires = {{"A", "C"}, {"A", "D"}, {"A", "E"}, {"C", "A"}, {"D", "A"}, {"E", "A"}, {"B", "A"}, {"C", "B"}};
        for (String[] st : paires) {
            Resultat r = dijkstra(d1, st[0]);
            P(st[0], st[1], r.dist.get(st[1]), cheminOuNull(r, st[0], st[1]));
        }
        List<Object> lg = new ArrayList<>();
        for (String[] st : new String[][]{{"C", "A"}, {"A", "C"}}) {
            Resultat r = dijkstra(d1, st[0], Critere.LONGUEUR, Filtre.AUCUN);
            lg.add(new Object[]{st[0], st[1], r.dist.get(st[1]), chemin(r, st[0], st[1])});
        }
        P("longueur", lg);
        List<Object> nbr = new ArrayList<>();
        for (String[] st : new String[][]{{"A", "C"}, {"A", "D"}}) {
            Resultat r = dijkstra(d1, st[0], Critere.NB_REMONTEES, Filtre.AUCUN);
            nbr.add(new Object[]{st[0], st[1], r.dist.get(st[1])});
        }
        P("nb remontées", nbr);
        P("dénivelé C->A", dijkstra(d1, "C", Critere.DENIVELE, Filtre.AUCUN).dist.get("A"));
        P("filtres: C nivmax BLEUE", trie(dijkstra(d1, "C", Critere.DUREE, Filtre.niveauMax("BLEUE")).dist.keySet()),
                "| C->B ROUGE", dijkstra(d1, "C", Critere.DUREE, Filtre.niveauMax("ROUGE")).dist.get("B"),
                "| A->D sans téléski", dijkstra(d1, "A", Critere.DUREE, Filtre.sansTypes("TELESKI")).dist.get("D"),
                "| A VERTE", trie(dijkstra(d1, "A", Critere.DUREE, Filtre.niveauMax("VERTE")).dist.keySet()));

        P("== fermetures (ref A)");
        String[][] fermetures = {{}, {"R1"}, {"P3", "P4"}, {"P6"}, {"P2"}, {"P1", "P2"}, {"R2"}, {"R3"}, {"P5"}, {"P7"}, {"P3"}};
        for (String[] cl : fermetures) {
            P(cl, impact(d1, "A", Filtre.fermes(cl)).tuple());
        }
        P("critiques", critiques(d1, "A"));

        P("== services D1");
        String[][] svcs = {{"C", "SANITAIRES"}, {"E", "SANITAIRES"}, {"A", "RESTAURANT"}, {"B", "SALLE_HORS_SAC"},
                {"A", "SALLE_HORS_SAC"}, {"A", "SANITAIRES"}, {"A", "SECOURS"}};
        for (String[] st : svcs) {
            P(st[0], st[1], plusProche(d1, st[0], st[1]));
        }

        P("== circuits depuis A");
        List<Circuit> cs = circuits(d1, "A", Filtre.AUCUN);
        P("nb", cs.size(), "plus court", plusCourt(cs).tuple(), "max desc", plusDeDescentes(cs).tuple());
        P("<=40:", tuples(triesParDuree(filtrer(cs, c -> c.duree <= 40))));
        List<Circuit> quatre = triesParDuree(filtrer(cs, c -> c.nbDescentes >= 4));
        P(">=3 desc & <=40:", tuples(filtrer(cs, c -> c.nbDescentes >= 3 && c.duree <= 40)),
                "| >=4:", tuples(quatre.subList(0, Math.min(2, quatre.size()))),
                "| <=15:", tuples(filtrer(cs, c -> c.duree <= 15)));
        List<Circuit> sansP3 = circuits(d1, "A", Filtre.fermes("P3"));
        P("sans P3:", sansP3.size(), plusCourt(sansP3).tuple());

        P("== capacité E1..E4");
        P("E1", charge(d1, PIC, Filtre.AUCUN, null), bilan(d1, PIC, Filtre.AUCUN, null));
        P("A->C seul Φ", fluxMax(d1, "A", Arrays.asList("C"), Filtre.AUCUN, null).tuple());
        P("E2 R3 fermée", charge(d1, PIC, Filtre.fermes("R3"), null), bilan(d1, PIC, Filtre.fermes("R3"), null));
        Map<String, Map<String, Long>> scenarios = new LinkedHashMap<>();
        scenarios.put("S0", null);
        scenarios.put("S1 R3 +20%", mp("R3", 840));
        scenarios.put("S2 R3 1200", mp("R3", 1200));
        scenarios.put("S3 R3 doublée", mp("R3", 1400));
        scenarios.put("S4 R1 +20%", mp("R1", 2400));
        scenarios.put("S5 R1,R3 +20%", mp("R1", 2400, "R3", 840));
        for (Map.Entry<String, Map<String, Long>> e : scenarios.entrySet()) {
            P(e.getKey(), bilan(d1, PIC, Filtre.AUCUN, e.getValue()));
        }
        Map<String, Object> e4 = new LinkedHashMap<>();
        e4.put("R2+20%", bilan(d1, PIC, Filtre.fermes("R3"), mp("R2", 2160)));
        e4.put("R2 doublée", bilan(d1, PIC, Filtre.fermes("R3"), mp("R2", 3600)));
        e4.put("R1,R2 +20%", bilan(d1, PIC, Filtre.fermes("R3"), mp("R1", 2400, "R2", 2160)));
        P("E4 R3 fermée +:", e4);

        P("== D4");
        Domaine d4 = new Domaine(D4_PTS, D4_PIS, D4_REM, D4_SVC, rows(row("P4", "FERMEE", "Avalanche")));
        P("n", d4.pts.size(), "m", d4.liens.size(), "comps", composantes(d4, Filtre.AUCUN));
        for (String ref : new String[]{"B1", "B2"}) {
            P(ref, "desc", trie(atteignables(d4, ref, false, Filtre.AUCUN)),
                    "asc", trie(atteignables(d4, ref, true, Filtre.AUCUN)),
                    "inacc/piégés", impact(d4, ref, Filtre.AUCUN).tuple());
        }
        Resultat r = dijkstra(d4, "B1");
        P("B1->", r.dist, cheminOuNull(r, "B1", "CR"), cheminOuNull(r, "B1", "CU"));
        P("PL->", dijkstra(d4, "PL").dist);
        P("B2->", dijkstra(d4, "B2").dist);
        P("services B1 restaurant", plusProche(d4, "B1", "RESTAURANT"), "salle", plusProche(d4, "B1", "SALLE_HORS_SAC"));
        List<Circuit> cb1 = circuits(d4, "B1", Filtre.AUCUN);
        P("circuits depuis PL", circuits(d4, "PL", Filtre.AUCUN).size(), "depuis CU", circuits(d4, "CU", Filtre.AUCUN).size(),
                "depuis B1", cb1.size(), cb1.isEmpty() ? null : plusCourt(cb1).tuple());
        P("critiques D4 (ref B1)", critiques(d4, "B1"));
        Domaine d4o = new Domaine(D4_PTS, D4_PIS, D4_REM, D4_SVC, null);   // P4 ouverte
        P("D4 P4 ouverte: B1 desc/asc", trie(atteignables(d4o, "B1", false, Filtre.AUCUN)),
                trie(atteignables(d4o, "B1", true, Filtre.AUCUN)), impact(d4o, "B1", Filtre.AUCUN).tuple());

        P("== D5");
        Domaine d5 = new Domaine(d5pts, d5pis, d5rem, d5svc, null);
        P("n", d5.pts.size(), "m", d5.liens.size(), "P", compte(d5, false), "R", compte(d5, true),
                "comps", composantes(d5, Filtre.AUCUN).size());
        r = dijkstra(d5, "V0_0");
        Map<String, Long> cibles5 = new LinkedHashMap<>();
        for (String t : new String[]{"V4_0", "V4_5", "V2_3", "V3_7"}) {
            cibles5.put(t, r.dist.get(t));
        }
        P("atteignables", r.dist.size(), cibles5);
        P("V0_0->V4_5 chemin", cheminOuNull(r, "V0_0", "V4_5"));
        P("services depuis V0_0", plusProche(d5, "V0_0", "RESTAURANT"), plusProche(d5, "V0_0", "SECOURS"));
        Resultat rb = dijkstra(d5, "V0_0", Critere.DUREE, Filtre.niveauMax("BLEUE"));
        P("nivmax BLEUE atteint", rb.dist.size(), rb.dist.get("V4_5"));
        Resultat rs = dijkstra(d5, "V0_0", Critere.DUREE, Filtre.sansTypes("TELESKI"));
        P("sans téléski atteint", rs.dist.size(), rs.dist.get("V4_5"));
        List<String> niveau4 = new ArrayList<>();
        for (int j = 0; j < PW; j++) {
            niveau4.add("V4_" + j);
        }
        Flot fl5 = fluxMax(d5, "V0_0", niveau4, Filtre.AUCUN, null);
        P("flot V0_0 -> niveau 4", fl5.valeur, fl5.coupe);

        P("== D6");
        Domaine d6 = new Domaine(d6pts, d6pis, d6rem, new ArrayList<>(), null);
        P("n", d6.pts.size(), "m", d6.liens.size(), "P", compte(d6, false), "R", compte(d6, true),
                "comps", composantes(d6, Filtre.AUCUN).size());
        r = dijkstra(d6, "N0_0");
        Map<String, Long> cibles6 = new LinkedHashMap<>();
        for (String t : new String[]{"N9_0", "N9_49", "N5_10", "N9_25"}) {
            cibles6.put(t, r.dist.get(t));
        }
        P("atteignables", r.dist.size(), cibles6);
        List<String> niveau9 = new ArrayList<>();
        for (int j = 0; j < W6; j++) {
            niveau9.add("N9_" + j);
        }
        Flot fl6 = fluxMax(d6, "N0_0", niveau9, Filtre.AUCUN, null);
        P("flot N0_0 -> niveau 9", fl6.valeur, fl6.coupe.size());
        Impact i6 = impact(d6, "N0_0", Filtre.AUCUN);
        P("D6 inacc", i6.inaccessibles.size(), "piégés", i6.pieges.size(), "critiques", critiques(d6, "N0_0").size());
    }

    // =====================================================================
    //  Point d'entrée
    // =====================================================================

    /**
     * Génère les jeux de données puis affiche les résultats de référence.
     *
     * @param args {@code args[0]} (optionnel) : dossier de sortie, par défaut {@code jeux_de_donnees}
     */
    public static void main(String[] args) throws IOException {
        sortie = new PrintStream(new FileOutputStream(FileDescriptor.out), false, "UTF-8");
        if (args.length > 0) {
            racine = Paths.get(args[0]);
        }
        genererDonnees();
        afficherReferences();
        sortie.flush();
    }
}