# PASADA TRICYCLE - Java 2D Game

**Tagline:** Sakay, Hatid, Kita!

A single-player top-down driving / arcade / simulation game. Pick up passengers, deliver them safely, collect fares, avoid traffic, and upgrade your tricycle.

## What's new in this build

- Continuously scrolling road background using `assets/Street Loop.png` (the road loops as the player drives).
- Three selectable routes:
  - **Calapan Town Proper** - balanced traffic.
  - **Public Market** - heavier traffic and colorful market stalls.
  - **Coastal Highway** - seaside shoulders and faster traffic.
- Route-specific traffic challenge and fare bonus.
- Your original passenger, tricycle, traffic, pickup, coin, money and tool assets are retained.
- Separate Java classes for the game panel, buttons, assets, traffic, passengers, game states and locations.
- Passenger pickup and delivery, fare collection, collision limit, increasing traffic difficulty, pause, restart and upgrade shop.

## Requirements

- JDK 17 or newer recommended (JDK 8+ should also work).
- Visual Studio Code with Java Extension Pack, or another Java IDE.

## Run on Windows

1. Extract the ZIP file.
2. Open the folder that contains `src`, `assets`, and `run-windows.bat` in VS Code.
3. Double-click `run-windows.bat`, or run these commands in the terminal:

```bash
mkdir out
javac -encoding UTF-8 -d out src/*.java
java -cp out Main
```

Keep the `assets` folder beside `src`. Do not move individual image files into the `src` folder.

## Controls

- Arrow keys or WASD: drive.
- E: pick up a passenger / interact.
- U: open or close the upgrade shop.
- P or Esc: pause / resume.
- On route selection: Left / Right to choose a route, Enter to start.
- In the shop: 1-4 to buy an upgrade.

## Project structure

```text
Pasada-Tricycle-Remake/
├── assets/
│   ├── Street Loop.png
│   ├── Main Road.png
│   ├── Main Vehicle Tricycle.gif
│   ├── Passenger 1.gif ... Passenger 6.gif
│   ├── Bus.png, Motor.png, Truck.png
│   ├── Vehicle 1.png ... Vehicle 3.png
│   └── Coin.png, Money.png, Tool.png, Pick Up.png
├── src/
│   ├── Main.java
│   ├── GamePanel.java
│   ├── GameButton.java
│   ├── GameState.java
│   ├── Location.java
│   ├── AssetManager.java
│   ├── Passenger.java
│   └── Traffic.java
├── github-link.txt
└── run-windows.bat
```


## Visual fixes in this revision
- Removed the pale gray/white checkerboard background from edge-connected pixels on vehicle PNGs. The original asset files are unchanged; transparency is applied when the game loads them.
- Reduced traffic vehicle dimensions so cars, motorcycles, buses, and trucks fit the roadway more naturally.
- Reduced the player tricycle to 64 x 96 pixels and adjusted its collision box.
- Moved waiting passengers onto the left and right sidewalks (outside the roadway).
- Reduced passenger sprite size to 24 x 46 pixels and resized the pickup marker.
- Added image previews to the route selection cards using the supplied `Street Loop.png` and `Main Road.png` artwork. The coastal card uses the supplied road artwork with a blue route tint; no replacement character art was created.


## Sprite size adjustment (latest)
- Player tricycle display: 88 x 132 pixels.
- Cars: 62 x 100 pixels.
- Motorcycles: 48 x 84 pixels.
- Buses and trucks: 70 x 122 pixels.
- Sidewalk passenger: 34 x 58 pixels, with a larger pickup marker.
- Player collision box enlarged to match the new tricycle display size.


## Latest right-lane and sprite sizing update
- The player tricycle is displayed at 108 x 162 pixels and starts in the right-side travel lane.
- Traffic spawns in the two right-side lanes rather than across the center of the road.
- Traffic sprites are slightly larger: cars 70 x 112, motorcycles 52 x 94, buses/trucks 78 x 136.
- Passenger sprite draw size is 54 x 96, with a larger pickup marker and highlight.
- PNG vehicle assets are cropped to their visible alpha bounds after checkerboard removal, so empty transparent canvas no longer makes the vehicles look tiny.
- Animated GIF playback is preserved; GIFs are enlarged at draw time rather than flattened into static images.


## Final pickup marker adjustment
- Removed the vehicle-shaped `Pick Up.png` icon displayed above waiting passengers.
- The passenger is now identified by the visible `PICK UP` label and the oval highlight only.
- All other supplied assets remain in the assets folder and are still available to the game.


## Two-way traffic update
- Traffic now uses four separate lanes.
- Vehicles on the left two lanes travel upward (toward the top of the screen).
- Vehicles on the right two lanes travel downward (toward the bottom of the screen).
- Vehicles spawn at the correct end of the road for their direction and are removed after leaving that end.
- Traffic remains independent from the player's tricycle and uses the existing collision detection.
