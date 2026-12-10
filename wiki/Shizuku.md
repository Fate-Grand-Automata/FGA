[Shizuku](https://shizuku.rikka.app) lets FGA tap, swipe and take screenshots without the Accessibility Service or the screen capture permission.

Use it if:

- Android keeps turning FGA's Accessibility Service off, or won't let you turn it on for an app installed outside Google Play.
- You don't want to grant screen capture every time you start the service. Android 14 and later ask again each time.
- Your phone is rooted. Shizuku started with root replaces `Use Root for Screenshots` and takes screenshots much faster.

## Set up Shizuku

1. Install the [Shizuku app](https://shizuku.rikka.app/download/).
2. Start Shizuku. The [Shizuku guide](https://shizuku.rikka.app/guide/setup/) explains each way:

| Your phone          | How to start Shizuku                              |
|---------------------|---------------------------------------------------|
| Rooted              | Tap **Start** under "Start (for rooted devices)". |
| Android 11 or later | Wireless debugging, from the phone itself.        |
| Android 7 to 10     | A computer with `adb`.                            |

Without root, Shizuku usually stops when the phone restarts. Start it again before using FGA.

### Phone-specific settings

Some phones limit what wireless debugging and `adb` may do. Shizuku then starts, but parts of FGA don't work. Change these settings before starting Shizuku. They are in Developer options unless noted:

| Phone                   | Setting                                                                                                                             |
|-------------------------|-------------------------------------------------------------------------------------------------------------------------------------|
| Xiaomi, POCO (MIUI)     | Turn on **USB debugging (Security options)**. It's a separate switch from "USB debugging".                                          |
| OPPO, OnePlus (ColorOS) | Turn off **Permission monitoring**. On ColorOS 17 (Android 17), this setting is called **Disable system optimization**: turn it on. |
| Meizu (Flyme)           | Turn off **Flyme payment protection**.                                                                                              |
| GrapheneOS              | You may have to turn off **Secure app spawning** in Settings → Security.                                                            |

## Turn it on in FGA

1. Stop the FGA service if it's running.
2. Go to `More options` → `Advanced` and turn on **Use Shizuku instead of Accessibility and screen capture**.
3. Shizuku asks whether FGA may use it. Tap **Allow all the time**.
4. Start the FGA service. It doesn't ask for Accessibility or screen capture anymore.

## What changes

- FGA taps, swipes and takes screenshots through Shizuku.
- **Game Server: Auto-detect** asks Shizuku which FGO app is open.
- The Accessibility Service section disappears from the main screen. You can turn the service off in Android's settings.
- **Record Screen** works on every Android version.

## Troubleshooting

**"Shizuku is not available"** when starting the service or a script: Shizuku isn't running, or FGA doesn't have its permission. Open the Shizuku app, start it, and check that FGA is in its list of authorized apps. This also happens when Shizuku stops during a run.

**The switch doesn't turn on:** the message under it says why. Start Shizuku first, then try again.

**Shizuku stops on its own:**

- Let Shizuku run in the background, see [dontkillmyapp.com](https://dontkillmyapp.com).
- Leave Developer options and USB debugging on.
- On Android 11 and later, turn on **Disable adb authorization timeout** in Developer options.
- Set **Default USB configuration** in Developer options to **No data transfer**.

For problems with starting Shizuku itself, see the FAQ in the [Shizuku guide](https://shizuku.rikka.app/guide/setup/).

To go back to the Accessibility Service and screen capture, turn the setting off and restart the FGA service.
