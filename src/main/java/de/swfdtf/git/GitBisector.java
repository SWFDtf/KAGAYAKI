package de.swfdtf.git;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * Geführte Regressionssuche ({@code #1368}): binäre Suche nach dem ersten fehlerhaften Commit einer linearen
 * Historie zwischen einem bekannt guten und einem bekannt fehlerhaften Endpunkt.
 */
public final class GitBisector {

    private GitBisector() {
    }

    /**
     * Ergebnis einer Suche.
     *
     * @param culprit  erster fehlerhafter Commit
     * @param testRuns Anzahl der ausgeführten Prüfungen (ohne die beiden Endpunkte)
     */
    public record Result(String culprit, int testRuns) {
    }

    /**
     * Sucht den ersten fehlerhaften Commit.
     *
     * @param oldestFirst lineare Historie, ältester Commit zuerst; der erste Eintrag gilt als gut, der letzte als
     *                    fehlerhaft
     * @param isBad       Prüfung eines Commits (true = fehlerhaft)
     * @return schuldiger Commit und Anzahl der Prüfungen
     * @throws IllegalArgumentException wenn die Historie weniger als zwei Commits enthält
     */
    public static Result find(List<String> oldestFirst, Predicate<String> isBad) {
        if (oldestFirst.size() < 2) {
            throw new IllegalArgumentException("Bisect braucht mindestens einen guten und einen fehlerhaften Commit");
        }
        int good = 0;
        int bad = oldestFirst.size() - 1;
        int runs = 0;
        while (bad - good > 1) {
            int mid = (good + bad) >>> 1;
            runs++;
            if (isBad.test(oldestFirst.get(mid))) {
                bad = mid;
            } else {
                good = mid;
            }
        }
        return new Result(oldestFirst.get(bad), runs);
    }

    /**
     * Liefert die First-Parent-Kette ab {@code tip}, ältester Commit zuerst.
     *
     * @param svc Repository-Dienst
     * @param tip Commit-ID der Spitze
     * @return lineare Historie
     * @throws IOException bei Lesefehlern
     */
    public static List<String> firstParentHistory(GitRepositoryService svc, String tip) throws IOException {
        List<String> chain = new ArrayList<>();
        String current = tip;
        while (current != null) {
            chain.add(current);
            List<String> parents = svc.readCommit(current).parents();
            current = parents.isEmpty() ? null : parents.get(0);
        }
        Collections.reverse(chain);
        return chain;
    }
}
