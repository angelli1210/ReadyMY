# Design assets

Everything visual in ReadyMY starts in this folder. The app uses copies of these files in `app/src/main/res`.

## How the look changed

| Date (2026) | Stage | What changed |
|---|---|---|
| 19–20 Oct | Sticker | First build: soft "sticker" cards, rounded tiles, a clay-style mascot. |
| 26–27 Oct | Pixel game | The mascot and icons were redrawn as pixel sprites, and every screen moved to a pixel-game style: HUD strip, XP and streak counters, pixel hearts on answers. Style tests are in `mockups/`. |
| 10 Nov | Motion | Kenyalang blinks and the five disaster icons loop short pixel animations. |
| Late Nov | Game kit on white | For the database screens (log in, practice, admin) the reading areas went back to plain white, and only tappable or scored parts kept the pixel chrome. |

## Folders

| Folder | What is inside |
|---|---|
| [`buddy/`](buddy) | Kenyalang, the hornbill mascot. The root holds the clay-style originals (four growth stages, three poses, five pieces of gear). [`buddy/pixel/`](buddy/pixel) holds the 12 pixel sprites the app uses, and [`buddy/transparent/`](buddy/transparent) the cut-out clay versions. |
| [`anim-assets/`](anim-assets) | Frame-by-frame animations: the blink (`blink/`) and the disaster icon loops (`icons/`). [`anim-assets/src/`](anim-assets/src) has the Python scripts that build the frames and check them pixel by pixel, so only the eye or the moving part changes between frames. |
| [`icons/`](icons) | The five disaster icons: flood, haze, landslide, fire, earthquake. |
| [`items/`](items) | Pixel art for the go-bag and the things that go in it (water, torch, first aid, power bank and others). |
| [`levelup-assets/`](levelup-assets) | The confetti popper and growth arrow for the level-up moment. |
| [`brand/`](brand) | The Kuala Lumpur skyline backgrounds (morning, noon, evening) and the pixel app icon. |
| [`nearby/`](nearby) | Icons for the sheet that tells a student where to get a missing go-bag item (pharmacy, hardware shop, supermarket and others). |
| [`mockups/`](mockups) | Interactive HTML style tests. Open them in a browser. |

## The mockups

| File | What it tests |
|---|---|
| [`home-pixel-compare.html`](mockups/home-pixel-compare.html) | Home in the first sticker style next to Home with pixel accents. |
| [`home-rpg.html`](mockups/home-rpg.html), [`home-indie.html`](mockups/home-indie.html) | Two pixel directions for Home: a retro RPG skin with the hornbill in a dialogue box, and a softer indie touch. |
| [`heading-fonts.html`](mockups/heading-fonts.html), [`body-fonts.html`](mockups/body-fonts.html) | Font candidates for titles and for body text. |
| [`thumb-style.html`](mockups/thumb-style.html) | The whole app redrawn in the style of the pixel app icon. |
| [`start-flow.html`](mockups/start-flow.html) | First launch: the splash screen flowing into the welcome screen. |
| [`quiz-anim.html`](mockups/quiz-anim.html), [`quiz-heart.html`](mockups/quiz-heart.html) | Feedback for right and wrong answers, and three options for the heart on the picked answer. |
| [`mistakes-flow.html`](mockups/mistakes-flow.html) | What happens after a wrong answer: the round that makes you fix it. |

The same mockups can be opened online from the [design case study](https://angelli1210.github.io/ReadyMY/).

## Design rules the app follows

1. **Pixel font for what you tap or score, plain font for what you read or type.** Jersey 10 sizes are whole multiples of its pixel grid, never faux-bold.
2. **One panel style.** A one-pixel navy border, a stepped corner and a hard drop edge for cards, fields and dialogs. No rounded corners, no blur shadows.
3. **Colour has one meaning each.** Orange `#E05A00` is the main action, yellow `#FFD21F` is "you are here", sky `#1E7BF2` is game space, navy `#0B2A6B` is ink, green `#1F7A4D` and red `#D64545` are right and wrong.
4. **Pixel art scales by whole numbers** with nearest-neighbour sampling, so edges stay sharp.

Kenyalang's artwork was made with AI image generation. The scripts in `anim-assets/src` build and check the animation frames.
