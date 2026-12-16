import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.*;
import java.util.List;

/** Main game screen, gameplay loop, road scrolling, route selection and HUD. */
public class GamePanel extends JPanel implements ActionListener, KeyListener {
    static final int W = 1000, H = 700;
    private GameState state = GameState.MENU;
    private final javax.swing.Timer timer = new javax.swing.Timer(16, this);
    private long lastTime = System.nanoTime();
    private final Random random = new Random();
    private final AssetManager assets = new AssetManager("assets");

    private Image roadTile, tricycle, bus, motor, truck, car1, car2, car3;
    private Image[] passengers = new Image[6];
    private Image coin, money, tool, pickup;
    private Image townPreview, marketPreview, coastalPreview;

    private final GameButton menuStart = new GameButton(370, 505, 260, 54, "CHOOSE ROUTE");
    private final GameButton[] routeButtons = {
        new GameButton(92, 465, 240, 42, "SELECT TOWN PROPER"),
        new GameButton(367, 465, 240, 42, "SELECT MARKET"),
        new GameButton(642, 465, 240, 42, "SELECT COASTAL")
    };
    private final GameButton[] upgradeButtons = {
        new GameButton(620, 257, 90, 34, "BUY"),
        new GameButton(620, 329, 90, 34, "BUY"),
        new GameButton(620, 401, 90, 34, "BUY"),
        new GameButton(620, 473, 90, 34, "BUY")
    };
    private final GameButton resumeButton = new GameButton(385, 405, 230, 48, "RESUME");
    private final GameButton restartButton = new GameButton(385, 465, 230, 48, "PLAY AGAIN");

    private Location selectedLocation = Location.TOWN_PROPER;
    private double playerX = 555, playerY = 520;
    private double playerW = 108, playerH = 162;
    private double speed = 245;
    private boolean up, down, left, right;
    private int cash, deliveries, crashes;
    private int engineLevel, tireLevel, brakeLevel, suspensionLevel;
    private double trafficTimer, passengerTimer, difficulty = 1;
    private double roadOffset, roadTileHeight = 1536, currentRoadSpeed = 95;
    private Passenger waiting;
    private boolean carrying;
    private int destinationSide = 1;
    private double destinationY = 150;
    private final List<Traffic> traffic = new ArrayList<>();
    private String toast = "Find a passenger and press E to pick up!";
    private double toastTimer = 4;

    private final Font titleFont = new Font("SansSerif", Font.BOLD, 42);
    private final Font headingFont = new Font("SansSerif", Font.BOLD, 22);
    private final Font normalFont = new Font("SansSerif", Font.BOLD, 15);

