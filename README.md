# GitHub Repos for UltraBar X

GitHub Repos runs on Core. The compact widget counts open issues and pull
requests separately and shows their sum. Tap to expand across five slots.
Repositories are sorted by open work and include stars and fork counts. Up to
five appear per page. Pages rotate every ten seconds.

![Compact GitHub card and five-slot panel with example counts](preview.png)

## Sign in

1. Install GitHub Repos, place the card and deploy it using UltraBar Studio
   0.52.92 or newer. The existing Live widget API displays the app's output.
   Core needs internet access. Keep the desktop bridge connected for live cards.
2. On Core, open GitHub Repos. The first request also starts sign-in when the
   widget runs. Visit [github.com/login/device](https://github.com/login/device)
   on a phone or computer and enter the short code shown by the app. Only
   approve codes from your own device. Check the app name and permissions.
3. If prompted, [install the GitHub App](https://github.com/apps/ultrabar-github-repos/installations/new)
   on your personal account. Grant access to the repositories you want to share.
   Return to Core and tap Refresh or wait for the next update.
4. Open **Repositories** in GitHub Repos on Core. Select names and save, or use
   **Use all**. This filter applies to every instance on this Core. Change the
   installation on GitHub to restrict what the app may access.

Open the app and tap **Sign in with GitHub** for a fresh code after expiry or
denial. **Sign out** removes the local session and filter. Revoke authorization
on GitHub separately to invalidate existing grants.

If the card shows **App registration pending**, the publisher still needs to
register the GitHub App described below. An optional **Use token** button in
the Core app accepts a fine-grained personal access token with read permissions
for Issues and Pull requests. Neither route asks the desktop for credentials.

### Upgrading from 1.0.0

Before upgrading, use **Forget connection** on the old card to remove the old
desktop token if present. Revoke any old token you no longer need on GitHub.
Version 1.1 uses a single account and selection on Core. Sign in again and select
repositories on Core. The app does not import or erase the old desktop credentials.

## Data handling

The APK requests INTERNET only. Android Keystore protects the AES-GCM key for
local credentials. The app polls GitHub and rotates expiring device tokens.
The widget exposes the short user code during setup, account login, repository
names and counts. Keep the display private during setup. The private device
code, access token and refresh token stay inside the app and its HTTPS exchange
with GitHub. No issue contents or source code are queried.

The widget requests data every 30 seconds. It includes owned non-archived
repositories, including forks, and counts draft PRs. OAuth queries only the
personal installation. Organizations are excluded. The app handles up to 1,000
repositories within network and 128 KiB result limits. Narrow the installation
if the result is too large.

## Publisher setup

Register a public GitHub App owned by qlerup with slug
`ultrabar-github-repos`. Enable Device Flow, disable webhooks and allow
read-only Metadata, Issues and Pull requests. The app discovers the public
client ID on GitHub and checks owner, slug and permissions. Do not embed a
client secret or a private signing key. Registration can happen after build.
See [GitHub device flow](https://docs.github.com/en/apps/creating-github-apps/authenticating-with-a-github-app/generating-a-user-access-token-for-a-github-app).

## Build and test

This is one signed APK with a bundled scene. Account.java manages authorization,
Vault.java handles encrypted storage, GitHub.java reads the installation and
repository counts, and layout.py defines all card views.

Use Python 3.11+, Pillow, JDK 17 or 21, Android SDK 35 and Build Tools 35.
Set ANDROID_BUILD_TOOLS to the build tools directory, ANDROID_JAR to the
platform android.jar, WIDGET_KEYSTORE to your signing keystore and
WIDGET_PASSWORD through a private environment variable. Run `python layout.py`
then `python build.py`. Use `git archive --format=zip -o source.zip HEAD`
for the matching source archive.

For offline tests use org.json:json:20250517 as json.jar.

```sh
javac -encoding UTF-8 -cp json.jar -d out src/Account.java src/GitHub.java src/Repos.java tests/*.java
java -ea -cp json.jar:out dk.qlerup.githubwidget.AccountTest
java -ea -cp json.jar:out dk.qlerup.githubwidget.ReposTest
```

On Windows use a semicolon as the classpath separator. The tests use simulated
authorization responses. Hardware acceptance should include a live grant,
expiry, relaunch after reboot, repository selection and sign-out.
