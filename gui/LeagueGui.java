package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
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
import simulation_object.transfer;

/**
 * Swing front end for the football league simulation: live league table,
 * fixtures and results by matchweek, top scorers and club squads, with
 * buttons to simulate a matchweek, the whole season, or auto-play it.
 */
public class LeagueGui extends JFrame {

    private static final Integer[] TEAM_COUNTS = {10, 12, 16, 18, 20, 24};
    private static final String[] TABLE_COLUMNS =
            {"Pos", "Team", "Formation", "P", "W", "D", "L", "GF", "GA", "GD", "Pts", "Form"};
    private static final String[] SCORER_COLUMNS = {"#", "Player", "Pos", "Club", "Goals"};
    private static final String[] SQUAD_COLUMNS =
            {"Pos", "Player", "Age", "Ovr", "Pos Rtg", "XI", "Att", "Def", "Goals", "Pace",
             "Shooting", "Passing", "Vision", "Tackle", "Physical", "Stamina", "Jumping",
             "Consistency", "Value"};
    private static final String[] TRANSFER_COLUMNS =
            {"#", "Player", "Pos", "Age", "Ovr", "From", "To", "Fee", "Value", "Fee vs Value"};
    private static final String[] FINANCE_COLUMNS =
            {"Club", "Start Budget", "Spent", "Received", "Budget Now", "Change", "In", "Out"};
    private static final int TRANSFERS_TAB = 2;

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
    private final DefaultTableModel transferModel = new DefaultTableModel(TRANSFER_COLUMNS, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final DefaultTableModel financeModel = new DefaultTableModel(FINANCE_COLUMNS, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel transferSummary = new JLabel();
    private final FormationPitchPanel pitchPanel = new FormationPitchPanel();
    private JTabbedPane tabs;
    private boolean transferDialogShown = false;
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
            if (season.isTransferWindowCompleted() && !transferDialogShown) {
                logTransfers(season.getTransfers());
                tabs.setSelectedIndex(TRANSFERS_TAB);
                showTransferWindowDialog(season.getTransfers());
            }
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
        int[] widths = {36, 150, 72, 32, 32, 32, 32, 38, 38, 38, 40, 64};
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

        tabs = new JTabbedPane();
        tabs.addTab("Fixtures & Results", buildFixturesPanel());
        tabs.addTab("Top Scorers", new JScrollPane(new JTable(scorerModel)));
        tabs.addTab("Transfers", buildTransfersPanel());
        tabs.addTab("Club", buildClubPanel());

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tablePanel, tabs);
        split.setDividerLocation(620);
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
        clubTitle.setFont(clubTitle.getFont().deriveFont(Font.BOLD, 13f));
        panel.add(clubTitle, BorderLayout.NORTH);
        JTable squadTable = new JTable(squadModel);
        squadTable.setRowHeight(18);
        squadTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] squadWidths = {42, 132, 36, 36, 54, 32, 36, 36, 44,
                48, 58, 52, 48, 48, 56, 52, 52, 70, 62};
        for (int i = 0; i < squadWidths.length; i++) {
            squadTable.getColumnModel().getColumn(i).setPreferredWidth(squadWidths[i]);
        }
        JPanel pitchHolder = new JPanel(new BorderLayout());
        pitchHolder.setBorder(BorderFactory.createTitledBorder("Formation — Starting XI"));
        pitchHolder.add(pitchPanel, BorderLayout.CENTER);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                pitchHolder, new JScrollPane(squadTable));
        split.setDividerLocation(280);
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildTransfersPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        transferSummary.setFont(transferSummary.getFont().deriveFont(Font.BOLD, 13f));
        panel.add(transferSummary, BorderLayout.NORTH);

        JTable transferTable = new JTable(transferModel);
        transferTable.setRowHeight(20);
        int[] widths = {30, 150, 44, 36, 36, 130, 130, 70, 70, 84};
        for (int i = 0; i < widths.length; i++) {
            transferTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        transferTable.setDefaultRenderer(Object.class, new TransferRenderer());
        JPanel dealsPanel = new JPanel(new BorderLayout());
        dealsPanel.setBorder(BorderFactory.createTitledBorder("Completed Transfers (biggest fee first)"));
        dealsPanel.add(new JScrollPane(transferTable), BorderLayout.CENTER);

        JTable financeTable = new JTable(financeModel);
        financeTable.setRowHeight(18);
        JPanel financePanel = new JPanel(new BorderLayout());
        financePanel.setBorder(BorderFactory.createTitledBorder("Club Finances"));
        financePanel.add(new JScrollPane(financeTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, dealsPanel, financePanel);
        split.setDividerLocation(260);
        panel.add(split, BorderLayout.CENTER);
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
        transferDialogShown = false;
        logArea.setText("");
        log("New season started with " + teamCount + " clubs, "
                + season.getRoundCount() + " matchweeks. Mid-season transfer window "
                + "after Matchweek " + season.getTransferWindowRound() + ".");
        refreshAll();
    }

    private void playNextRound() {
        if (season.isFinished()) {
            stopAutoPlay();
            return;
        }
        if (season.isTransferWindowDue()) {
            List<transfer> deals = season.runTransferWindow();
            logTransfers(deals);
            refreshAll();
            tabs.setSelectedIndex(TRANSFERS_TAB);
            if (!autoPlayBox.isSelected()) {
                showTransferWindowDialog(deals);
                return;
            }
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
        refreshTransfers();
        showSelectedClub();
        int played = season.getNextRoundIndex();
        if (season.isFinished()) {
            statusLabel.setText("Season finished — champions: " + season.getChampion().getName());
        } else if (season.isTransferWindowDue()) {
            statusLabel.setText("Halfway — transfer window opens next");
        } else if (season.isTransferWindowCompleted()) {
            statusLabel.setText("Matchweek " + played + " of " + season.getRoundCount()
                    + " played · window closed (" + season.getTransfers().size()
                    + " deals, " + transfer.formatMoney(season.getTotalTransferSpend()) + ")");
        } else {
            statusLabel.setText("Matchweek " + played + " of " + season.getRoundCount()
                    + " played · transfer window after Matchweek "
                    + season.getTransferWindowRound());
        }
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        List<league_table.Standing> standings = season.getTable().getStandings();
        for (int i = 0; i < standings.size(); i++) {
            league_table.Standing standing = standings.get(i);
            tableModel.addRow(new Object[]{
                    i + 1,
                    standing.getClub().getName(),
                    standing.getClub().getFormation().getDisplayName(),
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
                    i + 1, scorer.player().getName(), scorer.player().getPosition(),
                    scorer.club().getName(), scorer.goals()});
        }
    }

    private void showSelectedClub() {
        int row = leagueTable.getSelectedRow();
        squadModel.setRowCount(0);
        if (row < 0 || row >= season.getTable().getStandings().size()) {
            clubTitle.setText("Select a club in the table");
            pitchPanel.setClub(null);
            return;
        }
        club selected = season.getTable().getStandings().get(row).getClub();
        simulation_object.manager manager = selected.getManager();
        clubTitle.setText(String.format(
                "<html>%s — squad %.1f (attack %.1f, defence %.1f)<br>"
                        + "Manager: %s (%s, coaching %d) · Formation %s<br>"
                        + "Budget %s (started %s, %s)</html>",
                selected.getName(), selected.getSquadRating(),
                selected.getAttackRating(), selected.getDefenceRating(),
                manager.getName(), manager.getStyle(), manager.getCoachingRating(),
                selected.getFormation().getDisplayName(),
                transfer.formatMoney(selected.getTransferBudget()),
                transfer.formatMoney(selected.getInitialTransferBudget()),
                signedMoney(selected.getBudgetChange())));
        pitchPanel.setClub(selected);

        List<player> squad = new java.util.ArrayList<>(List.of(selected.getSquad()));
        squad.sort(java.util.Comparator
                .comparingInt((player p) -> p.getPosition().getGroup().ordinal())
                .thenComparing(java.util.Comparator.comparingDouble(
                        (player p) -> p.getRatingAt(p.getPosition())).reversed()));
        java.util.Set<player> starters = new java.util.HashSet<>();
        for (simulation_object.manager.selection selection : selected.getStartingXI()) {
            starters.add(selection.player());
        }
        for (player squadPlayer : squad) {
            squadModel.addRow(new Object[]{
                    squadPlayer.getPosition(),
                    squadPlayer.getName(),
                    squadPlayer.getAge(),
                    String.format("%.0f", squadPlayer.getOverall()),
                    String.format("%.0f", squadPlayer.getRatingAt(squadPlayer.getPosition())),
                    starters.contains(squadPlayer) ? "Yes" : "",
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
                    squadPlayer.getAttributes().getAttribute("consistency"),
                    transfer.formatMoney(
                            squadPlayer.getMarketValue(season.getGoals(squadPlayer)))
            });
        }
    }

    private void refreshTransfers() {
        transferModel.setRowCount(0);
        List<transfer> deals = new java.util.ArrayList<>(season.getTransfers());
        deals.sort(java.util.Comparator.comparingLong(transfer::fee).reversed());
        for (int i = 0; i < deals.size(); i++) {
            transfer deal = deals.get(i);
            transferModel.addRow(new Object[]{
                    i + 1,
                    deal.player().getName(),
                    deal.playerPosition(),
                    deal.playerAge(),
                    deal.playerOverall(),
                    deal.fromClub().getName(),
                    deal.toClub().getName(),
                    deal.formattedFee(),
                    deal.formattedMarketValue(),
                    deal.feeVsValue()
            });
        }

        financeModel.setRowCount(0);
        for (league_table.Standing standing : season.getTable().getStandings()) {
            club team = standing.getClub();
            long in = season.getTransfers().stream()
                    .filter(deal -> deal.toClub() == team).count();
            long out = season.getTransfers().stream()
                    .filter(deal -> deal.fromClub() == team).count();
            financeModel.addRow(new Object[]{
                    team.getName(),
                    transfer.formatMoney(team.getInitialTransferBudget()),
                    transfer.formatMoney(team.getTransferSpent()),
                    transfer.formatMoney(team.getTransferReceived()),
                    transfer.formatMoney(team.getTransferBudget()),
                    signedMoney(team.getBudgetChange()),
                    in,
                    out
            });
        }

        if (!season.isTransferWindowCompleted()) {
            transferSummary.setText("Transfer window opens after Matchweek "
                    + season.getTransferWindowRound() + " — no deals yet");
        } else if (deals.isEmpty()) {
            transferSummary.setText("Window closed after Matchweek "
                    + season.getTransferWindowRound() + ": no deals completed");
        } else {
            transfer biggest = season.getBiggestTransfer();
            transferSummary.setText(String.format(
                    "Window closed after Matchweek %d: %d deals · %s spent · Biggest: %s %s (%s → %s)",
                    season.getTransferWindowRound(), deals.size(),
                    transfer.formatMoney(season.getTotalTransferSpend()),
                    biggest.player().getName(), biggest.formattedFee(),
                    biggest.fromClub().getName(), biggest.toClub().getName()));
        }
    }

    private void logTransfers(List<transfer> deals) {
        if (deals.isEmpty()) {
            log("Mid-season transfer window: no deals completed.");
            return;
        }
        List<transfer> byFee = new java.util.ArrayList<>(deals);
        byFee.sort(java.util.Comparator.comparingLong(transfer::fee).reversed());
        StringBuilder builder = new StringBuilder();
        builder.append(String.format(
                "Mid-season transfer window closed: %d deals, %s spent.%n",
                deals.size(), transfer.formatMoney(season.getTotalTransferSpend())));
        for (transfer deal : byFee) {
            builder.append("  TRANSFER ").append(deal).append("\n");
        }
        builder.append("Club finances and squads updated — see the Transfers tab.");
        log(builder.toString());
    }

    private void showTransferWindowDialog(List<transfer> deals) {
        transferDialogShown = true;
        StringBuilder detail = new StringBuilder();
        if (deals.isEmpty()) {
            detail.append("The mid-season transfer window has closed with no deals.\n");
        } else {
            List<transfer> byFee = new java.util.ArrayList<>(deals);
            byFee.sort(java.util.Comparator.comparingLong(transfer::fee).reversed());
            detail.append(String.format("%d deals completed, %s spent in total.%n%n",
                    deals.size(), transfer.formatMoney(season.getTotalTransferSpend())));
            detail.append("Biggest deals:\n");
            for (int i = 0; i < Math.min(5, byFee.size()); i++) {
                detail.append("  ").append(byFee.get(i)).append("\n");
            }
            detail.append("\nSquads and club finances have changed for the second half. "
                    + "Full list and finances are in the Transfers tab.");
        }
        JOptionPane.showMessageDialog(this, detail.toString(),
                "Mid-Season Transfer Window", JOptionPane.INFORMATION_MESSAGE);
    }

    private String signedMoney(long amount) {
        return (amount > 0 ? "+" : "") + transfer.formatMoney(amount);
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
        detail.append(String.format("%s %d - %d %s%n",
                game.getHomeClub().getName(), result.homeGoals(),
                result.awayGoals(), game.getAwayClub().getName()));
        detail.append(String.format("%s (%s, %s) vs %s (%s, %s)%n%n",
                game.getHomeClub().getName(),
                game.getHomeClub().getFormation().getDisplayName(),
                game.getHomeClub().getManager().getName(),
                game.getAwayClub().getName(),
                game.getAwayClub().getFormation().getDisplayName(),
                game.getAwayClub().getManager().getName()));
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

    /** Bolds the fee column in the transfers table. */
    private class TransferRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            if (column == 7) {
                component.setFont(component.getFont().deriveFont(Font.BOLD));
            }
            return component;
        }
    }

    /**
     * Draws the selected club's formation on a pitch: the manager's
     * starting XI placed at their formation slots, attacking end at
     * the top.
     */
    private class FormationPitchPanel extends JPanel {
        private club displayedClub;

        FormationPitchPanel() {
            setPreferredSize(new Dimension(290, 400));
            setMinimumSize(new Dimension(220, 300));
        }

        void setClub(club newClub) {
            displayedClub = newClub;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            g.setColor(new Color(58, 140, 66));
            g.fillRect(0, 0, width, height);
            g.setColor(Color.WHITE);
            g.drawRect(10, 10, width - 20, height - 20);
            g.drawLine(10, height / 2, width - 10, height / 2);
            g.drawOval(width / 2 - 30, height / 2 - 30, 60, 60);
            g.drawRect(width / 2 - 55, 10, 110, 42);
            g.drawRect(width / 2 - 55, height - 52, 110, 42);

            if (displayedClub == null) {
                g.setFont(g.getFont().deriveFont(Font.BOLD, 12f));
                String text = "Select a club";
                FontMetrics metrics = g.getFontMetrics();
                g.drawString(text, (width - metrics.stringWidth(text)) / 2, height / 2);
                return;
            }

            g.setFont(g.getFont().deriveFont(Font.BOLD, 13f));
            String heading = displayedClub.getFormation().getDisplayName()
                    + " — " + displayedClub.getManager().getName();
            FontMetrics headingMetrics = g.getFontMetrics();
            g.drawString(heading, (width - headingMetrics.stringWidth(heading)) / 2, 24);

            for (simulation_object.manager.selection selection : displayedClub.getStartingXI()) {
                int x = 16 + selection.slot().x() * (width - 32) / 100;
                int y = 30 + selection.slot().y() * (height - 46) / 100;
                g.setColor(switch (selection.position().getGroup()) {
                    case GOALKEEPER -> new Color(245, 197, 66);
                    case DEFENCE -> new Color(70, 120, 220);
                    case MIDFIELD -> new Color(240, 240, 240);
                    case ATTACK -> new Color(220, 70, 60);
                });
                g.fillOval(x - 13, y - 13, 26, 26);
                g.setColor(Color.DARK_GRAY);
                g.drawOval(x - 13, y - 13, 26, 26);
                g.setFont(g.getFont().deriveFont(Font.BOLD, 8f));
                String positionLabel = selection.position().name();
                FontMetrics labelMetrics = g.getFontMetrics();
                g.drawString(positionLabel,
                        x - labelMetrics.stringWidth(positionLabel) / 2, y + 3);
                g.setColor(Color.WHITE);
                g.setFont(g.getFont().deriveFont(Font.BOLD, 9f));
                String surname = surnameOf(selection.player().getName());
                FontMetrics nameMetrics = g.getFontMetrics();
                g.drawString(surname, x - nameMetrics.stringWidth(surname) / 2, y + 24);
            }
        }

        private String surnameOf(String fullName) {
            int space = fullName.lastIndexOf(' ');
            return space < 0 ? fullName : fullName.substring(space + 1);
        }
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
            if (column == 10) {
                component.setFont(component.getFont().deriveFont(Font.BOLD));
            }
            return component;
        }
    }
}
