# GitHub Repos for UltraBar X

See the total number of open issues and pull requests on one Core card.
Tap to expand across five slots. The panel shows up to five repositories at
a time, ranked by open work, with separate issue, pull request, star and fork
counts. Pages rotate every ten seconds. The app refreshes every two minutes.

![Compact GitHub card and five-slot panel with example counts](preview.png)

## Connect in UltraBar Studio

1. Use [Studio 0.52.92 or newer](https://github.com/qlerup/ultrabar-studio/releases) on Windows or Ubuntu. Connect a CB01 with LineOS 1.0.8 or 1.0.9 and internet access. Install GitHub Repos from the Store once approved, then drag the card onto the bar.
2. Create a [fine-grained personal access token](https://github.com/settings/personal-access-tokens/new) for your account. Choose only the repositories you want to share. Give Issues and Pull requests read access. No write permission is needed.
3. In the card settings, enter your token under **GitHub access token** and click **Save connection**. Leave **Repository names** empty for all accessible, non-archived repositories you own, or enter names like `website, docs`. Use names without an owner prefix. Different cards may have different filters.
4. Save and **Deploy to Core**. The first request runs on Core after deployment. Keep Studio connected. Tap the card for details or use **Preview unfolded widget** in Studio.

The token is shared by this widget type on this Core. **Forget connection**
removes the saved desktop copy. Revoke a token on GitHub if you no longer need it.
If you see **Check access**, verify both read permissions and the token's expiry.
**Repo not found** means at least one selected name is unavailable. Remove it
or fix the spelling. The app rejects partial counts and never reports an error as zero.

## Privacy and limits

The APK requests INTERNET only. Studio uses DPAPI on Windows or the desktop
keyring on Ubuntu. The app decrypts the request with its Android Keystore key
and uses the token in memory for a read-only query to api.github.com. The app
does not save the token. Use a trusted Core and ADB network. Account name,
repository names and counts can appear on Core, in the private response file
and in Studio. No issue titles, descriptions or code are requested.

The query includes owned forks and draft PRs. It excludes archived and
organization-owned repositories. It reads up to 1,000 repositories subject to
a network time budget. A large result may require filtering to fit the 128 KiB
response limit. GitHub rate limits and connection failures can delay updates.

## Developer example

This is one signed APK with a bundled scene using [Live widget API 1](https://github.com/qlerup/ultrabar-store/blob/main/LIVE-WIDGETS.md).
See [StudioLiveReceiver](src/StudioLiveReceiver.java) for the encrypted
exchange, [Repos](src/Repos.java) for the service and [layout.py](layout.py)
for the card definitions. Changing the service or layout only requires a new
app release within the API contract.

Build with Python 3.11+, Pillow, JDK 17 or 21, Android SDK 35 and Build Tools 35.
Set ANDROID_BUILD_TOOLS to the build tools directory, ANDROID_JAR to the
platform android.jar, WIDGET_KEYSTORE to your own signing keystore and
WIDGET_PASSWORD through a private environment variable. Run `python layout.py`
and `python build.py`. The output is app.apk. Use `git archive --format=zip -o source.zip HEAD`
for the matching Store source archive. Never commit your signing material.

For offline logic tests, add org.json:json:20250517 to the classpath, compile
src/Repos.java and tests/ReposTest.java, then run dk.qlerup.githubwidget.ReposTest
with Java assertions enabled. Tests cover empty data, separate issue and PR
counts, duplicate and missing filters, ordering and pagination. Physical Core
deployment remains a separate hardware check.
