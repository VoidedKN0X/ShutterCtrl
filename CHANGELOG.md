# Changelog

What changed in each ShutterCtrl release. Every release on the [Releases page](https://github.com/VoidedKN0X/ShutterCtrl/releases) also lists the exact changes in that build.

To publish a new version: bump `versionCode` and `versionName` in `app/build.gradle.kts`, add a section here, and push to `main`. Pushes without a version bump only build; they don't make a release.

## v0.13.10 (2027-01-01)

Checked before this release was published, without a camera, with builds that can't use the network and are shrunk like the released one, and without a crash. **On a Samsung Galaxy S9:** updated from 0.13.9 with the app lock on, where a wrong PIN was refused and the right one opened the app. Also there: the list "Lock again" of the app lock, in six text sizes on its side and in three upright: opened, an entry tapped, scrolled to its last line and closed with Back. Not tried: a real camera and a real fingerprint.

### Fixed
- **A panel that fills almost the whole screen reacts to taps.** In two of the Ctrl apps, such a panel took no tap and didn't close with Back, with the phone on its side or with large text. ShutterCtrl has the same kind of panel; a narrow strip above it stays free now.

## v0.13.9 (2026-12-31)

Checked before this release was published, with builds shrunk like the released one that had no network permission, and without a crash. **On a Samsung Galaxy S9:** updated from 0.13.8 with the app lock on, where a wrong PIN was refused, the right one opened the app and the settings were kept; "Forgot PIN?" read to its end in German with the largest text, upright and on its side, and left with "Cancel"; and the app lock turned off and on again, with a restart after each. **On an Android emulator:** "Forgot PIN?" in German, English, Dutch and French with the largest text, upright and on its side, to its last word; the address of a camera typed, upright and on its side: the field stayed above the keyboard; the panel of a made-up picture on the card, to "Delete from the card" and tapped, on its side and with the largest German text, which one of these builds opened without a camera; all settings changed and still there after a new start; and the settings file saved and read into a new installation, which named what it would change. **Not tried:** a real camera.

### Fixed
- **With large text or the phone on its side, a question uses more of the screen and scrolls as a whole,** so that a long one can be read to its end. Buttons that don't fit beside each other stand under each other.
- With large text, titles and the words on a button get more lines instead of ending in dots, such as "Download to this phone" in German. The panel of a picture on the card scrolls to its last button.
- While a list is open at the bottom of the screen, the letters of the status bar follow a change between light and dark.

## v0.13.8 (2026-12-27)

Checked before this release was published. On a Samsung Galaxy S9 with a build like the released one: updated from 0.13.7 with the app lock on, where the PIN and the settings were kept and a wrong PIN was refused; Back pressed twice while a new PIN was being saved; the lock turned off, and on again after a restart; the PIN page on its side in German at the largest text, also turned in the middle of a PIN; the main pages opened; the settings saved to a file and taken back. On an Android emulator with a test build: settings saved after Android had ended ShutterCtrl behind its file page; settings that can't be read, where no file was written and an earlier one stayed as it was; damaged settings with "Try again" and "Start over"; a damaged lock file, where the PIN still worked, and its copy damaged as well, where ShutterCtrl stayed locked; a setting that couldn't be saved; a pretended fingerprint in Android's own prompt, where the switch asked for the PIN first; and "Forgot PIN?" with a real screen lock, which changed nothing until the screen lock was given. **Not tried:** a real finger, "Forgot PIN?" on a phone with a screen lock, a phone with full storage, a camera.

### Changed
- **Turning on fingerprint unlock asks for your PIN first.** That way nobody can add their own finger while the app happens to be open. If it is on already, nothing changes.

### Fixed
- A setting that can't be saved, for example because the phone's storage is full, says so. Before, the switch only jumped back.
- Turning the lock off is refused when the app locks at that same moment.
- Back and Cancel no longer leave a PIN page while your PIN is being checked or saved. The page says "Saving…" meanwhile.
- The PIN keys no longer move when a longer message comes or goes.
- After a wrong PIN, some of the keys you had pressed lost their background.
- With the phone on its side, the PIN keys were below the edge of the screen. They now stand beside the dots.
- When your settings can't be read, saving them to a file leaves no empty file behind.

## v0.13.7 (2026-12-26)

Checked before this release was published, on a Samsung Galaxy S9 with test builds shrunk like the released ones and a made-up position, with location not allowed, without internet and without a crash: updating from 0.13.6 with the app lock on, where the logged place stayed; turning the lock off and on again; "Forgot PIN?" while something of the logged places couldn't be deleted, where the lock stayed on and ShutterCtrl said so; and "Forgot PIN?" to the end, after which no place and no key was left, and a new place was logged and still readable after a restart. **Done with test commands instead of taps:** turning "Add the phone's location" on and logging the places. **Not tried:** a real position and a camera.

### Fixed
- **"Forgot PIN?" only turns the lock off when the places logged for your photos are really gone.** They were deleted in the background, and nobody heard when that failed. Now the lock stays on then and ShutterCtrl says that something couldn't be deleted. The question before it also says that these places go.
- The key they were encrypted with goes too. It stayed on the phone, although it opened nothing any more.

## v0.13.6 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with test builds shrunk like the released ones and made-up positions, without a camera, without internet and without a crash. **Done with taps:** the PIN after the update from 0.13.5 with the app lock on; turning the lock off and on again; "Try again" and "Start over" after damaged settings, which 0.13.5 silently replaced by the standard ones and this version says and keeps; and "Forgot PIN?" to the end, with the settings and the logged places gone and the lock off. **Set up with test commands:** the made-up positions, which stayed with "Geotag downloads" on during the update, while the settings were damaged, after starting over and after a restart; and a damaged lock file, where the PIN still worked. **Only in automatic tests:** that a video may be bigger than in the list, a full storage, a lock that can't be turned off or reset because nothing can be saved, and both lock files damaged. **Only read in the code:** the two messages about the camera, that ShutterCtrl doesn't connect over Wi-Fi while the settings can't be read, and the export of settings. **Not tried:** a real camera, downloading and deleting, your real location, and a real fingerprint.

### Fixed
- **A video that the camera was still writing can be downloaded.** Its size had changed since the list was made, and ShutterCtrl refused it until you loaded the card again.
- When a photo isn't on the card any more, or the camera stops sending part-way, ShutterCtrl says so in your language and what you can do.
- **Settings that can't be read are no longer taken for the standard ones.** ShutterCtrl says so and lets you try again or start over. Until then ShutterCtrl hides itself in screenshots and recent apps, logs no places, downloads nothing by itself, and doesn't connect over Wi-Fi, because the camera would take it for another phone, and nothing is written over the damaged file.
- **A damaged lock file no longer turns the app lock off.** ShutterCtrl keeps a second copy, and your PIN is checked with that. If both can't be read, the app stays locked.
- Starting over with the settings leaves the logged places of the last 24 hours alone.
- Turning the app lock off only counts once that is saved. When it can't be, the lock stays on, your PIN keeps working and ShutterCtrl says so.
- An exported settings file always holds your own settings, also when Android ended ShutterCtrl while you were choosing where to save it.

## v0.13.5 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with made-up positions and test builds shrunk like the released ones. **No real camera was used:** the checks on a photo before downloading and deleting, and the comparison of sizes, were only tested on a computer. The S9 has no separate security chip, so lost and busy keys, the fingerprint and the phone's screen lock were stand-ins. Tried: updating from 0.13.4 with the PIN on; the location log during the update, closed by force at each step of the move to the new key; the log with a busy key, a lost key and a key that came back; the lock with a lost key, opened with the fingerprint and by a reset; and turning the phone. Location itself was never allowed in these tests. In 0.13.4 the location log was gone after restarting the app, although nothing was wrong with its key.

### Fixed
- **Your PIN works again after a phone update that broke its key.** Some phones lose the key behind the PIN when the system is updated, and then refuse the right PIN. ShutterCtrl now says so, and lets you in with your fingerprint or by resetting the lock with your phone's screen lock. What the app keeps stays.
- **Geotag downloads after a phone update.** Some phones lose the key that encrypts the location log (the last 24 hours) when the system is updated. The key is now kept in a way that doesn't depend on the phone's separate security chip; a key that still works moves over by itself. When it is really lost, a new log starts; the old one is kept for a day, as long as its positions are of use, and joins the new one if the key works again.
- **The location log lasts 24 hours again.** Every time ShutterCtrl started anew, the log was deleted, although "Geotag downloads" was on. Photos taken before that got no position.
- **When the phone's secure storage is only busy for a moment,** the log is no longer deleted. New positions wait in memory and are added later.
- **Your positions are never saved unencrypted any more.** Earlier versions did that when there was no key.
- A download that the phone's media library doesn't take is no longer called finished. It says that it failed, and the original is still on the card.
- **A save that can't be put in its place no longer removes the copy that was there.**
- **A photo is only marked as downloaded when it's the same photo.** The app went by the number the camera gives a photo, and another card or camera can use that number for another photo: after connecting again, a photo that isn't on your phone could look downloaded. Now the name, size and time have to be the same, and the mark goes away when you remove the photo from your phone.
- **Deleting and downloading first ask the camera whether it's still the same photo.** When it isn't, or the camera doesn't answer, nothing is deleted. Questions about a photo close when the camera disconnects; an answer given after connecting to another card could have reached another photo.
- **The question before deleting** says whether ShutterCtrl knows of a complete copy on this phone, and for how many when you delete several. Afterwards it names the files that weren't deleted.
- A download that ends before the whole photo has arrived is no longer saved as finished. When the camera doesn't say how big a file is, the app says that it couldn't check it, and doesn't mark it as downloaded.

## v0.13.4 (2026-12-23)

Checked before this release was published, with test builds on a Samsung Galaxy S9 without a camera connected: updating from 0.13.3 with the app lock on. Not tried: an interval series with a real camera, where the change is.

### Fixed
- **Interval photos:** the seconds to the next photo are only counted down while the page is on screen. The series itself goes on as before.

## v0.13.3 (2026-12-23)

Seen on a Galaxy S9 with the code of this version, without a camera: starting after the update from 0.13.2, tapping the Camera tab again to go to the top, and both tabs in four languages, dark, light, large text and landscape. Not tried: anything with a camera connected (so also the JPG label on real photos), turning the phone in the middle of something, and the setting names at the largest text size.

### Added
- **Tap the tab you're on to go back to the top** of its page (the side rail in landscape does the same).

### Fixed
- **Largest text sizes:** the names of settings are no longer cut after two lines.
- **The JPG label on photos** in the Card tab is readable on any photo now: white on a dark plate.
- **Turning the phone** no longer starts the page you were on again.
- **The selected tab's name** in the bottom bar could stay hidden after it hadn't fit once; it now shows whenever there is room.
- **Side rail (landscape, tablets):** tab names keep a margin and end in an ellipsis instead of touching the edge.
- **Settings rows:** a switch's icon has the same tile as the rows around it, and rows that only tell you something show their whole text.
- Text fields ask the keyboard not to learn from what you type.

### Behind the scenes
- Releases are now signed with APK Signature Scheme v3 as well as v2 (same key: installs as an update). Every release build is checked for unexpected permissions, libraries with known vulnerabilities and logging, and the unit tests run before a release is built.
- README: the four languages, and what isn't included, are up to date.

## v0.13.2 (2026-12-15)

Checked on a phone with a debug build before this release was published: Back, the bottom bar, landscape, large text and Dutch. The settings switch change is checked in code only.

### Fixed
- **Back tapped twice quickly** on a screen could also close the screen under it and leave an empty screen. Back is now ignored while a screen is still closing, and never closes the first screen.
- **Large text and larger display size:** every tab of the bottom bar stays whole and tappable. The selected tab's name shows only when it fits; the tab keeps its name for TalkBack either way.
- **Landscape:** screens keep clear of the navigation buttons and the camera cutout at the side of the screen; the background still runs edge to edge.
- **Empty and error messages** stay clear of the bottom bar and scroll when large text doesn't fit them on screen, so their button is always reachable.
- **Settings switches** show their whole explanation instead of cutting it after three lines.

## v0.13.1 (2026-12-15)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed
- **The floating tab bar sits lower.** It is now 12 dp above the navigation bar instead of 28 dp, so it sits closer to the bottom edge and covers less of the screen. Everything that floats above it (buttons and pop-up messages) and the room left at the end of lists move down with it, so the gaps stay the same.

### Documentation
- README: the Ctrl series table now lists DiagCtrl, the new offline phone test and report app. Docs only; the app itself is unchanged.
- README: the Ctrl series table now lists AuthCtrl, the new offline two-factor authenticator (TOTP, HOTP, Steam, Yandex and mOTP codes in an encrypted vault, with Aegis-compatible backups). Docs only; the app itself is unchanged.

## v0.13.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **A hidden easter egg.** When the camera saves file number 9999 (the end of its file counter), the app throws a golden party.

### Changed
- **System fonts only.** The app no longer bundles its own fonts: numbers, IDs and other fixed-width text now use your phone's built-in monospace font, and everything else uses the system font as before. The app is a little smaller too.

## v0.12.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed
- **New look: Ctrl Tonal.** The background glows are gone. Every screen is built from deep, dark tones in one colour family (soft light ones in light mode), with cards as solid rounded blocks one tone above the background instead of glass.
- **Colours follow your wallpaper.** With "Colour from wallpaper" on (the default), the background, cards, text tones and accent all come from your wallpaper. Turn it off in Settings and the same tones are worked out from the app's own colour instead.
- **Buttons and the selected tab** use the accent: main buttons are filled with it, and the selected tab sits on a soft pill of a deeper accent tone instead of a white (or black) pill.
- **Stronger blur** on the floating tab bar: what scrolls under it is blurred more, and the bar is more see-through. "Reduce transparency" in Settings still makes it solid.
- **Switches** are one solid accent colour when on (no more two-colour gradient).

## v0.11.0 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **New look: Ctrl Island.** Cards and settings lists now sit in frosted-glass islands with rounded corners and a thin edge, over a true-black (or light) background with soft glows in two colours. Text inside cards keeps clear of the edges.
- **New app icon.** A drawn camera on a tile that follows your phone's theme: light in light mode, dark graphite in dark mode. With themed icons turned on, it takes your system colours like the other icons.
- **Reduce transparency** (Settings): turns the glass into solid panels and switches off the blur, if you find it easier to read or want to save a little battery.

### Changed
- **Colours from your wallpaper are now on by default.** The accent and the second glow colour come from your wallpaper (Material You). To keep the app's own pink, turn off "Colour from wallpaper" in Settings; if you had turned it off before, it stays off.
- **Switches** run from the accent into the second colour when on, the knob is white and springs across, and the phone gives a light tick when you flip one.
- **Tab bar**: the floating tab bar is frosted glass that blurs whatever scrolls under it, and the selected tab is a soft tint of the accent instead of a solid white (or black) pill.

## v0.10.3 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

Not tested with a real camera yet: these changes follow what libgphoto2 does with the EOS R50, R10, R7 and R6 over USB, and were only run against ShutterCtrl's simulated camera.

### Fixed

- **Connecting over USB follows libgphoto2's start sequence.** The first test with a real camera (an EOS R50 on an OPPO Find X9 Pro) listed the camera but failed to connect. ShutterCtrl now connects the way libgphoto2 (the library behind gphoto2, darktable and Entangle, which tethers the R50) does: it opens the session first and only then asks for the camera's details, and it checks the camera's answer to every step (Canon remote mode, event mode and a first status read) instead of carrying on after an error.
- **Leftovers from an earlier connection are read first.** libgphoto2 found that an EOS R50 (and an EOS M50) doesn't answer a new connection while data or an answer from an interrupted one is still waiting on the cable. ShutterCtrl now reads and throws away anything left over before it starts, as libgphoto2 does since November 2026.
- **No more reset of a busy camera at the start.** ShutterCtrl used to send the camera a USB reset straight away when it said it was busy. libgphoto2 found that an EOS R50 recovers from an interrupted connection by itself unless it gets that reset, so the reset is now only sent when the camera doesn't answer the "open session" request.
- **A slow camera gets three tries.** If the camera doesn't answer "open session" within 1.5 seconds, ShutterCtrl resets the USB connection and tries again, up to three times (libgphoto2 says Canon cameras "occasionally need 2 retries"). If the camera says the session number is wrong, the next number is tried.
- **A stalled USB read is cleared.** When a read from the camera fails straight away (not a timeout), ShutterCtrl clears the stall on that endpoint and reads again, as libgphoto2 does. If it fails again it switches to smaller transfers (16 KB) before giving up.

### Changed

- **The USB error says exactly what failed.** When connecting over USB fails, the Camera tab now names the step that went wrong (opening the USB device, opening a session, reading the camera's details, Canon remote mode, event mode or the first status read) and shows an error report: the camera's answer code (for example 0x2019 DeviceBusy), whether a USB transfer timed out or failed, the camera's USB ids and endpoints, and each start-up step with its result. You can select the report or tap **Copy report** and send it along with a bug report. A lost USB connection also shows its report. The report contains no personal data, only ShutterCtrl's version, the Android version and phone model, and the camera's USB details.
- **USB tips after a failed connection**, in English, Dutch, French and German: wait 10 seconds or turn the camera off and on, close Android's "open with" prompt or the Files or photo import app if it opened, check ColorOS's **OTG connection** switch (it turns itself off after about 10 minutes without a device), plug in directly without a hub with a data cable, a camera battery that isn't low, and the camera's Wi-Fi and Bluetooth off.

## v0.10.2 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **Text and icons are readable again.** The previous version made screen backgrounds see-through to show the glow, and on those screens text and icons without their own colour, such as screen titles, list names and top-bar icons, fell back to black on the dark background. They use the theme's text colour again.
- **No more bright blocks in lists.** Every row drew its glow past its own edges, so the rows stacked their glow on top of each other and the top of a list showed a bright, hard-edged block of colour. Each row now draws only its own part of the glow, so the glow looks the same as on the rest of the screen.
- **Labels above the big number are no longer cut off.** The first and last letters of the small labels at the top of the main card (for example the label on the left and the sort order on the right) were clipped by the card's rounded corners, left over from when the card had a box.

## v0.10.1 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **The status bar is no longer black.** The app asked Android to paint the status bar (and the navigation bar) a solid colour, which your phone draws over the app. Both are now see-through, so the accent glow carries on behind the clock and icons, and the gesture bar sits over the app instead of a black strip.
- **The glow on every screen.** Screens, top bars, tab rows and the lock screen used to paint a plain background over the accent glow, so it only showed on some screens, or only behind the status bar. They now draw the same glow, lined up with the rest of the app, so it looks the same everywhere and nothing shows through when a list scrolls under a top bar.
- **A softer status bar over pictures.** The layer behind the clock is now slightly see-through (92%), so over a backdrop or artwork it reads as a soft shade rather than a solid band, while text that scrolls under it stays hidden.

## v0.10.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **The status bar follows the theme.** The strip behind the clock and icons now shows the app's soft accent glow over its background instead of plain black (or white), and lists scroll softly under it instead of stopping at a hard edge.

## v0.9.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **Your phone's own font.** All text now uses your phone's system font (Roboto, or the font your phone maker uses) instead of the bundled Instrument Sans, so the app matches the rest of your phone. Numbers and code keep JetBrains Mono. The app is a little smaller because it no longer carries its own font.
- **A floating tab bar.** The tab bar at the bottom is now a rounded pill only as wide as its tabs, centred, slightly see-through with a soft shadow and no outline. The selected tab is a round white pill (black in light mode) with its name; the others show just their icon.
- **A smaller tab title.** Each tab's title is now 24-point semibold instead of the big bold heading, and sits right under "ShutterCtrl", so lists start higher on the screen.
- **Icons in small tiles.** Icons in lists and settings sit in small rounded grey tiles, and grey icons are drawn in the text colour so they're easier to see.

## v0.8.1 (2026-12-02)

Built and checked by CI only: not yet run on a phone when it was published.

### Fixed

- **"Colour from wallpaper" now reaches every control.** With the switch on, standard controls such as loading spinners, text cursors and selections, sliders and date or time pickers also take your wallpaper's colour instead of staying in ShutterCtrl's own colour.

## v0.8.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Colour from wallpaper.** A new switch in Settings, "Colour from wallpaper", lets ShutterCtrl use your wallpaper's colour (Material You) as its accent instead of its own, for the glow, switches, highlights and anything else in the accent colour. It's off by default; black, white and the rest of the look stay the same.

### Changed

- **No more boxes.** Lists, settings groups, cards and stat tiles no longer sit in grey boxes: everything is straight on the background, separated by spacing and thin lines, like AdCtrl.
- **The big card at the top is no longer a coloured box.** Its big number and text now sit straight on the background in white (black in light mode), with the accent kept for highlights.
- **A simpler header.** The top of each tab shows "ShutterCtrl" small and grey instead of the capitalised wordmark.
- **Main buttons are white pills** (black in light mode), like in the other Ctrl apps.

## v0.7.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **A new look: Pulse.** ShutterCtrl gets the calmer, more modern design that AdCtrl got first, replacing the violet "Signal" look. Dark mode is now pure black with deeper, borderless cards; light mode is a soft cool white. Dark or light still follows your phone.
- **A colour of its own.** ShutterCtrl's accent is now pink instead of violet, so each Ctrl app is easy to tell apart while they all share the same look.
- **A soft glow.** A faint pink glow sits behind the top of the screen.
- **The selected tab is a white pill** (black in light mode) in the tab bar, instead of a violet one.
- **Main buttons are white pills** (black in light mode) instead of violet rounded rectangles.
- **Rounder controls.** Switches, chips, small buttons and the profile picture are now fully round.
- **A new font.** Text uses Instrument Sans instead of Space Grotesk, and small labels use it too instead of a monospaced font, so the app reads more calmly.
- **Cards no longer have outlines**; they stand out from the background by their colour alone.

## v0.6.3 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **Live view stops when you leave ShutterCtrl.** With the live view screen open, pressing Home or turning the screen off kept ShutterCtrl fetching viewfinder pictures from the camera about 15 times a second over Wi-Fi or USB, draining both batteries and keeping the camera's viewfinder output on the phone. Live view now pauses as soon as ShutterCtrl is in the background and starts again when you come back. A focus stack that is running keeps its live view, because it needs it; leaving the live view screen still stops a stack, as before.
- **Live view can start again after the camera was busy for a long time.** When the camera didn't send a picture for a long while (about 100 tries in a row), live view gave up but ShutterCtrl still thought it was running: the screen kept the last frozen picture and live view couldn't be started again until you left the screen. It now clears itself, so going back to live view (or retrying) works.

### Changed

- **Fewer checks with the camera while ShutterCtrl is in the background.** While connected, ShutterCtrl asks the camera for news (new photos, changed settings) twice a second. In the background it now asks every 2 seconds instead, so a new shot can show up to 2 seconds later when you come back. While an intervalometer, bracket, focus stack or bulb exposure is running, or auto-download is on, it keeps asking twice a second, so nothing is picked up later.

### Security

- **"Forgot PIN?" now asks for your phone's screen lock first.** Before, anyone holding your unlocked phone could tap "Forgot PIN?" on ShutterCtrl's lock screen and reset it. Now the reset first asks for your phone's own PIN, pattern, password or fingerprint. If you cancel or it fails, nothing is reset. If your phone has no screen lock at all, the reset works as before.

### Project

- CI now runs the unit tests on every build (`:app:testDebugUnitTest`), with a new test for the polling rates.
- README: the DriveLens operation codes (0x9155, 0x0001–0x0003, 0x8001–0x8003) had broken characters in place of the leading 0; fixed.

## v0.6.2 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Removed

- **127.0.0.1 is refused in every build.** Builds made on a computer (never the release you install) also accepted the phone's own address 127.0.0.1, to test against a pretend camera through a USB cable. That exception is gone: every build now only connects to cameras on the local network (private and link-local addresses), exactly as the release always did. A 127.0.0.1 in a settings file is ignored when it is read, as it always was in the release.
- **Log lines are stripped from the release build.** The release build already removed debug, verbose and info log lines; it now also removes warning, error and other log lines, so anything a library writes to Android's log, or a log line that sneaks in later, doesn't end up in the app you install. ShutterCtrl's own code doesn't log at all.
- Nothing else changes.

## v0.6.1 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **Dutch: two labels were still in English.** The exposure-compensation control on the camera screen now reads "Bel." (belichting) instead of "Exp", and the badge line at the bottom of the You screen reads "Google-vrij · Zonder telemetrie · arm64", as the French and German versions already did.

## v0.6.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Added

- **ShutterCtrl in French and German, following the phone's language.** Every screen, setting and message now also has a French translation (polite "vous", as Android itself uses) and a German one (informal "du", as modern Android apps use). Android picks French or German when your phone is set to that language; otherwise ShutterCtrl stays in English, or Dutch as before. ShutterCtrl now also tells Android which languages it has (English, Dutch, French, German), so you can choose one for ShutterCtrl alone in Android's per-app language setting. Canon's own names (Av, Tv, One Shot, AI Focus, Servo, EOS Utility, Camera Connect), units, folder names and the app name stay as they are.

## v0.5.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Added

- **Bluetooth remote (needs confirming on your device).** **Camera > Bluetooth remote** pairs the camera as a Bluetooth remote, the way Canon's BR-E1 wireless remote is paired (start pairing with a wireless remote in the camera's wireless menu, then tap **Pair a camera**), and then offers **Focus** (held until you let go) and **Shoot** without the camera's Wi-Fi. The camera is remembered (**Connect to …**, **Forget this camera**). Only what two open-source projects both send is used: furble's `CanonEOSRemote` (EOS M6, RP, R6 Mark II) and eos-remote-web (EOS 250D): the pairing write `0x03` + name, and the button bytes `0x4C`, `0x8C` and `0x0C`. It hasn't been tried with an EOS R50, so it's marked "Needs confirming on your device". **Not included:** waking the camera and switching its Wi-Fi on over Bluetooth: no public source or open-source project confirms those commands, so ShutterCtrl doesn't send them.
- **Live-view aids.** Live view has three new chips: a rule-of-thirds **grid**, a brightness **histogram** (with an accent edge when part of the picture is pure black or white) and **magnify** (2× or 4×; tap the picture to choose the point to magnify around). All on the phone, from the live-view picture; nothing extra is sent to the camera. Grid and histogram are remembered.
- **Movie start and stop.** In live view, **Movie > Start recording / Stop recording** records a movie to the camera's card, on cameras that report the movie record setting (libgphoto2's `movierecordtarget`, property 0xD1B8: 4 = card, 0 = stop). Set the camera to movie mode first. Shown only when the camera reports the setting.
- **More remote settings.** A second row of tiles under Av, Tv, ISO and EV: **white balance (0xD109), drive mode (0xD106), AF mode (0xD108) and picture style (0xD110)**, chosen from the values the camera allows right now, with libgphoto2's names for the values. A tile appears only when the camera reports that setting.
- **Bulb timer.** When the camera is on Bulb, **Camera > Bulb timer** keeps the shutter open for 2 seconds to 30 minutes with a countdown and **Stop**. It uses Canon's BulbStart/BulbEnd (0x9125/0x9126, libgphoto2) when the camera lists them, otherwise it holds the remote release fully down and lets go (libgphoto2's "Press Full" and "Release Full"). The shutter is always closed again, also when you stop early or the connection ends. The other shutter buttons wait while a bulb exposure runs.
- **Card filters, batch download and auto-download.** The Card tab has filters (All, JPEG, RAW, Today). Long-press a thumbnail to select it (tap more to add them, or **Select all shown**), then download the selection or delete it. Downloads now go through one queue, one file at a time, with a progress line ("Downloading · 3 of 12"). **Auto: …** chooses whether new photos download by themselves while ShutterCtrl is connected: off (the default), JPEG, RAW or all photos.
- **Delete from the card.** One file (**Delete from the card** in its sheet) or a selection, after a confirmation that says copies on the phone stay. Uses the standard PTP DeleteObject (0x100B), or Canon's own (0x9105, libgphoto2) when the camera lists only that. Shown only when the camera lists one of them.
- **Resume interrupted downloads.** When a download stops part-way (the Wi-Fi or cable dropped), what arrived is kept, hidden from your library, and **Continue download (45 %)** picks up where it stopped, also after reconnecting. It works with cameras that can send parts of a file, and while ShutterCtrl stays open; an unfinished file Android never sees finished is removed by Android after about a week.

