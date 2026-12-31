package io.github.fate_grand_automata.shizuku;

import android.os.ParcelFileDescriptor;
import android.view.Surface;

interface IShizukuService {
    // Transaction code reserved by Shizuku, which calls it to stop the UserService.
    void destroy() = 16777114;

    // Injects one touchscreen event. action is a MotionEvent.ACTION_* constant.
    boolean injectTouch(int action, float x, float y, long downTime) = 1;

    // Package name of the app in the foreground, or null if it can't be determined.
    String foregroundPackage() = 2;

    // Writes the raw output of one screencap run into output and closes it. oneway, so the caller
    // can read while the service writes; a frame is much larger than the pipe buffer.
    oneway void screencap(in ParcelFileDescriptor output) = 3;

    // Mirrors the screen into surface, scaled to width x height, until stopMirror is called with
    // the returned id. Several mirrors can run at once. Returns -1 if this Android version doesn't
    // allow it.
    int startMirror(in Surface surface, int width, int height) = 4;

    void stopMirror(int id) = 5;

    boolean configureFga(boolean enable) = 6;
}
