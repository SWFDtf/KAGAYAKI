package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Modellprüfung der GPU-Lebenszyklus-Zustandsmaschine ({@code #5607}). */
class GpuLifecycleModelCheckTest {

    @Test
    void noReachableStateUsesGpuResourcesWithoutContext() {
        GpuLifecycleModelChecker.Result result = GpuLifecycleModelChecker.check(GpuLifecycleMachine::next);
        assertEquals(java.util.Optional.empty(), result.violation());
        assertTrue(result.states() >= 6, "Zustände: " + result.states());
        assertEquals(result.states() * GpuLifecycleMachine.Event.values().length, result.transitions());
    }

    @Test
    void checkerFindsCounterexampleInBrokenMachine() {
        GpuLifecycleModelChecker.Result result = GpuLifecycleModelChecker.check((state, event) -> {
            if (event == GpuLifecycleMachine.Event.DRAW) {
                return new GpuLifecycleMachine.Transition(state, List.of(GpuLifecycleMachine.Action.DRAW));
            }
            return GpuLifecycleMachine.next(state, event);
        });
        assertTrue(result.violation().isPresent());
        assertEquals(List.of(GpuLifecycleMachine.Event.CONTEXT_LOST, GpuLifecycleMachine.Event.DRAW),
                result.violation().get().trace());
    }

    @Test
    void controllerGatesRegistryWork() {
        GpuRecipeRegistry registry = new GpuRecipeRegistry();
        int[] created = {0};
        registry.register("tex", () -> { }, () -> created[0]++);
        GpuLifecycleController controller = new GpuLifecycleController(registry);
        controller.signal(GpuLifecycleMachine.Event.SUSPEND);
        controller.signal(GpuLifecycleMachine.Event.CONTEXT_LOST);
        controller.signal(GpuLifecycleMachine.Event.CONTEXT_RESTORED);
        assertEquals(0, created[0]);
        controller.signal(GpuLifecycleMachine.Event.FRAME_BEGIN);
        assertFalse(controller.draw(() -> { }));
        controller.signal(GpuLifecycleMachine.Event.RESUME);
        assertEquals(1, created[0]);
        controller.signal(GpuLifecycleMachine.Event.FRAME_BEGIN);
        assertTrue(controller.draw(() -> { }));
    }
}
