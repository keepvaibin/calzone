# Calzone — Android Calendar App

**Calzone** is a Samsung One UI–inspired calendar app for Android, built with Jetpack Compose, Room, Hilt, and Material3. It targets Android 16 (SDK 36) and features full Samsung Fold/Flip adaptive layouts.

---

## Features

### Calendar Views
- **Month** — full grid with event dots, RRULE-expanded recurring events, today highlight with bounce animation
- **Week** — zoomable timeline with now-line and event blocks
- **Day** — scrollable hourly timeline, per-day navigation
- **Agenda / Schedule** — Samsung One UI–style list view with time-left column, accent bar, sticky date headers, auto-scroll to today
- **Year** — compact 12-month mini grid, tap to jump to month

### View Navigation
- Swipe left/right on Month/Week/Day pagers to navigate
- M / W / D pills sit between the date header and weekday row for fast view switching
- Tap today badge to jump to today with a quick bubble animation

### Events
- Create events via "Add on [date]" floating pill or double-tap on a day
- Tap a day to open a **Day Preview Sheet** (list or timeline toggle):
  - Timeline view auto-scrolls to the first event of the day
  - All-day events shown in a top strip
  - Now-line in red
- Events support recurrence rules (RRULE), exceptions (EXDATE), locations, colour, icons, and timezone locking
- Nearby Share can send a single event or a recurring series via Android's system share sheet, and incoming shares open a review sheet where title and reminder can be changed before import
- Emoji sticker picker on event cards

### Themes
Settings → **APPEARANCE** → Theme selector:
| Option | Description |
|--------|-------------|
| **Light** | White/grey background, dark text, deep blue accent |
| **Dark** | iOS-style dark grey surfaces (`#1C1C1E`), Samsung blue accent |
| **OLED Black** | True black (`#000000`) for AMOLED screens — default |

All calendar composables react immediately to theme changes with no restart required.
Dashboard, agenda, settings, branch manager, and import flows all switch theme in-place without a transition flash.

### Batch Calendar Import
Settings → **BATCH IMPORT** → Import calendar file

Supports iCalendar (`.ics` / `.ical` / RFC 5545) files exported from:
- Google Calendar (Settings → Export)
- Apple Calendar (File → Export)
- Outlook
- Proton Calendar, Fastmail, Nextcloud, and any RFC 5545-compliant source

**Parser handles:**
- `DTSTART` / `DTEND` with DATE, DATE-TIME (UTC `Z`, local, and `TZID=` param)
- `RRULE` recurrence rules preserved as-is
- `EXDATE` exception dates
- `SUMMARY`, `DESCRIPTION`, `LOCATION`, `UID`
- Line folding (RFC 5545 §3.1)
- All-day events (`VALUE=DATE`)

**Import flow:** Pick file → Preview (event count + any warnings) → Confirm → Progress → Done

