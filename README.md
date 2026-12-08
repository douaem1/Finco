# FinCo

FinCo est une application de comptabilité financière et de contrôle de gestion. Elle comprend un frontend React, une API Spring Boot et une base de données MySQL.

## Application en ligne

Accéder à l’application : [https://finco-frontend.vercel.app/](https://finco-frontend.vercel.app/)

## Fonctionnalités

- **Comptabilité financière** : journal, saisie des écritures, tiers, factures comptabilisées, paiements et grand livre/balance.
- **Contrôle de gestion** : centres de coûts avec clés de répartition, budgets, demandes d’augmentation, ventilation des charges auxiliaires et rapports analytiques.
- **Administration** : plan comptable filtrable par classe, gestion des utilisateurs et traitement des réclamations.
- **Direction financière** : tableau de bord et validation des paiements.

## Technologies

- **Frontend** : React, Vite et Axios
- **Backend** : Java 17, Spring Boot et Maven
- **Base de données** : MySQL 8

## Lancer le projet en local

Prérequis : JDK 17, Maven, Node.js et MySQL 8.

1. Depuis la racine du dépôt, initialiser la base :
   ```powershell
   Get-Content database\finco_db.sql | mysql -u root -p
   ```
   **Attention :** ce script supprime puis recrée `finco_db` si la base existe déjà.
2. Configurer les identifiants MySQL. Dans PowerShell :
   ```powershell
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "votre-mot-de-passe"
   ```
   `DB_USERNAME` est facultatif si vous utilisez `root`. `DB_URL` permet de remplacer l’URL MySQL locale par défaut.
3. Démarrer l’API dans un terminal :
   ```powershell
   cd backend
   mvn spring-boot:run
   ```
4. Démarrer le frontend dans un autre terminal :
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

Le frontend est accessible sur http://localhost:5173 et l’API sur http://localhost:8081. L’endpoint http://localhost:8081/api/test permet de vérifier que le backend répond (`Backend Spring Boot opérationnel`). Par défaut, le frontend appelle l’API à `http://localhost:8081`; pour utiliser une autre adresse, définissez `VITE_API_URL` avant de lancer ou construire le frontend.

## Configuration des emails en local (Gmail)

Sans SMTP configuré, le code OTP est affiché dans les logs du backend. Pour envoyer les emails :

1. Copier `backend/src/main/resources/application-local.properties.example` vers `backend/src/main/resources/application-local.properties`. Le fichier local est ignoré par Git.
2. Dans PowerShell, définir l’adresse Gmail et un **mot de passe d’application Google** (et non le mot de passe habituel du compte) :
   ```powershell
   $env:MAIL_USERNAME = "votre-adresse@gmail.com"
   $env:MAIL_PASSWORD = "votre-mot-de-passe-application"
   ```
   Pour personnaliser l’adresse d’expédition, définissez également `MAIL_FROM`.
3. Démarrer le backend comme indiqué plus haut. La configuration SMTP locale est chargée automatiquement si le fichier existe.

Ces variables ne sont définies que pour la session PowerShell courante. Sans configuration SMTP, les codes OTP restent affichés dans la console du backend en mode développement.