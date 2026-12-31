# The app compared with the website

"Checked" says how each part was tested:

- **S**: a test presses through the app against the website's own API on a local server and reads the result back
- **U**: unit or UI test
- **E**: looked at on an emulator

| Part | In the app | Checked |
|---|---|---|
| Sign in, session, sign out | Yes. The session is renewed while the app is used | S U E |
| Create an account | **Website only** | |
| Profile: name, email | Yes | S E |
| Today, with alerts behind the bell | Yes, with entries added from here | U E |
| Five prayers: not yet, alone, with jama'at | Yes | S U E |
| Azkaar and own habits: tick, add, delete | Yes | S E |
| Quran memorization | Yes | S E |
| Other good deeds, shortcomings | Yes | S E |
| Past days | Yes: from the week strip, the arrows and the register | E |
| Prayer statistics and history | Yes | U E |
| Morning, evening and sleeping azkaar | Yes, the website's own texts | E |
| Duas: add, edit, delete, search | Yes | S E |
| Islamic events, Hijri date with offset | Yes | U E |
| Tasks: today, flexible, history; add, tick, delete | Yes | S U E |
| Weekend tasks | Yes | S U E |
| Trackers | Yes | S E |
| Transactions: add, edit, delete, filters, search, breakdown | Yes | S U E |
| CSV export | Yes, the same file as the website's | U E |
| Ledger: people, records, paid or pending | Yes | S E |
| One fixed goal on the first page | Yes | U |
| Journal: four kinds, pin, search, filters | Yes | S E |
| Notes, books, documents, with folders | Yes | S E |
| Fitness | Yes | S E |
| Recovery: days, year, logs | Yes | S U E |
| The fixed day with the current moment, and the Hijri months, on the first page | Yes | U |
| Prayer place, method, Asr timing | Yes, from the phone's location or typed in | S E |
| Focus timer and its history | Yes, also with the app closed | U E |

## Only in the app

| Part | Checked |
|---|---|
| Reading offline, with the time of the last update | U E |
| Reminder for each prayer, also after a restart | U E |
| App lock, and hiding the app's content in the recent apps | E |
| Home screen widget | E |

## Different on purpose

- **Statistics for all time** count from the first recorded day. The website counts them over a fixed number of days.
- **A focus session that ended offline** is saved when there is a connection again, with the time it was saved.
- **Adding, changing and deleting need a connection.** What was typed is kept until it is saved.
- **The first time a day, a list or the prayer times are needed, there must have been a connection.** Prayer times are
  kept for a month ahead.
- **Reminders can be up to an hour late** when exact alarms aren't allowed. Settings says so and offers to allow them.
