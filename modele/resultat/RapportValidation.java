package snowride.modele.resultat;

import java.util.ArrayList;
import java.util.List;

/** Résultat de la validation d'un domaine : erreurs bloquantes (H43) et avertissements. */
public class RapportValidation {
    private final List<String> erreurs = new ArrayList<>();
    private final List<String> avertissements = new ArrayList<>();

    public void erreur(String m) { erreurs.add(m); }
    public void avertissement(String m) { avertissements.add(m); }
    public List<String> getErreurs() { return erreurs; }
    public List<String> getAvertissements() { return avertissements; }
    public boolean estValide() { return erreurs.isEmpty(); }
}
