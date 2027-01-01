package de.swfdtf.state;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;

/** Remembers where jumps came from so that the player can go back and forward; moves the head only ({@code #2270}). */
public final class TimelineUndoRedoStack {

    private final BranchingTimelineStore timeline;
    private final Deque<ContentHash> back = new ArrayDeque<>();
    private final Deque<ContentHash> forward = new ArrayDeque<>();

    /**
     * Wraps a timeline.
     *
     * @param timeline store
     */
    public TimelineUndoRedoStack(BranchingTimelineStore timeline) {
        this.timeline = timeline;
    }

    /**
     * Jumps to a node and forgets the forward history.
     *
     * @param node target
     * @return state there
     */
    public Map<String, Object> jump(ContentHash node) {
        ContentHash from = timeline.head();
        Map<String, Object> state = timeline.load(node);
        back.push(from);
        forward.clear();
        return state;
    }

    /**
     * Returns to where the last jump started.
     *
     * @return state there, empty if there is no earlier jump
     */
    public Optional<Map<String, Object>> back() {
        return move(back, forward);
    }

    /**
     * Undoes {@link #back}.
     *
     * @return state there, empty if there is nothing ahead
     */
    public Optional<Map<String, Object>> forward() {
        return move(forward, back);
    }

    private Optional<Map<String, Object>> move(Deque<ContentHash> from, Deque<ContentHash> to) {
        ContentHash target = from.peek();
        if (target == null) {
            return Optional.empty();
        }
        ContentHash current = timeline.head();
        // Load first: if it fails, both stacks stay as they are.
        Map<String, Object> state = timeline.load(target);
        from.pop();
        to.push(current);
        return Optional.of(state);
    }
}
