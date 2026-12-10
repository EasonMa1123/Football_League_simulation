package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import simulation_object.club;
import simulation_object.league_table;
import simulation_object.match;
import simulation_object.player;
import simulation_object.season;

/**
 * Swing front end for the football league simulation: live league table,
 * fixtures and results by matchweek, top scorers and club squads, with
 * buttons to simulate a matchweek, the whole season, or auto-play it.
 */
public class LeagueGui extends JFrame {

    private static final Integer[] TEAM_COUNTS = {10, 12, 16, 18, 20, 24};
    private static final String[] TABLE_COLUMNS =
            {"Pos", "Team", "P", "W", "D", "L", "GF", "GA", "GD", "Pts", "Form"};
    private static final String[] SCORER_COLUMNS = {"#", "Player", "Club", "Goals"};
    private static final String[] SQUAD_COLUMNS =
            {"Player", "Age", "Ovr", "Att", "Def", "Goals", "Pace", "Shooting",
             "Passing", "Vision", "Tackle", "Physical", "Stamina", "Jumping", "Consistency"};

    private season season;

    private final JLabel statusLabel = new JLabel();
    private final DefaultTableModel tableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable leagueTable = new JTable(tableModel);
    private final DefaultTableModel scorerModel = new DefaultTableModel(SCORER_COLUMNS, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final DefaultTableModel squadModel = new DefaultTableModel(SQUAD_COLUMNS, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JComboBox<String> roundSelector = new JComboBox<>();
    private final DefaultTableModel fixtureModel = new DefaultTableModel(
            new String[]{"Home", "Score", "Away"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable fixtureTable = new JTable(fixtureModel);
    private final JTextArea logArea = new JTextArea(6, 40);
    private final JLabel clubTitle = new JLabel("Select a club in the table");
    private final JCheckBox autoPlayBox = new JCheckBox("Auto-play");
    private final Timer autoPlayTimer;

    public LeagueGui() {
        super("Football League Simulation");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 720);
        setLocationRelativeTo(null);

        autoPlayTimer = new Timer(700, event -> {
            if (season.isFinished()) {
                stopAutoPlay();
            } else {
                playNextRound();
            }
        });

        add(buildToolbar(), BorderLayout.NORTH);
        add(buildMainSplit(), BorderLayout.CENTER);
        add(buildLogPanel(), BorderLayout.SOUTH);

        newSeason(20);
    }

    public static void launch() {
        SwingUtilities.invokeLater(() -> new LeagueGui().setVisible(true));
    }

    // ---- Layout ----

    private JPanel buildToolbar() {
        JPanel toolbar = new JPanel();
        JButton newSeasonButton = new JButton("New Season");
        JComboBox<Integer> teamCountBox = new JComboBox<>(TEAM_COUNTS);
        teamCountBox.setSelectedItem(20);
        JButton nextRoundButton = new JButton("Simulate Matchweek");
        JButton simulateAllButton = new JButton("Simulate All");
        JSlider speedSlider = new JSlider(100, 2000, 700);
        speedSlider.setPreferredSize(new Dimension(110, 24));
        speedSlider.setToolTipText("Auto-play speed");

        newSeasonButton.addActionListener(event -> {
            stopAutoPlay();
            newSeason((Integer) teamCountBox.getSelectedItem());
        });
        nextRoundButton.addActionListener(event -> playNextRound());
        simulateAllButton.addActionListener(event -> {
            stopAutoPlay();
            season.simulateAll();
            log("Season simulated to the end.");
            refreshAll();
            announceChampion();
        });
        autoPlayBox.addActionListener(event -> {
            if (autoPlayBox.isSelected()) {
                autoPlayTimer.start();
            } else {
                autoPlayTimer.stop();
            }
        });
        speedSlider.addChangeListener(event ->
                autoPlayTimer.setDelay(speedSlider.getValue()));

        toolbar.add(newSeasonButton);
        toolbar.add(new JLabel("Teams:"));
        toolbar.add(teamCountBox);
        toolbar.add(nextRoundButton);
        toolbar.add(simulateAllButton);
        toolbar.add(autoPlayBox);
        toolbar.add(speedSlider);
        toolbar.add(statusLabel);
        return toolbar;
    }

    private JSplitPane buildMainSplit() {
        leagueTable.setRowHeight(20);
        leagueTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {36, 158, 32, 32, 32, 32, 38, 38, 38, 40, 64};
        for (int i = 0; i < widths.length; i++) {
            leagueTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        leagueTable.setDefaultRenderer(Object.class, new LeagueTableRenderer());
        leagueTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedClub();
            }
        });
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("League Table"));
        tablePanel.add(new JScrollPane(leagueTable), BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Fixtures & Results", buildFixturesPanel());
        tabs.addTab("Top Scorers", new JScrollPane(new JTable(scorerModel)));
        tabs.addTab("Club", buildClubPanel());

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tablePanel, tabs);
        split.setDividerLocation(560);
        return split;
    }

