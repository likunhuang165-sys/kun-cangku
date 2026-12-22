package com.exhibit.cellplayer;

import android.app.Activity;
import android.content.Context;
import android.content.ClipData;
import android.net.Uri;
import android.widget.Toast;
import org.json.JSONObject;
import java.util.LinkedHashSet;
import java.util.Set;
import android.content.Intent;
import android.graphics.Color;
import android.media.AudioManager;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.ValueCallback;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private static final int PICK_FILE = 101;
    private static final int PICK_LIBRARY = 102;
    private static final String HOME_URL = "file:///android_asset/index.html";
    private VideoStore videoStore;
    private String pickingScope;
    private boolean importing;
    private FrameLayout root;
    private WebView webView;
    private View customView;
    private boolean backPending;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private ValueCallback<android.net.Uri[]> fileCallback;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        videoStore = new VideoStore(this);
        pickingScope = state == null ? null : state.getString("pickingScope");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        immersive();
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(6, 23, 28));
        setContentView(root);
        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(6, 23, 28));
        root.addView(webView, new FrameLayout.LayoutParams(-1, -1));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        webView.addJavascriptInterface(new AudioBridge(), "AndroidAudio");
        webView.addJavascriptInterface(new VideoBridge(), "AndroidVideos");
        // Only the bundled local interface may navigate in this WebView.
        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !(HOME_URL.equals(url) || url.startsWith(HOME_URL + "#"));
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<android.net.Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try { startActivityForResult(params.createIntent(), PICK_FILE); }
                catch (Exception error) { fileCallback = null; callback.onReceiveValue(null); return false; }
                return true;
            }
            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) { callback.onCustomViewHidden(); return; }
                customView = view;
                customViewCallback = callback;
                webView.setVisibility(View.GONE);
                root.addView(view, new FrameLayout.LayoutParams(-1, -1));
                immersive();
            }
            @Override public void onHideCustomView() { closeFullscreen(); }
        });
        webView.loadUrl(HOME_URL);
    }

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(5894 | 1024 | 512);
    }
    private class AudioBridge {
        @JavascriptInterface public int getVolume() {
            AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            return max == 0 ? 0 : Math.round(100f * audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max);
        }
        @JavascriptInterface public void setVolume(int percent) {
            AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            int safe = Math.max(0, Math.min(100, percent));
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(max * safe / 100f), 0);
        }
    }
    private class VideoBridge {
        @JavascriptInterface public String getLibrary() { return videoStore.snapshot(); }
        @JavascriptInterface public void pick(String scope) {
            if (!VideoStore.validScope(scope)) return;
            runOnUiThread(() -> openVideoPicker(scope));
        }
    }

    private void openVideoPicker(String scope) {
        if (pickingScope != null || importing || isFinishing()) {
            Toast.makeText(this, "正在导入视频，请稍候", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("video/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        pickingScope = scope;
        try { startActivityForResult(intent, PICK_LIBRARY); }
        catch (Exception error) {
            // Some exhibit/kiosk Android builds ship a legacy file picker only.
            intent.setAction(Intent.ACTION_GET_CONTENT);
            try { startActivityForResult(intent, PICK_LIBRARY); }
            catch (Exception fallbackError) {
                pickingScope = null;
                Toast.makeText(this, "无法打开视频选择器", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void importSelected(String scope, Intent data) {
        Set<Uri> selected = new LinkedHashSet<>();
        ClipData clip = data.getClipData();
        if (clip != null) for (int i = 0; i < clip.getItemCount(); i++) {
            Uri uri = clip.getItemAt(i).getUri();
            if (uri != null) selected.add(uri);
        }
        if (data.getData() != null) selected.add(data.getData());
        if (selected.isEmpty()) return;
        importing = true;
        webView.evaluateJavascript("window.ExhibitPlayer && window.ExhibitPlayer.setImportBusy(true)", null);
        Toast.makeText(this, "正在保存视频，请勿关闭应用", Toast.LENGTH_LONG).show();
        new Thread(() -> {
            int saved = 0, failed = 0;
            for (Uri uri : selected) {
                try { videoStore.importVideo(scope, uri); saved++; }
                catch (Exception error) { failed++; }
            }
            final int count = saved, errors = failed;
            runOnUiThread(() -> {
                importing = false;
                if (isFinishing() || isDestroyed()) return;
                webView.evaluateJavascript("window.ExhibitPlayer && window.ExhibitPlayer.setImportBusy(false)", null);
                String message = "已保存 " + count + " 个视频" +
                    (errors > 0 ? "，" + errors + " 个未成功（请检查格式和剩余空间）" : "，下次打开自动恢复");
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                if (count > 0) webView.evaluateJavascript(
                    "window.ExhibitPlayer && window.ExhibitPlayer.onNativeImport(" + JSONObject.quote(scope) + ")", null);
            });
        }, "exhibit-video-import").start();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("pickingScope", pickingScope);
    }

    private void closeFullscreen() {
        if (customView == null) return;
        root.removeView(customView);
        customView = null;
        webView.setVisibility(View.VISIBLE);
        if (customViewCallback != null) customViewCallback.onCustomViewHidden();
        customViewCallback = null;
        immersive();
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_LIBRARY) {
            String scope = pickingScope;
            pickingScope = null;
            if (result == RESULT_OK && data != null && VideoStore.validScope(scope)) importSelected(scope, data);
            return;
        }
        if (request == PICK_FILE && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
            fileCallback = null;
        }
    }
    @Override public void onBackPressed() {
        if (customView != null) { closeFullscreen(); return; }
        if (backPending) return;
        backPending = true;
        webView.evaluateJavascript("(window.ExhibitPlayer ? window.ExhibitPlayer.exitFullscreen() : false)", consumed -> {
            backPending = false;
            if ("true".equals(consumed) || isFinishing() || isDestroyed()) return;
            if (webView.canGoBack()) webView.goBack(); else webView.loadUrl(HOME_URL);
        });
    }
    @Override protected void onPause() { super.onPause(); webView.onPause(); }
    @Override protected void onResume() { super.onResume(); immersive(); webView.onResume(); }
    @Override protected void onDestroy() {
        if (fileCallback != null) fileCallback.onReceiveValue(null);
        webView.destroy();
        super.onDestroy();
    }
}

