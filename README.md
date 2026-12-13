# GitHub Repos for UltraBar X

GitHub Repos runs on Core. The compact widget counts open issues and pull
requests separately and shows their sum. Tap to expand across five slots.
Repositories are sorted by open work and include stars and fork counts. Up to
five appear per page. Pages rotate every ten seconds.

![Compact GitHub card and five-slot panel with example counts](preview.png)

## Set up the card in Studio

1. Install GitHub Repos 1.2.0, select the card in the layout and open **Widget
   settings** on the right. The app supplies these controls in widget.json.
   Studio 0.52.92 or newer displays the fields and deploys their values.
2. Select **Sign in with GitHub** under **GitHub account**. Save and Deploy.
   When there is no saved session, enter the short code shown in the Studio
   preview at [github.com/login/device](https://github.com/login/device).
   Only approve a code from your own card. The app runs on Core, which needs
   internet access. Keep the desktop bridge connected for previews and live cards.
3. If prompted, [install the GitHub App](https://github.com/apps/ultrabar-github-repos/installations/new)
   on your personal account. Grant access only to the repositories you want.
4. Type names such as `website, docs` in **Repository names**. Leave it empty for
   all accessible, non-archived repositories you own. Never paste a token here.
   Choose how to sort the expanded view and whether to hide repos with no open work.
   Save and Deploy changes. Each card can have a different filter and sort order.

Use **Use saved login only** on additional cards that should not start a sign-in.
All cards share one account. To disconnect, deploy **Sign out on this Core**.
To reconnect after expiry, denial or a change of account, deploy sign-out, then
switch back to sign-in. Remove sign-out from all cards and allow up to two
polls for the new code. Revoke authorization on GitHub separately if needed.

If the card shows **App registration pending**, the publisher still needs to
register the GitHub App described below. An optional **Use token** button in
the Core app accepts a fine-grained personal access token with read permissions
for Issues and Pull requests. Choose **Use saved login only** in the widget to
reuse it. Regular Studio settings are stored in drafts and must never contain
secrets.

### Upgrading

Version 1.2 reuses existing 1.1 sessions. The card now takes its repository
filter from Widget settings. The Android app's own list remains independent.
Version 1.0 desktop tokens are not imported. Revoke unused tokens on GitHub.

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
