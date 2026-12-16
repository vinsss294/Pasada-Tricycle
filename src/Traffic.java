import java.awt.Image;

/** Represents a vehicle moving through the road. */
public class Traffic {
    double x, y, vy, cooldown = 0;
    int w, h;
    Image image;

    public Traffic(double x, double y, int w, int h, double vy, Image image) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.vy = vy;
        this.image = image;
    }
}
