# Muhasabah design

Muhasabah means holding yourself to account. The app is opened many times a day for a few seconds, usually right
after a prayer or when money is spent, and once in the evening to look back. It should feel like a quiet, personal
object: calm, unhurried and honest, never a scoreboard.

## The idea: the academy's look

The app shares the look of the Darse Quran Academy website: emerald and gold on ivory, serif titles, and a faint pattern
of plus signs. An eight-pointed star is the mark of the app, in its icon and inside the ring of the focus timer.

The five prayers are five plain tiles with their times. The state is told by a sign as well as colour:

- **Not yet:** an empty tile
- **Prayed alone:** soft green, one tick
- **With jama'at:** full emerald, two gold ticks

A tap on a tile shows its three answers. The same two greens return in the statistics, the register and the widget. A
day, a period and a focus session are gold rings that close as they are filled.

Every screen begins with an emerald head that holds its title and what narrows the page. Below it, each part and each
item of a list is a card. The main figure of a page has a gold upper edge.

## Places

Today, Deen, Tasks, Money and More are in a bar at the bottom, as in the academy's app: an icon over a word, the open one
filled, in gold on a soft pill. More lists the other places under small gold capitals. Today has Umar's
words on a card with a gold edge, the goal, the prayers, the fixed day, the Hijri months, today's tasks if there are any,
the weekend, and what was spent. What waits (near Islamic days, overdue regular care) is behind the bell, which has a dot
when there is something.

## Colour

| Role | Light | Dark |
|---|---|---|
| Background | `#F7F4EC` | `#0D1713` |
| Surface (cards, fields, menus) | `#FFFDF8` | `#14221B` |
| Sunken | `#F1EAD8` | `#24382E` |
| Text | `#18251F` | `#EDF3EE` |
| Quiet text | `#59665F` | `#AAB8B0` |
| Line | `#E2DAC6` | `#30463A` |
| Accent: links, ticks, income | `#0A4936` | `#B7D9C8` |
| With jama'at | `#0A4936` | `#11634B` |
| Prayed alone | `#B7D9C8` | `#30463A` |
| Care: delete, what you owe | `#B3261E` | `#FF9D8F` |
| Gold text and icons | `#765508` | `#E2BD58` |
| Pill of the open tab | `#F1EAD8` | `#3A3417` |

The emerald of heads (`#073D2D` to `#0A4936` to `#042A1F`) and the gold of buttons (`#D8AE45`) are the same
in both. A test checks the contrast. A missed prayer is an empty tile, not a warning. Dynamic colour is off, as it would
replace this palette.

## Type

Source Serif 4 for titles and prayer names, Poppins for the rest, and IndoPak Nastaleeq for Arabic, as on the academy
website. The focus clock is in Source Serif, whose figures are all as wide, so it never jumps.

| Style | Size / line | Weight |
|---|---|---|
| Hero (Source Serif 4) | 38 / 43 | 600 |
| Title (Source Serif 4) | 28 / 34 | 600 |
| Section (Source Serif 4) | 21 / 27 | 600 |
| Quote (Source Serif 4) | 17 / 27 | 600 |
| Prayer name (Source Serif 4) | 13 / 20 | 600 |
| Focus clock (Source Serif 4) | 54 / 60 | 600 |
| Large number | 44 / 52 | 600 |
| Figure | 28 / 36 | 600 |
| Heading | 16 / 23 | 600 |
| Amount | 15 / 22 | 600 |
| Body | 15 / 23 | 400 |
| Label | 13 / 19 | 500 |
| Small gold heading, in capitals | 12 / 16 | 600 |
| Caption | 12 / 16 | 500 |
| Arabic | 27 / 58 | 400 |

The files come from the website's own fonts. In the IndoPak file the brackets, the hyphen and the Arabic digits are blank,
so they are taken out and Android's own font draws them. Its licence isn't stated by its makers (QuranWBW); the others are
under the SIL Open Font License, in `docs/licenses`.

## Space and shape

- 4dp grid. Screen margin 20, between cards 16, inside a card 16 to 18.
- Buttons and chips are round, fields have a radius of 12, cards 16, the head of a screen 26, sheets 28.

## Motion

- Checking in a prayer: the tile fills (300 ms) with one light haptic tick.
- The ring of the focus timer closes as the session passes.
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
