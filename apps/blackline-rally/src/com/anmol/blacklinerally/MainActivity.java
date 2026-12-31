package com.anmol.blacklinerally;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Self-contained Fire TV host. Phones use their existing web browsers. */
public final class MainActivity extends Activity {
    private RallyServer server;
    private WebView web;
    private String origin;
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(5894);
        try {
            server = new RallyServer(getAssets());
            server.start();
            origin = "http://127.0.0.1:" + server.port();
            web = new WebView(this);
            web.setBackgroundColor(0xff080e16);
            web.getSettings().setJavaScriptEnabled(true);
            web.getSettings().setDomStorageEnabled(true);
            web.getSettings().setAllowFileAccess(false);
            web.getSettings().setAllowContentAccess(false);
            web.setWebChromeClient(new WebChromeClient());
            web.setWebViewClient(new WebViewClient() {
                @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                    if(request.getUrl().toString().equals(origin+"/exit")){finish();return true;}
                    return !request.getUrl().toString().startsWith(origin + "/");
                }
                @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                    if(url.equals(origin+"/exit")){finish();return true;}
                    return !url.startsWith(origin + "/");
                }
            });
            setContentView(web);
            web.loadUrl(origin + "/");
            web.requestFocus();
        } catch (Exception e) {
            new AlertDialog.Builder(this).setTitle("Unable to start Blackline Rally")
                .setMessage("Restart the app to retry. " + e.getMessage())
                .setPositiveButton("Close", (d,w) -> finish()).setCancelable(false).show();
        }
    }
    @Override protected void onPause() {
        if (server != null) server.pauseAll();
        super.onPause();
    }
    @Override protected void onDestroy() {
        if (web != null) {web.loadUrl("about:blank"); web.destroy();}
        if (server != null) server.close();
        super.onDestroy();
    }
    @Override public void onBackPressed() {
        if (web != null) web.evaluateJavascript("window.rallyRemote&&window.rallyRemote('back',true)", null);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        String action = null;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_MEDIA_REWIND: case KeyEvent.KEYCODE_BUTTON_X: action="slot0"; break;
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD: case KeyEvent.KEYCODE_BUTTON_Y: action="slot1"; break;
            case KeyEvent.KEYCODE_MEDIA_NEXT: case KeyEvent.KEYCODE_BUTTON_B: action="slot2"; break;
            case KeyEvent.KEYCODE_DPAD_LEFT: action="left"; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: action="right"; break;
            case KeyEvent.KEYCODE_DPAD_UP: action="up"; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: action="down"; break;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: action="select"; break;
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE: case KeyEvent.KEYCODE_MENU: action="pause"; break;
        }
        if (action != null && web != null) {
            web.evaluateJavascript("window.rallyRemote&&window.rallyRemote('"+action+"',"+(e.getAction()==KeyEvent.ACTION_DOWN)+")", null);
            return true;
        }
        return super.dispatchKeyEvent(e);
    }
}
