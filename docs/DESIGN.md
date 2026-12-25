# Muhasabah design

Muhasabah means holding yourself to account. The app is opened many times a day for a few seconds, usually right
after a prayer or when money is spent, and once in the evening to look back. It should feel like a quiet, personal
object: calm, unhurried and honest, never a scoreboard.

## The idea: windows

The five prayers are five windows in a warm wall. Each looks out on its own sky: the pink dawn of Fajr, the clear blue of
Zuhur, the amber of Asr, the ember of Maghrib, and the crescent and stars of Isha. The state is told by shape as well as
colour:

- **Not yet:** the window is behind its lattice shutter
- **Prayed alone:** the shutter is up and the sky is seen
- **With jama'at:** the window also has a gold frame

A tap on a window shows its three answers. The same windows are used on Today, in Deen, in the timetable and on the
widget, and the website draws them too. The sky colours return in the statistics, as each prayer's own bar and marks.

A whole day is one small arch that fills with light, one part for each prayer.

Every screen begins with a piece of the same wall, which holds the title and what narrows the page. Below it the page is
plain: headings, and rows with thin lines. There are no cards.

## Places

Today, Deen, Tasks, Money and More are words in a dark strip at the bottom. Today stays short: the windows, what is next,
today's tasks if there are any, the top goal and what was spent. What waits (near Islamic days, overdue regular care) is
behind the bell, which has a dot when there is something.

## Colour

Light and dark are two designs, not one inverted. Light is a terracotta wall over warm paper, dark is a plum wall over
night.

| Role | Light | Dark |
|---|---|---|
| Background | `#FBF4F0` | `#1C1220` |
| Surface (fields, menus) | `#FFFFFF` | `#261829` |
| Sunken | `#F6E9E3` | `#352239` |
| Text | `#3A1C22` | `#FBEAE4` |
| Quiet text | `#7A585F` | `#C3A3AD` |
| Line | `#ECD9D1` | `#3A2636` |
| Accent: buttons, links, done, income | `#0E6B6B` | `#6FD0C6` |
| Care: delete, what you owe | `#B3261E` | `#FF9D8F` |
| Wall, top to foot | `#EEB49C` to `#DF9A80` | `#5A2F45` to `#3C1F30` |
| Window frame, shutter, lattice | `#F3C2AD` `#C47C63` `#E6A58C` | `#6B3D55` `#2A1524` `#553046` |
| Gold: jama'at, light | `#FFD98A` | `#FFD98A` |

On the wall only the text colour is used for words, as the others would be hard to read. A test checks the contrast.
A missed prayer is a closed shutter, not a warning. Dynamic colour is off, as it would replace this palette.

## Type

Marcellus, a letter with the feel of carved stone, for titles and prayer names, and Hanken Grotesk for the rest, as on the
website. Numbers are always in Hanken: its figures are all as wide, so amounts line up and a countdown never jumps, while
the zero of Marcellus looks like the letter O.

| Style | Size / line | Weight |
|---|---|---|
| Display (Marcellus) | 52 / 58 | 400 |
| Title (Marcellus) | 30 / 36 | 400 |
| Section (Marcellus) | 22 / 28 | 400 |
| Window name (Marcellus) | 16 / 20 | 400 |
| Large number | 50 / 58 | 400 |
| Figure | 32 / 40 | 400 |
| Heading, amount | 16 / 23 | 700 |
| Body | 15 / 22 | 500 |
| Label | 13 / 18 | 600 |
| Caption | 12 / 16 | 500 |

Arabic uses Scheherazade New at 26 / 52, right to left. It covers every character used in the website's azkaar and has
room for the marks. The website's IndoPak font isn't used because its licence isn't stated. Font licences are in
`docs/licenses`.

## Space and shape

- 4dp grid. Screen margin 20, between groups 32, inside a group 12.
- Buttons and chips are round, fields have a radius of 14, sheets 28.
- Lists sit directly on the background with thin lines.

## Motion

- Checking in a prayer: the shutter slides up (450 ms) with one light haptic tick.
- Numbers and progress move to their new value instead of jumping.
- With "Remove animations" on, everything changes at once.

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
