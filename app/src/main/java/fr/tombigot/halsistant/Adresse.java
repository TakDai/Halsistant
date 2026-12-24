package fr.tombigot.halsistant;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** L'adresse du panneau, et ce que l'application a le droit d'ouvrir chez elle. */
final class Adresse {
    private final String hote;
    private final String domaine;
    private final int port;
    private final String chemin;

    private Adresse(String hote, int port, String chemin) {
        this.hote = hote;
        this.port = port;
        this.chemin = chemin;
        // maison.exemple.fr et connexion.exemple.fr partagent exemple.fr ; exemple.fr reste seul.
        String suite = hote.substring(hote.indexOf('.') + 1);
        domaine = suite.contains(".") ? suite : hote;
    }

    /** Lit ce qui a été écrit à la main, ou rend null. Seul https est accepté. */
    static Adresse lire(String saisie) {
        if (saisie == null) return null;
        String texte = saisie.trim();
        if (texte.isEmpty()) return null;
        if (!texte.contains("://")) texte = "https://" + texte;
        URI lien = decouper(texte);
        if (lien == null || lien.getUserInfo() != null) return null;
        String hote = lien.getHost().toLowerCase(Locale.ROOT);
        if (hote.startsWith(".") || hote.endsWith(".") || !hote.contains(".")) return null;
        String chemin = lien.getRawPath() == null ? "" : lien.getRawPath();
        return new Adresse(hote, lien.getPort(), chemin.endsWith("/") ? chemin : chemin + "/");
    }

    private static URI decouper(String texte) {
        try {
            URI lien = new URI(texte);
            return "https".equalsIgnoreCase(lien.getScheme()) && lien.getHost() != null ? lien : null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    String complete() {
        return "https://" + hote + (port < 0 ? "" : ":" + port) + chemin;
    }

    /** Sans https:// ni barre finale, comme on l'écrit. */
    String courte() {
        String texte = complete().substring("https://".length());
        return texte.substring(0, texte.length() - 1);
    }

    /** Vrai pour le panneau lui-même : lui seul peut demander la dictée et recevoir une phrase. */
    boolean estPanneau(String url) {
        URI lien = url == null ? null : decouper(url);
        return lien != null && hote.equalsIgnoreCase(lien.getHost()) && port == lien.getPort()
                && lien.getRawPath() != null && lien.getRawPath().startsWith(chemin);
    }

    /** Vrai pour le panneau et sa page de connexion. Le reste s'ouvre dans le navigateur. */
    boolean estChezMoi(String url) {
        URI lien = url == null ? null : decouper(url);
        if (lien == null) return false;
        String autre = lien.getHost().toLowerCase(Locale.ROOT);
        return autre.equals(hote) || autre.equals(domaine) || autre.endsWith("." + domaine);
    }
}
