package de.swfdtf.state;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Tooltip lines for a branch point in the flowchart: seen options in plain text, others masked ({@code #2267}). */
public final class SiblingChoicePreview {

    private SiblingChoicePreview() {
    }

    /**
     * Lists the options of a menu at one node.
     *
     * @param timeline store holding the visited branches
     * @param node     branch point
     * @param menuId   menu shown there
     * @param options  all option texts of the menu
     * @param mask     text for options never taken, for example {@code "???"}
     * @return one line per option, in menu order
     */
    public static List<String> lines(BranchingTimelineStore timeline, ContentHash node, String menuId,
                                     List<String> options, String mask) {
        Set<Integer> seen = new HashSet<>();
        for (ContentHash child : timeline.children(node)) {
            TimelineNode.ChoiceEdge edge = timeline.edge(child);
            if (edge.choiceId().equals(menuId)) {
                seen.add(edge.optionIndex());
            }
        }
        List<String> lines = new ArrayList<>(options.size());
        for (int i = 0; i < options.size(); i++) {
            lines.add(seen.contains(i) ? options.get(i) : mask);
        }
        return lines;
    }
}
