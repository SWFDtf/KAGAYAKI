package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Live2dModelBridgeTest {

    @Test
    void setValuesAreClampedToParameterRange() {
        Live2dModelBridge bridge = new Live2dModelBridge();
        bridge.register(new Live2dModelBridge.Parameter("ParamAngleX", -30, 30, 0));
        assertEquals(15.0, bridge.set("ParamAngleX", 15.0), 0.0);
        assertEquals(30.0, bridge.set("ParamAngleX", 45.0), 0.0);
        assertEquals(-30.0, bridge.set("ParamAngleX", -50.0), 0.0);
        assertEquals(-30.0, bridge.get("ParamAngleX"), 0.0);
    }

    @Test
    void unknownParameterAndNonFiniteValueAreRejected() {
        Live2dModelBridge bridge = new Live2dModelBridge();
        bridge.register(new Live2dModelBridge.Parameter("ParamEyeLOpen", 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> bridge.set("ParamMissing", 0.5));
        assertThrows(IllegalArgumentException.class, () -> bridge.set("ParamEyeLOpen", Double.NaN));
    }

    @Test
    void snapshotReportsAllParametersInRegistrationOrder() {
        Live2dModelBridge bridge = new Live2dModelBridge();
        bridge.register(new Live2dModelBridge.Parameter("ParamAngleX", -30, 30, 0));
        bridge.register(new Live2dModelBridge.Parameter("ParamEyeLOpen", 0, 1, 1));
        bridge.set("ParamEyeLOpen", 0.25);
        assertEquals("[ParamAngleX, ParamEyeLOpen]", bridge.snapshot().keySet().toString());
        assertEquals(0.25, bridge.snapshot().get("ParamEyeLOpen"), 0.0);
    }
}