- **Settings export and import.** **Settings > Settings file** saves your shooting, intervalometer, bracketing, focus stacking, bulb, live view and auto-download settings and the camera's last address to a JSON file you choose, and imports one again after listing exactly which settings it changes. Never in the file: this phone's PTP/IP pairing identity, the Bluetooth camera, geotagging (it would turn on location), the app lock and the privacy settings. An imported address is used only if it's on a local network.

- **Dutch.** ShutterCtrl now has a complete Dutch (Belgian Dutch, informal "je") translation of every screen, setting and message, including everything above. Android picks it when your phone's language is Dutch; otherwise ShutterCtrl stays in English. There's no language setting in the app. Camera values and technical names (Av, Tv, ISO, JPEG, RAW, USB, AUTO, BULB…) stay as they are, and so do the camera's own error codes shown after a failure.

### Permissions

- **Nearby devices (Bluetooth scan and connect), new and optional.** Only for the Bluetooth remote; asked for when you first pair or connect. The scan is declared as never used to work out where you are, so no location is involved. The build check's list of allowed permissions now includes these two.

## v0.4.1 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published. It is the first release built with the new build tools (Android Gradle Plugin 9, stricter code shrinking), so update over your installed version and check that your data and settings are still there. It has also never been tried with a real Canon camera.