    private JPanel buildFixturesPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        JPanel selectorPanel = new JPanel();
        selectorPanel.add(new JLabel("Matchweek:"));
        selectorPanel.add(roundSelector);
        selectorPanel.add(new JLabel("(double-click a result for scorers)"));
        panel.add(selectorPanel, BorderLayout.NORTH);

        fixtureTable.setRowHeight(20);
        fixtureTable.getColumnModel().getColumn(0).setPreferredWidth(180);
        fixtureTable.getColumnModel().getColumn(1).setPreferredWidth(60);
        fixtureTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        fixtureTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2) {
                    showMatchDetail();
                }
            }
        });
        panel.add(new JScrollPane(fixtureTable), BorderLayout.CENTER);

        roundSelector.addActionListener(event -> refreshFixtures());
        return panel;
    }

    private JPanel buildClubPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        clubTitle.setFont(clubTitle.getFont().deriveFont(Font.BOLD, 14f));
        panel.add(clubTitle, BorderLayout.NORTH);
        JTable squadTable = new JTable(squadModel);
        squadTable.setRowHeight(18);
        panel.add(new JScrollPane(squadTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildLogPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Latest Results"));
        logArea.setEditable(false);
        panel.add(new JScrollPane(logArea), BorderLayout.CENTER);
        return panel;
    }

    // ---- Behaviour ----

    private void newSeason(int teamCount) {
        season = new season(teamCount);
        roundSelector.removeAllItems();
        for (int round = 0; round < season.getRoundCount(); round++) {
            roundSelector.addItem("Matchweek " + (round + 1)
                    + " (Day " + (season.getRoundDay(round) + 1) + ")");
        }
        roundSelector.setSelectedIndex(0);
        logArea.setText("");
        log("New season started with " + teamCount + " clubs, "
                + season.getRoundCount() + " matchweeks.");
        refreshAll();
    }

    private void playNextRound() {
        if (season.isFinished()) {
            stopAutoPlay();
            return;
        }
        int roundIndex = season.getNextRoundIndex();
        List<match> played = season.simulateNextRound();
        StringBuilder builder = new StringBuilder();
        builder.append("Matchweek ").append(roundIndex + 1)
                .append(" (Day ").append(season.getRoundDay(roundIndex) + 1).append("):\n");
        for (match game : played) {
            match.Result result = game.getResult();
            builder.append(String.format("  %s %d - %d %s%n",
                    game.getHomeClub().getName(), result.homeGoals(),
                    result.awayGoals(), game.getAwayClub().getName()));
        }
        log(builder.toString());
        roundSelector.setSelectedIndex(Math.min(roundIndex + 1, season.getRoundCount() - 1));
        refreshAll();
        if (season.isFinished()) {
            stopAutoPlay();
            announceChampion();
        }
    }

    private void stopAutoPlay() {
        autoPlayTimer.stop();
        autoPlayBox.setSelected(false);
    }

    private void announceChampion() {
        club champion = season.getChampion();
        if (champion != null) {
            log("Champions: " + champion.getName());
            JOptionPane.showMessageDialog(this,
                    champion.getName() + " win the league!",
                    "Season Finished", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void refreshAll() {
        refreshTable();
        refreshFixtures();
        refreshScorers();
        showSelectedClub();
        int played = season.getNextRoundIndex();
        statusLabel.setText(season.isFinished()
                ? "Season finished — champions: " + season.getChampion().getName()
                : "Matchweek " + played + " of " + season.getRoundCount() + " played");
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        List<league_table.Standing> standings = season.getTable().getStandings();
        for (int i = 0; i < standings.size(); i++) {
            league_table.Standing standing = standings.get(i);
            tableModel.addRow(new Object[]{
                    i + 1,
                    standing.getClub().getName(),
                    standing.getPlayed(),
                    standing.getWon(),
                    standing.getDrawn(),
                    standing.getLost(),
                    standing.getGoalsFor(),
                    standing.getGoalsAgainst(),
                    standing.getGoalDifference(),
                    standing.getPoints(),
                    standing.getForm()
            });
        }
    }

    private void refreshFixtures() {
        int roundIndex = roundSelector.getSelectedIndex();
        fixtureModel.setRowCount(0);
        if (roundIndex < 0 || roundIndex >= season.getRoundCount()) {
            return;
        }
        for (match game : season.getRounds().get(roundIndex)) {
            String score = game.isPlayed()
                    ? game.getResult().homeGoals() + " - " + game.getResult().awayGoals()
                    : "vs";
            fixtureModel.addRow(new Object[]{
                    game.getHomeClub().getName(), score, game.getAwayClub().getName()});
        }
    }

    private void refreshScorers() {
        scorerModel.setRowCount(0);
        List<season.Scorer> scorers = season.getTopScorers(20);
        for (int i = 0; i < scorers.size(); i++) {
            season.Scorer scorer = scorers.get(i);
            scorerModel.addRow(new Object[]{
                    i + 1, scorer.player().getName(), scorer.club().getName(), scorer.goals()});
        }
    }

    private void showSelectedClub() {
        int row = leagueTable.getSelectedRow();
        squadModel.setRowCount(0);
        if (row < 0 || row >= season.getTable().getStandings().size()) {
            clubTitle.setText("Select a club in the table");
            return;
        }
        club selected = season.getTable().getStandings().get(row).getClub();
        clubTitle.setText(String.format("%s — squad rating %.1f (attack %.1f, defence %.1f)",
                selected.getName(), selected.getSquadRating(),
                selected.getAttackRating(), selected.getDefenceRating()));
        for (player squadPlayer : selected.getSquad()) {
            squadModel.addRow(new Object[]{
                    squadPlayer.getName(),
                    squadPlayer.getAge(),
                    String.format("%.0f", squadPlayer.getOverall()),
                    String.format("%.0f", squadPlayer.getAttackRating()),
                    String.format("%.0f", squadPlayer.getDefenceRating()),
                    season.getGoals(squadPlayer),
                    squadPlayer.getAttributes().getAttribute("pace"),
                    squadPlayer.getAttributes().getAttribute("shooting"),
                    squadPlayer.getAttributes().getAttribute("passing"),
                    squadPlayer.getAttributes().getAttribute("vision"),
                    squadPlayer.getAttributes().getAttribute("tackle"),
                    squadPlayer.getAttributes().getAttribute("physical"),
                    squadPlayer.getAttributes().getAttribute("stamina"),
                    squadPlayer.getAttributes().getAttribute("jumping"),
                    squadPlayer.getAttributes().getAttribute("consistency")
            });
        }
    }

    private void showMatchDetail() {
        int row = fixtureTable.getSelectedRow();
        int roundIndex = roundSelector.getSelectedIndex();
        if (row < 0 || roundIndex < 0) {
            return;
        }
        match game = season.getRounds().get(roundIndex).get(row);
        if (!game.isPlayed()) {
            JOptionPane.showMessageDialog(this, "This match has not been played yet.",
                    "Match Detail", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        match.Result result = game.getResult();
        StringBuilder detail = new StringBuilder();
        detail.append(String.format("%s %d - %d %s%n%n",
                game.getHomeClub().getName(), result.homeGoals(),
                result.awayGoals(), game.getAwayClub().getName()));
        for (match.Goal goal : result.allGoals()) {
            club scoringClub = result.homeScorers().contains(goal)
                    ? game.getHomeClub() : game.getAwayClub();
            detail.append(String.format("%d'  %s (%s)%n",
                    goal.minute(), goal.scorer().getName(), scoringClub.getName()));
        }
        if (result.allGoals().isEmpty()) {
            detail.append("No goals.");
        }
        JOptionPane.showMessageDialog(this, detail.toString(),
                "Match Detail", JOptionPane.INFORMATION_MESSAGE);
    }

    private void log(String text) {
        logArea.append(text.endsWith("\n") ? text : text + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    /** Highlights the champions' place, the top four and the relegation zone. */
    private class LeagueTableRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                int teams = table.getRowCount();
                if (row == 0) {
                    component.setBackground(new Color(255, 236, 170));
                } else if (row < 4) {
                    component.setBackground(new Color(220, 242, 220));
                } else if (teams > 4 && row >= teams - 3) {
                    component.setBackground(new Color(250, 222, 222));
                } else {
                    component.setBackground(Color.WHITE);
                }
            }
            if (column == 9) {
                component.setFont(component.getFont().deriveFont(Font.BOLD));
            }
            return component;
        }
    }
}
