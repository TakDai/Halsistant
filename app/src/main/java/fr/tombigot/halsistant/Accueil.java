package fr.tombigot.halsistant;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SslErrorHandler;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedDispatcher;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Une seule fenêtre : le panneau de la maison, sa page de connexion, ou un message quand rien ne répond. */
public final class Accueil extends Activity {
    private static final String ADRESSE = "adresse";
    private static final String PARLER = "parler";
    private static final List<String> ECRANS = Arrays.asList("jour", "maison", "cameras", "projets");
    private static final int DICTEE = 1;

    private SharedPreferences reglages;
    private Adresse adresse;
    private WebView page;
    private View attente;
    private View message;
    private TextView titre;
    private TextView texte;
    private EditText champ;
    private Button principal;
    private Button second;
    /** Écran demandé par un raccourci, gardé le temps de se connecter. */
    private String voulu;
    private boolean panne;

    @Override
    protected void onCreate(Bundle garde) {
        super.onCreate(garde);
        setContentView(R.layout.accueil);
        reglages = getSharedPreferences("reglages", MODE_PRIVATE);
        page = findViewById(R.id.page);
        attente = findViewById(R.id.attente);
        message = findViewById(R.id.message);
        titre = findViewById(R.id.titre);
        texte = findViewById(R.id.texte);
        champ = findViewById(R.id.adresse);
        principal = findViewById(R.id.principal);
        second = findViewById(R.id.second);
        champ.setOnEditorActionListener((v, action, touche) -> {
            // Un vrai clavier annonce Entrée deux fois, appui puis relâche : on n'enregistre qu'au premier, sans perdre le champ.
            boolean entree = touche != null && touche.getKeyCode() == KeyEvent.KEYCODE_ENTER;
            if (action == EditorInfo.IME_ACTION_GO && !entree || entree && touche.getAction() == KeyEvent.ACTION_DOWN) enregistrer();
            return action == EditorInfo.IME_ACTION_GO || entree;
        });
        second.setOnClickListener(v -> demanderAdresse());
        laisserLesBarres();
        preparerPage();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::reculer);
        }

        if (garde == null) retenir(getIntent());
        else voulu = garde.getString("voulu");
        adresse = Adresse.lire(reglages.getString(ADRESSE, null));
        if (adresse == null) demanderAdresse();
        else if (garde == null || page.restoreState(garde) == null) ouvrir();
    }

    /** Le dessin va jusqu'aux bords de l'écran : on s'écarte des barres, de l'encoche et du clavier. */
    private void laisserLesBarres() {
        findViewById(R.id.racine).setOnApplyWindowInsetsListener((vue, bords) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets b = bords.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                vue.setPadding(b.left, b.top, b.right, b.bottom);
                return WindowInsets.CONSUMED;
            }
            return vue.onApplyWindowInsets(bords);
        });
    }

    @SuppressLint("SetJavaScriptEnabled") // le panneau est une page vivante ; rien d'autre que lui et sa connexion ne s'ouvre ici
    private void preparerPage() {
        page.setBackgroundColor(getColor(R.color.papier));
        WebSettings r = page.getSettings();
        r.setJavaScriptEnabled(true);
        r.setDomStorageEnabled(true);
        r.setAllowFileAccess(false);
        r.setAllowContentAccess(false);
        r.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        r.setUserAgentString(r.getUserAgentString() + " Halsistant/" + BuildConfig.VERSION_NAME);
        page.setWebViewClient(new Gardien());
    }

    // ---------- Adresse et pannes ----------

    private void ouvrir() {
        panne = false;
        fermerMessage();
        attente.setVisibility(View.VISIBLE);
        page.loadUrl(adresse.complete());
    }

    private void demanderAdresse() {
        titre.setText(R.string.adresse_titre);
        texte.setText(R.string.adresse_texte);
        if (adresse != null) champ.setText(adresse.courte());
        champ.setVisibility(View.VISIBLE);
        principal.setText(R.string.adresse_ouvrir);
        principal.setOnClickListener(v -> enregistrer());
        second.setVisibility(View.GONE);
        montrerMessage();
    }

    private void enregistrer() {
        Adresse lue = Adresse.lire(champ.getText().toString());
        if (lue == null) {
            texte.setText(R.string.adresse_refusee);
            champ.requestFocus();
            return;
        }
        adresse = lue;
        reglages.edit().putString(ADRESSE, lue.complete()).apply();
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(champ.getWindowToken(), 0);
        ouvrir();
    }

    private void montrerPanne(int explication) {
        panne = true;
        titre.setText(R.string.panne_titre);
        texte.setText(explication);
        champ.setVisibility(View.GONE);
        principal.setText(R.string.panne_reessayer);
        principal.setOnClickListener(v -> ouvrir());
        second.setVisibility(View.VISIBLE);
        montrerMessage();
    }

    private void montrerMessage() {
        attente.setVisibility(View.GONE);
        page.setVisibility(View.INVISIBLE);
        message.setVisibility(View.VISIBLE);
    }

    private void fermerMessage() {
        message.setVisibility(View.GONE);
        page.setVisibility(View.VISIBLE);
    }

    // ---------- Raccourcis et dictée ----------

    @Override
    protected void onNewIntent(Intent demande) {
        super.onNewIntent(demande);
        retenir(demande);
        servir();
    }

    /** Une autre application peut nous appeler : seuls les écrans connus sont suivis. */
    private void retenir(Intent demande) {
        String ecran = demande == null ? null : demande.getStringExtra("ecran");
        if (PARLER.equals(ecran) || ECRANS.contains(ecran)) voulu = ecran;
    }

    private boolean surLePanneau() {
        return adresse != null && !panne && message.getVisibility() != View.VISIBLE && adresse.estPanneau(page.getUrl());
    }

    private void servir() {
        if (voulu == null || !surLePanneau()) return;
        String ecran = voulu;
        voulu = null;
        if (PARLER.equals(ecran)) ecouter();
        else page.evaluateJavascript("location.hash='" + ecran + "'", null);
    }

    private void ecouter() {
        Intent dictee = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                .putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.dictee_question));
        try {
            startActivityForResult(dictee, DICTEE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.dictee_absente, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int demande, int resultat, Intent donnees) {
        super.onActivityResult(demande, resultat, donnees);
        if (demande != DICTEE || resultat != RESULT_OK || donnees == null) return;
        ArrayList<String> phrases = donnees.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (phrases == null || phrases.isEmpty() || !surLePanneau()) return;
        // quote() rend la phrase inoffensive : elle reste du texte, jamais du code.
        page.evaluateJavascript("window.dicter&&dicter(" + JSONObject.quote(phrases.get(0)) + ")", null);
    }

    // ---------- Vie de la fenêtre ----------

    @Override
    @SuppressLint("GestureBackNavigation") // seulement avant Android 13 ; ensuite, c'est le rappel posé dans onCreate
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        reculer();
    }

    /** Le panneau referme d'abord ce qu'il a ouvert ; sinon l'application passe derrière. */
    private void reculer() {
        if (message.getVisibility() == View.VISIBLE && champ.getVisibility() == View.VISIBLE && adresse != null) {
            ouvrir();
        } else if (surLePanneau()) {
            page.evaluateJavascript("!!(window.retour&&retour())", fait -> {
                if (!"true".equals(fait)) moveTaskToBack(true);
            });
        } else {
            moveTaskToBack(true);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        page.onResume();
    }

    @Override
    protected void onPause() {
        // La page se sait cachée : elle ne demande plus rien à la maison.
        page.onPause();
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle garde) {
        super.onSaveInstanceState(garde);
        garde.putString("voulu", voulu);
        if (surLePanneau()) page.saveState(garde);
    }

    @Override
    protected void onDestroy() {
        page.destroy();
        super.onDestroy();
    }

    /** Décide de ce qui s'ouvre ici et signale les pannes. */
    private final class Gardien extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView vue, WebResourceRequest demande) {
            Uri lien = demande.getUrl();
            if ("halsistant".equals(lien.getScheme())) {
                if (surLePanneau() && "ecouter".equals(lien.getSchemeSpecificPart())) ecouter();
                return true;
            }
            if (adresse != null && adresse.estChezMoi(lien.toString())) return false;
            if (demande.isForMainFrame() && ("https".equals(lien.getScheme()) || "http".equals(lien.getScheme()))) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, lien).addCategory(Intent.CATEGORY_BROWSABLE));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(Accueil.this, R.string.lien_impossible, Toast.LENGTH_LONG).show();
                }
            }
            return true;
        }

        @Override
        public void onPageStarted(WebView vue, String url, Bitmap icone) {
            panne = false;
        }

        @Override
        public void onPageCommitVisible(WebView vue, String url) {
            attente.setVisibility(View.GONE);
        }

        @Override
        public void onPageFinished(WebView vue, String url) {
            attente.setVisibility(View.GONE);
            servir();
        }

        @Override
        public void onReceivedError(WebView vue, WebResourceRequest demande, WebResourceError erreur) {
            if (demande.isForMainFrame()) montrerPanne(R.string.panne_reseau);
        }

        @Override
        public void onReceivedSslError(WebView vue, SslErrorHandler reponse, SslError erreur) {
            reponse.cancel();
            montrerPanne(R.string.panne_certificat);
        }

        @Override
        public boolean onRenderProcessGone(WebView vue, RenderProcessGoneDetail detail) {
            // Android a repris la mémoire de la page : on repart d'une fenêtre neuve.
            recreate();
            return true;
        }
    }
}
