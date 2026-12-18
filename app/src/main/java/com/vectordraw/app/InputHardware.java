package com.vectordraw.app;

import android.view.InputDevice;

/** Reports what the attached input hardware can actually supply; used for defaults, never for gating stylus events. */
final class InputHardware {
    private InputHardware() {}

    /** True when any attached device declares a stylus source (for example an S Pen digitizer). */
    static boolean hasStylus() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (device != null && device.supportsSource(InputDevice.SOURCE_STYLUS)) return true;
        }
        return false;
    }

    /** Pressure is only meaningful when a stylus reports a non-degenerate pressure range. */
    static boolean stylusPressure() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (device == null || !device.supportsSource(InputDevice.SOURCE_STYLUS)) continue;
            InputDevice.MotionRange range = device.getMotionRange(android.view.MotionEvent.AXIS_PRESSURE, InputDevice.SOURCE_STYLUS);
            if (range != null && range.getMax() - range.getMin() > 1e-3f) return true;
        }
        return false;
    }

    /** Finger drawing defaults on for touch-only hardware so a pen tool never silently pans. */
    static boolean defaultFingerDrawing() {
        return !hasStylus();
    }
}
