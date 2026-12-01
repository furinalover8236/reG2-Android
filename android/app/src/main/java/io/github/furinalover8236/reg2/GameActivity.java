package io.github.furinalover8236.reg2;

import android.os.Bundle;
import org.libsdl.app.SDL;
import org.libsdl.app.SDLActivity;

public class GameActivity extends SDLActivity {
    // Game constructors read the registry and data while libgta2 loads, so SDL's JNI context must
    // be ready before that library, not only afterwards as in the stock SDLActivity.
    @Override
    public void loadLibraries() {
        SDL.setContext(this);
        System.loadLibrary("SDL3");
        SDL.setupJNI();
        System.loadLibrary("gta2");
    }

    @Override
    protected String[] getLibraries() {
        return new String[] {"SDL3", "gta2"};
    }

    private TouchControls touchControls;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (mBrokenLibraries || mLayout == null) return;
        touchControls = new TouchControls(this);
        mLayout.addView(touchControls, new android.view.ViewGroup.LayoutParams(-1, -1));
    }

    @Override
    protected void onPause() {
        if (touchControls != null) touchControls.releaseAll();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (touchControls != null) touchControls.stop();
        super.onDestroy();
    }

    native int nativeTouchState();
    native void nativeTouchPad(int buttons, int lx, int ly, int rx, int ry, int lt, int rt);
}
