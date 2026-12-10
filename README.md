# Football League Simulation

A football league simulator with a Swing GUI: live league table, fixtures
and results by matchweek, top scorers and club squads. Match results are
simulated from each squad's player attributes (attack vs defence ratings),
with goals credited to individual players.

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
  points and last-five form; top four and relegation places highlighted)
- Browse fixtures and results by matchweek — double-click a result to see
  the goalscorers and minutes
- See the top scorers chart
- Click a club in the table to inspect its squad and player attributes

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
