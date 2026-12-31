# Blackline Rally — Android / Fire TV pilot

Original couch multiplayer arcade racing. Version **0.3.0**, Android version code **2**, package **com.anmol.blacklinerally**.

This APK is a self-contained TV host, not a link to a laptop server. It includes a native Java HTTP/SSE server, authoritative race simulation, WebGL track/vehicle rendering, and the phone controller webpage. No Node.js installation, cloud service, login, or phone app is required. This is an early playable pilot.

## Combat racing update

- Lateral momentum, tyre grip, centrifugal cornering load, speed-dependent drag, off-road slowdown, and barrier impacts.
- Hold drift while steering to charge a short turbo; release drift to spend the charge. Steering remains assisted and track-relative; free rotation and a full rigid-body vehicle model are not implemented.
- Three inventory slots, collectible track pickups, and four original power-ups: **Spark** launches a guided forward bolt (34 hull damage), **Pulse** strikes nearby rivals (24 damage within 20 track metres), **Ward** blocks one attack for up to five seconds, and **Repair** restores up to 50 hull points.
- Depleted hull causes a short recoverable wreck rather than elimination. Recovering racers briefly resist further hits.
- AI racers collect pickups and use the same weapons. Pickups respawn after six simulation seconds; combat and cooldown timers freeze on pause.
- Lit coupe meshes with round wheels, specular highlights, an elevated waterfront circuit, trackside barriers and gantries, collectible markers, shields, projectile trails, impact bursts, and a smoother speed-sensitive chase camera.
- Phone controllers show three tap-to-use slots and hull/shield status. TV HUD shows inventory, drift charge, damage, and a combat feed. Keyboard 1/2/3 uses slots. Remote Rewind/Fast-forward/Next or gamepad X/Y/B maps to slots where those keys exist.

## Play

1. Install Blackline Rally from Ghost Store and open it on Fire TV.
2. Connect the TV and phones to the same trusted local Wi-Fi network.
3. Scan the QR code on the TV. Each phone enters a driver name and joins. Alternatively, type the LAN address and room code displayed on the TV into the phone browser.
4. Use the TV remote to choose race laps and AI rivals, then start the race.
5. On each phone, hold ACCEL, steer with the wheel or arrows, and use BRAKE, DRIFT, and BOOST. Turn the phone sideways.

Supports 1–4 human racers, up to 4 AI rivals, split-screen chase cameras, Harbor Loop, lap/position/speed/boost displays, race results, replay, and pause/resume.

## TV remote

- Lobby: arrows move focus. Left/right changes a focused setting; OK cycles a setting or activates a button.
- Add remote racer: optional practice seat. During a race, Up accelerates, Down brakes, Left/Right steer, and OK boosts. Smartphone controls are recommended for combined inputs.
- Menu or Play/Pause: pause/resume the race.
- Back: return to the lobby; from the lobby, confirm exit.
- The race pauses automatically when the app goes into the background. Resume deliberately after returning. Held driving inputs are cleared on resume.

## Requirements and privacy

Android 6.0 / API 23 or later, hardware-accelerated WebGL 1.0, and a WebView supporting JavaScript modules and optional chaining. A modern Fire OS WebView is required; older devices may not render the game. Includes standard Android and TV launcher entries, a TV banner, and remote focus navigation. Touchscreen hardware is optional.

Only the INTERNET permission is requested. Race state is held in RAM. Driver names and controller reconnection tokens are stored in browser local/session storage on their respective devices. No analytics, advertising, accounts, microphone, camera, or external storage access. All game assets are bundled; play does not require internet access once installed.

The LAN server binds port 8080, falling back to a free port when busy. Use the address actually displayed on the TV. It runs while the activity is alive and closes when the app exits. This prototype uses unencrypted HTTP on the trusted LAN so ordinary phone browsers can connect; do not forward its port to the internet. Android target SDK 28 is intentional for this sideloaded Fire TV pilot and existing local-network behavior; this is not a Google Play submission.

## Files and signing

- `../../blackline-rally-v2.apk.b64`: signed APK encoded as standard base64, matching Ghost Store's existing distribution format.
- `../../catalog.json`: one new Blackline Rally entry with the decoded APK's SHA-256 and byte length. Existing entries are preserved.
- `src/`: Android activity and native host/simulation.
- `assets/`: self-contained copy of the supplied Blackline Rally web assets, with Android remote navigation and older WebView layout compatibility.
- `res/`: original launcher icon and TV banner. `make-icons.py` regenerates them with Python's standard library.
- `build.sh`: dependency-free direct Android SDK build; no Gradle or third-party app runtime.
- `release.json`: APK identity, digest, file size, and public signing certificate fingerprint.
- `test/`: short desktop smoke and deterministic combat checks of the native server using an asset-manager test stub and org.json runtime.

The release keystore and passwords are private and are **not** in this repository, source ZIP, or APK assets. Keep the original private key safe: Android updates must retain this package name and signing identity, and increase versionCode. The initial build's key is retained in the originating Codex workspace under `work/blackline-signing/`.

To rebuild, provide JDK 17+ and the official Android SDK platform 35/build-tools 35. Set `ANDROID_JAR`, `BUILD_TOOLS`, `KEYSTORE`, and `STORE_PASSWORD`, then run `./build.sh`. Output is `build/blackline-rally-v2.apk`. The signing alias is `blackline-rally`. Do not generate a replacement signing key for updates to installed copies.

## Verification and limits

The APK compiles, its manifest and bundled assets are inspected, and Android apksigner verifies its release signature. A short desktop run of the native server checks asset serving, four seats, host authority, six-car race setup, SSE delivery, frozen pause state, resume, phone acceleration, and background pause. A deterministic combat check covers guided attacks, shield blocking, pulse range, repair, pickup collection, steering inertia, drift-release turbo, wreck recovery, and paused timers. The v0.3 WebGL build was checked in Chrome for rendering, HUD display, and keyboard acceleration.

A physical Fire TV installation, its WebView rendering/performance, TV remote behavior, real phone/Wi-Fi latency, and combat balance have **not** been verified. This is an original combat-racing pilot; it does not reproduce another game’s assets or claim equivalent production scope. Check those in a couch pilot before treating this as a production release. No store application, installer logic, or existing game is changed by this addition.