### Developer Tools (`</>` icon)
Inject structured JSON payloads directly into the database. See [JSON Payload Reference](#calzone-json-payload--complete-reference) below.

### Samsung Fold/Flip support
- Z Fold horizontal flex: calendar on left, event detail on right
- Z Fold book mode: full calendar on left pane
- Z Flip flex mode: compact calendar on upper panel, controls on lower panel
- Cover screen calendar mode

### Other
- Side drawer with view shortcuts, timezone lock, advanced settings, Schedule Branches, Nearby Share, search, recycle bin, and developer tools
- Recycle Bin for soft-deleted events
- Schedule Branches for alternate timeline scenarios
- S Pen canvas overlay annotations
- Weather integration (requires location permission)
- Auto-tag rules
- Search across all events

---

## Build

```bash
./gradlew assembleDebug
```

Windows:

```powershell
.\gradlew.bat assembleDebug
```

Release APK:

```bash
./gradlew assembleRelease
```

Windows:

```powershell
.\gradlew.bat assembleRelease
```

Artifacts:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk`
- If release signing is not configured, Gradle may emit `app-release-unsigned.apk` instead

### GitHub Release flow
1. Build the APK with `assembleRelease`.
2. Push the commit you want to ship, and optionally create a version tag such as `v1.0.0`.
3. Open GitHub → **Releases** → **Draft a new release**.
4. Pick the tag, write release notes, and upload the APK from `app/build/outputs/apk/...` as a binary asset.
5. Publish the release.

- **Min SDK:** 36 (Android 16)  
- **Target SDK:** 36  
- **Kotlin:** 2.2.10  
- **Compose BOM:** 2026.02.01  
- **Room:** 2.7.1 (schema v3, `fallbackToDestructiveMigration`)  
- **Hilt:** 2.59.2

---

# Calzone JSON Payload — Complete Reference

The **Calzone JSON Payload** is the universal input format accepted by the
Developer Tools sheet (`</>` in the top bar).  Paste any valid payload and tap
**Inject** to create or overwrite an event in the local Room database, schedule
all alerts, and refresh every calendar view immediately.

This JSON format is only for the in-app Developer Tools injector. Batch import uses RFC 5545 iCalendar files (`.ics`, `.ical`), and event-to-event sharing uses Calzone's plain-text share payload through Android's system share sheet.

---

## Table of Contents

1. [Top-level structure](#1-top-level-structure)
2. [payload_id](#2-payload_id)
3. [metadata block](#3-metadata-block)
4. [event block](#4-event-block)
   - [event.location](#41-eventlocation)
   - [event.visuals](#42-eventvisuals)
5. [schedule block](#5-schedule-block)
6. [recurrence block](#6-recurrence-block)
   - [RRULE quick reference](#61-rrule-quick-reference)
7. [alerts array](#7-alerts-array)
   - [offset_unit values](#71-offset_unit-values)
   - [alert_style values](#72-alert_style-values)
   - [background_override values](#73-background_override-values)
8. [Complete field table](#8-complete-field-table)
9. [Sample payloads](#9-sample-payloads)
   - [9.1 Minimal single event](#91-minimal-single-event)
   - [9.2 All-day event](#92-all-day-event)
   - [9.3 Weekly recurring meeting](#93-weekly-recurring-meeting)
   - [9.4 Recurring with exceptions](#94-recurring-with-exceptions)
   - [9.5 Full-featured event](#95-full-featured-event)
   - [9.6 Multiple alerts with custom vibration](#96-multiple-alerts-with-custom-vibration)
   - [9.7 Full-screen Samsung alarm](#97-full-screen-samsung-alarm)
   - [9.8 Annual birthday reminder](#98-annual-birthday-reminder)
   - [9.9 Multi-day conference (all-day range)](#99-multi-day-conference-all-day-range)
   - [9.10 God-mode payload (every field populated)](#910-god-mode-payload-every-field-populated)
10. [Injection behaviour](#10-injection-behaviour)
11. [Error reference](#11-error-reference)

---

## 1. Top-level structure

```json
{
  "payload_id": "<string>",
  "metadata":   { ... },          // optional
  "event":      { ... },          // required
  "schedule":   { ... },          // required
  "recurrence": { ... },          // optional — defaults shown below
  "alerts":     [ ... ]           // optional — empty list = no alarms
}
```

| Key | Type | Required | Notes |
|---|---|---|---|
| `payload_id` | string | **yes** | Unique event identifier |
| `metadata` | object | no | Calendar routing, timezone locking |
| `event` | object | **yes** | Title, description, location, visuals |
| `schedule` | object | **yes** | Start/end times, timezone, all-day flag |
| `recurrence` | object | no | RRULE recurrence rule + exception dates |
| `alerts` | array | no | One or more alarm definitions |

---

## 2. payload_id

```json
"payload_id": "event_standup_2026_04_21"
```

- **Primary key** — injecting a payload with an existing `payload_id` **overwrites**
  the stored event and all its alerts.  This is intentional; it lets you re-inject
  to update an event without creating duplicates.
- Can be any non-empty string.  Recommended formats:
  - UUID: `"a1b2c3d4-e5f6-7890-abcd-ef1234567890"`
  - Slug: `"weekly_standup_mon"` (good for recurring templates)
  - Prefixed timestamp: `"ev_20260421_1400"`
- Must be **unique across all events** if you want to create a new event rather
  than update an existing one.

---

## 3. metadata block

Controls where the event is stored and whether its timezone is pinned.

```json
"metadata": {
  "target_calendar": "primary",
  "lock_time_zone":  false
}
```

| Field | Type | Default | Description |
|---|---|---|---|
| `target_calendar` | string | `"primary"` | Calendar ID to store the event in. `"primary"` = the app's default local calendar.  Any string matching a `CalendarSourceEntity.calendarId` routes to that source. |
| `lock_time_zone` | boolean | `false` | When `true`, the event's displayed time does **not** convert to the device's local timezone.  Useful for events in a remote city that you always want shown in that city's time. |

---

## 4. event block

The human-readable content of the event.

```json
"event": {
  "title":       "Weekly Standup",
  "description": "Sprint sync — 15 min, no exceptions.",
  "location": { ... },
  "visuals":  { ... }
}
```

| Field | Type | Required | Description |
|---|---|---|---|
| `title` | string | **yes** | Event title displayed on calendar cells and in list views. |
| `description` | string | no (default `""`) | Rich freeform notes.  Supports newlines (`\n`). |
| `location` | object | no | See §4.1 |
| `visuals` | object | no | See §4.2 |

### 4.1 event.location

```json
"location": {
  "name":                "Server Room B3",
  "hide_place_name_in_ui": false
}
```

| Field | Type | Default | Description |
|---|---|---|---|
| `name` | string | `""` | Display name shown on the event card and in detail views. |
| `hide_place_name_in_ui` | boolean | `false` | When `true`, the location label is hidden on calendar cells (still stored and searchable). |

### 4.2 event.visuals

Controls colour, icon, sticker, and the S Pen overlay.

```json
"visuals": {
  "ui_color_hex":      "#6CB4F5",
  "icon_tag":          "ic_work",
  "sticker_id":        "",
  "canvas_overlay_svg": ""
}
```

| Field | Type | Default | Description |
|---|---|---|---|
| `ui_color_hex` | string | `"#4285F4"` | Hex colour (6 or 8 digits, `#` prefix).  Paints the event chip, the left colour strip in list views, and the dot on the month grid.  Any valid CSS colour hex works. |
| `icon_tag` | string | `""` | Drawable resource ID name or semantic tag (e.g. `"ic_work"`, `"ic_gym"`, `"ic_birthday"`).  Empty = no icon overlay. |
| `sticker_id` | string | `""` | Unicode emoji or drawable name placed as a sticker on the calendar cell (e.g. `"🎂"`, `"ic_flag_red"`). |
| `canvas_overlay_svg` | string | `""` | Raw SVG markup for an S Pen drawing layer rendered on top of the cell.  Leave empty unless you're exporting/importing S Pen annotations. |

**Suggested colour palette:**

| Colour | Hex | Use |
|---|---|---|
| Calzone Blue | `#6CB4F5` | Default / work |
| Calzone Red | `#E74C3C` | Urgent / deadline |
| Green | `#4CAF50` | Health / gym |
| Purple | `#9C27B0` | Personal |
| Orange | `#FF9800` | Travel |
| Teal | `#009688` | Study |
| Pink | `#E91E63` | Social |
| Amber | `#FFC107` | Reminder |

---

## 5. schedule block

Defines when the event occurs.

```json
"schedule": {
  "timezone":  "America/Los_Angeles",
  "start_time": "2026-04-21T14:00:00-07:00",
  "end_time":   "2026-04-21T14:30:00-07:00",
  "is_all_day": false
}
```

| Field | Type | Required | Description |
|---|---|---|---|
| `timezone` | string | **yes** | IANA timezone ID.  Examples: `"UTC"`, `"America/New_York"`, `"Europe/London"`, `"Asia/Tokyo"`, `"Australia/Sydney"`.  Used to localise recurrence expansion and display. |
| `start_time` | string | **yes** | ISO 8601 datetime with timezone offset, e.g. `"2026-04-21T09:00:00+05:30"`.  For all-day events this still must be a valid ISO string — the time component is ignored. |
| `end_time` | string | **yes** | Must be strictly after `start_time`.  Calzone does not validate; a malformed range will store but display incorrectly. |
| `is_all_day` | boolean | no (default `false`) | `true` renders the event in the all-day banner at the top of day/week views.  The time components of `start_time` / `end_time` are hidden but still stored. |

**Multi-day all-day events:**  set `is_all_day: true` and make `end_time` the
**start of the day after the last day**, e.g. a 3-day conference from Apr 21–23:

```json
"start_time": "2026-04-21T00:00:00-07:00",
"end_time":   "2026-04-24T00:00:00-07:00"
```

---

## 6. recurrence block

```json
"recurrence": {
  "is_recurring":   true,
  "rrule_string":   "FREQ=WEEKLY;BYDAY=MO,WE,FR;COUNT=20",
  "exceptions_dates": ["2026-05-01", "2026-05-25"]
}
```

| Field | Type | Default | Description |
|---|---|---|---|
| `is_recurring` | boolean | `false` | Master switch.  Must be `true` for `rrule_string` to be applied. |
| `rrule_string` | string | `""` | Standard iCalendar RRULE value (everything **after** `RRULE:`).  See §6.1. |
| `exceptions_dates` | array of strings | `[]` | ISO date strings (`"YYYY-MM-DD"`) to skip within the recurrence series.  Useful for holidays or one-off cancellations. |

### 6.1 RRULE quick reference

Only the value part goes in `rrule_string` — **no `RRULE:` prefix**.

| Pattern | rrule_string |
|---|---|
| Daily | `FREQ=DAILY` |
| Every weekday | `FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR` |
| Every Monday | `FREQ=WEEKLY;BYDAY=MO` |
| Every Mon & Wed | `FREQ=WEEKLY;BYDAY=MO,WE` |
| Bi-weekly | `FREQ=WEEKLY;INTERVAL=2;BYDAY=MO` |
| Monthly on the 1st | `FREQ=MONTHLY;BYMONTHDAY=1` |
| Last Friday of month | `FREQ=MONTHLY;BYDAY=-1FR` |
| Yearly (birthday) | `FREQ=YEARLY` |
| 10 occurrences then stop | `FREQ=DAILY;COUNT=10` |
| Until a date | `FREQ=WEEKLY;UNTIL=20261231T000000Z` |
| Every 3 months | `FREQ=MONTHLY;INTERVAL=3` |
| Every 2 years | `FREQ=YEARLY;INTERVAL=2` |

**BYDAY shortcodes:** `MO` Mon · `TU` Tue · `WE` Wed · `TH` Thu · `FR` Fri · `SA` Sat · `SU` Sun

---

## 7. alerts array

An ordered list of alarms to fire before (or at) the event.  Each object in the
array creates one independent `AlertEntity` row.

```json
"alerts": [
  {
    "offset_unit":          "minutes",
    "offset_value":         15,
    "alert_style":          "heads_up_notification",
    "background_override":  "blur_dark",
    "message":              "Standup in 15 minutes",
    "vibrate_pattern":      [0, 500, 250, 500],
    "bypass_dnd":           false
  }
]
```

| Field | Type | Default | Description |
|---|---|---|---|
| `offset_unit` | string | `"minutes"` | Unit of `offset_value`.  See §7.1. |
| `offset_value` | integer | `0` | How far before the event start time the alert fires.  `0` = fire exactly at start.  Negative values fire **after** start. |
| `alert_style` | string | `"heads_up_notification"` | Visual style.  See §7.2. |
| `background_override` | string | `"blur_dark"` | Full-screen alarm background.  See §7.3.  Ignored for `heads_up_notification`. |
| `message` | string | `""` | Notification body text / alarm label.  Falls back to event title if empty. |
| `vibrate_pattern` | array of integers | `null` | Millisecond vibration pattern in Android `VibrationEffect` format: `[delay, on, off, on, ...]`.  `null` = device default. |
| `bypass_dnd` | boolean | `false` | When `true`, the alarm fires even if the device is in Do Not Disturb mode (requires `ACCESS_NOTIFICATION_POLICY` permission). |

### 7.1 offset_unit values

| Value | Meaning |
|---|---|
| `"minutes"` | Minutes before event start |
| `"hours"` | Hours before event start |
| `"days"` | Days before event start |
| `"weeks"` | Weeks before event start |

### 7.2 alert_style values

| Value | Behaviour |
|---|---|
| `"heads_up_notification"` | Standard Android heads-up notification (default).  Appears as a banner at the top of the screen.  Dismissable. |
| `"full_screen_samsung_alarm"` | Launches a full-screen alarm activity (Samsung One UI style).  Used for high-priority wake-up alarms.  Requires the app to be in the foreground or to have `USE_FULL_SCREEN_INTENT` permission. |

### 7.3 background_override values

Applies only when `alert_style` is `"full_screen_samsung_alarm"`.

| Value | Effect |
|---|---|
| `"blur_dark"` | Blurred dark overlay behind alarm text (default) |
| `"solid_black"` | Pure AMOLED black background |
| `"gradient_accent"` | Gradient from `CAL_ACCENT` blue to black |

---

## 8. Complete field table

All fields, types, defaults, and constraints in one place.

| JSON path | Type | Default | Nullable | Notes |
|---|---|---|---|---|
| `payload_id` | string | — | no | Primary key; duplicate = overwrite |
| `metadata.target_calendar` | string | `"primary"` | no | |
| `metadata.lock_time_zone` | boolean | `false` | no | |
| `event.title` | string | — | no | Required |
| `event.description` | string | `""` | no | Newlines OK |
| `event.location.name` | string | `""` | no | |
| `event.location.hide_place_name_in_ui` | boolean | `false` | no | |
| `event.visuals.ui_color_hex` | string | `"#4285F4"` | no | Any 6/8-digit hex |
| `event.visuals.icon_tag` | string | `""` | no | |
| `event.visuals.sticker_id` | string | `""` | no | Emoji or drawable name |
| `event.visuals.canvas_overlay_svg` | string | `""` | no | Raw SVG |
| `schedule.timezone` | string | — | no | IANA tz ID |
| `schedule.start_time` | string | — | no | ISO 8601 + offset |
| `schedule.end_time` | string | — | no | ISO 8601 + offset |
| `schedule.is_all_day` | boolean | `false` | no | |
| `recurrence.is_recurring` | boolean | `false` | no | |
| `recurrence.rrule_string` | string | `""` | no | iCal RRULE value only |
| `recurrence.exceptions_dates` | string[] | `[]` | no | `"YYYY-MM-DD"` strings |
| `alerts[].offset_unit` | string | `"minutes"` | no | |
| `alerts[].offset_value` | integer | `0` | no | 0 = at event start |
| `alerts[].alert_style` | string | `"heads_up_notification"` | no | |
| `alerts[].background_override` | string | `"blur_dark"` | no | |
| `alerts[].message` | string | `""` | no | |
| `alerts[].vibrate_pattern` | integer[] | `null` | yes | Android VibrationEffect pattern |
| `alerts[].bypass_dnd` | boolean | `false` | no | |

---

## 9. Sample payloads

### 9.1 Minimal single event

The absolute minimum required fields.

```json
{
  "payload_id": "ev_minimal_001",
  "event": {
    "title": "Coffee with Alex"
  },
  "schedule": {
    "timezone":   "America/Los_Angeles",
    "start_time": "2026-04-22T10:00:00-07:00",
    "end_time":   "2026-04-22T10:30:00-07:00"
  }
}
```

---

### 9.2 All-day event

```json
{
  "payload_id": "ev_allday_holiday",
  "event": {
    "title": "Earth Day",
    "visuals": {
      "ui_color_hex": "#4CAF50",
      "icon_tag":     "ic_leaf"
    }
  },
  "schedule": {
    "timezone":   "UTC",
    "start_time": "2026-04-22T00:00:00Z",
    "end_time":   "2026-04-23T00:00:00Z",
    "is_all_day": true
  }
}
```

---

### 9.3 Weekly recurring meeting

Fires every Monday and Wednesday for 30 occurrences.

```json
{
  "payload_id": "ev_standup_series",
  "event": {
    "title":       "Morning Standup",
    "description": "Sprint sync — 15 min.",
    "visuals": {
      "ui_color_hex": "#6CB4F5"
    }
  },
  "schedule": {
    "timezone":   "America/New_York",
    "start_time": "2026-04-20T09:00:00-04:00",
    "end_time":   "2026-04-20T09:15:00-04:00"
  },
  "recurrence": {
    "is_recurring": true,
    "rrule_string": "FREQ=WEEKLY;BYDAY=MO,WE;COUNT=30"
  }
}
```

---

### 9.4 Recurring with exceptions

Weekly gym session, skipping public holidays.

```json
{
  "payload_id": "ev_gym_weekly",
  "event": {
    "title": "Gym — Legs Day",
    "visuals": {
      "ui_color_hex": "#4CAF50",
      "icon_tag":     "ic_fitness_center"
    }
  },
  "schedule": {
    "timezone":   "America/Chicago",
    "start_time": "2026-04-21T06:30:00-05:00",
    "end_time":   "2026-04-21T07:30:00-05:00"
  },
  "recurrence": {
    "is_recurring":    true,
    "rrule_string":    "FREQ=WEEKLY;BYDAY=TU,TH,SA",
    "exceptions_dates": ["2026-05-25", "2026-07-04", "2026-09-07"]
  },
  "alerts": [
    {
      "offset_unit":  "minutes",
      "offset_value": 30,
      "alert_style":  "heads_up_notification",
      "message":      "Gym in 30 min — pack your bag"
    }
  ]
}
```

---

### 9.5 Full-featured event

Work presentation with location, colour, two reminders.

```json
{
  "payload_id": "ev_q2_presentation_2026",
  "metadata": {
    "target_calendar": "work",
    "lock_time_zone":  true
  },
  "event": {
    "title":       "Q2 Results Presentation",
    "description": "All-hands review of Q2 OKRs.\n\nAgenda:\n1. Revenue summary\n2. Engineering velocity\n3. Q3 planning",
    "location": {
      "name":                  "HQ — Boardroom 4F",
      "hide_place_name_in_ui": false
    },
    "visuals": {
      "ui_color_hex": "#E74C3C",
      "icon_tag":     "ic_bar_chart",
      "sticker_id":   "📊"
    }
  },
  "schedule": {
    "timezone":   "America/Los_Angeles",
    "start_time": "2026-07-08T10:00:00-07:00",
    "end_time":   "2026-07-08T11:30:00-07:00"
  },
  "alerts": [
    {
      "offset_unit":  "days",
      "offset_value": 1,
      "alert_style":  "heads_up_notification",
      "message":      "Presentation tomorrow — review slides tonight"
    },
    {
      "offset_unit":  "minutes",
      "offset_value": 15,
      "alert_style":  "heads_up_notification",
      "message":      "Boardroom in 15 — head up now",
      "bypass_dnd":   true
    }
  ]
}
```

---

### 9.6 Multiple alerts with custom vibration

Doctor appointment — three escalating reminders.

```json
{
  "payload_id": "ev_doctor_checkup_apr",
  "event": {
    "title": "Annual Check-up — Dr. Patel",
    "location": {
      "name": "Patel Medical Group, 200 W. Hamilton Ave"
    },
    "visuals": {
      "ui_color_hex": "#9C27B0",
      "icon_tag":     "ic_local_hospital"
    }
  },
  "schedule": {
    "timezone":   "America/Los_Angeles",
    "start_time": "2026-05-12T14:00:00-07:00",
    "end_time":   "2026-05-12T15:00:00-07:00"
  },
  "alerts": [
    {
      "offset_unit":  "days",
      "offset_value": 1,
      "alert_style":  "heads_up_notification",
      "message":      "Doctor appointment tomorrow at 2 PM"
    },
    {
      "offset_unit":    "hours",
      "offset_value":   2,
      "alert_style":    "heads_up_notification",
      "message":        "Leave in ~90 min for Dr. Patel",
      "vibrate_pattern": [0, 300, 200, 300]
    },
    {
      "offset_unit":    "minutes",
      "offset_value":   10,
      "alert_style":    "heads_up_notification",
      "message":        "Doctor appointment in 10 minutes!",
      "vibrate_pattern": [0, 500, 100, 500, 100, 500],
      "bypass_dnd":      true
    }
  ]
}
```

---

### 9.7 Full-screen Samsung alarm

Early-morning flight — uses the full-screen alarm so it wakes you up even
from a locked screen.

```json
{
  "payload_id": "ev_flight_lax_to_jfk",
  "event": {
    "title":       "Flight LAX → JFK",
    "description": "United 4821 · Terminal 7 · Gate 41B\nCheck-in closes 60 min before departure.",
    "location": {
      "name": "LAX — United Terminal 7"
    },
    "visuals": {
      "ui_color_hex": "#FF9800",
      "icon_tag":     "ic_flight_takeoff"
    }
  },
  "schedule": {
    "timezone":   "America/Los_Angeles",
    "start_time": "2026-06-01T06:45:00-07:00",
    "end_time":   "2026-06-01T15:00:00-04:00"
  },
  "alerts": [
    {
      "offset_unit":          "hours",
      "offset_value":         10,
      "alert_style":          "heads_up_notification",
      "message":              "Flight tomorrow — pack tonight"
    },
    {
      "offset_unit":          "hours",
      "offset_value":         3,
      "alert_style":          "full_screen_samsung_alarm",
      "background_override":  "gradient_accent",
      "message":              "WAKE UP — flight in 3 hours",
      "vibrate_pattern":      [0, 1000, 500, 1000, 500, 1000],
      "bypass_dnd":           true
    }
  ]
}
```

---

### 9.8 Annual birthday reminder

Repeats every year indefinitely.

```json
{
  "payload_id": "ev_birthday_mom",
  "event": {
    "title": "Mom's Birthday 🎂",
    "visuals": {
      "ui_color_hex": "#E91E63",
      "sticker_id":   "🎂"
    }
  },
  "schedule": {
    "timezone":   "UTC",
    "start_time": "2026-08-14T00:00:00Z",
    "end_time":   "2026-08-15T00:00:00Z",
    "is_all_day": true
  },
  "recurrence": {
    "is_recurring": true,
    "rrule_string": "FREQ=YEARLY"
  },
  "alerts": [
    {
      "offset_unit":  "days",
      "offset_value": 7,
      "alert_style":  "heads_up_notification",
      "message":      "Mom's birthday is next week — order something!"
    },
    {
      "offset_unit":  "days",
      "offset_value": 1,
      "alert_style":  "heads_up_notification",
      "message":      "Mom's birthday tomorrow 🎂"
    }
  ]
}
```

---

### 9.9 Multi-day conference (all-day range)

Three-day event spanning Apr 28–30.

```json
{
  "payload_id": "ev_wwdc_2026",
  "event": {
    "title": "WWDC 2026",
    "description": "Apple Worldwide Developers Conference.\nStreaming + in-person labs.",
    "location": {
      "name": "Apple Park, Cupertino CA"
    },
    "visuals": {
      "ui_color_hex": "#007AFF",
      "icon_tag":     "ic_apple"
    }
  },
  "schedule": {
    "timezone":   "America/Los_Angeles",
    "start_time": "2026-04-28T00:00:00-07:00",
    "end_time":   "2026-05-01T00:00:00-07:00",
    "is_all_day": true
  },
  "alerts": [
    {
      "offset_unit":  "days",
      "offset_value": 1,
      "alert_style":  "heads_up_notification",
      "message":      "WWDC starts tomorrow — download session list"
    }
  ]
}
```

---

### 9.10 God-mode payload (every field populated)

Every possible field at once.  Use this as a reference template.

```json
{
  "payload_id": "ev_godmode_template_001",

  "metadata": {
    "target_calendar": "primary",
    "lock_time_zone":  true
  },

  "event": {
    "title":       "Full Feature Demo Event",
    "description": "This payload exercises every available field.\nUse as a copy-paste template.",
    "location": {
      "name":                  "Innovation Lab — Floor 3",
      "hide_place_name_in_ui": false
    },
    "visuals": {
      "ui_color_hex":      "#9C27B0",
      "icon_tag":          "ic_star",
      "sticker_id":        "⭐",
      "canvas_overlay_svg": ""
    }
  },

  "schedule": {
    "timezone":   "America/Los_Angeles",
    "start_time": "2026-09-01T09:00:00-07:00",
    "end_time":   "2026-09-01T10:00:00-07:00",
    "is_all_day": false
  },

  "recurrence": {
    "is_recurring":    true,
    "rrule_string":    "FREQ=WEEKLY;BYDAY=TU;COUNT=12",
    "exceptions_dates": ["2026-09-08", "2026-10-13"]
  },

  "alerts": [
    {
      "offset_unit":          "days",
      "offset_value":         1,
      "alert_style":          "heads_up_notification",
      "background_override":  "blur_dark",
      "message":              "Tomorrow — Full Feature Demo",
      "vibrate_pattern":      null,
      "bypass_dnd":           false
    },
    {
      "offset_unit":          "minutes",
      "offset_value":         30,
      "alert_style":          "heads_up_notification",
      "background_override":  "blur_dark",
      "message":              "Demo in 30 minutes",
      "vibrate_pattern":      [0, 400, 200, 400],
      "bypass_dnd":           false
    },
    {
      "offset_unit":          "minutes",
      "offset_value":         5,
      "alert_style":          "full_screen_samsung_alarm",
      "background_override":  "solid_black",
      "message":              "DEMO STARTS IN 5 MIN",
      "vibrate_pattern":      [0, 600, 100, 600, 100, 600],
      "bypass_dnd":           true
    }
  ]
}
```

---

## 10. Injection behaviour

1. Calzone parses the JSON using `kotlinx.serialization` with lenient mode — unknown
   fields are silently ignored, so payloads from future schema versions won't crash
   older app builds.
2. The `payload_id` is looked up in the `events` Room table.
   - **Not found** → new event row inserted; all alerts inserted and scheduled.
   - **Found** → existing event row updated; all old `AlertEntity` rows for that
     `payloadId` are cascade-deleted and new ones are inserted and re-scheduled.
3. Alert trigger times are computed as:
   `triggerEpochMillis = startEpochMillis − (offsetValue × offsetUnit_millis)`
   Alerts with a trigger time already in the past are still inserted but will not
   fire (WorkManager and AlarmManager ignore past triggers silently).
4. After injection the UI snapshot is updated via `StateFlow` — no app restart or
   manual refresh is needed.

---

## 11. Error reference

| Error shown in sheet | Cause | Fix |
|---|---|---|
| `JSON parse error` | Malformed JSON — missing comma, unclosed brace, etc. | Validate with a JSON linter |
| `Missing required field: title` | `event.title` is absent or null | Add `"title": "..."` |
| `Missing required field: start_time` | `schedule.start_time` is absent | Add `"start_time": "..."` |
| `Missing required field: end_time` | `schedule.end_time` is absent | Add `"end_time": "..."` |
| `Invalid ISO date` | `start_time` / `end_time` is not valid ISO 8601 | Use format `"YYYY-MM-DDTHH:MM:SS±HH:MM"` |
| `payload_id must not be empty` | `payload_id` is `""` | Provide a non-empty string |
| `Sync failed` | Network error during weather sync (unrelated) | Check Wi-Fi / mobile data |