    public GamePanel() {
        setPreferredSize(new Dimension(W, H));
        setFocusable(true);
        setDoubleBuffered(true);
        addKeyListener(this);
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                handleMouseClick(e.getX(), e.getY());
                requestFocusInWindow();
            }
        });
        loadAssets();
        timer.start();
    }

    private void loadAssets() {
        roadTile = assets.loadImage("Street Loop.png", false);
        if (roadTile == null) roadTile = assets.loadImage("Main Road.png", false);
        townPreview = roadTile;
        marketPreview = assets.loadImage("Main Road.png", false);
        coastalPreview = assets.loadImage("Street Loop.png", false);
        tricycle = assets.loadImage("Main Vehicle Tricycle.gif", true);
        bus = assets.loadImage("Bus.png", true);
        motor = assets.loadImage("Motor.png", true);
        truck = assets.loadImage("Truck.png", true);
        car1 = assets.loadImage("Vehicle 1.png", true);
        car2 = assets.loadImage("Vehicle 2.png", true);
        car3 = assets.loadImage("Vehicle 3.png", true);
        coin = assets.loadImage("Coin.png", true);
        money = assets.loadImage("Money.png", true);
        tool = assets.loadImage("Tool.png", true);
        pickup = assets.loadImage("Pick Up.png", true);
        for (int i = 0; i < passengers.length; i++) {
            passengers[i] = assets.loadImage("Passenger " + (i + 1) + ".gif", true);
        }
        if (roadTile != null && roadTile.getWidth(this) > 0) {
            roadTileHeight = roadTile.getHeight(this) * (W / (double) roadTile.getWidth(this));
        }
    }

    private void handleMouseClick(int x, int y) {
        if (state == GameState.MENU && menuStart.contains(x, y)) {
            state = GameState.LOCATION_SELECT;
        } else if (state == GameState.LOCATION_SELECT) {
            for (int i = 0; i < routeButtons.length; i++) {
                if (routeButtons[i].contains(x, y)) {
                    selectedLocation = Location.values()[i];
                    resetGame();
                    return;
                }
            }
        } else if (state == GameState.SHOP) {
            for (int i = 0; i < upgradeButtons.length; i++) {
                if (upgradeButtons[i].contains(x, y)) {
                    buy(i + 1);
                    break;
                }
            }
        } else if (state == GameState.PAUSED && resumeButton.contains(x, y)) {
            state = GameState.PLAYING;
        } else if (state == GameState.GAME_OVER && restartButton.contains(x, y)) {
            resetGame();
        }
    }

    private void resetGame() {
        playerX = 555; playerY = 520;
        cash = deliveries = crashes = 0;
        engineLevel = tireLevel = brakeLevel = suspensionLevel = 0;
        speed = 245; difficulty = 1;
        traffic.clear(); waiting = null; carrying = false;
        trafficTimer = 0; passengerTimer = 1;
        roadOffset = 0; currentRoadSpeed = 95;
        up = down = left = right = false;
        state = GameState.PLAYING;
        showToast("Route: " + selectedLocation.displayName + " - find your first passenger!");
    }

    private void showToast(String message) { toast = message; toastTimer = 3.2; }

    @Override public void actionPerformed(ActionEvent e) {
        long now = System.nanoTime();
        double dt = Math.min(0.04, (now - lastTime) / 1_000_000_000.0);
        lastTime = now;
        if (state == GameState.PLAYING) updateGame(dt);
        repaint();
    }

    private void updateGame(double dt) {
        difficulty = (1 + deliveries * 0.10 + (cash / 350.0) * 0.08) * selectedLocation.trafficMultiplier;
        double moveSpeed = speed + engineLevel * 24;
        double handling = 1 + tireLevel * 0.12;

        if (up) playerY -= moveSpeed * dt;
        if (down) playerY += moveSpeed * dt;
        if (left) playerX -= moveSpeed * dt * handling;
        if (right) playerX += moveSpeed * dt * handling;
        playerX = Math.max(345, Math.min(655, playerX));
        playerY = Math.max(105, Math.min(585, playerY));

        currentRoadSpeed = Math.max(35, 95 + (up ? 210 : 0) - (down ? 65 : 0) + engineLevel * 12);
        roadOffset = (roadOffset + currentRoadSpeed * dt) % Math.max(1, roadTileHeight);

        trafficTimer += dt;
        double spawnGap = Math.max(0.58, 1.75 / difficulty);
        if (trafficTimer >= spawnGap) {
            trafficTimer = 0;
            spawnTraffic();
        }

        int safetyInset = Math.min(9, suspensionLevel * 2);
        Rectangle playerHitbox = new Rectangle((int) playerX - 34 + safetyInset, (int) playerY - 52 + safetyInset,
                68 - safetyInset * 2, 104 - safetyInset * 2);
        for (Iterator<Traffic> it = traffic.iterator(); it.hasNext();) {
            Traffic vehicle = it.next();
            // Opposite traffic moves upward on the left half and downward on the right half.
            double roadFlow = vehicle.vy < 0 ? -currentRoadSpeed * 0.20 : currentRoadSpeed * 0.20;
            vehicle.y += (vehicle.vy + roadFlow) * dt;
            if (vehicle.vy < 0 && vehicle.y + vehicle.h < -140) { it.remove(); continue; }
            if (vehicle.vy >= 0 && vehicle.y > H + 140) { it.remove(); continue; }
            Rectangle vehicleHitbox = new Rectangle((int) vehicle.x + vehicle.w / 5, (int) vehicle.y + vehicle.h / 6,
                    Math.max(12, vehicle.w * 3 / 5), Math.max(12, vehicle.h * 2 / 3));
            if (playerHitbox.intersects(vehicleHitbox) && vehicle.cooldown <= 0) {
                vehicle.cooldown = 1.4 + brakeLevel * 0.25;
                crashes++;
                playerY = Math.min(585, playerY + 30);
                showToast("Collision! " + Math.max(0, 3 - crashes) + " crash chances remaining.");
                if (crashes >= 3) state = GameState.GAME_OVER;
            }
            vehicle.cooldown -= dt;
        }

        if (waiting == null && !carrying) {
            passengerTimer += dt;
            if (passengerTimer > 5.0) {
                passengerTimer = 0;
                int side = random.nextBoolean() ? 0 : 1;
                double px = side == 0 ? 300 : 700;
                waiting = new Passenger(px, 190 + random.nextInt(390), passengers[random.nextInt(passengers.length)]);
            }
        }

        if (carrying && Math.abs(playerY - destinationY) < 62
                && Math.abs(playerX - (destinationSide == 0 ? 390 : 610)) < 100) {
            int fare = 50 + random.nextInt(41) + tireLevel * 5 + selectedLocation.fareBonus;
            cash += fare;
            deliveries++;
            carrying = false;
            waiting = null;
            showToast("Passenger delivered! You earned P" + fare + ".");
        }
        if (toastTimer > 0) toastTimer -= dt;
    }

    private void spawnTraffic() {
        // Two-way traffic: left lanes travel upward, right lanes travel downward.
        // Keep the lanes separated so vehicles do not drive through the middle of the road.
        double[] lanes = {385, 455, 550, 635};
        int lane = random.nextInt(lanes.length);
        boolean goingUp = lane < 2;

        Image[] choices = {car1, car2, car3, motor, bus, truck};
        Image chosen = choices[random.nextInt(choices.length)];
        int w = chosen == motor ? 52 : (chosen == bus || chosen == truck ? 78 : 70);
        int h = chosen == motor ? 94 : (chosen == bus || chosen == truck ? 136 : 112);

        double x = lanes[lane] - w / 2.0;
        double y = goingUp ? H + random.nextInt(150) : -h - random.nextInt(150);
        double speedValue = (125 + random.nextInt(55)) * Math.min(1.45, difficulty * 0.62);
        double vy = goingUp ? -speedValue : speedValue;
        traffic.add(new Traffic(x, y, w, h, vy, chosen));
    }

    private void interact() {
        if (state != GameState.PLAYING) return;
        if (!carrying && waiting != null && distance(playerX, playerY, waiting.x, waiting.y) < 112) {
            carrying = true;
            destinationSide = waiting.x < 500 ? 1 : 0;
            destinationY = 135 + random.nextInt(430);
            showToast("Passenger aboard! Drive to the green DROP OFF marker.");
        } else if (carrying) {
            showToast("Your passenger is on board. Reach the green destination marker!");
        } else {
            showToast("Move near the passenger, then press E to pick up.");
        }
    }

    private double distance(double x1, double y1, double x2, double y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawWorld(g);
        switch (state) {
            case MENU: drawMenu(g); break;
            case LOCATION_SELECT: drawLocationSelect(g); break;
            case PLAYING: drawHUD(g); break;
            case SHOP: drawHUD(g); drawShop(g); break;
            case PAUSED: drawHUD(g); drawPause(g); break;
            case GAME_OVER: drawHUD(g); drawGameOver(g); break;
        }
        g.dispose();
    }

    private void drawWorld(Graphics2D g) {
        if (roadTile != null && roadTileHeight > 0) {
            int tileH = (int) Math.ceil(roadTileHeight);
            int offset = (int) roadOffset;
            g.drawImage(roadTile, 0, offset - tileH, W, tileH, this);
            g.drawImage(roadTile, 0, offset, W, tileH, this);
        } else {
            drawFallbackRoad(g);
        }
        // Route-specific atmosphere tint, while keeping the road and sprites readable.
        g.setColor(selectedLocation.tint);
        g.fillRect(0, 0, W, H);
        drawRoadsideRouteDetails(g);

        for (Traffic vehicle : traffic) drawImage(g, vehicle.image, (int) vehicle.x, (int) vehicle.y, vehicle.w, vehicle.h);
        if (waiting != null && !carrying) {
            drawImage(g, waiting.image, (int) waiting.x - 27, (int) waiting.y - 48, 54, 96);
            // Pickup is indicated by the PICK UP label and passenger highlight; no vehicle-shaped icon.
            g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.drawString("PICK UP", (int) waiting.x - 29, (int) waiting.y - 65);
            g.setStroke(new BasicStroke(3)); g.drawOval((int) waiting.x - 31, (int) waiting.y - 55, 62, 110);
        }
        if (carrying) {
            int dx = destinationSide == 0 ? 390 : 610;
            g.setColor(new Color(20, 210, 95, 65)); g.fillOval(dx - 45, (int) destinationY - 45, 90, 90);
            g.setColor(new Color(40, 255, 125)); g.setStroke(new BasicStroke(4));
            g.drawOval(dx - 34, (int) destinationY - 34, 68, 68);
            g.setFont(normalFont); g.drawString("DROP OFF", dx - 38, (int) destinationY - 51);
        }
        drawImage(g, tricycle, (int) playerX - (int) playerW / 2, (int) playerY - (int) playerH / 2,
                (int) playerW, (int) playerH);
    }

    private void drawFallbackRoad(Graphics2D g) {
        g.setColor(new Color(70, 125, 75)); g.fillRect(0, 0, W, H);
        g.setColor(new Color(55, 60, 72)); g.fillRect(285, 0, 430, H);
        g.setColor(new Color(225, 220, 195)); g.fillRect(280, 0, 5, H); g.fillRect(715, 0, 5, H);
        g.setColor(Color.WHITE);
        for (int y = -40; y < H + 60; y += 90) g.fillRoundRect(496, y + (int) roadOffset % 90, 8, 48, 4, 4);
    }

    private void drawRoadsideRouteDetails(Graphics2D g) {
        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        g.setColor(new Color(15, 25, 35, 155)); g.fillRoundRect(20, 76, 210, 27, 10, 10);
        g.setColor(Color.WHITE); g.drawString(selectedLocation.displayName, 31, 94);
        int drift = (int) (roadOffset % 230);
        if (selectedLocation == Location.MARKET_DISTRICT) {
            // Colorful market stalls scroll past along both sidewalks.
            for (int y = -230 + drift; y < H + 100; y += 230) {
                drawMarketStall(g, 18, y, new Color(220, 75, 65));
                drawMarketStall(g, 825, y + 105, new Color(65, 145, 205));
            }
        } else if (selectedLocation == Location.COASTAL_HIGHWAY) {
            // The outer edges become a seaside shoulder with moving wave marks.
            g.setColor(new Color(35, 145, 180, 185));
            g.fillRect(0, 0, 105, H); g.fillRect(W - 105, 0, 105, H);
            g.setColor(new Color(175, 235, 230, 190));
            for (int y = -80 + (int)(roadOffset % 80); y < H + 80; y += 80) {
                g.drawArc(12, y, 70, 24, 0, 180);
                g.drawArc(W - 92, y + 35, 70, 24, 0, 180);
            }
        }
    }

    private void drawMarketStall(Graphics2D g, int x, int y, Color awning) {
        g.setColor(new Color(75, 48, 35, 220));
        g.fillRoundRect(x, y + 22, 150, 42, 7, 7);
        g.setColor(awning);
        g.fillRect(x, y, 150, 25);
        g.setColor(new Color(255, 240, 205));
        for (int stripe = 0; stripe < 5; stripe++) {
            g.fillRect(x + stripe * 30, y, 15, 25);
        }
        g.setColor(new Color(255, 220, 135));
        g.fillRect(x + 8, y + 31, 134, 5);
    }

    private void drawImage(Graphics2D g, Image image, int x, int y, int width, int height) {
        if (image != null) g.drawImage(image, x, y, width, height, this);
        else {
            g.setColor(new Color(30, 120, 220));
            g.fillRoundRect(x, y, width, height, 12, 12);
        }
    }

    private void drawHUD(Graphics2D g) {
        g.setColor(new Color(15, 24, 35, 225)); g.fillRoundRect(18, 14, 964, 50, 16, 16);
        g.setFont(normalFont); g.setColor(Color.WHITE);
        drawImage(g, money, 28, 21, 34, 30); g.drawString("P " + cash, 68, 43);
        drawImage(g, coin, 128, 23, 24, 24);
        g.drawString("DELIVERIES: " + deliveries, 180, 43);
        g.drawString("CRASHES: " + crashes + "/3", 345, 43);
        g.drawString("TRAFFIC: " + (difficulty < 1.5 ? "LIGHT" : difficulty < 2.3 ? "MODERATE" : "HEAVY"), 500, 43);
        g.drawString("E PICK UP  |  P PAUSE  |  U UPGRADES", 690, 43);
        if (toastTimer > 0) {
            g.setColor(new Color(10, 20, 30, 220)); g.fillRoundRect(220, 635, 560, 42, 14, 14);
            g.setColor(Color.WHITE); center(g, toast, 661);
        }
        if (carrying) {
            g.setColor(new Color(0, 70, 30, 220)); g.fillRoundRect(345, 75, 310, 32, 12, 12);
            g.setColor(Color.WHITE); center(g, "PASSENGER ON BOARD - DELIVER SAFELY", 96);
        }
    }

    private void drawMenu(Graphics2D g) {
        g.setColor(new Color(4, 12, 20, 190)); g.fillRect(0, 0, W, H);
        g.setColor(new Color(14, 27, 39, 240)); g.fillRoundRect(220, 95, 560, 535, 30, 30);
        g.setColor(new Color(255, 190, 50)); g.setFont(titleFont); center(g, "PASADA TRICYCLE", 180);
        g.setColor(Color.WHITE); g.setFont(headingFont); center(g, "SAKAY, HATID, KITA!", 222);
        drawImage(g, tricycle, 452, 260, 96, 140);
        g.setFont(normalFont); g.setColor(new Color(220, 230, 240));
        center(g, "Drive around town, pick up passengers and earn fares.", 435);
        center(g, "Upgrade your tricycle and survive the traffic!", 462);
        menuStart.draw(g);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13)); g.setColor(Color.WHITE);
        center(g, "ARROWS / WASD: DRIVE     E: PICK UP     U: SHOP     P: PAUSE", 585);
    }

    private void drawLocationSelect(Graphics2D g) {
        g.setColor(new Color(5, 14, 22, 205)); g.fillRect(0, 0, W, H);
        g.setColor(new Color(14, 27, 39, 245)); g.fillRoundRect(55, 95, 890, 500, 28, 28);
        g.setColor(new Color(255, 190, 50)); g.setFont(titleFont); center(g, "CHOOSE YOUR ROUTE", 155);
        g.setColor(Color.WHITE); g.setFont(normalFont);
        center(g, "Choose a place to drive. Each route has its own traffic challenge and fare bonus.", 190);

        String[] names = {"TOWN PROPER", "PUBLIC MARKET", "COASTAL HIGHWAY"};
        String[] descriptions = {"Calapan town streets", "Busy market surroundings", "Open seaside road"};
        Color[] colors = {new Color(75, 145, 100), new Color(190, 105, 55), new Color(55, 135, 175)};
        Image[] previews = {townPreview, marketPreview, coastalPreview};

        for (int i = 0; i < 3; i++) {
            int x = 85 + i * 275;
            int cardY = 220;
            g.setColor(new Color(25, 39, 52)); g.fillRoundRect(x, cardY, 255, 265, 18, 18);
            if (selectedLocation.ordinal() == i) {
                g.setColor(new Color(255, 210, 85));
                g.setStroke(new BasicStroke(4));
                g.drawRoundRect(x - 3, cardY - 3, 261, 271, 20, 20);
            }
            g.setClip(x + 10, cardY + 10, 235, 112);
            if (previews[i] != null) g.drawImage(previews[i], x + 10, cardY + 10, 235, 112, this);
            else { g.setColor(colors[i]); g.fillRect(x + 10, cardY + 10, 235, 112); }
            g.setClip(null);
            g.setColor(new Color(colors[i].getRed(), colors[i].getGreen(), colors[i].getBlue(), 75));
            g.fillRoundRect(x + 10, cardY + 10, 235, 112, 10, 10);
            g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, 17));
            centerIn(g, names[i], x + 10, cardY + 151, 235);
            g.setFont(normalFont); g.setColor(new Color(225, 232, 238));
            centerIn(g, descriptions[i], x + 10, cardY + 176, 235);
            g.setColor(new Color(255, 210, 95));
            centerIn(g, "FARE BONUS: P" + Location.values()[i].fareBonus, x + 10, cardY + 199, 235);
            routeButtons[i].draw(g);
        }
        g.setColor(Color.WHITE); g.setFont(normalFont);
        center(g, "Click a route to start your shift  |  ESC: Back", 555);
    }

    private void drawShop(Graphics2D g) {
        g.setColor(new Color(5, 13, 22, 225)); g.fillRoundRect(230, 115, 540, 490, 25, 25);
        g.setColor(new Color(255, 190, 50)); g.setFont(titleFont); center(g, "TRICYCLE SHOP", 170);
        g.setColor(Color.WHITE); g.setFont(normalFont); center(g, "Spend your fares to improve your ride", 205);
        String[] names = {"ENGINE - higher speed", "TIRES - better handling", "BRAKES - safer collisions", "SUSPENSION - safer driving"};
        int[] levels = {engineLevel, tireLevel, brakeLevel, suspensionLevel};
        for (int i = 0; i < 4; i++) {
            int y = 245 + i * 72;
            g.setColor(new Color(35, 52, 67)); g.fillRoundRect(275, y, 450, 58, 12, 12);
            drawImage(g, tool, 290, y + 10, 38, 38);
            g.setColor(Color.WHITE); g.setFont(normalFont); g.drawString(names[i], 340, y + 24);
            g.setColor(new Color(255, 205, 75)); g.drawString("LEVEL " + levels[i] + "   COST P" + (120 + levels[i] * 100), 340, y + 45);
            upgradeButtons[i].draw(g);
        }
        g.setColor(Color.WHITE); g.setFont(normalFont); center(g, "Press 1-4 to buy upgrades   |   U or ESC to return", 565);
        center(g, "Your money: P" + cash, 590);
    }

    private void drawPause(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 175)); g.fillRect(0, 0, W, H);
        g.setColor(Color.WHITE); g.setFont(titleFont); center(g, "PAUSED", 300);
        g.setFont(normalFont); center(g, "Press P or click RESUME to continue", 345);
        resumeButton.draw(g);
    }

    private void drawGameOver(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 185)); g.fillRect(0, 0, W, H);
        g.setColor(Color.WHITE); g.setFont(titleFont); center(g, "SHIFT OVER!", 285);
        g.setFont(headingFont); center(g, "Your tricycle had too many crashes.", 330);
        g.setColor(new Color(255, 195, 55)); center(g, "Earnings: P" + cash + "     Deliveries: " + deliveries, 385);
        restartButton.draw(g);
        g.setColor(Color.WHITE); g.setFont(normalFont); center(g, "Press ENTER to play again  |  ESC for main menu", 550);
    }

    private void buy(int item) {
        int level = item == 1 ? engineLevel : item == 2 ? tireLevel : item == 3 ? brakeLevel : suspensionLevel;
        int cost = 120 + level * 100;
        if (cash < cost) { showToast("Not enough money! Complete more passenger trips."); return; }
        cash -= cost;
        if (item == 1) engineLevel++;
        if (item == 2) tireLevel++;
        if (item == 3) brakeLevel++;
        if (item == 4) suspensionLevel++;
        showToast("Upgrade purchased! Your tricycle is improved.");
    }

    private void center(Graphics2D g, String text, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (W - fm.stringWidth(text)) / 2, y);
    }

    private void centerIn(Graphics2D g, String text, int x, int y, int width) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, x + (width - fm.stringWidth(text)) / 2, y);
    }

    @Override public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();
        if (state == GameState.MENU) {
            if (key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE) state = GameState.LOCATION_SELECT;
            return;
        }
        if (state == GameState.LOCATION_SELECT) {
            if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) selectedLocation = selectedLocation.previous();
            if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) selectedLocation = selectedLocation.next();
            if (key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE) resetGame();
            if (key == KeyEvent.VK_ESCAPE) state = GameState.MENU;
            return;
        }
        if (state == GameState.GAME_OVER) {
            if (key == KeyEvent.VK_ENTER) resetGame();
            if (key == KeyEvent.VK_ESCAPE) state = GameState.MENU;
            return;
        }
        if (state == GameState.PAUSED) {
            if (key == KeyEvent.VK_P || key == KeyEvent.VK_ESCAPE) state = GameState.PLAYING;
            return;
        }
        if (state == GameState.SHOP) {
            if (key == KeyEvent.VK_1) buy(1);
            if (key == KeyEvent.VK_2) buy(2);
            if (key == KeyEvent.VK_3) buy(3);
            if (key == KeyEvent.VK_4) buy(4);
            if (key == KeyEvent.VK_U || key == KeyEvent.VK_ESCAPE) state = GameState.PLAYING;
            return;
        }
        if (key == KeyEvent.VK_UP || key == KeyEvent.VK_W) up = true;
        if (key == KeyEvent.VK_DOWN || key == KeyEvent.VK_S) down = true;
        if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) left = true;
        if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) right = true;
        if (key == KeyEvent.VK_E) interact();
        if (key == KeyEvent.VK_P || key == KeyEvent.VK_ESCAPE) state = GameState.PAUSED;
        if (key == KeyEvent.VK_U) state = GameState.SHOP;
    }

    @Override public void keyReleased(KeyEvent e) {
        int key = e.getKeyCode();
        if (key == KeyEvent.VK_UP || key == KeyEvent.VK_W) up = false;
        if (key == KeyEvent.VK_DOWN || key == KeyEvent.VK_S) down = false;
        if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) left = false;
        if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) right = false;
    }

    @Override public void keyTyped(KeyEvent e) { }
}
