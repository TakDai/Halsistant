# Halsistant

L'application Android du panneau de la maison : agenda, lumières, volets, prises, caméras et projets, avec la dictée du téléphone.

Elle affiche le panneau tel qu'il est servi chez toi, derrière ta page de connexion. Ce dépôt ne contient ni adresse, ni clé, ni plan : l'application demande l'adresse à la première ouverture et la garde sur le téléphone.

## Installer

1. Sur le téléphone, ouvre la [dernière version](../../releases/latest) et télécharge le fichier `.apk`.
2. Ouvre-le. Android demande une fois d'autoriser l'installation depuis le navigateur.
3. Écris l'adresse de ton panneau, puis connecte-toi. Coche « Se souvenir de moi » pour ne pas recommencer à chaque fois.

Il faut Android 8 ou plus récent. Pour une mise à jour, installe la nouvelle version par-dessus : l'adresse et la connexion restent.

## Utiliser

- **Appui long sur l'icône** : Maison, Caméras, Projets, ou Parler pour dicter tout de suite.
- **Retour** : referme ce qui est ouvert, revient à Aujourd'hui, puis quitte.
- **Changer d'adresse** : le bouton apparaît quand la maison ne répond pas. Sinon, efface les données de l'application dans les réglages d'Android.

## Sécurité

- Connexions chiffrées seulement. Un certificat invalide bloque la page.
- Seuls le panneau et les sites du même domaine, comme ta page de connexion, s'ouvrent dans l'application. Les autres liens vont dans le navigateur.
- L'application n'a pas accès au micro : la dictée est celle du téléphone, qui lui rend seulement la phrase.
- La session n'est jamais copiée dans une sauvegarde.
- Les clés d'accès (passkeys) ne marchent pas dans l'application : utilise un code à usage unique pour la double authentification.

## Faire une nouvelle version

Augmente `versionCode` et `versionName` dans `app/build.gradle`, puis pousse une étiquette :

    git tag v1.0.1 && git push origin v1.0.1

GitHub construit l'APK et prépare la release. Android n'accepte une mise à jour que signée avec la même clé que la version installée. Deux façons de signer :

- **Automatique** : ajoute dans les secrets du dépôt `CLE_ANDROID` (le fichier de clé en base64) et `CLE_ANDROID_MOT_DE_PASSE`. La release est alors signée et publiée toute seule.
- **À la main** : sans ces secrets, l'APK attend dans un brouillon de release. Signe-le avec `apksigner`, remplace le fichier, puis publie.

Construire chez soi : `./gradlew assembleDebug`, avec le SDK Android 36.

La police Glacial Indifference est sous licence SIL OFL ([texte](LICENCE-POLICE.txt)).
