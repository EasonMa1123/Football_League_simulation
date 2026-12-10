import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import simulation_object.club;
import simulation_object.manager;
import simulation_object.player;
import simulation_object.position;
import simulation_object.season;
import simulation_object.transfer;

class transferAndFormationTest {

    @Test
    void squadsHaveBalancedPositionsAndAManager() {
        club team = new club("Test United");

        assertEquals(club.SQUAD_SIZE, team.getSquadSize());
        long goalkeepers = java.util.Arrays.stream(team.getSquad())
                .filter(p -> p.getPosition() == position.GK).count();
        assertEquals(2, goalkeepers);
        for (position.group group : position.group.values()) {
            assertTrue(java.util.Arrays.stream(team.getSquad())
                    .anyMatch(p -> p.getPosition().getGroup() == group),
                    "no players in group " + group);
        }
        assertNotNull(team.getManager());
        assertNotNull(team.getManager().getName());
        assertEquals(11, team.getFormation().getSlots().size());
    }

    @Test
    void managerPicksAnElevenWithAGoalkeeperInGoal() {
        club team = new club("Formation FC");

        List<manager.selection> xi = team.getStartingXI();
        assertEquals(11, xi.size());
        Set<player> picked = new HashSet<>();
        for (manager.selection selection : xi) {
            assertTrue(picked.add(selection.player()), "player picked twice");
            if (selection.position() == position.GK) {
                assertEquals(position.GK, selection.player().getPosition());
            }
            assertTrue(selection.rating() > 0);
        }
        assertTrue(team.getAttackRating() >= 1 && team.getAttackRating() <= 99);
        assertTrue(team.getDefenceRating() >= 1 && team.getDefenceRating() <= 99);
        assertTrue(team.getFormationRating() > 0);
    }

    @Test
    void playersRateBestInTheirNaturalPosition() {
        club team = new club("Position Rovers");
        player striker = java.util.Arrays.stream(team.getSquad())
                .filter(p -> p.getPosition() == position.ST).findFirst().orElseThrow();
        player keeper = java.util.Arrays.stream(team.getSquad())
                .filter(p -> p.getPosition() == position.GK).findFirst().orElseThrow();

        assertTrue(striker.getRatingAt(position.ST) > striker.getRatingAt(position.GK));
        assertTrue(keeper.getRatingAt(position.GK) > keeper.getRatingAt(position.ST));
        assertTrue(striker.getMarketValue() >= 100_000);
    }

    @Test
    void transferWindowRunsAtHalfwayAndMovesPlayersAndMoney() {
        season season = new season(20);
        assertEquals(19, season.getTransferWindowRound());
        assertFalse(season.isTransferWindowDue());

        while (!season.isTransferWindowDue()) {
            season.simulateNextRound();
        }
        long totalBudgetBefore = 0;
        for (club team : season.getClubs()) {
            totalBudgetBefore += team.getTransferBudget();
        }

        List<transfer> deals = season.runTransferWindow();

        assertFalse(deals.isEmpty(), "expected at least one mid-season transfer");
        assertTrue(season.isTransferWindowCompleted());
        assertTrue(season.runTransferWindow().isEmpty(), "window must only run once");

        long totalBudgetAfter = 0;
        long totalSpent = 0;
        long totalReceived = 0;
        for (club team : season.getClubs()) {
            totalBudgetAfter += team.getTransferBudget();
            totalSpent += team.getTransferSpent();
            totalReceived += team.getTransferReceived();
            assertEquals(team.getTransferReceived() - team.getTransferSpent(),
                    team.getBudgetChange());
            assertEquals(team.getInitialTransferBudget() + team.getBudgetChange(),
                    team.getTransferBudget());
            assertTrue(team.getSquadSize() >= club.MIN_SQUAD_SIZE);
            assertTrue(team.getSquadSize() <= club.MAX_SQUAD_SIZE);
        }
        assertEquals(totalBudgetBefore, totalBudgetAfter, "fees only move money around");
        assertEquals(season.getTotalTransferSpend(), totalSpent);
        assertEquals(totalSpent, totalReceived);

        Set<player> moved = new HashSet<>();
        for (transfer deal : deals) {
            assertTrue(deal.fee() > 0);
            assertTrue(deal.marketValue() > 0);
            assertNotNull(deal.playerPosition());
            assertTrue(moved.add(deal.player()), "player moved twice");
            assertTrue(deal.toClub().hasPlayer(deal.player()));
            assertFalse(deal.fromClub().hasPlayer(deal.player()));
            assertEquals(deal.toClub(), season.getClubOf(deal.player()));
        }
        assertNotNull(season.getBiggestTransfer());

        season.simulateAll();
        assertTrue(season.isFinished());
        assertNotNull(season.getChampion());
    }
}
