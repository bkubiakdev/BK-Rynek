package pl.bkubiak.bkrynek.client.market.clean;

import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.*;

import java.util.Collection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
public final class ScoreboardUtility {

    private static final Pattern BALANCE_LINE_PATTERN = Pattern.compile(
        "(?i)(?:pieniądze|pieniadze|balance|stan konta|portfel|wallet|saldo|finanse|konto|^\\s*[»>]?\\s*\\$)\\s*[:=\\-»]*[^0-9.,]*([0-9][0-9., \\u00a0\\u202f]*)(mld|[kmbt])?");
    public static double parseBalanceLine(String raw) {
        if(raw==null)return -1;
        String clean=ItemStackExtractor.toReadablePlain(raw);
        Matcher m=BALANCE_LINE_PATTERN.matcher(clean);
        if(!m.find())return -1;
        return AutoMarketScanner.parsePriceWithSuffix(m.group(1).trim()+(m.group(2)==null?"":m.group(2)));
    }

    private ScoreboardUtility() {
    }

    public static double getBalance() {
        try {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.world == null || client.player == null)
                return -1;

            Scoreboard scoreboard = client.world.getScoreboard();

            ScoreboardObjective sidebarObj = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
            if (sidebarObj != null) {
                double result = extractFromObjective(scoreboard, sidebarObj);
                if (result >= 0)
                    return result;
            }

            for (ScoreboardObjective obj : scoreboard.getObjectives()) {
                if (obj == sidebarObj)
                    continue;
                double result = extractFromObjective(scoreboard, obj);
                if (result >= 0)
                    return result;
            }

        } catch (Exception ignored) {
        }
        return -1;
    }

    private static double extractFromObjective(Scoreboard scoreboard, ScoreboardObjective objective) {
        Collection<ScoreboardEntry> entries = scoreboard.getScoreboardEntries(objective);

        for (ScoreboardEntry entry : entries) {
            String owner = entry.owner();
            StringBuilder fullLine = new StringBuilder();

            Team team = scoreboard.getScoreHolderTeam(owner);
            if (team != null) {
                fullLine.append(team.getPrefix().getString());
                fullLine.append(owner);
                fullLine.append(team.getSuffix().getString());
            } else {
                fullLine.append(owner);
            }

            if (entry.display() != null) {
                fullLine.append(" ").append(entry.display().getString());
            }

            double value=parseBalanceLine(fullLine.toString());
            if(value>=0)return value;
        }
        return -1;
    }

    public static String getFormattedBalance() {
        double bal = getBalance();
        if (bal < 0)
            return "---";
        return TextUtility.formatMoney(bal) + "$";
    }
}


