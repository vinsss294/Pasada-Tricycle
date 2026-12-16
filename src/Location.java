import java.awt.Color;

/** Playable route choices. Each route changes the scenery tint and traffic challenge. */
public enum Location {
    TOWN_PROPER("CALAPAN TOWN PROPER", "Busy streets, shops and steady traffic", new Color(255, 205, 120, 24), 1.0, 0),
    MARKET_DISTRICT("PUBLIC MARKET", "Crowded market roads and tighter traffic", new Color(255, 145, 75, 42), 1.22, 10),
    COASTAL_HIGHWAY("COASTAL HIGHWAY", "Open seaside route with faster vehicles", new Color(65, 175, 205, 38), 1.12, 15);

    public final String displayName;
    public final String description;
    public final Color tint;
    public final double trafficMultiplier;
    public final int fareBonus;

    Location(String displayName, String description, Color tint, double trafficMultiplier, int fareBonus) {
        this.displayName = displayName;
        this.description = description;
        this.tint = tint;
        this.trafficMultiplier = trafficMultiplier;
        this.fareBonus = fareBonus;
    }

    public Location next() {
        Location[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public Location previous() {
        Location[] values = values();
        return values[(ordinal() + values.length - 1) % values.length];
    }
}
