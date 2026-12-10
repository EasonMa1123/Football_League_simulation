# Football League Simulation

A football league simulator with a Swing GUI: live league table, fixtures
and results by matchweek, top scorers, club squads and a mid-season
transfer window. Every player has a position (goalkeeper to striker) with
position-based attributes, and every club has a manager who chooses a
formation (4-4-2, 4-3-3, 4-2-3-1, 3-5-2, 3-4-3 or 5-3-2) and picks the
starting XI. Match results are simulated from the two starting XIs
(attack vs defence ratings), with goals credited to individual players.
Halfway through the season the transfer window opens: managers sign
upgrades for the weakest slot in their formation, fees are negotiated
from each player's market value, and club budgets change as money moves
between clubs.

## Requirements

- JDK 17 or newer (`java -version`)
- Apache Maven 3.9 or newer (`mvn -version`)

On Windows, install Maven with WinGet:

```powershell
winget install --id Apache.Maven --exact
```

Open a new terminal after installation so the Maven `bin` directory is on
`PATH`. Set `JAVA_HOME` to your JDK installation if it is not already set.

## Run the GUI

```powershell
mvn compile exec:java
```

or build a runnable jar:

```powershell
mvn package
java -jar target/football-league-simulation-1.0-SNAPSHOT.jar
```

In the GUI you can:

- Start a new season with 10–24 clubs (names and squads are generated)
- Simulate one matchweek at a time, the whole season at once, or auto-play
  it at an adjustable speed
- Watch the league table update (played, W/D/L, goals, goal difference,
  points, last-five form and each club's formation; top four and
  relegation places highlighted)
- Browse fixtures and results by matchweek — double-click a result to see
  the goalscorers, minutes, managers and formations
- See the top scorers chart, with each scorer's position
- At halfway, the transfer window runs: a summary pops up, and the
  Transfers tab lists every deal with its fee and market value, plus a
  club finances table showing how each budget changed (start budget,
  spent, received, budget now)
- Click a club in the table to see its manager, a pitch diagram of his
  formation and starting XI, and the full squad with positions, position
  ratings, market values and attributes

## Console mode

```powershell
mvn compile exec:java -Dexec.args="--console"
```

prints every result, the final league table and the top scorers. Console
mode is also used automatically when no display is available.

## Build and test

Run these commands from the repository root:

```powershell
mvn clean test
mvn package
```

The application entry point is `main.java`; the simulation model is in
`simulation_object` (`season` drives a whole season, `league_table` holds
the standings, `match` simulates a game from squad ratings) and the Swing
front end is in `gui`. Maven compiles everything for Java 17. Tests belong
in `src/test/java`. Maven writes compiled classes and reports to `target`;
test reports are in `target/surefire-reports`.
