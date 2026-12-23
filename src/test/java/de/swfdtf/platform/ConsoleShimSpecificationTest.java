package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5615}: der Entwurf der Konsolen-Shim-Schnittstelle deckt jedes Pflichtereignis der
 * Zertifizierungs-Hooks ab und lässt sich an die echten {@link CertificationHooks} anschließen.
 */
class ConsoleShimSpecificationTest {

    @Test
    void draftCoversEveryMandatoryCertificationEvent() {
        Set<CertificationEvent> covered = ConsoleShimSpecification.draft().stream()
                .map(ConsoleShimSpecification.Hook::event)
                .collect(Collectors.toSet());

        assertEquals(Set.of(CertificationEvent.values()), covered);
        assertEquals(CertificationEvent.values().length, ConsoleShimSpecification.draft().size());
        assertTrue(ConsoleShimSpecification.uncoveredEvents().isEmpty());
    }

    @Test
    void everyCallbackNameIsUniqueAndDescribesAReaction() {
        List<String> callbacks = ConsoleShimSpecification.draft().stream()
                .map(ConsoleShimSpecification.Hook::shimCallback)
                .toList();

        assertEquals(callbacks.size(), Set.copyOf(callbacks).size());
        assertTrue(ConsoleShimSpecification.draft().stream()
                .allMatch(hook -> !hook.engineReaction().isBlank()));
    }

    @Test
    void draftWiresIntoRealCertificationHooksWithoutGaps() {
        CertificationHooks hooks = new CertificationHooks();
        assertEquals(Set.of(CertificationEvent.values()), hooks.uncovered());
        List<String> fired = new ArrayList<>();
        for (ConsoleShimSpecification.Hook hook : ConsoleShimSpecification.draft()) {
            hooks.on(hook.event(), event -> fired.add(hook.shimCallback()));
        }

        assertTrue(hooks.uncovered().isEmpty());
        for (CertificationEvent event : CertificationEvent.values()) {
            assertEquals(1, hooks.fire(event));
        }
        assertEquals(ConsoleShimSpecification.draft().stream()
                .map(ConsoleShimSpecification.Hook::shimCallback).toList(), fired);
    }

    @Test
    void hookRejectsUppercaseOrBlankCallbackNames() {
        assertThrows(IllegalArgumentException.class, () -> new ConsoleShimSpecification.Hook(
                CertificationEvent.USER_SWITCH, "OnUserSwitch", "x"));
        assertThrows(IllegalArgumentException.class, () -> new ConsoleShimSpecification.Hook(
                CertificationEvent.USER_SWITCH, "", "x"));
        assertFalse(ConsoleShimSpecification.uncoveredEvents().contains(CertificationEvent.NETWORK_LOSS));
    }
}
