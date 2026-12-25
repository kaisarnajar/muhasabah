# Muhasabah design

Muhasabah means holding yourself to account. The app is opened many times a day for a few seconds, usually right
after a prayer or when money is spent, and once in the evening to look back. It should feel like a quiet, personal
object: calm, unhurried and honest, never a scoreboard.

## The idea: the day's light

The home header is the sky at your location, now. It follows the real prayer times and changes with them, minute by
minute, never in jumps.

| Period | Sky |
|---|---|
| Isha to Fajr | Deep ink, faint stars, a crescent |
| Fajr | Indigo opening into a warm line at the horizon |
| Sunrise to Zuhur | Morning blue, clearing |
| Zuhur | Clear daylight |
| Asr | Warm amber |
| Maghrib | Ember and rose |

A thin arc crosses it from Fajr to Isha. The five prayers sit on the arc at their real times, and the sun (or the
crescent) moves along it. Everything else in the app stays quiet, so this is the one thing that stands out.

Text on the sky is always light. The upper sky is kept dark enough for WCAG AA at every minute of the day, and a unit
test checks this. The brightest colours stay near the horizon, where there is no text.

## The second idea: the arch

Prayers are shown as small arches, like the niches of a mosque wall. The state is told by shape as well as colour:

- **Not prayed:** an empty outline
- **Individual:** half filled, with one figure's mark
- **Jamaat:** filled with light, with a row's mark

The same arch is used on the home screen, the check-in, the week strip and the widget.

## Colour

Light and dark are two designs, not one inverted. Light is warm paper, dark is ink.

| Role | Light | Dark |
|---|---|---|
| Background | `#F7F5F0` | `#090D16` |
| Surface | `#FFFFFF` | `#121829` |
| Sunken | `#EEEAE0` | `#1B2336` |
| Text | `#141B2B` | `#EDEAE2` |
| Quiet text | `#5A6173` | `#A0A8B9` |
| Line | `#E1DCD0` | `#273047` |
| Gold (fills, marks) | `#BF9129` | `#D4A737` |
| Gold (text) | `#7F5C10` | `#E2BC5E` |
| Income, done | `#2C7254` | `#86CBA8` |
| Expense, care | `#A8472F` | `#ECA28C` |
| Info | `#38598A` | `#9DBBE3` |

Gold marks what is yours to act on or has been fulfilled: the main button, the current prayer, a jamaat prayer. It is
never a background for a whole screen. Red isn't used to scold: a missed prayer is an empty arch, not a warning.
Dynamic colour is off, as it would replace this palette.

## Type

Plus Jakarta Sans, with tabular figures for money, timers and times so numbers never jump.

| Style | Size / line | Weight |
|---|---|---|
| Display | 48 / 52 | 600 |
| Large figure | 32 / 38 | 600 |
| Title | 24 / 30 | 700 |
| Heading | 17 / 24 | 700 |
| Body | 15 / 22 | 500 |
| Label | 13 / 18 | 600 |
| Caption | 12 / 16 | 500 |

Arabic uses Scheherazade New at 26 / 52, right to left. It covers every character used in the website's azkaar and has
room for the marks. The website's IndoPak font isn't used because its licence isn't stated. Font licences are in
`docs/licenses`.

## Space and shape

- 4dp grid. Screen margin 20, between groups 32, inside a group 12.
- Three radii: 12 for controls, 20 for panels, 28 for sheets.
- A panel is used only where things belong together or need a tap. Lists sit directly on the background with thin lines.
- Screens differ because their content differs: money leads with one large figure, tasks are a plain list, the
  timetable is a line through the day, recovery is a calendar.

## Motion

- Checking in a prayer: the arch fills with light from below (350 ms) with one light haptic tick.
- Numbers and progress move to their new value instead of jumping.
- The sky moves only as time moves. Stars twinkle very slightly.
- With "Remove animations" on, everything changes at once and the stars are still.

## States

- **Loading:** the shape of the screen in soft blocks, only when nothing is saved yet.
- **Empty:** one sentence on what will be here, and the button to start.
- **Offline:** saved data stays readable, with a small "Offline · updated 10:42" note.
- **Error:** says what happened and offers Retry. Typed text is never lost.

## Words

Plain and kind. Recovery speaks of care and beginning again, never of failure. No streak is ever "lost" or "broken".
Destructive actions name what will be deleted, including what goes with it.

## Accessibility

48dp touch targets, AA contrast in both themes, labels and states for TalkBack, layouts that hold at 200% text, and
never colour alone.
