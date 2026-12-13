package snowride.controleur;

import java.util.Map;
import snowride.modele.charge.ScenarioDemande;
import snowride.modele.domaine.*;
import snowride.service.ServiceDomaines.Chargement;

/** État courant de l'utilisateur : domaine choisi, position, scénarios de demande disponibles. */
public class Session {
    private Chargement chargement;
    private Point position;

    public Chargement getChargement() { return chargement; }
    public DomaineSkiable getDomaine() { return chargement.getDomaine(); }
    public Map<String, ScenarioDemande> getScenarios() { return chargement.getScenarios(); }
    public Point getPosition() { return position; }

    public void choisirDomaine(Chargement c) {
        chargement = c;
        DomaineSkiable d = c.getDomaine();
        position = d.getPoints().get(0);
        for (Point p : d.getPoints()) if (p.estBasDeStation()) { position = p; break; }
    }
    public void setPosition(Point p) { position = p; }
}
