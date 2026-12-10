package simulation_object;

/**
 * One completed transfer in the mid-season window: who moved, from where
 * to where, and what he cost. The fee is the negotiated price actually
 * paid; the market value is what the player was worth on paper, so the
 * GUI can show whether a club overpaid or got a bargain.
 */
public record transfer(player player, club fromClub, club toClub, long fee,
                       long marketValue, int matchweek, int day,
                       int playerOverall, int playerAge, int goalsAtTransfer,
                       position playerPosition) {

    /** Fee as display text, e.g. £7.5m. */
    public String formattedFee() {
        return formatMoney(fee);
    }

    /** Market value as display text, e.g. £6.0m. */
    public String formattedMarketValue() {
        return formatMoney(marketValue);
    }

    /** How far the fee sits from market value, e.g. +25% or -10%. */
    public String feeVsValue() {
        if (marketValue <= 0) {
            return "—";
        }
        long percent = Math.round((fee - marketValue) * 100.0 / marketValue);
        return (percent >= 0 ? "+" : "") + percent + "%";
    }

    /** Formats a pound amount as £7.5m, £850k or £0. */
    public static String formatMoney(long amount) {
        if (amount == 0) {
            return "£0";
        }
        String sign = amount < 0 ? "-" : "";
        long absolute = Math.abs(amount);
        if (absolute >= 1_000_000) {
            return String.format("%s£%.1fm", sign, absolute / 1_000_000.0);
        }
        return String.format("%s£%dk", sign, Math.round(absolute / 1_000.0));
    }

    @Override
    public String toString() {
        return String.format("%s (%s, Ovr %d, age %d) %s → %s — %s",
                player.getName(), playerPosition, playerOverall, playerAge,
                fromClub.getName(), toClub.getName(), formattedFee());
    }
}
