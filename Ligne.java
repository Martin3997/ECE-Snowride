package snowride.donnees;

import snowride.exception.FormatFichierException;

/** Une ligne de données d'un fichier texte (avec son numéro, l'en-tête étant la ligne 1). */
final class Ligne {
    final String fichier;
    final int numero;
    final String[] c;

    Ligne(String fichier, int numero, String[] champs) { this.fichier = fichier; this.numero = numero; this.c = champs; }

    String lieu() { return fichier + ", ligne " + numero; }
    String id() { return c.length > 0 ? c[0] : "?"; }

    void colonnes(int min, int max) throws FormatFichierException {
        if (c.length < min || c.length > max)
            throw new FormatFichierException((min == max ? min + " colonnes attendues" : "entre " + min + " et " + max + " colonnes attendues")
                    + ", " + c.length + " trouvées");
    }
    String texte(int i, String nom) throws FormatFichierException {
        if (c[i].isEmpty()) throw new FormatFichierException(nom + " absent(e)");
        return c[i];
    }
    int entier(int i, String nom, int min) throws FormatFichierException {
        if (c[i].isEmpty()) throw new FormatFichierException(nom + " absent(e)");
        int v;
        try { v = Integer.parseInt(c[i]); }
        catch (NumberFormatException e) { throw new FormatFichierException(nom + " : valeur non numérique « " + c[i] + " »"); }
        if (v < min) throw new FormatFichierException(nom + " : " + v + " est inférieur au minimum autorisé (" + min + ")");
        return v;
    }
    int entierSigne(int i, String nom) throws FormatFichierException { return entier(i, nom, Integer.MIN_VALUE); }

    <E extends Enum<E>> E enumeration(int i, String nom, Class<E> type) throws FormatFichierException {
        try { return Enum.valueOf(type, c[i].toUpperCase()); }
        catch (IllegalArgumentException e) { throw new FormatFichierException(nom + " inconnu(e) : « " + c[i] + " »"); }
    }
    boolean ouiNon(int i, String nom) throws FormatFichierException {
        String v = c[i].toLowerCase();
        if (v.equals("oui")) return true;
        if (v.equals("non")) return false;
        throw new FormatFichierException(nom + " : « oui » ou « non » attendu, trouvé « " + c[i] + " »");
    }
}
