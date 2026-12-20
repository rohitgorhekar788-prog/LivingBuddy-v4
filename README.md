# Living Buddy v0.2

Custom Android Home launcher (Kotlin + Jetpack Compose + Room) with autonomous AI buddies.

## Run
1. Android Studio (Koala or newer) -> Open this folder -> let Gradle sync (it generates the wrapper).
2. Run on a device/emulator (API 26+). Press Home -> "Living Buddy" -> Always.

## What is implemented
- Launcher: app grid, dock (first 4 apps), launching apps, wallpaper chooser, Back never closes it.
- Home-only visibility: render loop + speech stop in onPause (another app opened), resume in onResume.
- 6 original buddies (Tinku, Vinu, Gotya, Raka, Mithu, Veer) with personality traits, up to 3 active.
- Brain: mood (12), energy, cooldowns, recency penalty, personality-weighted scheduler, user settings.
- Buddies stand on dock/app icons/ground, walk, hop between icons, sleep, dance, selfie, cry, laugh, fall...
- Buddy-to-buddy: wake up, high-five, push, dance together, argue, gift, steal; relationships
  (Best Friends / Friends / Rivals / Jealous / Angry / Playful) that change with interactions; jealousy.
- Touch: tap (head/hands/body/feet differ), repeated taps -> irritated, double tap = dance,
  drag + drop (lands on icon below; near another buddy -> they interact), hold 3 s -> action menu.
- Rocket launcher: backpack -> aim -> fire, recoil/smoke/explosion particles, target dodges / catches /
  runs / falls (soot, roll, get up), revenge rockets, reload, overheat cooldown, continuous mode, Stop button,
  tap another buddy to choose the target.
- 14 gadgets with backpack animation (Anywhere Door, Holo Computer, Jetpack, Invisibility Cloak, Laser Blaster,
  Shrink Ray, Portal Gun, Giant Hammer, Magic Umbrella, Mini Drone, Bubble Gun, Freeze Ray, Super Jump Shoes,
  Teleport Watch) + random gadget surprises. 6 are listed as "Coming soon".
- Dialogue in Marathi / Hindi / English (offline bank), speech bubbles, Android TTS with per-buddy pitch/rate,
  mood-based voice, synthesized sound effects (no asset files).
- Chat: typed or microphone (only when you tap the mic), offline personality or your secure backend (Gemini).
- Room memory: preferred name + last chats, on/off, clear memory, delete chats.
- Control panel: buddies, sizes (5 presets + slider), customise hair/outfit/accessory/voice pitch, gadgets,
  actions, behaviour/prank/animation sliders, quiet mode, battery saver, voice, privacy, about.

## Added in v0.3
- All 20 gadgets: + Mini Flying Car, Clone Machine (2 temporary clones), Hologram Projector (translucent duplicate),
  Magnetic Gloves (metal bits fly to the hand), Time Machine (rings + vanish + reappear elsewhere), Magic Pencil (draws a heart/star/house in the air).
- Icon interactions: hide behind an icon and peek (real occlusion), push an icon (springy slide), pick an icon up and carry it
  (it disappears from the grid while carried), sit on icons/dock, sleep/stand/jump between icons.
- Finger: buddies look at, follow and try to catch your finger (reach arm + "got it!").
- Buddy Store: 4 more buddies unlocked with Buddy Points earned by playing (no real money), more hairstyles/accessories.
- Lip-sync: mouth shapes (closed / slight / A / O / E) from the TTS character stream.
- /unity: Blender generator for rigged 3D buddies (face blendshapes, 5 fingers per hand), Unity rig scripts
  (expressions, visemes, finger poses, two-bone IK, procedural poses) and integration steps. Kotlin already exposes
  `BuddyWorld.stateJson()` + `UnityBridge`.

## Realistic human renderer (v0.4)
- Characters are now drawn with realistic proportions (~6.3 heads), shaded skin, almond eyes with iris/pupil/highlight, brows,
  nose, lips with teeth/tongue, ears, neck + collar, tapered arms/legs with elbows/knees (2-bone IK), five-finger hands,
  hair styles, beard, accessories. See app/.../Human.kt (same maths as the HTML preview).
- Still 2D vector art, not a photo-real 3D model. Photo-real needs 3D assets (see /unity).

## Known limits
- Not compiled/tested by the author (no Android SDK / Blender / Unity in the authoring sandbox): expect to fix a few errors
  on the first build; paste them back and they get fixed.
- "Hey Buddy" always-on wake word is intentionally not included (needs a foreground service + on-device wake-word engine).

## Backend (optional, for online AI)
See backend/index.js. Deploy to Cloud Run with GEMINI_API_KEY as a secret, then paste the URL in
Control panel -> Settings -> AI conversation. The API key never ships in the APK.
Add Firebase App Check / auth before public release.

## Next: Unity as a Library
Replace the Canvas in BuddyLayer with a transparent UnityPlayer view. Kotlin sends platform rectangles
(world.plats) to Unity; Unity returns tap/hold events. Brain/world logic can be ported 1:1 to C#.
