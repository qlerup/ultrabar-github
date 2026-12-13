# GitHub Repos for UltraBar X

Install GitHub Repos 1.4.1 from the UltraBar Store with Studio 0.52.94+
on Windows or Ubuntu. Drag the card onto CoreBAR and select it.

1. Choose **Sign in with GitHub** in Widget settings. Copy the short code
   from the panel to the GitHub page opened in your browser and approve.
   Keep the settings open until your username appears.
2. Use **Manage GitHub access** to install the read-only GitHub App on
   your account or grant access to private repositories, then choose
   **Refresh repositories**. The app requests metadata, issues and pull
   requests with read access only.
3. Choose repositories, sorting and the open-items filter. By default the
   widget includes all accessible non-archived repositories you own.
   Use **Background color** to choose a color for this card. The same color
   applies to the small, large and expanded views. Check the preview and
   use **Save and Deploy** when ready.
4. Tap the card to unfold it across five slots. The total counts open
   issues plus open pull requests. The details show five repositories
   at a time with stars and forks. Pages rotate every 10 seconds.
   Keep Studio connected for updates every two minutes.

All cards share one account in Studio. Switch account or sign out in the
panel. Studio protects tokens on the desktop. Account names, repository
names and counts are visible on the display. Revoke access separately
in [GitHub settings](https://github.com/settings/apps/authorizations).

## Notifications and paging

Swipe left or right across the expanded card to browse pages of five.
Manual paging pauses rotation for 30 seconds. Swipe down to close.

Enable or disable **Notify on new issues** and **Notify on new pull requests**
independently in Widget settings. Both default to on. Save and Deploy.
The first successful sample establishes a baseline. Each refresh checks the
latest issue and pull request numbers in all selected repositories, even
when the open count stays the same. Reopened items do not count as new.
Core Notifications shows silent banners with repository names. Multiple
changes may be grouped. Keep Studio connected and Core awake.

Upgrading from 1.3 changes the data query. Sign in again in Studio, then
Deploy to load swipe support on Core. No new GitHub permissions are needed.

## Upgrading from 1.2

No Android app is needed. The existing card keeps its filters and the old
companion leaves Background apps when Studio migrates the card. Sign in
again in Studio. An older APK and any credentials on Core are separate.
Sign out there or remove that app if you no longer use it.

## Development

Edit layout.py and run `python layout.py` with Pillow installed. Commit
widget.json and icon.png with the generator. See the [live widget API](https://github.com/qlerup/ultrabar-studio/blob/main/docs/LIVE-WIDGETS.md).
Only the public device client ID belongs in the descriptor.
