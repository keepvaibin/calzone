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

### Navigation Drawer
The Navigation Drawer features a modern, translucent background:
- **Opacity**: 97% (`0.97f`) alpha for a glass-morphism effect.
- **Blur**: 16dp background blur for depth.
- **Content**: View shortcuts, search bar, timezone lock, and developer tools.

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

## Build Instructions

### Compile Debug APK
```bash
./gradlew assembleDebug
```
The APK will be located at: `app/build/outputs/apk/debug/app-debug.apk`

### Compile Release APK
To build a signed release APK for GitHub Releases:

1. **Configure Signing**: Ensure your `keystore` file is present and `signingConfigs` are set in `app/build.gradle.kts` (or provide them via environment variables).
2. **Run Build Task**:
   ```bash
   ./gradlew assembleRelease
   ```
3. **Locate Artifact**:
   The release APK will be at: `app/build/outputs/apk/release/app-release.apk`
   *Note: If signing is not configured, look for `app-release-unsigned.apk`.*

### GitHub Release Workflow
1. Build the APK using the instructions above.
2. Push your changes to GitHub.
3. Create a new Tag (e.g., `v1.2.0`).
4. In GitHub, go to **Releases** → **Draft a new release**.
5. Select the tag, provide a title and description of changes.
6. **Upload Assets**: Drag and drop the `app-release.apk` from your build folder into the release assets area.
7. Click **Publish release**.

---

## Technical Specifications
- **Min SDK:** 36 (Android 16)  
- **Target SDK:** 36  
- **Kotlin:** 2.2.10  
- **Compose BOM:** 2026.02.01  
- **Room:** 2.7.1 (schema v3, `fallbackToDestructiveMigration`)  
- **Hilt:** 2.59.2

---

# Calzone JSON Payload — Complete Reference

The **Calzone JSON Payload** is the universal input format accepted by the Developer Tools sheet. Paste any valid payload and tap **Inject** to create or overwrite an event in the local Room database.

## Top-level structure

```json
{
  "payload_id": "<string>",
  "metadata":   { ... },          // optional
  "event":      { ... },          // required
  "schedule":   { ... },          // required
  "recurrence": { ... },          // optional
  "alerts":     [ ... ]           // optional
}
```

### Full God-mode Payload Template
This payload exercises every available field. Use this as a reference or copy-paste template.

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
      "message":              "Tomorrow — Full Feature Demo"
    },
    {
      "offset_unit":          "minutes",
      "offset_value":         30,
      "alert_style":          "heads_up_notification",
      "message":              "Demo in 30 minutes",
      "vibrate_pattern":      [0, 400, 200, 400]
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

## Free/Busy Sharing (Technical Only)
Calzone also uses an internal encrypted JSON format for P2P Free/Busy sharing:
```json
{
  "ownerHash": "sha256-string",
  "slots": [
    {
      "dateIso": "2026-04-21",
      "startHour": 9,
      "startMinute": 0,
      "endHour": 10,
      "endMinute": 0,
      "titleHash": "sha256-string"
    }
  ]
}
```
*Note: This is automatically generated and encrypted during P2P sync.*
