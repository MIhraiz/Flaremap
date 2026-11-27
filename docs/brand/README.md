# Flaremap brand masters

The Flaremap logo is the Lens: a magnifier with the severity star in its glass. It stands for the app's core job, which is finding what sets a flare off.

This folder holds the master artwork and the usage rules. Nothing here ships in the app. Where each file goes in the project, and under which name, is decided in `docs/plans/2026-11-26-brand.md`; that plan wins over anything below about destinations or file names.

## Files

| Path | What it is |
|---|---|
| `svg/` | Vector masters, the source of truth. `mark`, `horizontal`, `stacked` and `wordmark`, each in five colourways: default (light surface), `-dark`, `-on-brand`, `-mono-black`, `-mono-white`. Plus the app icon masters `app-icon-light.svg`, `app-icon-brand.svg` and `app-icon-dark.svg`, and `app-icon.svg`, a copy of the current default (light). |
| `play-store/icon-512.png` | Store listing icon, 512 x 512, light version. |
| `desktop/flaremap-1024.png` | Plated app icon, 1024 x 1024, light version, for deriving desktop icon sizes. |

The wordmark is outlines, not text, so no font file is needed to display it.

## Usage rules

### Construction

The mark is drawn on a 96 unit grid.

| Part | Geometry |
|---|---|
| Ring | Centre (40, 40), radius 28, stroke 9 |
| Handle | From (63, 63) to (85, 85), stroke 11, round caps |
| Star | Centre (40, 40), 8 points, outer radius 15, inner ratio 0.6, corners softened by a 2 unit stroke |

The wordmark is "Flaremap" in Bricolage Grotesque 700, converted to outlines. "Flare" and "map" take different colours so the compound reads as two words.

### Colour

| Context | Lens | Star | "Flare" | "map" |
|---|---|---|---|---|
| Light surface | `#2C6B66` | `#CB683C` | `#1D1B16` | `#2C6B66` |
| Dark surface | `#7ED3C9` | `#EE9E63` | `#E9E3D7` | `#7ED3C9` |
| On primary teal | `#F8F5EE` | `#F0C685` | `#F8F5EE` | `#F8F5EE` |
| One colour | Any single colour for all four parts | | | |

Contrast against the background: lens 5.67:1 on light, 10.66:1 on dark, 5.67:1 on teal; star 3.45:1 on light, 8.59:1 on dark, 3.86:1 on teal. These figures are the pack author's. The brand plan (section 4, item 3) restricts where the full-colour logo may sit in the app.

### Lockups

| Lockup | Use it for |
|---|---|
| Mark | App icon, small spaces, anywhere the name is already shown |
| Horizontal | Top of onboarding, about screen, repository README, store graphics |
| Stacked | Splash-style layouts and square spaces |
| Wordmark | Where the mark is already present nearby |

Which screens show a logo is decided in those features' own plans, not here.

### Clear space and minimum size

- Keep clear space of at least one quarter of the mark's height on every side of any lockup.
- Minimum sizes: mark 16dp, horizontal lockup 20dp tall, stacked lockup 48dp tall.
- The mark is not mirrored in right-to-left layouts. A logo is not a directional icon.

### App icon

- The app icon is the light version on Android, iOS and desktop: a teal lens `#2C6B66` with a `#CB683C` star on paper `#F8F5EE` (owner, 2026-11-27). The brand (teal background) and dark versions are kept only as SVG masters; see "App icon variants".
- Android adaptive icon: 108dp layers. The mark's enclosing circle has a 29dp radius, inside the 33dp safe-zone radius.
- Android splash: 288dp canvas with the mark inside the 192dp circle.

### App icon variants

The pack has the app icon in three versions. The app uses `light`. Only the SVG masters of the other two are kept here (`svg/app-icon-brand.svg`, `svg/app-icon-dark.svg`).

| Variant | Background | Lens | Star |
|---|---|---|---|
| `light` (in use) | `#F8F5EE` | `#2C6B66` | `#CB683C` |
| `brand` | `#2C6B66` | `#F8F5EE` | `#F0C685` |
| `dark` | `#14130F` | `#7ED3C9` | `#EE9E63` |

The iOS dark and tinted appearances (`AppIcon-dark.png`, `AppIcon-tinted.png`) are the same for every variant: the dark one has a transparent background and the system supplies the dark plate; the tinted one is greyscale on black.

### Do not

- Recolour the logo outside the colour table.
- Rotate, flip, stretch or outline the mark, or change the star's shape.
- Set the wordmark in live text or another typeface.
- Place the full-colour logo on a busy image; use a one-colour version on a plain area.

## Not yet verified

- No Arabic wordmark exists yet.
- The icon files derived from these masters (Android, iOS, desktop) have not been opened in their platform tools; each is listed in `docs/UNVERIFIED.md` when it is added.
