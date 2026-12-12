package snowride.modele.charge;

import java.util.ArrayList;
import java.util.List;

/** Ensemble de demandes (ex. "pic du matin"). */
public class ScenarioDemande {
    private final String nom;
    private final List<Demande> demandes = new ArrayList<>();
    public ScenarioDemande(String nom) { this.nom = nom; }
    public void ajouter(Demande d) { demandes.add(d); }
    public String getNom() { return nom; }
    public List<Demande> getDemandes() { return demandes; }
    public int total() { int t = 0; for (Demande d : demandes) t += d.getDebit(); return t; }
}
