package pl.bkubiak.bkrynek.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.Team;
import java.util.Collection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ScoreboardUtils {

    public static String getBalance() {
        try {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.world == null || client.player == null)
                return "---";

            Scoreboard scoreboard = client.world.getScoreboard();

            ScoreboardObjective sidebarObj = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
            if (sidebarObj != null) {
                String result = extractFromObjective(scoreboard, sidebarObj);
                if (!result.equals("---"))
                    return result;
            }

            for (ScoreboardObjective obj : scoreboard.getObjectives()) {
                if (obj == sidebarObj)
                    continue;
                String result = extractFromObjective(scoreboard, obj);
                if (!result.equals("---"))
                    return result;
            }

        } catch (Exception e) {
        }
        return "---";
    }

    private static String extractFromObjective(Scoreboard scoreboard, ScoreboardObjective objective) {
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

            String clean = pl.bkubiak.bkrynek.core.util.ColorStripUtils.stripAllColorsAndFormats(fullLine.toString());
            String lower = clean.toLowerCase();

            if (lower.contains("pieni\u0105dze") || lower.contains("pieniadze") || lower.contains("balance")
                    || lower.contains("stan konta") || lower.contains("$")) {

                String filtered = clean.replaceAll("(?i)[^0-9.,kKmM\u0024\u007A\u0142LNP]", "").trim();

                Pattern p = Pattern.compile("([0-9.,]+)\\s?([$]|z\u0142|PLN|k|m)?", Pattern.CASE_INSENSITIVE);
                Matcher m = p.matcher(filtered);

                String bestMatch = null;
                while (m.find()) {
                    String candidate = m.group(0).trim();
                    if (candidate.matches(".*[0-9].*")) {
                        bestMatch = candidate;
                    }
                }

                if (bestMatch != null) {
                    if (!bestMatch.contains("$") && !bestMatch.contains("z\u0142") && !bestMatch.contains("PLN"))
                        bestMatch += "$";
                    return bestMatch;
                }
            }
        }
        return "---";
    }
}
