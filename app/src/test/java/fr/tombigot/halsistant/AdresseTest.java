package fr.tombigot.halsistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AdresseTest {
    private final Adresse maison = Adresse.lire("maison.exemple.fr/hub");

    @Test
    public void saisieALaMain() {
        assertEquals("https://maison.exemple.fr/hub/", maison.complete());
        assertEquals("maison.exemple.fr/hub", maison.courte());
        assertEquals("https://maison.exemple.fr/hub/", Adresse.lire(" https://Maison.exemple.fr/hub/#cameras ").complete());
        assertEquals("https://exemple.fr:8443/", Adresse.lire("exemple.fr:8443").complete());
    }

    @Test
    public void saisiesRefusees() {
        for (String s : new String[]{null, "", "  ", "maison", "http://maison.exemple.fr", "javascript:alert(1)", "file:///etc/hosts",
                "https://", "maison exemple.fr", "https://moi:secret@maison.exemple.fr", "exemple."}) {
            assertNull(s, Adresse.lire(s));
        }
    }

    @Test
    public void lePanneauEtRienQueLui() {
        assertTrue(maison.estPanneau("https://maison.exemple.fr/hub/#maison"));
        for (String s : new String[]{null, "about:blank", "https://maison.exemple.fr/", "https://maison.exemple.fr/hubert/", "http://maison.exemple.fr/hub/",
                "https://connexion.exemple.fr/hub/", "https://maison.exemple.fr:81/hub/", "https://maison.exemple.fr.mechant.fr/hub/"}) {
            assertFalse(s, maison.estPanneau(s));
        }
    }

    @Test
    public void laPageDeConnexionResteDansLApplication() {
        assertTrue(maison.estChezMoi("https://connexion.exemple.fr/?rd=https%3A%2F%2Fmaison.exemple.fr%2Fhub%2F"));
        assertTrue(maison.estChezMoi("https://exemple.fr/"));
        for (String s : new String[]{null, "https://mechant.fr/", "https://pasexemple.fr/", "https://exemple.fr.mechant.fr/", "http://connexion.exemple.fr/", "intent://exemple.fr/"}) {
            assertFalse(s, maison.estChezMoi(s));
        }
        // Une adresse courte ne doit pas faire de tout le .fr un voisin.
        assertFalse(Adresse.lire("exemple.fr").estChezMoi("https://autre.fr/"));
    }
}
