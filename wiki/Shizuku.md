[Shizuku](https://shizuku.rikka.app) lets FGA tap, swipe and take screenshots without the Accessibility Service or the screen capture permission.

Use it if:

- Android keeps turning FGA's Accessibility Service off, or won't let you turn it on for an app installed outside Google Play.
- You don't want to grant screen capture every time you start the service. Android 14 and later ask again each time.
- Your phone is rooted. Shizuku started with root replaces `Use Root for Screenshots` and takes screenshots much faster.

## Set up Shizuku

1. Install the [Shizuku app](https://shizuku.rikka.app/download/).
2. Start Shizuku. The [Shizuku guide](https://shizuku.rikka.app/guide/setup/) explains each way:

| Your phone | How to start Shizuku |
|---|---|
| Rooted | Tap **Start** under "Start (for rooted devices)". |
| Android 11 or later | Wireless debugging, from the phone itself. |
| Android 7 to 10 | A computer with `adb`. |

Without root, Shizuku usually stops when the phone restarts. Start it again before using FGA.

## Turn it on in FGA

1. Stop the FGA service if it's running.
2. Go to `More options` → `Advanced` and turn on **Use Shizuku instead of Accessibility and screen capture**.
3. Shizuku asks whether FGA may use it. Tap **Allow all the time**.
4. Start the FGA service. It doesn't ask for Accessibility or screen capture anymore.

## What changes

- FGA taps, swipes and takes screenshots through Shizuku.
- **Game Server: Auto-detect** asks Shizuku which FGO app is open.
- The Accessibility Service section disappears from the main screen. You can turn the service off in Android's settings.
- **Record Screen** isn't available, because it needs screen capture.

## Troubleshooting

**"Shizuku is not available"** when starting the service or a script: Shizuku isn't running, or FGA doesn't have its permission. Open the Shizuku app, start it, and check that FGA is in its list of authorized apps. This also happens when Shizuku stops during a run.

**The switch doesn't turn on:** the message under it says why. Start Shizuku first, then try again.

To go back to the Accessibility Service and screen capture, turn the setting off and restart the FGA service.
