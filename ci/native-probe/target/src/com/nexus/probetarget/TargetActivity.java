package com.nexus.probetarget;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

/** A harmless full-colour screen: red at first, green after a tap. */
public class TargetActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (getPackageName().endsWith("probetype")) { textScreen(); return; }
        View view = new View(this);
        view.setBackgroundColor(Color.RED);
        view.setOnClickListener(v -> { v.setBackgroundColor(Color.GREEN); Log.i("NexusProbe", "target tapped in " + getPackageName()); });
        view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                Log.i("NexusProbe", "target is " + (r - l > b - t ? "landscape" : "portrait") + " in " + getPackageName()));
        setContentView(view);
        Log.i("NexusProbe", "target created on display " + getWindowManager().getDefaultDisplay().getDisplayId() + " in " + getPackageName());
    }
    /** One big text box that asks for the keyboard as hard as an app can. */
    private void textScreen() {
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        EditText box = new EditText(this);
        box.setBackgroundColor(Color.BLUE);
        box.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        box.setOnClickListener(v -> {
            v.requestFocus();
            getSystemService(InputMethodManager.class).showSoftInput(v, InputMethodManager.SHOW_IMPLICIT);
            Log.i("NexusProbe", "text box tapped in " + getPackageName());
        });
        box.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable e) {
                StringBuilder hex = new StringBuilder();
                for (int i = 0; i < e.length(); i++) hex.append(String.format("%04x", (int) e.charAt(i)));
                Log.i("NexusProbe", "text now " + hex);
            }
        });
        setContentView(box);
        box.requestFocus();
        Log.i("NexusProbe", "target created on display " + getWindowManager().getDefaultDisplay().getDisplayId() + " in " + getPackageName());
    }

    /** Android 12 and newer keeps a root launcher screen open on Back, so this one closes itself. */
    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() { Log.i("NexusProbe", "target got back"); finish(); }

    @Override protected void onDestroy() { Log.i("NexusProbe", "target destroyed in " + getPackageName()); super.onDestroy(); }
}
