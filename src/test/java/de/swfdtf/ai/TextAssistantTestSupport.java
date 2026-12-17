package de.swfdtf.ai;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.function.Function;

/** Skriptbarer lokaler Anbieter für die Tests der Textassistenten (kein Sprachmodell). */
final class TextAssistantTestSupport {

    private TextAssistantTestSupport() {
    }

    static AiProviderRegistry registry(Function<AiRequest, String> answer) {
        AiProviderRegistry registry = new AiProviderRegistry(AiProjectPolicy.LOCAL_ONLY);
        registry.register(new AiProvider() {
            @Override
            public String id() {
                return "scripted";
            }

            @Override
            public boolean remote() {
                return false;
            }

            @Override
            public Set<AiCapability> capabilities() {
                return Set.of(AiCapability.TEXT_GENERATION);
            }

            @Override
            public AiResponse generate(AiRequest request) {
                return new AiResponse(id(), "test", "1", request.capability(), "text/plain",
                        answer.apply(request).getBytes(StandardCharsets.UTF_8));
            }
        });
        return registry;
    }
}
