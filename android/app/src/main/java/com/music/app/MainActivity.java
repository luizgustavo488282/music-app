package com.music.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.SslErrorHandler;
import android.net.http.SslError;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Pede permissão de notificação no Android moderno para o app não fechar
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        // CORREÇÃO DA TELA PRETA: Força o WebView do Capacitor a carregar o site remoto e ignorar erros de SSL
        if (this.bridge != null) {
            this.bridge.getWebView().post(new Runnable() {
                @Override
                public void run() {
                    WebView webView = bridge.getWebView();
                    if (webView != null) {
                        webView.getSettings().setJavaScriptEnabled(true);
                        webView.getSettings().setDomStorageEnabled(true);
                        
                        webView.setWebViewClient(new WebViewClient() {
                            @Override
                            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                                handler.proceed(); // Ignora erros de certificado e força o carregamento do site
                            }
                        });
                    }
                }
            });
        }
    }
}