package snowride.modele.domaine;

import java.util.*;
import snowride.exception.*;

/** Graphe complet d'une station : points, liaisons, services. Point d'accès unique du modèle. */
public class DomaineSkiable {
    private final String nom, description;
    private final List<Point> points = new ArrayList<>();
    private final List<Liaison> liaisons = new ArrayList<>();
    private final Map<String, Point> pointsParId = new LinkedHashMap<>();
    private final Map<String, Liaison> liaisonsParId = new LinkedHashMap<>();
    private final List<Service> services = new ArrayList<>();
    private final List<EcouteurDomaine> ecouteurs = new ArrayList<>();

    public DomaineSkiable(String nom, String description) { this.nom = nom; this.description = description; }

    public void ajouterPoint(Point p) throws DonneesInvalidesException {
        if (pointsParId.containsKey(p.getId())) throw new DonneesInvalidesException("Identifiant de point en double : " + p.getId());
        p.setIndice(points.size());
        points.add(p); pointsParId.put(p.getId(), p);
    }

    public void ajouterLiaison(Liaison l) throws DonneesInvalidesException {
        if (liaisonsParId.containsKey(l.getId())) throw new DonneesInvalidesException("Identifiant de liaison en double : " + l.getId());
        l.setIndice(liaisons.size());
        liaisons.add(l); liaisonsParId.put(l.getId(), l);
        l.getOrigine().ajouterSortante(l);          // liste d'adjacence dans les deux sens
        l.getDestination().ajouterEntrante(l);
    }

    public void ajouterService(Service s) { services.add(s); }
    public void ajouterEcouteur(EcouteurDomaine e) { ecouteurs.add(e); }

    public Point getPoint(String id) throws PointInconnuException {
        Point p = pointsParId.get(id);
        if (p == null) throw new PointInconnuException("Point inconnu : " + id);
        return p;
    }
    public Liaison getLiaison(String id) throws LiaisonInconnueException {
        Liaison l = liaisonsParId.get(id);
        if (l == null) throw new LiaisonInconnueException("Liaison inconnue : " + id);
        return l;
    }

    /** Ferme une liaison ; renvoie false si elle l'était déjà (aucune notification). */
    public boolean fermerLiaison(String id, String motif) throws LiaisonInconnueException {
        Liaison l = getLiaison(id);
        if (!l.estOuverte()) return false;
        l.fermer(motif); notifier(l);
        return true;
    }
    public boolean ouvrirLiaison(String id) throws LiaisonInconnueException {
        Liaison l = getLiaison(id);
        if (l.estOuverte()) return false;
        l.ouvrir(); notifier(l);
        return true;
    }
    private void notifier(Liaison l) { for (EcouteurDomaine e : ecouteurs) e.etatModifie(l); }

    public List<Remontee> remontees() {
        List<Remontee> r = new ArrayList<>();
        for (Liaison l : liaisons) if (l instanceof Remontee) r.add((Remontee) l);
        return r;
    }
    public List<Service> services(TypeService type) {
        List<Service> r = new ArrayList<>();
        for (Service s : services) if (s.getType() == type) r.add(s);
        return r;
    }

    public String getNom() { return nom; }
    public String getDescription() { return description; }
    public List<Point> getPoints() { return Collections.unmodifiableList(points); }
    public List<Liaison> getLiaisons() { return Collections.unmodifiableList(liaisons); }
    public List<Service> getServices() { return Collections.unmodifiableList(services); }
}
