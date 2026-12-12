package snowride.donnees;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;
import snowride.modele.domaine.Niveau;

/** Paramètres de l'application, lus dans un fichier (H5) : vitesses moyennes de descente par niveau (km/h). */
public class Parametres {
    private final Map<Niveau, Double> vitesses = new EnumMap<>(Niveau.class);

    public Parametres() {                                   // valeurs par défaut si pas de fichier
        vitesses.put(Niveau.VERTE, 12.0);
        vitesses.put(Niveau.BLEUE, 18.0);
        vitesses.put(Niveau.ROUGE, 24.0);
        vitesses.put(Niveau.NOIRE, 30.0);
    }

    /** Lit "vitesse.VERTE=12" etc. ; une ligne absente ou illisible garde la valeur par défaut. */
    public static Parametres lire(Path fichier) {
        Parametres p = new Parametres();
        if (!Files.isRegularFile(fichier)) return p;
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(fichier)) { props.load(in); }
        catch (IOException e) { return p; }
        for (Niveau n : Niveau.values()) {
            String v = props.getProperty("vitesse." + n.name());
            if (v == null) continue;
            try { double x = Double.parseDouble(v.trim()); if (x > 0) p.vitesses.put(n, x); }
            catch (NumberFormatException e) { /* on garde la valeur par défaut */ }
        }
        return p;
    }

    /** Durée estimée (minutes, au moins 1) d'une piste dont la durée est absente. */
    public int estimerDuree(Niveau niveau, int longueurMetres) {
        double metresParMinute = vitesses.get(niveau) * 1000.0 / 60.0;
        return Math.max(1, (int) Math.round(longueurMetres / metresParMinute));
    }
}
