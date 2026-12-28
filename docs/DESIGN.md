# Muhasabah design

Muhasabah means holding yourself to account. The app is opened many times a day for a few seconds, usually right
after a prayer or when money is spent, and once in the evening to look back. It should feel like a quiet, personal
object: calm, unhurried and honest, never a scoreboard.

## The idea: a garden

What you work towards is a tree. The first page leads with one goal, and its tree has as many green leaves as the goal has
progress, with a blossom here and there. The website draws the same tree from the same seed. It also grows during a focus
session, and stands at sign-in and on the lock screen. In a list a goal is a sprout with up to six leaves, and a day is
one with a leaf for each prayer.

The five prayers are five plain tiles with their times. The state is told by a sign as well as colour:

- **Not yet:** an empty tile
- **Prayed alone:** soft green, one tick
- **With jama'at:** full green, two ticks

A tap on a tile shows its three answers. The same two greens return in the statistics, the register and the widget.

The first page, the focus timer and sign-in begin in a deep green. Every other page begins with its title on the plain
background, with a twig in the corner where nothing else is. Lists are rows with thin lines; only Today groups them on
white sheets.

## Places

Today, Deen, Tasks, Money and More are words in a dark strip at the bottom. Today has the goal, the prayers, what is
next, today's tasks if there are any, the weekend, what was spent and the other goals. What waits (near Islamic days, overdue regular care) is
behind the bell, which has a dot when there is something.

## Colour

Light is a garden by day, dark is the same garden by night. The tree has the same colours in both.

| Role | Light | Dark |
|---|---|---|
| Background | `#EEF6EA` | `#0B1F17` |
| Surface (fields, menus, sheets of Today) | `#FFFFFF` | `#132C21` |
| Sunken | `#DCEBD5` | `#1B3A2C` |
| Text | `#12372A` | `#EAF5E4` |
| Quiet text | `#47685A` | `#A6C3AE` |
| Line | `#CFE0CA` | `#20402F` |
| Accent: buttons, links, done, jama'at, income | `#237045` | `#97DD8B` |
| Soft: prayed alone | `#BFE0B5` | `#2F6141` |
| Care: delete, what you owe | `#B3261E` | `#FF9D8F` |
| Deep: first page, focus, sign-in | `#12372A` | `#0F2E22` |
| Lime: buttons on the deep green | `#B5EC8D` | `#B5EC8D` |

A test checks the contrast. A missed prayer is an empty tile, not a warning. Dynamic colour is off, as it would replace
this palette.

## Type

Young Serif for titles and prayer names, and Figtree for the rest, as on the website. Amounts are always in Figtree, with
figures that are all as wide, so they line up and a countdown never jumps.

| Style | Size / line | Weight |
|---|---|---|
| Display (Young Serif) | 42 / 50 | 400 |
| Hero (Young Serif) | 35 / 42 | 400 |
| Title (Young Serif) | 27 / 34 | 400 |
| Section (Young Serif) | 20 / 27 | 400 |
| Prayer name (Young Serif) | 13 / 20 | 400 |
| Large number | 48 / 56 | 700 |
| Figure | 32 / 40 | 700 |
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
- Lists sit directly on the background with thin lines, the sheets of Today have a radius of 20.

## Motion

- Checking in a prayer: the tile fills (300 ms) with one light haptic tick.
- The tree gains or loses its leaves while the progress is being set.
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
