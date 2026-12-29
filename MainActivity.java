package br.rota.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.view.WindowManager;
import android.webkit.*;
import java.io.InputStream;
import java.util.Locale;
import java.util.Scanner;

public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech voz;
    private ValueCallback<Uri[]> arquivo;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        voz = new TextToSpeech(this, s -> {
            if (s == TextToSpeech.SUCCESS) voz.setLanguage(new Locale("pt", "BR"));
        });
        web = new WebView(this);
        setContentView(web);
        WebSettings c = web.getSettings();
        c.setJavaScriptEnabled(true);
        c.setDomStorageEnabled(true);
        c.setGeolocationEnabled(true);
        c.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(this, "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String o, GeolocationPermissions.Callback cb) {
                cb.invoke(o, true, false);
            }
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (arquivo != null) arquivo.onReceiveValue(null);
                arquivo = cb;
                try {
                    startActivityForResult(p.createIntent(), 1);
                } catch (Exception e) {
                    arquivo = null;
                    return false;
                }
                return true;
            }
        });
        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION}, 2);
        try (InputStream in = getAssets().open("index.html")) {
            String html = new Scanner(in, "UTF-8").useDelimiter("\\A").next();
            web.loadDataWithBaseURL("https://rota.local/", html, "text/html", "UTF-8", null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @JavascriptInterface
    public void falar(String texto) {
        voz.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "msg");
    }

    @JavascriptInterface
    public void bluetooth() {
        startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && arquivo != null) {
            arquivo.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            arquivo = null;
        }
    }

    @Override
    protected void onDestroy() {
        voz.shutdown();
        web.destroy();
        super.onDestroy();
    }
}
