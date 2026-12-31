# Cool Tech Owner Portal

This is a static owner dashboard for issuing and managing one-installation activation licences.

## Firebase setup required before it can work

1. Create a Firebase project at https://console.firebase.google.com/.
2. Add an Android app with package name `pk.cooltech.app` and download `google-services.json` into the Android project's `app/` folder. Do not commit this file publicly.
3. In Firebase Authentication, enable **Anonymous** sign-in for app customers and **Email/Password** sign-in for the owner.
4. Create your private owner user in Firebase Authentication. Copy its UID.
5. Create a Firestore database.
6. Replace `REPLACE_WITH_OWNER_FIREBASE_UID` in the root `firestore.rules` with the owner's actual UID and deploy the rules.
7. Add a Firebase Web App in Project Settings. Copy its config values into `admin-portal/index.html`, replacing the four `REPLACE_...` values.
8. Host the `admin-portal` folder on a private/controlled HTTPS host (Firebase Hosting is suitable). Keep the owner email/password private.

## How to use

- Sign in to the owner portal using the owner email/password.
- Create a licence for each paying customer. The activation code is displayed once; send it privately.
- The customer installs the APK and enters the code.
- Each code can be claimed once by one app installation.
- Use **Revoke** to block an installation, or **Reset device** to permit reactivation after a legitimate phone replacement.

## Important limitations

- This is an installation-bound licence, not an unbreakable hardware lock. A reinstall creates a new installation identity; the owner can reset the licence after verifying the customer.
- App access requires online licence verification. Business records remain stored locally in the existing Room database.
- Never put Firebase service-account credentials, private keys, or the owner password in the Android app or this website.
- The Android app will remain at the activation screen until a valid Firebase Android configuration and deployed Firestore rules are supplied.
- Keep the existing Android application ID `pk.cooltech.app` and use a compatible signing key for future updates.
