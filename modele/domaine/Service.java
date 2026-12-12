package snowride.modele.domaine;

/** Équipement situé en un point (sanitaires, restaurant, salle hors-sac, secours). */
public class Service {
    private final String id, nom;
    private final TypeService type;
    private final Point point;

    public Service(String id, String nom, TypeService type, Point point) {
        this.id = id; this.nom = nom; this.type = type; this.point = point;
    }
    public String getId() { return id; }
    public String getNom() { return nom; }
    public TypeService getType() { return type; }
    public Point getPoint() { return point; }
}