### Security

- **The signing key is no longer available to the build.** Nothing in the app changed. Until now the release key and its passwords were present in the same GitHub Actions job that runs Gradle, so any build plugin or library could in principle have read them. The build job now has no secrets at all and produces an unsigned APK. A separate job, which checks out no code and runs no Gradle, signs it with `apksigner`, and then refuses to hand it on unless it is signed by exactly the certificate published in SECURITY.md and its contents are identical to what the build job made. Releases are signed with the same key and the same signature scheme (v2) as before, so updates install as usual. The release job itself has not run with the new workflow yet; the next version will be the first.
- **The build checks that the published fingerprint and the enforced one are the same.** If `build.yml` and SECURITY.md ever disagree about the signing certificate, the build fails.

### Project

- **Builds no longer use a saved Gradle cache.** Other Ctrl apps had builds fail with "Dependency verification failed ... from repository Gradle Central Plugin Repository", and keep failing until the caches were deleted by hand. The cause (found on DateCtrl): with a restored cache Gradle still fetches the plugin files from Maven Central on every build; when Maven Central can't be reached for a moment, Gradle takes the Kotlin plugin "marker" file from the Gradle plugin portal instead, the portal serves a different file under the same name, verification rightly refuses it, and the failed run then saved that state as the cache for every later run. Now every build and the weekly code scan start from a clean Gradle home, and the plugin portal is no longer a plugin source at all (`settings.gradle.kts`): everything the build needs is on Maven Central and Google's Maven. Dependency verification itself is unchanged and as strict as before. Builds take a little longer.

