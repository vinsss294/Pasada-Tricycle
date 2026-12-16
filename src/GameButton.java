import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Reusable clickable button used by the menu and upgrade shop. */
public class GameButton {
    private final int x, y, width, height;
    private final String label;

    public GameButton(int x, int y, int width, int height, String label) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.label = label;
    }

    public boolean contains(int mouseX, int mouseY) {
        return new Rectangle(x, y, width, height).contains(mouseX, mouseY);
    }

    public void draw(Graphics2D g) {
        Color oldColor = g.getColor();
        Font oldFont = g.getFont();
        g.setColor(new Color(65, 170, 100));
        g.fill(new RoundRectangle2D.Double(x, y, width, height, 14, 14));
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        FontMetrics fm = g.getFontMetrics();
        int textX = x + (width - fm.stringWidth(label)) / 2;
        int textY = y + (height - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(label, textX, textY);
        g.setColor(oldColor);
        g.setFont(oldFont);
    }
}
