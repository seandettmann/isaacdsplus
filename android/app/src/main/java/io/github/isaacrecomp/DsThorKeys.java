package io.github.isaacrecomp;

import android.os.Build;
import android.view.InputDevice;
import android.view.KeyEvent;
import java.util.Locale;

/** Translate both edges once, before SDL, menu navigation and custom bindings. */
final class DsThorKeys {
    private static final boolean THOR = (Build.MODEL + " " + Build.DEVICE + " " + Build.PRODUCT)
            .toLowerCase(Locale.ROOT).contains("thor");

    static KeyEvent translate(KeyEvent event) {
        if (!THOR || !event.isFromSource(InputDevice.SOURCE_GAMEPAD)) return event;
        int key;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_BUTTON_A: key = KeyEvent.KEYCODE_BUTTON_B; break;
            case KeyEvent.KEYCODE_BUTTON_B: key = KeyEvent.KEYCODE_BUTTON_A; break;
            case KeyEvent.KEYCODE_BUTTON_X: key = KeyEvent.KEYCODE_BUTTON_Y; break;
            case KeyEvent.KEYCODE_BUTTON_Y: key = KeyEvent.KEYCODE_BUTTON_X; break;
            default: return event;
        }
        InputDevice device = event.getDevice();
        if (device == null || (Build.VERSION.SDK_INT >= 29 && device.isExternal())) return event;
        return new KeyEvent(event.getDownTime(), event.getEventTime(), event.getAction(), key,
                event.getRepeatCount(), event.getMetaState(), event.getDeviceId(), event.getScanCode(),
                event.getFlags(), event.getSource());
    }
}