### Changed

- **Newer build tools; nothing changes in how ShutterCtrl looks or works.** ShutterCtrl is now built with the current stable toolchain: Android Gradle Plugin 8.13.2 → 9.5.1, Gradle 8.14.3 → 9.9.2, Kotlin stays 2.4.21 (with its Compose and serialization compiler plugins) and Compose BOM 2026.06.01 → 2026.09.00 (Compose 1.12.1, Material 3 1.4.0). The libraries were already on the versions the newest Ctrl apps use and are unchanged. No library was added, and the app is still Google-free (CI checks it).
- **Compiled against the Android 17 SDK.** Compose 1.12 needs `compileSdk` 37, so that goes from 36 to 37. The Android versions ShutterCtrl runs on and targets are unchanged (`minSdk` 35, `targetSdk` 36), so Android treats the app exactly as before.
- **The app is shrunk by a newer R8.** Android Gradle Plugin 9 compiles Kotlin itself (the separate Kotlin Android plugin is gone from the build files) and brings the R8 version that understands Kotlin 2.4; the release APK is about 4% smaller (3.51 MB → 3.38 MB). ShutterCtrl's own keep rules are unchanged. The new R8 shrinks differently from the old one (stricter keep rules, resources removed together with unused code, classes repackaged), so the release build needs a run on a phone before the next version is published.
- The checksums Gradle verifies every download against (`gradle/verification-metadata.xml`) were regenerated on CI for the new versions. Built and checked by CI only; not yet run on a phone.

