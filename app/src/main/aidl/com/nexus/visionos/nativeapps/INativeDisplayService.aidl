package com.nexus.visionos.nativeapps;

import android.view.Surface;

// The whole privileged interface. It deliberately has no way to run a command.
interface INativeDisplayService {
    // Stops the helper process.
    void destroy() = 16777114;

    // Returns the new display's id.
    int create(in Surface surface, int width, int height, int dpi) = 1;
    void resize(int displayId, int width, int height, int dpi, in Surface surface) = 2;
    // Opens the normal launcher screen of an installed app. Returns "" or a short reason.
    String launch(int displayId, String packageName) = 3;
    boolean touch(int displayId, int action, float x, float y, long downTime) = 4;
    boolean key(int displayId, int action, int keyCode, int metaState) = 5;
    void release(int displayId) = 6;
    // Asks Android never to show an on-screen keyboard for this private display. True when it agreed.
    boolean hideKeyboard(int displayId) = 7;
    // Enters text, in any language, into the focused text box of an app on this display. Method 0 sends
    // it as a text key event, method 1 puts it on the clipboard and presses Paste.
    boolean typeText(int displayId, String text, int method) = 8;
}