## v0.4.0 (2026-11-20)

**This release encrypts some of what the app stores on the phone. An older version cannot read it afterwards, so export or back up anything you need before you update (details below).** Built and checked by CI only: nothing in this release had been run on a phone when it was published. It has also never been tried with a real Canon camera.

### Privacy

- **The geotagging location notes are now encrypted on the phone.** With **Add the phone's location** on, ShutterCtrl keeps the phone's positions of the last 24 hours in a private file (`location-log.csv`). That file is now sealed with AES-256-GCM. Its key (32 random bytes, in `data.key` in ShutterCtrl's private storage) is itself locked with a key in the phone's secure hardware (Android Keystore, StrongBox when the phone has it) that can't be copied off the phone. The key is only made the first time notes are saved, so nothing changes if you never turned geotagging on. This protects the notes in files copied off the phone; it doesn't depend on the app lock and doesn't protect against someone who can use the unlocked phone or a compromised running app.
- **Existing notes are converted the first time they're read** (when ShutterCtrl comes to the screen with geotagging on): the old file is read as before, an encrypted copy is written next to it, read back and compared, and only then put in its place in one step. If any of that fails, the old file stays in use and it's tried again at the next start. ShutterCtrl reads both kinds of file from now on.
- **If the key can't be made or used** (the secure hardware fails), the notes are kept as an ordinary private file, exactly as before. **If encrypted notes can't be opened** (the key is gone, or the file is damaged), they're deleted and new notes start: at most the last 24 hours of positions are lost, so photos taken before that moment and downloaded later aren't geotagged. There's no message for this, because the notes are a short-lived working file. An existing key file is never replaced.
- **An older ShutterCtrl can't read the encrypted notes.** After going back to an older version, it would see no usable notes and start over (again at most 24 hours of positions). There's nothing to export: positions already written into downloaded photos are in those photos.
- **Deliberately not encrypted:** the settings, including the last camera address (a local-network address) and this phone's pairing identity, because the connection code reads them and a change there could not be tried on a real camera; the app lock's own data, which is already protected; downloaded photos, which are in your photo library and not in ShutterCtrl's storage. Turning geotagging off still deletes the notes.

### Changed

- **The saved location notes are read in the background** instead of on the main thread when ShutterCtrl comes to the screen. They're available a moment later than before, so a photo downloaded in the first instant after opening the app could miss a position from an earlier session.

## v0.3.1 (2026-11-20)

Built and checked by CI only: nothing in this release had been run on a phone when it was published. It has also never been tried with a real Canon camera.

### Fixed

- **Card thumbnails that stayed empty after a fast scroll.** When a photo scrolled off the screen before its thumbnail had been fetched, ShutterCtrl wrongly noted it as "has no thumbnail" and never asked the camera for it again until you reconnected. It's now simply fetched the next time the photo is on screen. A file the camera really has no thumbnail for is still asked for only once.

### Smoother

- **Live view no longer makes a new picture in memory for every frame.** Frames (about 15 a second) are now decoded into three bitmaps used in turn, which avoids the short stutters Android's memory clean-up could cause. One frame is decoded at a time; a frame that arrives while the previous one is still being decoded is skipped, and a frame that can't be decoded leaves the last picture on screen, as before.

## v0.3.0 (2026-11-13)

### New

- **Exposure bracketing** on the Camera tab: take 3, 5, 7 or 9 shots ⅓, ⅔, 1 or 2 stops apart around the current exposure, for HDR or tricky light. ShutterCtrl uses exposure compensation, or the shutter speed when the camera is in M mode, and only values the camera says it accepts right now; it shows the steps it will use before you start. Autofocus runs on the first shot only, and the camera's starting value is put back afterwards. The section only appears when the camera reports those values.
- **Focus stacking** in live view: ShutterCtrl takes a shot, moves the focus a few steps with Canon's lens-drive command, takes the next shot, and so on, without autofocus, for 5 to 50 shots. Choose the step size, how many steps between shots and the direction; **Near** and **Far** move the focus to your starting point first. Merge the photos in a focus-stacking program afterwards. The section only appears on cameras that offer the lens-drive command. Not tested on a real camera yet: please report your model.
- **Geotag downloads** (Settings > Downloads, off until you turn it on): downloaded JPEG photos get the phone's position at the time they were taken. While the option is on and ShutterCtrl is open, the phone notes its position (kept on the phone for 24 hours, never sent anywhere); each photo gets the position nearest to its capture time, within 10 minutes. Photos that already have a position from the camera keep it, and RAW files are left as they are. Turning the option off deletes the notes.

### Privacy

- **Location permission, only if you turn on geotagging.** ShutterCtrl now lists precise and approximate location; Android asks only when you turn on Geotag downloads, and with the option off nothing reads your location. Allowing only approximate location works too, less precisely.

## v0.2.1 (2026-11-13)

A security and maintenance release. Nothing changes in how you use ShutterCtrl.

### Security

- **Stricter checks on what a camera sends.** A camera (or a device on the network pretending to be one) that sends broken or oversized answers now gets a clean "connection lost" instead of possibly confusing ShutterCtrl or using up the phone's memory. Answers that are kept in memory (camera details, the card list, thumbnails, live view frames) are limited to 32 MB; photo and video downloads still stream straight to your library at any size.
- **File names from the camera are cleaned before saving.** A name with folder parts or odd characters can't make a download land anywhere but Pictures/ShutterCtrl (or Movies or Download/ShutterCtrl).
- The build tool download is now checked against its published checksum.

### Performance

- Updated Jetpack Compose, AndroidX and Kotlin libraries to their current versions.
- Release builds drop debug logging.

## v0.2.0 (2026-11-12)

ShutterCtrl now also works over a USB cable. Everything you can do over Wi-Fi works the same way on the cable. USB hasn't been tested with a real camera yet; please report your camera model and what works.

### New

- **Connect over USB:** plug the camera into the phone with a USB cable (USB-C to USB-C, or the camera's cable with an OTG adapter) and tap it under **Connect over USB** on the Camera tab. The first time, Android asks whether ShutterCtrl may use the camera. When you plug in a Canon camera, Android can also offer to open ShutterCtrl.
- **Everything works over the cable:** card browser and downloads to Pictures/ShutterCtrl, Focus and Shoot with the self-timer, live view with Av, Tv, ISO and exposure compensation, the intervalometer, and the firmware transfer with all its safety checks (full battery, model check, confirmation, blocking progress screen).
- **Pulling the cable** ends the session right away and stops a running intervalometer series. The Camera tab says the cable was disconnected; plug it in again and tap the camera to reconnect.

### Changed

- The Camera tab's connect screen now has two sections: **Connect over USB** and **Connect over Wi-Fi**.
- Messages that mentioned only Wi-Fi (live view not supported, firmware routes, the firmware warning) now cover both connections.
- No new permissions. Using a camera over USB needs only Android's per-camera "allow" dialog.

## v0.1.0 (2026-11-12)

The first release of ShutterCtrl: a private Wi-Fi remote for Canon cameras that replaces Canon Camera Connect, with no Canon account and no cloud. Not yet tested with a real camera; please report your camera model and what works.

### New

- **Connect over Wi-Fi** on the camera's own access point or your home Wi-Fi: search the network, use the access point's address, or type the camera's IP address. Traffic is bound to the Wi-Fi, so it reaches the camera even when Android prefers mobile data.
- **Card browser** with thumbnails from the camera.
- **Download JPEG and RAW** (CR2, CR3) to Pictures/ShutterCtrl, with progress.
- **Open in LumenCtrl** straight after downloading, when LumenCtrl is installed.
- **Remote shutter:** Focus (half press) and Shoot, with a 2 or 10 second self-timer.
- **Live view** with Av, Tv, ISO and exposure compensation, chosen from the values the camera allows.
- **Intervalometer:** N shots every T seconds, also with the screen off, with a notification and Stop.
- **Firmware transfer** of a .FIR file you downloaded from Canon, using Canon's own transfer (or a copy to the card on cameras without it), behind a full-battery check, a model check, a confirmation and a blocking progress screen. The camera installs it only when you start the update on the camera.
- **Privacy:** local network only (any other address is refused), no location permission, app lock, Hide in screenshots and Hide in recent apps.
