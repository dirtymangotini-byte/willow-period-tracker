# Build prompt: real import, safer predictions, off-phone encrypted backup

**Paste this whole file into the Willow app chat.** It is a build-ready brief for the three top priorities in [Edition 2 of the Willow review](willow-current-vs-market.md).

**Baseline:** public Willow repo at commit `b4f655b`, version 1.4.0 (versionCode 5).  
**Date:** 23 December 2026.  
**Scope:** only the three workstreams below. Do not start the other six priorities in Edition 2.

---

## 1. Ground rules

1. Keep Willow offline and local-only. No account, no ads, no cloud service, no paid API, no analytics and no new network call. Do not add a backend for backup or import.
2. Keep the existing Android stack: Kotlin, Compose, Room, DataStore, Health Connect and biometric. Keep `minSdk 26`.
3. Import and backup read files through Android's system file picker and Storage Access Framework (SAF). The user chooses every file and folder. Willow never scans storage on its own.
4. Do not change the encrypted backup format. Reuse `EncryptedBackup` and `BackupCodec` as they are. An existing `.willowbackup` file must still open.
5. Do not commit a real user export. Build tests from the small synthetic fixtures in this prompt.
6. Put every new user-facing string in `app/src/main/res/values/strings.xml`. Move each changed hard-coded string listed in this prompt into `strings.xml` at the same time. Use the exact copy in the tables. Do not reword it.
7. Add these runtime dependencies and one test-only dependency. Do not add other libraries:
   - `implementation("androidx.documentfile:documentfile:1.0.1")`
   - `implementation("net.lingala.zip4j:zip4j:2.11.5")`
   - `implementation("androidx.work:work-runtime-ktx:2.10.0")`
   - `testImplementation("androidx.work:work-testing:2.10.0")`
8. Run the checks in section 6 before you report back. Report what passed and what you could not check on a device.

**Definition of done:** all three workstreams work end to end; the listed acceptance tests exist and pass; the copy table is applied exactly; no out-of-scope item is started.

---

## 2. Baseline map

| Area | Current code | What this prompt changes |
|---|---|---|
| Import UI | `ui/ImportScreen.kt`: paste-only CSV. Says Flo, Clue and Apple exports can be copied and pasted. | Add file picker. Add Flo, Clue and Apple parsers. Keep CSV paste and column mapping. |
| CSV import | `domain/TrackerImport.kt`: `parse`, `detectSource`, `guess*Column`, `buildLogs`, `merge`. | Keep CSV functions. Add structured file import. Make `merge` fill every empty field. |
| Predictions | `domain/CyclePredictor.kt`, `domain/Models.kt`, `ui/TodayScreen.kt`, `ui/PredictionBasisCard.kt`, `ui/CalendarScreen.kt`, `ui/components/Common.kt`. | Remove the chance score and "late" counter. Hide fertile and ovulation estimates when history is irregular. Replace "Most likely" and single-day ovulation copy with ranges. |
| Summaries | `domain/ClinicSummary.kt`, `domain/DataSummary.kt`, `domain/Tips.kt`. | Use the same safe wording and suppress fertile estimates when irregular. |
| Backup core | `data/EncryptedBackup.kt`: `EncryptedBackup`, `AutoBackup`. `security/PassphraseVault.kt`. | Keep the envelope. Add a folder copy, restore path and schedule. |
| Backup UI/state | `ui/SettingsTail.kt`, `ui/SettingsScreen.kt`, `MainViewModel.kt`, `data/ProfileRepository.kt`. | Add folder choice, folder status, "Back up now", warning state and new copy. |
| Help | `domain/HelpContent.kt`. | Replace the import and backup answers. |

---

## 3. Workstream A: real Flo, Clue and Apple Health import

### A1. User flow

Keep the screen title **"Import from another tracker"**. Change the flow to this order:

1. The user taps **"Choose file"**. The system file picker opens with `ActivityResultContracts.OpenDocument()` and MIME type `*/*`. (Export files often arrive as `application/octet-stream`, so a narrow MIME filter hides them.)
2. Read the file on a background thread (`Dispatchers.IO`). Do not block the UI. Show a progress row while a large Apple ZIP is reading.
3. Detect the format from the file content, not only the file name:
   - ZIP signature `PK` and an entry ending in `export.xml` → Apple Health.
   - ZIP signature `PK` with an entry ending in `measurements.json` or `cycle_settings.json` → Clue ZIP.
   - ZIP signature `PK` that cannot be listed without a password → Clue ZIP. Ask for the password if the ZIP needs one. Apple exports are not encrypted, so a ZIP that needs a password is treated as Clue.
   - Any other ZIP that cannot be listed or has no matching entry → send it to the Apple ZIP check, which returns `import_error_apple_zip`. This keeps a ZIP with only `other.xml` on the Apple error path.
   - JSON whose text contains `operationalData` or `pointEventsManualData` or `point_events_manual_v2` → Flo JSON. Accept a top-level array only if its objects look like Clue measurements (`date` + `type` + `value`).
   - JSON with a top-level array, or an object with `data` or `measurements`, → Clue JSON.
   - XML that contains `<HealthData` → raw Apple `export.xml`.
   - Bytes that start with `%PDF` → return `Failed` with `import_error_apple_pdf`. Apple Cycle History is the common PDF case.
   - `.csv`, or text with a first line that matches the existing CSV parser → put the text in the existing CSV box and use the existing **"Check the columns"** step.
   - A Flo `.txt` export is plain text, not structured data. If a `.txt` file is not JSON and not CSV, show `import_error_flo_txt` and tell the user to request JSON from Flo. Do not try to guess a Flo TXT layout.
4. For a structured file, skip the column mapping step and go straight to the preview. The preview heading is **"Step 2 · Preview"**. For CSV, keep **"Step 2 · Check the columns"** and **"Step 3 · Preview"**.
5. The preview shows: source name, day count, period count, first and last date, how many items went into notes, how many rows were skipped, and how many values were not supported. List the first 14 days. For each day, list every imported field in plain words, for example "Medium flow · Cramps · Happy · Egg white · Positive test · Note".
6. The user taps one confirm button: **"Import N days"**. Call `viewModel.importLogs(logs)`. Show the toast "Imported N days" and return. Do not save anything before the confirm tap.
7. Cancelling the picker or the password dialog leaves the screen unchanged.

Keep the existing paste box below the file button, under a label **"Or paste a CSV"**. It still uses the 200,000-character limit and the existing mapping UI.

### A2. Contracts and limits

Add a new file `domain/TrackerFileImport.kt` with these public shapes (names are a guide; keep the behavior exact):

```kotlin
sealed interface FileImportResult {
    data class Preview(
        val source: ImportSource,      // FLO, CLUE, APPLE_HEALTH
        val logs: List<DayLog>,
        val skipped: Int,              // rows or values dropped because of bad date/range
        val keptInNotes: Int,          // values with no Willow field, saved as note text
        val dayCount: Int,
        val periodDayCount: Int,
        val firstDate: LocalDate?,
        val lastDate: LocalDate?
    ) : FileImportResult
    data class NeedPassword(val displayName: String) : FileImportResult
    data class Failed(val message: String) : FileImportResult
}

object TrackerFileImport {
    fun read(displayName: String, open: () -> InputStream, password: String? = null): FileImportResult
}
```

`ImportPreview` in `TrackerImport.kt` gets two defaulted fields so existing CSV tests keep compiling:

```kotlin
val keptInNotes: Int = 0,
val unsupported: Int = 0
```

Rules for all formats:

- Only import dates on or before `LocalDate.now()`.
- Skip impossible dates. Count one skipped row for each bad date or bad period start.
- Future dates: skip a future event or measurement record and count it in `skipped`. For a period or multi-day flow span that crosses today, fill only dates up to today and count one skipped row for the cut span. Skip a whole period cycle whose start is in the future and count one skipped row.
- Merge values for the same date into one `DayLog`. A real flow level beats Spotting on the same day. If two real flow levels occur on one day, the heavier one wins.
- Do not create a day with no usable field. Drop "Everything fine" and "No sex" values and do not count them as skipped.
- `note` is capped at 1,000 characters, the same as the manual log. Join multiple note parts with a newline.
- Parse on the phone only. Do not copy the picked file into app storage. For Clue ZIP, extract only `measurements.json` in memory and never write the JSON to disk.
- Limits:
  - Flo or Clue JSON text: 20 MB. Over that → error **"This file is too large to import on this phone."**
  - Clue ZIP entry `measurements.json`: 20 MB uncompressed. Reject larger entries.
  - Total imported days: 15,000. Stop and report **"This file has more than 15,000 days. Import a smaller date range."**
  - A filled period from cycle start/end: at most 15 days. Cut longer cycles at 15 days and count one skipped period.
  - Apple XML: stream it. Never read the whole XML into a string. Cap the total at 2,000,000 `<Record>` elements; if the cap is hit, stop and show **"This Apple export is too large to import on this phone."**

### A3. Flo JSON mapping

Accept these three layouts from real Flo exports:

- `operationalData.cycles[]`, `operationalData.point_events_manual_v2[]`, `operationalData.notes[]`
- Top-level `point_events_manual_v2[]` with `operationalData.cycles[]`
- `pointEventsManualData.point_events_manual_v2[]` with `operationalData.cycles[]` and `operationalData.notes[]`

**Ignore `predictions` everywhere.** Never import `operationalData.predictions` or a top-level `predictions` object. This is a safety rule.

**Cycles.** For each valid cycle:

- `period_start_date` → start date. It may be `"2024-01-03"`, `"2024-01-03 00:00:00"` or `"2024-01-03 00:00:00.0"`. Take the first 10 characters and parse `yyyy-MM-dd`.
- `period_end_date` → end date in the same shapes. Null or missing means the period is open. Use the start day only. An end before the start is a bad cycle: skip it and count one skipped row.
- Fill each date from start through end (max 15 days) with **Medium** flow, then replace a day's flow from `period_intensity` if present.
- `period_intensity` can be a JSON string such as `"{\"0\": 3, \"1\": 1, \"2\": 2}"` or an object/array. Keys are 0-based day offsets from start. Value map: `0` → Spotting, `1` → Light, `2` → Medium, `3` → Heavy. Missing or unknown value → Medium.
- A flow event (below) on the same day replaces the cycle flow. Real flow beats Spotting.

**Events.** Read all three event paths and combine them. Each event has `category`, `subcategory`, `date`, `local_date` and sometimes a numeric `value`.

- Use the first 10 characters of `local_date` when present and valid. Else use the first 10 characters of `date`. A bad date counts one skipped row.
- Normalise tokens for matching: lowercase, split CamelCase, replace spaces, `-` and `/` with `_`, and drop punctuation. `TenderBreasts` → `tender_breasts`; `Mood Swings` → `mood_swings`.
- Map categories and values as follows. Any unmatched value goes into the day note as `"Flo: <Category label>: <value in words>"` (for example `"Flo: Symptom: Abdominal pain"`). Count it in `keptInNotes`. Do not invent a field.

| Flo category | Flo subcategory / value | Willow field |
|---|---|---|
| `period` | `light`; value `1` | `flow = LIGHT` |
| `period` | `medium`; value `2` | `flow = MEDIUM` |
| `period` | `heavy`, `very_heavy`, `super_heavy`; value `3` or more | `flow = HEAVY` |
| `period` | `spotting`; value `0` | `flow = SPOTTING` |
| `symptom`, `pain` | `cramps`, `drawing_pain` | symptoms + `"Cramps"` |
| `symptom` | `headache`, `migraine` | symptoms + `"Headache"` |
| `symptom` | `bloating` | symptoms + `"Bloating"` |
| `symptom` | `tender_breasts` | symptoms + `"Tender breasts"` |
| `symptom` | `backache`, `lower_back_pain` | symptoms + `"Backache"` |
| `symptom` | `fatigue`, `tiredness` | symptoms + `"Fatigue"` |
| `symptom` | `acne` | symptoms + `"Acne"` |
| `symptom` | `cravings`, `food_cravings` | symptoms + `"Cravings"` |
| `symptom` | `nausea`, `nauseous` | symptoms + `"Nausea"` |
| `symptom` | `dizziness` | symptoms + `"Dizziness"` |
| `symptom` | `diarrhea`, `diarrhoea` | symptoms + `"Diarrhea"` |
| `symptom` | `constipation` | symptoms + `"Constipation"` |
| `symptom` | `insomnia` | symptoms + `"Insomnia"` |
| `symptom` | `everything_fine` | Drop this item. Do not add a note. |
| `mood` | `happy` | moods + `"Happy"` |
| `mood` | `sad`, `depressed` | moods + `"Sad"` |
| `mood` | `anxious`, `panic`, `nervous` | moods + `"Anxious"` |
| `mood` | `irritable`, `angry`, `irritated` | moods + `"Irritable"` |
| `mood` | `mood_swings`, `swings` | moods + `"Mood swings"` |
| `mood` | `tired`, `low_energy`, `apathetic` | moods + `"Low energy"` |
| `mood` | `energetic` | moods + `"Energetic"` |
| `mood` | `calm` | moods + `"Calm"` |
| `fluid` | `none` | `discharge = "None"` |
| `fluid` | `sticky` | `discharge = "Sticky"` |
| `fluid` | `creamy` | `discharge = "Creamy"` |
| `fluid` | `watery` | `discharge = "Watery"` |
| `fluid` | `eggwhite`, `egg_white` | `discharge = "Egg white"` |
| `ovulation_test` | `positive`, `peak` | `ovulationTest = "Positive"` |
| `ovulation_test` | `negative` | `ovulationTest = "Negative"` |
| `sex` | `protected`, `sex_protected` | `sex = "Protected"` |
| `sex` | `unprotected`, `sex_unprotected` | `sex = "Unprotected"` |
| `sex` | `masturbation`, `solo` | `sex = "Solo"` |
| `sex` | `sex_none`, `none` | Drop this item. Do not add a note. |
| `sex` | `high_drive`, `high_sex_drive` | `libido = "High"` |
| `sex` | `low_drive`, `low_sex_drive` | `libido = "Low"` |
| `sex` | `neutral_drive`, `medium_drive` | `libido = "Medium"` |
| `bbt` | numeric `value` or subcategory from 30 to 45 | `temperatureC` in °C. Outside that range → note. |
| any | unknown category or unmatched subcategory | Note text, counted in `keptInNotes` |

**Notes.** `operationalData.notes[]` has `text` and `date` (or `local_date`). Append the text to that day's note as `"Flo note: <text>"`. Use `text`, `note` or `content`, whichever is present. A note with no valid date counts as a skipped row. Unknown events are appended as `"Flo: Symptom: Abdominal pain"` style lines. Put real Flo notes first, then unmatched event lines in file order. Remove exact duplicate lines. Stop adding when the note reaches 1,000 characters.

### A4. Clue ZIP and JSON mapping

Accept all of these Clue shapes:

- A ZIP with an entry whose name ends in `measurements.json` (usually `ClueExport/measurements.json`). Ignore `cycle_settings.json` and all other entries.
- A bare `measurements.json` file.
- A top-level JSON array of measurement records: `[{"date":"2026-05-01","type":"period","value":{"option":"heavy"}}]`.
- An object with `measurements` as a list.
- The old `.cluedata` daily shape: `{"data":[{"day":"2026-08-15T00:00:00Z","period":"heavy","pain":["cramps"],"tags":["BACK PAIN"],"mind":["brain fog"],"notes":"rough day"}]}`.

**ZIP and password.** Clue ZIPs use a password from Clue's email. Some use AES and some use the older ZIP encryption. Add Zip4j for both. List entries first with no password. If the ZIP is encrypted or listing throws a password error, return `NeedPassword`. The UI opens the password dialog and calls the import again with a fresh `InputStream` for the same URI. If the password is wrong, show the error copy and let the user try again or cancel. Never write the ZIP or the JSON to app storage. If a ZIP still cannot be opened after a correct password, show the fallback message that tells the user to unzip it on a computer and choose `measurements.json`.

**Reading Clue values.** For a measurement record, read `date` (first 10 characters), `type`, and `value`. For an old daily record, read `day` (first 10 characters) and treat every other key except `id`, `date` and `timestamp` as a `type`. A value can be:

- a string, for example `"heavy"`;
- an object with `option`, for example `{"option":"heavy"}`;
- a list of those objects;
- an object with a number for `kilograms`, `celsius`, `fahrenheit` or `minutes`;
- a plain number for BBT.

Normalise type and option tokens: lowercase, split CamelCase, replace spaces, `-` and `/` with `_`, drop other punctuation. `"social life"` → `social_life`; `"unprotected_sex"` stays `unprotected_sex`. Accept the aliases in the table. A period value of `very_heavy` or `super_heavy` becomes **Heavy**. A `spotting` type or a `period` option `spotting` becomes **Spotting**; real flow beats Spotting on the same day.

| Clue type | Clue option / value | Willow field |
|---|---|---|
| `period` | `light` | `flow = LIGHT` |
| `period` | `medium` | `flow = MEDIUM` |
| `period` | `heavy`, `very_heavy`, `super_heavy` | `flow = HEAVY` |
| `period` | `spotting`, `light_spotting`, `heavy_spotting` | `flow = SPOTTING` |
| `spotting` | any value, for example `brown`, `light` or `heavy` | `flow = SPOTTING` |
| `pain` | `period_cramps`, `cramps` | symptoms + `"Cramps"` |
| `pain` | `headache`, `migraine` | symptoms + `"Headache"` |
| `pain` | `breast_tenderness`, `tender_breasts` | symptoms + `"Tender breasts"` |
| `pain` | `lower_back`, `back_pain` | symptoms + `"Backache"` |
| `feelings` | `happy`, `excited`, `grateful` | moods + `"Happy"` |
| `feelings` | `sad`, `sensitive`, `insecure` | moods + `"Sad"` |
| `feelings` | `anxious` | moods + `"Anxious"` |
| `feelings` | `irritable` | moods + `"Irritable"` |
| `feelings` | `mood_swings` | moods + `"Mood swings"` |
| `feelings` | `pms` | moods + `"Irritable"` |
| `feelings` | `fine`, `indifferent` | moods + `"Calm"` |
| `energy` | `energetic`, `fully_energized` | moods + `"Energetic"` |
| `energy` | `tired`, `exhausted` | moods + `"Low energy"` |
| `discharge` | `none` | `discharge = "None"` |
| `discharge` | `sticky` | `discharge = "Sticky"` |
| `discharge` | `creamy` | `discharge = "Creamy"` |
| `discharge` | `egg_white` | `discharge = "Egg white"` |
| `discharge` | `watery` | `discharge = "Watery"` |
| `sex` | `protected`, `protected_sex` | `sex = "Protected"` |
| `sex` | `unprotected`, `unprotected_sex` | `sex = "Unprotected"` |
| `sex` | `masturbation`, `solo` | `sex = "Solo"` |
| `sex` | `high_sex_drive` | `libido = "High"` |
| `sex` | `low_sex_drive` | `libido = "Low"` |
| `sex` | `withdrawal`, `orgasm`, `sex_toys` | Note text, counted in `keptInNotes` |
| `tests` | `ovulation_positive`, `ovulation_test_pos`, `positive` | `ovulationTest = "Positive"` |
| `tests` | `ovulation_negative`, `ovulation_test_neg`, `negative` | `ovulationTest = "Negative"` |
| `tests` | pregnancy tests or other options | Drop. Count in `unsupported`, not in `keptInNotes`. |
| `symptom` | `nausea`, `nauseous`, `vomiting` | symptoms + `"Nausea"` |
| `symptom` | `bloating`, `bloated`, `gassy` | symptoms + `"Bloating"` |
| `symptom` | `constipation` | symptoms + `"Constipation"` |
| `symptom` | `diarrhea`, `diarrhoea` | symptoms + `"Diarrhea"` |
| `symptom` | `insomnia` | symptoms + `"Insomnia"` |
| `cravings` | `sweet`, `salty`, `carbs`, `chocolate` | `cravings = "Sweet"` / `"Salty"` / `"Carbs"` / `"Chocolate"` |
| `sleep_duration` | object with `minutes` from 0 to 1,440 | `sleepHours` = minutes / 60.0, rounded to 1 decimal place |
| `weight` | object with `kilograms` from 20 to 400 | `weightKg` |
| `temperature`, `bbt` | object with `celsius` or `fahrenheit`, from 30 to 45 °C | `temperatureC` |
| `notes`, `note` | string | `note` line `"Clue note: <text>"` |
| `tags`, `tag`, `custom_tags` | strings | `note` line `"Clue tags: a, b"`. Remove duplicate tags per day without case sensitivity; keep the first spelling. Count in `keptInNotes`. |
| known Clue type not in this table, for example `collection_method`, `birth_control`, `party`, `appointment`, `mind`, `social_life` | any | Skip. Count in `unsupported`. |
| unknown type | any | Skip. Count in `unsupported`. |

Combine all values for one date into one `DayLog`. Put Clue notes first, then tags, then unmatched option lines as `"Clue: <Type label>: <value in words>"`. Count unmatched option lines in `keptInNotes`. A numeric value outside the stated range, or a value that misses the needed number, counts in `unsupported`. Cap the note at 1,000 characters. Skip records with a bad date and count each as one skipped row. If no day has data after parsing, show `import_error_clue_missing`.

### A5. Apple Health `export.zip` and `export.xml` mapping

Accept a ZIP with an entry whose name ends in `export.xml` (normally `apple_health_export/export.xml`) and a raw `export.xml` file. Do **not** accept or parse Apple's Cycle History PDF. If a user picks a PDF, show `import_error_apple_pdf` and tell them to use **Export All Health Data**.

**Stream the XML.** Use `ZipInputStream` over the picked URI and `XmlPullParser` with a large buffer. Check `next()` events and read only `<Record>` tags and their `<MetadataEntry>` children. Skip all other elements (`Workout`, `ActivitySummary`, `ClinicalRecord`, etc.) without storing them. For a `<Record>` tag, capture `type`, `startDate`, `endDate`, `value`, and `unit`. Capture direct child `<MetadataEntry key="..." value="..."/>` tags. Commit the record when its `END_TAG` arrives, including for self-closing tags. Do not use DOM parsing. Do not hold more than one record plus the accumulated `DayLog` map in memory.

**Dates.** Parse Apple dates with `DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss xx", Locale.US)` using `OffsetDateTime.parse`. Take `toLocalDate()` so the logged local day is kept. Example: `2026-11-28 23:30:00 -0800` is `2026-11-28`, not `2026-11-29`. Also accept `yyyy-MM-dd'T'HH:mm:ssZ` and a plain `yyyy-MM-dd`. Use `startDate` for point records. For MenstrualFlow and IntermenstrualBleeding, fill every date from the start local date through the end local date inclusive, up to 15 days. A longer span is cut at 15 days and counts one skipped row. Skip future dates.

**Values.** Match the record type against the HealthKit identifiers below. Strip any prefix before `:`. Ignore other record types without counting them in `unsupported` or `skipped`, because a full Apple export has millions of unrelated records.

| HealthKit record type | Value or metadata | Willow field |
|---|---|---|
| `HKCategoryTypeIdentifierMenstrualFlow` | `HKCategoryValueMenstrualFlowLight` or `2` | `flow = LIGHT` |
| same | `HKCategoryValueMenstrualFlowMedium` or `3` | `flow = MEDIUM` |
| same | `HKCategoryValueMenstrualFlowHeavy` or `4` | `flow = HEAVY` |
| same | `HKCategoryValueMenstrualFlowUnspecified` or `1` | `flow = MEDIUM`. Count one `keptInNotes` item for the day (will add `"Apple: Flow amount was not specified"` to the note). |
| same | `HKCategoryValueMenstrualFlowNone` or `5` | No flow. Do not create a day for this value alone. |
| `HKCategoryTypeIdentifierIntermenstrualBleeding` | any value, including `HKCategoryValueNotApplicable` | `flow = SPOTTING` |
| `HKCategoryTypeIdentifierCervicalMucusQuality` | `Dry` or `1` | `discharge = "None"` |
| same | `Sticky` or `2` | `discharge = "Sticky"` |
| same | `Creamy` or `3` | `discharge = "Creamy"` |
| same | `Watery` or `4` | `discharge = "Watery"` |
| same | `EggWhite` or `5` | `discharge = "Egg white"` |
| `HKCategoryTypeIdentifierOvulationTestResult` | `Negative` or `1` | `ovulationTest = "Negative"` |
| same | `LuteinizingHormoneSurge`, `Positive`, `Peak`, or `2` | `ovulationTest = "Positive"` |
| same | `Indeterminate`, `EstrogenSurge`, or `3` | Skip. Count in `unsupported`. |
| `HKQuantityTypeIdentifierBasalBodyTemperature` | numeric `value` in `degC`, `°C`, `degF` or `°F` | `temperatureC`, from 30 to 45 °C after converting °F with `(F - 32) × 5 / 9`. Outside that range → skip and count in `unsupported`. |
| `HKQuantityTypeIdentifierBodyMass` | numeric `value` in `kg`, `lb` or `lbs` | `weightKg`, from 20 to 400 kg after converting lb with `× 0.45359237`. Outside that range → skip and count in `unsupported`. |
| `HKCategoryTypeIdentifierSexualActivity` | child metadata `HKMetadataKeySexualActivityProtectionUsed` = `1` | `sex = "Protected"` |
| same | metadata value `0` | `sex = "Unprotected"` |
| same | metadata missing or another value | Skip. Count in `unsupported`. Do not guess. |

Value names can arrive with or without the `HKCategoryValue...` prefix, for example `Light` or `HKCategoryValueMenstrualFlowLight`. Accept both. Match by suffix and by the numeric value in the table. Merge records with the same date using the common rules: real flow beats Spotting, the heavier flow wins, and the first value fills an empty field. If a recognized cycle-related record has a value not in the table or out of range, count it in `unsupported`. If it has a bad date, count it in `skipped`. Continue either way. Show the Apple no-data error (`import_error_apple_missing`) only when no days remain.

### A6. Merge rule

Replace `TrackerImport.merge` with a field-level fill. Existing data always wins. Imported data fills only empty fields on an existing day.

- For each imported day with `hasAnything`, find the existing day with the same date.
- If there is no existing day, keep the imported day.
- If there is an existing day, create a copy with:
  - `flow = existing.flow ?: imported.flow`
  - `symptoms = existing.symptoms.ifEmpty { imported.symptoms }`
  - `moods = existing.moods.ifEmpty { imported.moods }`
  - `menopauseSigns = existing.menopauseSigns.ifEmpty { imported.menopauseSigns }`
  - `discharge = existing.discharge ?: imported.discharge`
  - `sex = existing.sex ?: imported.sex`
  - `ovulationTest = existing.ovulationTest ?: imported.ovulationTest`
  - `temperatureC = existing.temperatureC ?: imported.temperatureC`

  - `weightKg = existing.weightKg ?: imported.weightKg`
  - `sleepHours = existing.sleepHours ?: imported.sleepHours`
  - `libido = existing.libido ?: imported.libido`
  - every other nullable field: `existing.field ?: imported.field`
  - `note = existing.note.ifBlank { imported.note }`
- Return only days that changed, sorted by date. Importing the same file twice must return an empty list the second time. Keep `MainViewModel.importLogs` behavior: skip future dates, merge, save, update the last period start, push to Health Connect if connected, and run the backup check.

### A7. Import copy changes (exact)

Put the changed copy in `strings.xml` with these keys. Do not keep two versions.

| Where | Old copy | New copy |
|---|---|---|
| Import top bar subtitle | `Pasted on this phone. Nothing is uploaded.` | `Read on this phone. Nothing is uploaded.` |
| Step 1 label | `Step 1 · Paste the CSV` | `Step 1 · Choose a file` |
| Step 1 paragraph | `Export your history from Flo, Clue, Apple Health or Google Health History, open the file, copy all of it, and paste it here. A file with a date column and a flow column works too.` | `Flo: request your data as JSON, then choose the .json file.\nClue: download your data ZIP, then choose the .zip file. If Clue asks for a password, type the password from Clue's email.\nApple Health: tap Export All Health Data, then choose the export .zip file. Large files can take a few minutes.\nOther apps: choose a CSV file, or paste CSV below.` |
| New button | — | `Choose file` |
| New hint under button | — | `Flo JSON · Clue ZIP or JSON · Apple Health ZIP · CSV` |
| New label above paste box | — | `Or paste a CSV` |
| Helper text before a table | `Rows you paste stay on this phone. Willow reads them and shows a preview before anything is saved.` | `Files and pasted rows stay on this phone. Willow reads them and shows a preview before anything is saved.` |
| CSV columns label | `Step 2 · Check the columns` | Keep for CSV only. |
| Structured preview label | — | `Step 2 · Preview` (use this when the file was parsed directly; keep `Step 3 · Preview` for CSV) |
| Preview explanation | `Skipped rows have no readable date, are in the future, or have no flow or note. Days you already logged keep their details; an imported flow only fills a day that has no flow yet.` | `Skipped rows have no readable date, are in the future, or have no usable value. Unsupported values are left out. Days you already logged keep their details; imported values fill empty fields only.` |
| Structured preview summary | — | `%1$s · %2$d days · %3$d period days · %4$s · %5$d kept in notes · %6$d skipped · %7$d not supported` (use existing `DateMath.formatRange` for the date range) |
| Confirm button | `Import days` / `Import N days` | Keep. |
| Toast after import | `Imported N days` | Keep. |
| Flo name in import source label | `Flo` | Keep. Existing `ImportSource.CLUE` label `Clue`, `APPLE_HEALTH` label `Apple Health`. |
| Clarify old source label | — | Change `GOOGLE_HEALTH` label from `Google Health History` to `Google Health`. This prompt does not add a Google parser. |

**New dialog and error copy:**

| Key | Exact text |
|---|---|
| `import_clue_password_title` | `Clue ZIP password` |
| `import_clue_password_body` | `Enter the password from Clue's email or the Clue app. It stays on this phone.` |
| `import_clue_password_label` | `Password` |
| `import_clue_password_open` | `Open ZIP` |
| `import_clue_password_cancel` | `Cancel` |
| `import_error_clue_password` | `That password did not open the Clue ZIP. Check the password and try again.` |
| `import_error_clue_locked` | `This Clue ZIP is locked. Unzip it on a computer, then choose measurements.json.` |
| `import_error_unsupported` | `Willow could not read this file. Choose a Flo JSON, Clue ZIP or JSON, Apple Health export ZIP, or CSV file.` |
| `import_error_flo_missing` | `Willow could not find Flo cycles in this JSON. In Flo, request your data as JSON, then choose that file.` |
| `import_error_flo_txt` | `Flo TXT files are not supported. In Flo, request your data as JSON, then choose the .json file.` |
| `import_error_clue_missing` | `Willow could not find Clue measurements in this file. Choose the ZIP from Clue's Download my data email, or choose measurements.json.` |
| `import_error_apple_zip` | `This ZIP does not contain export.xml. Choose the ZIP from Apple Health's Export All Health Data.` |
| `import_error_apple_pdf` | `Apple Cycle History PDFs cannot be imported. In Apple Health, tap Export All Health Data and choose the .zip file.` |
| `import_error_apple_missing` | `This Apple Health export has no cycle records Willow can import.` |
| `import_error_empty` | `No cycle days were found in this file.` |
| `import_error_too_large` | `This file is too large to import on this phone.` |
| `import_error_too_many_days` | `This file has more than 15,000 days. Import a smaller date range.` |
| `import_error_apple_too_large` | `This Apple export is too large to import on this phone.` |
| `import_progress` | `Reading file on this phone…` |

**Settings, Your data card (`ui/SettingsTail.kt`):**

- Intro paragraph: replace `Share a plain-text summary, export CSV files for spreadsheets, or save a JSON backup file. You can restore a backup on this phone.` with `Share a plain-text summary, export CSV files for spreadsheets, or save a plain JSON file. The JSON file is not encrypted. You can restore a plain or encrypted backup from any file on this phone or in a folder you choose.`
- Button `Save backup` → `Save plain JSON`.
- Toast `Backup saved` → `Plain JSON saved`. Error toast `Could not save the backup` → `Could not save the file`.
- Footer paragraph: replace `Import: paste a CSV from Flo, Clue, Apple Health or Google Health History and map the columns on this phone. Clinic PDF: a one-page summary of your cycles, averages, symptoms and notes to share with a GP or gynaecologist. CSV files open in any spreadsheet app. A JSON backup holds every log, your cycle settings and reminder settings. Restoring a backup replaces everything on this phone.` with `Import: choose a Flo JSON, Clue ZIP or JSON, Apple Health export ZIP, or CSV file. Willow reads it on this phone, shows a preview, then saves only after you confirm. Clinic PDF: a one-page summary of your cycles, averages, symptoms and notes to share with a GP or gynaecologist. CSV files open in any spreadsheet app. An encrypted automatic backup is separate: see Encrypted backup below.`
- Add below the Restore button: `Restore from backup opens a plain or encrypted file. It asks before it replaces anything.`

**Help (`domain/HelpContent.kt`):**

- Question `How do I import from another tracker?` keeps its wording.
- New answer: `Go to Settings, Your data, then Import. Tap Choose file and pick your export: Flo JSON, Clue ZIP or JSON, Apple Health export ZIP, or CSV. A Clue ZIP can ask for the password from Clue's email. Willow reads the file on this phone, shows a preview, and waits for you to confirm. Days you already logged keep their details; imported values fill empty fields. Flo TXT files and Apple Cycle History PDFs are not supported.`
- New keywords: `import csv json zip xml flo clue apple health google history file choose transfer`

### A8. Import acceptance tests

Put pure parser tests under `app/src/test/java/com/mangotini/willow/domain/`. Use inline Kotlin strings or small files in `app/src/test/resources/import/`. Do not add real exports. `org.json` is already a test dependency. For ZIP tests, create encrypted ZIPs in the test with Zip4j. Run Apple XML tests with Robolectric because `XmlPullParser` needs the Android runtime.

**`TrackerFloImportTest.kt`**

1. `nestedLayout_importsCyclesEventsAndNotes`
   - Fixture: `operationalData.cycles` = 2024-01-03..2024-01-07; 2024-01-31..2024-02-04; open cycle start 2024-02-28; bad start `"garbage"` with end 2024-03-30. `operationalData.point_events_manual_v2` = Period Heavy 2024-01-04; OvulationTest Positive 2024-01-17; Symptom Cramps and TenderBreasts 2024-01-03; Symptom Acne and AbdominalPain 2024-01-04; Symptom EverythingFine 2024-01-10; Mood Happy 2024-01-04; Mood MoodSwings and FeelingGuilty 2024-01-05; PregnancyTest Negative 2024-02-20; Sex Unprotected 2024-01-16; Ovulation OtherMethods 2024-02-14; Symptom Cramps with date `"not-a-date"`. Top-level `predictions.cycles` = 2024-03-27..2024-03-31.
   - Expect: flow days are exactly Jan 3–7, Jan 31–Feb 4 and Feb 28; Jan 3 is Medium, Jan 4 is Heavy; no day on 2024-03-27; Jan 17 `ovulationTest = "Positive"`; Jan 3 symptoms contain `"Cramps"` and `"Tender breasts"`; Jan 4 symptoms contain `"Acne"` and its note contains `"Flo: Symptom: Abdominal pain"`; Jan 5 moods contain `"Mood swings"` and note contains `"Flo: Mood: Feeling guilty"`; Jan 10 is absent; Jan 16 `sex = "Unprotected"`; Feb 20 has no `ovulationTest` and its note contains `"Flo: Pregnancy test: Negative"`; Feb 14 note contains `"Flo: Ovulation: Other methods"`; `skipped == 2`; `keptInNotes` counts each unmatched event; `periodDayCount == 11`.
2. `topLevelEventsAndDateTimes`
   - Fixture: cycles 2026-03-01..2026-03-05, 2026-03-30..2026-04-03, and `"2026-04-27 00:00:00"`..`"2026-05-01 00:00:00"`; top-level events Period Heavy 2026-03-02, Period Light 2026-03-05, Period Medium 2026-05-24, Mood Happy 2026-03-03; `operationalData.predictions.cycles` = 2026-05-25..2026-05-29.
   - Expect: flows at Mar 2 Heavy, Mar 5 Light, Apr 27 and May 1 Medium, May 24 Medium; no day on May 25; Mar 3 mood `"Happy"`.
3. `dinksLayout_readsIntensityLocalDateAndNestedEvents`
   - Fixture: cycle `period_start_date = "2025-03-01 22:00:00.0"`, `period_end_date = "2025-03-04 22:00:00.0"`, `period_intensity = "{\"0\": 3, \"1\": 1, \"2\": 2}"`; `operationalData.notes` = `{text:"Felt awful", date:"2025-03-02 09:00:00.0"}`. Events under `pointEventsManualData.point_events_manual_v2`: Symptom DrawingPain with `local_date = "2025-03-02 00:30:00.0"` and `date = "2025-03-01 23:30:00.0"`; Symptom VaginalItching local 2025-03-03; Mood Panic and Swings local 2025-03-02; Fluid Eggwhite 2025-03-14; Fluid ClumpyWhite 2025-03-15; Sex SexProtected and HighDrive 2025-03-14; Sex SexNone 2025-03-16; Disturber Stress 2025-03-14; Bbt value 36.6 local 2025-03-14.
   - Expect: Mar 1 Heavy, Mar 2 Light, Mar 3 Medium, Mar 4 Medium; Mar 2 symptoms contain `"Cramps"`, moods contain `"Mood swings"` and `"Anxious"`, note starts with `"Flo note: Felt awful"`; Mar 14 `discharge = "Egg white"`, `temperatureC = 36.6`, `sex = "Protected"`, `libido = "High"`, note contains `"Flo: Disturber: Stress"`; Mar 15 has no discharge, note contains `"Flo: Fluid: Clumpy white"`; Mar 16 is absent; the DrawingPain event lands on Mar 2 from `local_date`, not Mar 1 from `date`.
4. `periodLongerThan15Days_isCutAt15Days` — cycle 2024-01-01..2024-02-15 → 15 flow days, `skipped == 1`.
5. `futureDatesAndEmptyInput` — a cycle starting in the future is skipped and counts one row. A cycle that starts before today and ends after today fills only through today and counts one skipped row. A future event is skipped and counts one row. An empty object returns `Failed` with `import_error_flo_missing`.
6. `notesStopAt1000Characters` — a 2,000-character Flo note yields a 1,000-character note and the import still succeeds.

**`TrackerClueImportTest.kt`**

1. `measurementsList_mapsOptionsAndDeduplicatesTags`
   - Fixture: `[{date:2026-05-01,type:"period",value:{option:"heavy"}}, {date:2026-05-01,type:"pain",value:[{option:"period_cramps"},{option:"breast_tenderness"}]}, {date:2026-05-01,type:"energy",value:[{option:"tired"}]}, {date:2026-05-02,type:"spotting",value:[{option:"brown"}]}, {date:2026-05-02,type:"sex",value:{option:"unprotected_sex"}}, {date:2026-05-02,type:"tags",value:["Seizure","seizure"]}, {date:2026-05-02,type:"tests",value:{option:"ovulation_positive"}}, {date:2026-05-02,type:"discharge",value:{option:"egg_white"}}, {date:2026-05-02,type:"sleep_duration",value:{minutes:430}}]`.
   - Expect: May 1 flow Heavy, symptoms `"Cramps"` and `"Tender breasts"`, mood `"Low energy"`; May 2 flow Spotting, sex `"Unprotected"`, `ovulationTest = "Positive"`, discharge `"Egg white"`, `sleepHours == 7.2`, note `"Clue tags: Seizure"` (one copy), `keptInNotes == 1`.
2. `dailyShapeAndPeriodAliases`
   - Fixture: `{data:[{day:"2026-08-15T00:00:00Z",period:"heavy",pain:["cramps","headache"],tags:["BACK PAIN"],mind:["brain fog","calm"],notes:"rough day"},{day:"2026-08-16T00:00:00Z",period:"very_heavy"},{day:"2026-08-20T00:00:00Z",spotting:"light"}]}`.
   - Expect: Aug 15 Heavy, symptoms Cramps and Headache, note contains `"Clue note: rough day"` and `"Clue tags: BACK PAIN"`; Aug 16 Heavy; Aug 20 Spotting; `unsupported >= 2` for `mind`; no day for unknown values.
3. `encryptedZip_requiresPasswordThenOpens`
   - In the test, build a ZIP with Zip4j containing `ClueExport/measurements.json` with the records from test 1. Encrypt it with password `"testpass"` using AES. Read with `password = null` → `NeedPassword`. Read with `"wrong"` → `Failed` with `import_error_clue_password`. Read with `"testpass"` → `Preview` with the same days as test 1. Repeat the test with standard ZIP encryption.
4. `measurementsObject_andBareArray_bothParse` — wrap the same list from test 1 in `{measurements:[...]}`, then pass the same list as a bare top-level array; both succeed and give the same days as test 1.
5. `badDatesAndUnsupportedTypes` — one record with date `"not-a-date"` counts in `skipped`; types `birth_control_pill`, `resting_heart_rate`, and `pregnancy_positive`, plus a `weight` record with no `kilograms`, count in `unsupported`; no day is created from them;
6. `zipWithoutMeasurements_returnsFailed` — ZIP with only `cycle_settings.json` → `Failed` with `import_error_clue_missing`.
7. `emptyOrNotClue_returnsFailed` — `not json` and `{hello:1}` → `Failed` with `import_error_unsupported`. `[]` and `{measurements:[]}` → `Failed` with `import_error_clue_missing`.

**`TrackerAppleImportTest.kt`** (Robolectric)

Use a helper that builds an `export.xml`, puts it in a ZIP as `apple_health_export/export.xml`, and opens it with a byte stream. Include `sourceName` and other attributes to match real files. The XML contains:

- MenstrualFlow Light on `2026-11-28 07:30:00 +0000`; Heavy on `2026-11-29`; Medium spanning `2026-12-01 08:00:00 +0000` to `2026-12-03 08:00:00 +0000`; Unspecified on `2026-12-05`; None on `2026-12-06`; future Light on `2099-01-01`.
- IntermenstrualBleeding on `2026-11-30`.
- CervicalMucusQuality EggWhite on `2026-11-28`; Dry on `2026-12-01`.
- OvulationTestResult LuteinizingHormoneSurge on `2026-11-29`; Indeterminate on `2026-11-30`.
- BasalBodyTemperature `36.6` unit `degC` on `2026-11-28`; `97.7` unit `degF` on `2026-11-29`; `20.0` unit `degC` on `2026-11-30`; `36.4` unit `degC` at `2026-12-10 23:30:00 -0800`.
- BodyMass `60` unit `kg` on `2026-11-28`; `132.277` unit `lb` on `2026-11-29`.
- SexualActivity on `2026-11-28` with `<MetadataEntry key="HKMetadataKeySexualActivityProtectionUsed" value="1"/>`; on `2026-11-29` with value `0`; on `2026-11-30` with no metadata.
- One StepCount record with value 12345, one Workout element, and one MenstrualFlow record with a bad date.

Tests:

1. `zipExport_importsCycleRecordsOnly` — Nov 28 Light flow, discharge `"Egg white"`, temp 36.6, weight 60.0, sex `"Protected"`; Nov 29 Heavy flow, temp 36.5, weight 60.0, sex `"Unprotected"`, ovulationTest Positive; Nov 30 flow Spotting, no sex, no temp; Dec 1–3 Medium flow each day, Dec 1 discharge `"None"`; Dec 5 Medium flow (Unspecified) with note `"Apple: Flow amount was not specified"` and `keptInNotes == 1`; Dec 6 has no day alone; Dec 10 has temp 36.4 and no Dec 11 day; no 2099 day; `unsupported == 3` (Indeterminate test, 20 °C temp, sex with no metadata); `skipped == 2` (future day and bad date); StepCount and Workout are ignored and do not add to skipped or unsupported.
2. `rawExportXml_isAccepted` — pass the same XML bytes without a ZIP; result is the same.
3. `symbolicAndNumericValues_match` — use `HKCategoryValueMenstrualFlowHeavy`, `4`, `"Light"`, and `2` in separate records; all map as the table says.
4. `zipWithoutExportXml_returnsFailed` — ZIP with `other.xml` → `Failed` with `import_error_apple_zip`.
5. `largeExport_streamsWithoutReadingAll` — generate 2,000 StepCount records and 10 flow records. Assert only the flow days are returned and the parser does not throw. Do not assert a time limit; this is a functional guard against DOM parsing.

**`TrackerFileImportTest.kt`**

1. `detectsFloJson_clueJson_clueZip_appleZip_rawXml` — each shape reaches the correct parser.
2. `plainTxt_returnsFloTxtMessage` — a `.txt` file with plain prose → `Failed` with `import_error_flo_txt`.
3. `pdf_returnsApplePdfMessage` — bytes starting with `%PDF` → `Failed` with `import_error_apple_pdf`.
4. `unknownBytes_returnsUnsupported` — `hello` → `Failed` with `import_error_unsupported`.
5. `overSizeJson_returnsTooLarge` — a stream over 20 MB → `Failed` with `import_error_too_large`.

**`TrackerImportTest.kt` (extend)**

1. Keep every existing CSV test passing.
2. `merge_fillsEveryEmptyField` — existing day has only a flow; imported day has symptoms, moods, discharge, sex, ovulation test, temperature, weight, sleep, libido, note, and a different flow. Expect the existing flow to stay and every empty field to fill.
3. `merge_existingSetsAndNoteWin` — existing symptoms and note stay; imported fills only empty fields.
4. `merge_isIdempotent` — merge the same imported list twice; the second result is empty.
5. `importLogs_ignoresFutureDates` — use a fake or existing repository test pattern if present; otherwise cover the filter through `TrackerImport.merge` plus the existing ViewModel code review. If no ViewModel test harness exists, do not add a large new one; note it in the report.

**Manual import checks (device or emulator):**

- Choose a Flo JSON, a Clue encrypted ZIP, an Apple `export.zip`, and a CSV. Confirm each preview and import.
- Enter a wrong Clue password, then the right one. Confirm the screen stays on the preview path and does not lose the file.
- Turn on airplane mode. Repeat one import. It must work because nothing uses the network.
- Import the same file twice. Confirm the second import does not overwrite a day that already has a manual log or note.

---

## 4. Workstream B: safer prediction wording

### B1. Logic rules

1. **Remove the chance score.** Delete `PregnancyChance` from `domain/Models.kt`, the `chance` field from `CyclePrediction`, and the chance `when` block in `CyclePredictor.predict`. Update every test that reads `prediction.chance`. No screen, summary or export may show Low/Medium/High chance.
2. **Keep late fields internal only.** `isLate` and `lateDays` may stay in `CyclePrediction` if the predictor needs them. Do not show the word "late", a late day count, or "past predicted" in any prediction UI, notification, summary or export. The UI says "Not logged yet" after the middle estimate passes.
3. **Add one availability flag.** On `CyclePrediction`, add:

   ```kotlin
   val fertilityEstimateAvailable: Boolean get() = certainty != PredictionCertainty.IRREGULAR
   ```

   Do not change the thresholds that set `certainty`. `SETTINGS` (fewer than 2 complete cycles) still shows a fertile-window range based on settings. `IRREGULAR` hides fertile and ovulation estimates completely.
4. **Hide fertile flags when irregular.** In `CyclePredictor.statusFor`, when `prediction.certainty == PredictionCertainty.IRREGULAR`, return `isFertile = false`, `isFertileRange = false` and `isPredictedOvulation = false` for every date. Keep the predicted period flags and cycle day. Logged days still show the user's own data.
5. **Use ranges everywhere.** Every fertile or ovulation estimate in the UI must use the range fields (`fertileEarliest`..`fertileLatest`, `ovulationEarliest`..`ovulationLatest`) or the period range. Do not show `fertileStart`..`fertileEnd` as a "Most likely" window. Do not show `ovulation` as a single fixed day in the fertile-window card, ring subline, summaries or forecast list.
6. **Ring visual.** When fertility is shown, draw the sage fertile arc from `fertileEarliest` to `fertileLatest`, and place the ovulation marker at the middle of `ovulationEarliest`..`ovulationLatest`. When `fertilityEstimateAvailable` is false, pass `showFertility = false`. Do not draw the sage arc or ovulation dot.
7. **Where to apply the flag:**
   - Today: `showFertility = goal.showsFertility && prediction.fertilityEstimateAvailable` for the ring, legend, fertile card, TTC banner and ovulation countdown.
   - Calendar: `showFertility = goal.showsFertility && prediction.fertilityEstimateAvailable` for legend, markers, month summary and Coming up.
   - Summaries: use `prediction.fertilityEstimateAvailable`. In `DataSummary`, also respect `goal.showsFertility`: no fertile or ovulation lines for goals that do not show fertility.
8. **No fertile estimate branch.** On Today, replace `FertileWindowCard` with a small `FertilityUnavailableCard` when `goal.showsFertility` is true and `fertilityEstimateAvailable` is false. It has the title "Fertile window · not estimated", the body about varying cycles and the footer "Willow is not a contraceptive method." Do not show the TTC inside-window banner in this state. Show the TTC irregular sentence instead.
9. **Settings-only history.** When certainty is `SETTINGS`, show the range but title it "Fertile window · estimate from your settings". Remove "Most likely" copy. Ovulation is a range.
10. **TTC banner condition.** Replace `prediction.chance == PregnancyChance.HIGH` with: fertility is available, and `today` is inside `fertileEarliest..fertileLatest` inclusive. Use the new copy in B2.
11. **Calendar month summary.** If `goal.showsFertility` is true and fertility is unavailable, show the no-fertility month summary string with the estimated period day count. It replaces the usual two-count summary. A month with zero period days can show "0 estimated period days in [month]. No fertile-window estimate, because your cycles vary too much."
    **PredictionBasisCard callers.** Change the signature to `PredictionBasisCard(prediction: CyclePrediction, showFertility: Boolean, modifier: Modifier = Modifier)`. Today and Cycles pass `goal.showsFertility && prediction.fertilityEstimateAvailable`. When `showFertility` is true, show the two-range line. When `showFertility` is false and `certainty == IRREGULAR`, show the no-fertility line. When `showFertility` is false for any other reason (contraception-only goal), show only the period range line.
12. **Coming up list.** For k = 1..3, compute the period range from the earliest and latest cycle lengths, as the code does now. When fertility is available, also compute the ovulation range from `cycleStart + earliestCycle - luteal` to `cycleStart + latestCycle - luteal`, clamped to at least 7 days after the cycle start (same minimum as the predictor). Show both ranges. When fertility is unavailable, show only the period estimate.
13. **Clinic and data summary text.** Use these exact plain-text lines:

   ```text
   Next period estimate: <range> (middle estimate <short date>)
   Fertile window estimate: <fertileEarliest..fertileLatest>
   Ovulation estimate: <ovulationEarliest..ovulationLatest>
   ```

   For irregular cycles, replace the last two lines with:

   ```text
   Fertile window: not estimated (cycles vary too much)
   ```

   In `DataSummary`, change `Predicted next period: <date>` to `Next period estimate: <range>`. Change `Predicted ovulation: <date>` and `Predicted fertile window: <start..end>` to `Ovulation estimate: <range>` and `Fertile window estimate: <range>` only when `goal.showsFertility && prediction.fertilityEstimateAvailable`. When `goal.showsFertility` is true and fertility is unavailable, print only `Fertile window: not estimated (cycles vary too much)`. When `goal.showsFertility` is false, print neither fertile nor ovulation lines.

### B2. Exact prediction copy changes

Search the code for the exact old text and replace it. Add these keys to `strings.xml` and use them from Compose and domain labels.

| Where / key | Old copy | New copy |
|---|---|---|
| `strings.xml` `prediction_basis_late` | `Today is past the middle estimate. That is common when cycles vary. A new period starts when you log it.` | `The estimate has passed. That is common when cycles vary. A new period starts when you log it.` |
| `strings.xml` `prediction_basis_footer` | `These dates are estimates, not facts. Willow is not contraception.` | `These dates are estimates, not facts. Willow is not a contraceptive method.` |
| `strings.xml` `contraception_body` | `This mode tracks your periods and reminders only. It shows no fertile window and no chance-of-pregnancy estimate.` | `This mode tracks your periods and reminders only. It shows no fertile window and no ovulation estimate.` |
| `strings.xml` `contraception_note` | `Willow is not contraception. Talk to a GP, sexual health clinic or pharmacy about birth control that suits you.` | `Willow is not a contraceptive method. Talk to a GP, sexual health clinic or pharmacy about birth control that suits you.` |
| `Models.kt` `Goal.CONTRACEPTION_ONLY` description | `Track your periods and get reminders. No fertile window and no chance-of-pregnancy estimate.` | `Track your periods and get reminders. No fertile window and no ovulation estimate.` |
| `Models.kt` `PredictionCertainty.IRREGULAR` label | `History is too irregular to predict well` | `Cycles vary too much for a reliable estimate` |
| `strings.xml` `legend_predicted` | `Predicted` | `Estimate` |
| `strings.xml` `legend_fertile` | `Fertile (estimate)` | `Fertile window (estimate)` |
| `strings.xml` `legend_ovulation` | `Ovulation` | `Estimated ovulation` |
| `strings.xml` `calendar_day_status_predicted` | `predicted period` | `estimated period day` |
| `strings.xml` `calendar_day_status_fertile` | `fertile day, estimate` | `fertile-window day, estimate` |
| `strings.xml` `calendar_day_status_ovulation` | `estimated ovulation` | `estimated ovulation day` |
| `strings.xml` `calendar_month_summary` | `%1$d predicted period days and %2$d fertile days in %3$s.` | `%1$d estimated period days and %2$d fertile-window days in %3$s.` |
| `strings.xml` `calendar_month_empty` | `No predicted period or fertile days in %1$s. Look at a month closer to today.` | `No estimated period or fertile-window days in %1$s. Look at a month closer to today.` |
| `strings.xml` `calendar_next_periods` | `Next predicted periods` | `Next period estimates` |
| `strings.xml` `calendar_estimate_fertility` | `Estimate %1$s · ovulation around %2$s` | `Period estimate %1$s · ovulation estimate %2$s` |
| `strings.xml` `calendar_estimate` | `Estimate %1$s` | `Period estimate %1$s` |
| `strings.xml` `ring_late` | `Period is late` | `Period not logged yet` |
| `strings.xml` `ring_late_sub` | `%1$s past predicted` | `Estimate was %1$s` (pass the period range) |
| `strings.xml` `ring_ovulation_in` | `Ovulation in %1$d days` | `Estimated ovulation in %1$d days` |
| `strings.xml` `ring_ovulation_tomorrow` | `Ovulation tomorrow` | `Estimated ovulation tomorrow` |
| `strings.xml` `ring_ovulation_today` | `Ovulation today` | `Estimated ovulation today` |
| `strings.xml` `ring_ovulation_peak` | `Peak of fertile window` | `Peak of estimated fertile window` |
| `TodayScreen.kt` hero top label | `Chance of pregnancy: ${prediction.chance.label}` | Delete the text. Leave the row with the phase pill and spacer; do not add a replacement score. |
| `TodayScreen.kt` hero pill | `${phase.label} phase` | Keep for regular history. When fertility is unavailable, show `Irregular history` in the same pill position. |
| `TodayScreen.kt` ring legend | `Period`, `Fertile`, `Ovulation` | Keep `Period`; change `Fertile` to `Fertile window` and `Ovulation` to `Estimated ovulation`. Hide both fertility legends when unavailable. |
| `TodayScreen.kt` TTC in-window message | `Today is inside your estimated fertile window. Trying every 1–2 days gives the best chance.` | `Today is inside your estimated fertile window. Trying every 1–2 days can raise the chance of pregnancy.` |
| `TodayScreen.kt` TTC outside-window message | `Your fertile window is estimated as ${DateMath.formatRange(prediction.fertileEarliest, prediction.fertileLatest)}.` | `Your fertile window estimate is %1$s.` (same range argument) |
| `TodayScreen.kt` TTC irregular message | — | `Your cycles vary too much for a fertile-window estimate. Willow cannot say which days are fertile.` |
| `TodayScreen.kt` countdown card label | `Next period` | `Next period estimate` |
| `TodayScreen.kt` late headline | `DateMath.formatDays(prediction.lateDays) + " late"` | `Not logged yet` (date line keeps `Estimate [range]`) |
| `TodayScreen.kt` ovulation countdown label | `Ovulation` | `Ovulation estimate`; hide this card when fertility is unavailable |
| `TodayScreen.kt` fertile card title | `Fertile window · estimate` | `Fertile window · estimate from your settings` when `certainty == SETTINGS`; otherwise `Fertile window · estimate from your cycles` |
| `TodayScreen.kt` fertile card subline | `Most likely ${DateMath.formatRange(prediction.fertileStart, prediction.fertileEnd)} · ovulation estimated around ${DateMath.formatLong(prediction.ovulation)}.` | `Ovulation estimate: ${DateMath.formatRange(prediction.ovulationEarliest, prediction.ovulationLatest)}.` |
| `TodayScreen.kt` chance chip | `${prediction.chance.label} chance (est.)` | Delete the chip and its `Surface`. |
| `TodayScreen.kt` fertile card footer (TTC) | `Most fertile days are the three days before ovulation and ovulation day itself. This is an estimate, not contraception.` | `Most fertile days are the three days before ovulation and ovulation day itself. This is an estimate. Willow is not a contraceptive method.` |
| `TodayScreen.kt` fertile card footer (other) | `Fertile days are an estimate from your logged dates. They are never certain, and Willow is not contraception.` | `Fertile days are an estimate from your logged dates. They are never certain. Willow is not a contraceptive method.` |
| `TodayScreen.kt` new irregular card | — | Title `Fertile window · not estimated`; body `Your recent cycles vary too much for a reliable fertile-window estimate. Willow will show one again when your cycles are steadier.`; footer `Willow is not a contraceptive method.` |
| `TodayScreen.kt` new TTC irregular card | — | Use the TTC irregular message above in the sage banner. |
| `PredictionBasisCard.kt` range line | Always `R.string.prediction_basis_ranges` | Use `prediction_basis_ranges` when `showFertility` is true. Use new key `prediction_basis_ranges_no_fertility` = `Next period estimate: %1$s. No fertile-window estimate, because your cycles vary too much.` when `showFertility` is false and `certainty == IRREGULAR`. Use new key `prediction_basis_ranges_period_only` = `Next period estimate: %1$s.` for a goal that does not show fertility. |
| `ui/components/Common.kt` late ring subline | `DateMath.formatDays(prediction.lateDays)` passed to `ring_late_sub` | Pass `DateMath.formatRange(prediction.nextPeriodEarliest, prediction.nextPeriodLatest)` to `ring_late_sub`. |
| `TodayScreen.kt` bottom disclaimer | `Willow predictions are estimates based on the dates you log. They are not medical advice, and Willow is not contraception.` | `Willow predictions are estimates based on the dates you log. They are not medical advice. Willow is not a contraceptive method.` |
| `PredictionBasisCard.kt` late note | `prediction_basis_late` | Keep the key with the new text from the first row. |
| `ClinicSummary.kt` fertile lines | `Estimated fertile window: ... estimated ovulation <single date>` | `Fertile window estimate: <range>` and `Ovulation estimate: <range>`, or `Fertile window: not estimated (cycles vary too much)` when irregular. |
| `DataSummary.kt` prediction lines | `Predicted next period: <date>`, `Predicted ovulation: <date>`, `Predicted fertile window: <range>` | Rules in B1 step 13. |
| `Tips.kt` trying-to-conceive tip | `Regular sex every one to two days across the fertile window gives the best chance.` | `Regular sex every one to two days across the fertile window can raise the chance of pregnancy.` |
| `HelpContent.kt` predictions answer | Current 4-sentence answer in `HelpContent.kt` | `Willow looks at the first day of each period you log and the time between them. With 2 or more complete cycles it averages your last 6 cycles. Without enough history it uses the cycle length in Settings. Every estimate has a range and a reason. If your logged cycles vary too much, Willow shows the period estimate only and hides the fertile window and ovulation estimate. Predictions are estimates, not medical advice. Willow is not a contraceptive method.` |
| `HelpContent.kt` predictions keywords | `predict estimate average cycle period late range confidence` | `predict estimate average cycle period range confidence irregular fertile ovulation` |

**New string keys to add** (exact text):

| Key | Text |
|---|---|
| `hero_irregular_pill` | `Irregular history` |
| `today_period_not_logged` | `Not logged yet` |
| `today_next_period_label` | `Next period estimate` |
| `today_ovulation_label` | `Ovulation estimate` |
| `today_fertile_settings_title` | `Fertile window · estimate from your settings` |
| `today_fertile_history_title` | `Fertile window · estimate from your cycles` |
| `today_ovulation_estimate` | `Ovulation estimate: %1$s.` |
| `today_fertile_irregular_title` | `Fertile window · not estimated` |
| `today_fertile_irregular_body` | `Your recent cycles vary too much for a reliable fertile-window estimate. Willow will show one again when your cycles are steadier.` |
| `today_fertile_irregular_footer` | `Willow is not a contraceptive method.` |
| `today_ttc_inside_window` | `Today is inside your estimated fertile window. Trying every 1–2 days can raise the chance of pregnancy.` |
| `today_ttc_outside_window` | `Your fertile window estimate is %1$s.` |
| `today_ttc_irregular` | `Your cycles vary too much for a fertile-window estimate. Willow cannot say which days are fertile.` |
| `today_fertile_footer_ttc` | `Most fertile days are the three days before ovulation and ovulation day itself. This is an estimate. Willow is not a contraceptive method.` |
| `today_fertile_footer_other` | `Fertile days are an estimate from your logged dates. They are never certain. Willow is not a contraceptive method.` |
| `prediction_basis_ranges_no_fertility` | `Next period estimate: %1$s. No fertile-window estimate, because your cycles vary too much.` |
| `prediction_basis_ranges_period_only` | `Next period estimate: %1$s.` |
| `calendar_month_summary_no_fertility` | `%1$d estimated period days in %2$s. No fertile-window estimate, because your cycles vary too much.` |

Remove any now-unused string such as the old chance label if one exists. Do not leave dead references to `prediction.chance` or `PregnancyChance`.

### B3. Prediction acceptance tests

**Update existing tests**

- `CyclePredictorTest`: remove every `prediction.chance` assertion and the `PregnancyChance` import. The remaining phase and cycle-day tests must still pass.
- `PredictionRangeTest`: keep the range and certainty tests. Update `calendarStatus_marksTheRangeAroundTheEstimate` to use a steady or non-irregular history. Add the irregular case below.
- Any test, screenshot helper or preview that references `chance` must compile without it. Do not leave a compatibility field just to keep a test green.

**Add to `CyclePredictorTest.kt` or `PredictionRangeTest.kt`**

1. `irregularHistory_hidesFertilityFlags` — use three logged period starts in the recent past whose gaps vary by more than 7 days (for example, today minus 93, 62 and 20 days). Assert `certainty == PredictionCertainty.IRREGULAR`, `fertilityEstimateAvailable == false`, and for several unlogged dates after today `statusFor(...)` returns `isFertile == false`, `isFertileRange == false` and `isPredictedOvulation == false`. Assert the predicted period flags still mark the next period range. Assert an existing logged day still shows the logged flow.
2. `steadyHistory_keepsFertilityRange` — use 28-day and 29-day cycles. Assert `fertilityEstimateAvailable == true`, `fertileEarliest == ovulationEarliest.minusDays(5)`, `fertileLatest == ovulationLatest`, and at least one day in the fertile range returns `isFertile == true`.
3. `settingsOnlyHistory_keepsSettingsRange` — no period logs, goal TRACK_CYCLE. Assert `certainty == PredictionCertainty.SETTINGS`, `fertilityEstimateAvailable == true`, and the period and fertile range fields cover the middle estimate.
4. `variationWithinSevenDays_doesNotHideFertility` — use two cycles that differ by 5 days. Assert certainty is not IRREGULAR and `fertilityEstimateAvailable == true`. This guards against over-hiding.

**New `PredictionCopyTest.kt` (Robolectric)**

Load each key with `context.getString(...)` and assert the exact text from B2. Include the format strings with sample arguments, for example:

- `ring_late` → `Period not logged yet`.
- `ring_late_sub` with `"2–6 Jan"` → `Estimate was 2–6 Jan`.
- `ring_ovulation_in` with `3` → `Estimated ovulation in 3 days`.
- `legend_predicted` → `Estimate`; `legend_ovulation` → `Estimated ovulation`.
- `calendar_next_periods` → `Next period estimates`.
- `prediction_basis_ranges_no_fertility` with `"2–6 Jan"` → `Next period estimate: 2–6 Jan. No fertile-window estimate, because your cycles vary too much.`
- `prediction_basis_ranges_period_only` with `"2–6 Jan"` → `Next period estimate: 2–6 Jan.`
- `today_ttc_inside_window` → the new TTC sentence.
- `prediction_basis_footer` → `These dates are estimates, not facts. Willow is not a contraceptive method.`
- `PredictionCertainty.IRREGULAR.label` → `Cycles vary too much for a reliable estimate`.
- `Goal.CONTRACEPTION_ONLY.description` → `Track your periods and get reminders. No fertile window and no ovulation estimate.`

Also assert that none of these user-facing strings contain `"late"`, `"Chance of pregnancy"`, `"chance (est.)"`, `"Most likely"`, `"past predicted"`, or `"predicted period"` (case-insensitive): all keys listed in the B2 change table plus all new keys. Keep the TTC sentence with "raise the chance of pregnancy": that is a health statement, not a personal score.

**New `PredictionSummaryTest.kt`**
1. `clinicSummary_regular_usesRanges` — build a clinic report with steady cycles. Assert it contains `Next period estimate: `, `Fertile window estimate: ` and `Ovulation estimate: `, and does not contain `Estimated fertile window:` or `estimated ovulation `. Assert it contains the fertile range and the ovulation range.
2. `clinicSummary_irregular_omitsFertileAndOvulation` — with an irregular prediction, assert it contains `Fertile window: not estimated (cycles vary too much)`, does not contain `Fertile window estimate:`, `Ovulation estimate:` or `Estimated fertile window:`.
3. `dataSummary_irregularAndGoals` — goal TRACK_CYCLE + irregular: contains `Next period estimate: ` and `Fertile window: not estimated (cycles vary too much)`, and no `Ovulation estimate:` line. Goal CONTRACEPTION_ONLY + steady: no fertile or ovulation lines. Goal TRACK_CYCLE + steady: contains both range lines.
4. `tryingToConceiveTip_hasNewWording` — `Tips` contains the new sentence and not `gives the best chance`.
5. `helpPredictions_answerHasNoLateOrContraceptionClaim` — the predictions Help entry contains the new irregular sentence and ends with `Willow is not a contraceptive method.`; it does not contain `late` or `not contraception`.

**Manual prediction checks (device or emulator):**

- Today with steady cycles: no "Chance of pregnancy" label, no "X late", no "Most likely" text, no chance chip. The fertile card shows the fertile range and an ovulation range. The ring text says "Estimated ovulation ...".
- Today with irregular cycles: the pill says "Irregular history"; the ring shows the period estimate and no sage arc, legend or ovulation countdown; the fertile card is replaced by the "not estimated" card; the prediction basis card shows the no-fertility range line and the new certainty badge. Rotate and use large font: no text overlap.
- Today in contraception-only mode: still no fertile or ovulation UI, and no chance wording.
- Switch to Trying to conceive: inside the fertile range the banner uses the new sentence; outside it uses the range sentence; with irregular cycles it shows the irregular sentence.
- Calendar with steady cycles: legends and day descriptions use the new words. With irregular cycles: no fertile markers or fertility legend, no ovulation estimate in Coming up, and the month summary uses the no-fertility line.
- Open Share summary and the clinician PDF for both steady and irregular cases. Check the plain-text lines in B1 step 13.

---

## 5. Workstream C: off-phone encrypted backup

Goal: a second encrypted copy can live in a folder the user chooses. That folder can be on a memory card, a computer-mounted drive, or a cloud drive the user controls. The phone can be lost, stolen or reset, and the user can still restore. Willow still has no account and no cloud service of its own.

### C1. State and shared backup runner

Add to `PrivacySettings` and its DataStore mapping in `data/ProfileRepository.kt`:

```kotlin
val offPhoneBackupFolderUri: String? = null,
val offPhoneBackupFolderLabel: String? = null,
val offPhoneBackupLastDay: Long? = null,
val offPhoneBackupFailedDay: Long? = null,
```

Add the matching DataStore keys and clear a key when its value is null, the same way the code handles `autoBackupLastDay`. Keep these rules:

- `autoBackupLastDay` means the last successful copy in Willow's private storage on this phone.
- `offPhoneBackupLastDay` means the last successful copy in the chosen folder.
- `offPhoneBackupFailedDay` is the epoch day of the last failed folder copy. Clear it on the next success.
- Never store the passphrase in DataStore or in a backup file. Keep using `PassphraseVault` and `EncryptedBackup`.
- `BackupCodec` and `EncryptedBackup` formats do not change. The folder file is the same envelope and the same JSON as the local automatic backup. Its name is `willow-backup-YYYY-MM-DD.willowbackup`.

Create `data/OffPhoneBackup.kt`:

```kotlin
object OffPhoneBackup {
    const val FILE_PREFIX = "willow-backup-"
    const val FILE_SUFFIX = ".willowbackup"
    const val KEEP = 3
    fun fileName(date: LocalDate): String
    fun filesToDelete(existingNames: List<String>, keep: Int = KEEP): List<String>
}
```

`filesToDelete` must only match names with the exact form `willow-backup-YYYY-MM-DD.willowbackup` and a valid date. A name such as `willow-backup-x.willowbackup` is not a match. Return the oldest names beyond the newest 3, sorted by name. Never touch any other file in the user's folder. Keep this pure logic in `OffPhoneBackup` so it is unit tested.

Put folder file access behind a small interface so the pure logic can use a fake in tests:

```kotlin
interface BackupFolder {
    fun listNames(): List<String>
    fun writeText(fileName: String, text: String): Boolean
    fun readText(fileName: String): String?
    fun rename(fileName: String, newName: String): Boolean
    fun delete(fileName: String): Boolean
}
```

Implement `SafBackupFolder(context, treeUri)` with `DocumentFile.fromTreeUri`. Keep the write sequence in the pure helper `OffPhoneBackup.write(folder: BackupFolder, fileName: String, text: String): Boolean` so unit tests can call it with a fake folder. The write must be safe:

1. Create or overwrite a temp file named `willow-backup-YYYY-MM-DD.tmp` in the folder. Write the UTF-8 encrypted text. Flush and close.
2. Read back the temp file and check its byte count and content match. If not, delete the temp file and return failure. The old good copy must still exist.
3. Delete an existing final file with today's name only after the temp file is verified. Rename the temp file to `willow-backup-YYYY-MM-DD.willowbackup`. If rename fails, copy the verified bytes into a new final file, then delete the temp file. If the copy fails, delete the partial final file and return failure.
4. After a successful write, list the folder and delete only the old names from `OffPhoneBackup.filesToDelete`. Prune failure is not fatal to the backup itself.
5. On any exception, delete only temp files Willow created and return failure. Never delete unrelated files.

Create `data/BackupRunner.kt`. It is the one place that encrypts and writes a backup. Use it from the ViewModel, the worker and the manual button.

```kotlin
sealed interface BackupRunResult {
    data object Disabled : BackupRunResult
    data object NotDue : BackupRunResult
    data object NoPassphrase : BackupRunResult
    data class Done(
        val localWritten: Boolean,
        val folderWritten: Boolean,
        val folderFailed: Boolean,
        val folderNotChosen: Boolean
    ) : BackupRunResult

    data class LocalFailed(val folderWritten: Boolean) : BackupRunResult
}
```

`suspend fun runIfDue(context: Context, container: AppContainer, force: Boolean = false): BackupRunResult` must:

1. Read privacy settings from `container.repository.privacyFlow.first()`. Return `Disabled` when `autoBackupEnabled` is false.
2. Compute `localDue = AutoBackup.isDue(privacy.autoBackupLastDay, today, interval)`. Compute `folderDue = folderUri != null && AutoBackup.isDue(privacy.offPhoneBackupLastDay, today, interval)`. Return `NotDue` when `!force && !localDue && !folderDue`.
3. Unwrap the passphrase with `PassphraseVault.unwrap(context)`. If null, return `NoPassphrase` and do not crash.
4. Build the backup JSON from the current database and profile with the same code the ViewModel uses today: `container.logDao.getAll()`, the profile and reminder settings from the repository, then `BackupCodec.encode(...)`. Use the existing Room entity mapping. Encrypt once with `EncryptedBackup.encrypt(json, passphrase)`.
5. Write the local file when `force || localDue || folderUri == null` is true. Keep the current local directory, file name (`AutoBackup.fileName(today)`), and newest-3 rule. On success update `autoBackupLastDay` and save it through `container.repository.updatePrivacy`. If the local write fails, still try the folder copy when it is due, then return `LocalFailed`.
6. If `folderUri != null` and `(force || folderDue)`, write the same encrypted text to the folder. On success update `offPhoneBackupLastDay = today.toEpochDay()` and clear `offPhoneBackupFailedDay`; on failure set `offPhoneBackupFailedDay = today.toEpochDay()` and leave `offPhoneBackupLastDay` unchanged. Return `Done` with the flags.
7. Never throw to the caller. Never log the passphrase, the plain JSON or a note. Provide an internal overload of `runIfDue` that accepts a `BackupFolder`, a fixed `LocalDate`, and the settings, dao and profile sources. The public function calls it. `BackupRunnerTest` uses this overload.

Replace the body of `MainViewModel.writeAutoBackup` and `runAutoBackupIfDue` with calls to `BackupRunner`. Keep the existing triggers: app foreground, onboarding and the log actions that call `runAutoBackupIfDue()`. Add a public `backUpNow()` that calls `BackupRunner.runIfDue(..., force = true)` on `Dispatchers.IO` and shows one toast from the C5 copy table.

Put the schedule calls in `data/OffPhoneBackupScheduler.kt` with two functions: `sync(context, enabled, intervalDays, hasFolder)` and `cancel(context)`. `sync` enqueues the periodic work only when `enabled && hasFolder`; otherwise it cancels it. Call `sync` after every change to enabled state, interval, or folder, and call `cancel` on disable or folder removal. Tests call `sync` and `cancel` directly.

Add `data/OffPhoneBackupWorker.kt` (`CoroutineWorker`):

- In `doWork`, get `(applicationContext as WillowApp).container` and call `BackupRunner.runIfDue(applicationContext, container)`.
- Return `Result.success()` for `Disabled`, `NotDue`, `NoPassphrase`, `LocalFailed`, and `Done` without a folder failure. Return `Result.retry()` only when `Done.folderFailed == true`. A missing folder is not a failure.
- Schedule it only when automatic backup is on and a folder is set. Use unique work name `willow-offphone-backup` with `PeriodicWorkRequestBuilder<OffPhoneBackupWorker>(intervalDays.toLong(), TimeUnit.DAYS)` and `ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE`. Reschedule when the interval or folder changes. Cancel it when automatic backup turns off or the folder is removed. Do not add a new boot receiver; WorkManager handles reboot.
- The existing on-open and after-log check stays as a catch-up. A folder copy can run on the same day as a local copy. The 3 local files and the 3 folder files are separate sets.

`disableAutoBackup()` keeps its current behavior: clear the sealed passphrase, turn the flag off, and cancel the worker. Keep the folder URI and label so the user can turn backup on again without picking the folder again. Existing files stay in the folder.

### C2. Folder picker UI

In `ui/SettingsScreen.kt`, add:

```kotlin
val folderLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocumentTree()
) { uri -> /* handle folder */ }
```

When a folder comes back:

1. Call `contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)`. If this throws or fails, show the toast **"Could not keep access to that folder. Choose it again."** and do not save the URI.
2. If an old folder URI exists and is different, release its persistable permission after the new one is saved.
3. Get the label from `DocumentFile.fromTreeUri(context, uri)?.name`; fall back to `"Backup folder"`.
4. Call `viewModel.setOffPhoneBackupFolder(uri.toString(), label)`. This stores the URI and label, reschedules the worker, and runs `backUpNow()` once when automatic backup is on. Show the toast **"Backup folder set. Willow will copy each encrypted backup there."**

When the user removes the folder, show a confirmation dialog. On confirm, release the persisted URI permission, clear the folder URI, label, last-folder day and failure day, cancel the worker, and leave every file in the folder untouched. Do not delete user files.

Add the folder choice after the automatic backup switch is on and a passphrase exists. The user can skip it. The status and buttons are in the Encrypted backup card.

### C3. Restore from the folder

The existing **Restore from backup** button already opens any file and handles both plain and encrypted backups. Keep that flow and its confirm dialog. It works for a file in the chosen folder because the system picker can browse that folder. Check these details:

- The picker accepts `application/octet-stream` and `*/*`, so `.willowbackup` files are visible.
- The existing size cap `BackupCodec.MAX_CHARS` stays.
- A folder file opens with the passphrase dialog. A wrong passphrase shows the existing plain error and does not replace data.
- Restoring replaces logs, profile and reminder settings, as today. It must not clear `offPhoneBackupFolderUri`, `offPhoneBackupFolderLabel`, `autoBackupEnabled`, the interval, or the sealed passphrase. The folder choice belongs to this phone, not to the backup file.
- After a successful restore, update the reminder schedule and the on-screen state as today. Do not show old cycle data before the confirm tap.
- Add the hint copy in C5 near the button.

A user who reinstalls Willow starts with no folder choice and no passphrase. They tap Restore from backup, browse to the folder file, enter the passphrase, and confirm. This must work with no network.

### C4. Reminder and Help consistency

The backup reminder may still use `autoBackupLastDay`. Change the full-detail notification text to tell the user to open Willow and check or run the backup. If a folder is set and its copy is stale, the Settings card shows the warning. Do not add a new notification channel.

### C5. Backup copy changes (exact)

| Where / key | Old copy | New copy |
|---|---|---|
| `SettingsTail.kt` section label | `Encrypted local backup` | `Encrypted backup` |
| `SettingsTail.kt` switch subtitle | `Saves an encrypted backup in Willow's private storage on this phone on a schedule. Copy or share it to another place yourself.` | `Saves an encrypted backup on this phone and, if you choose a folder, a second copy there. The folder copy can protect you if the phone is lost.` |
| `SettingsTail.kt` local status | `Last automatic backup: <date>` / `No automatic backup has run yet.` | `On this phone: <date>` / `On this phone: No backup yet.` |
| `SettingsTail.kt` folder status | — | No folder: `In your folder: No folder chosen.` With folder and no copy: `In your folder: No copy yet · <folder label>` With folder and copy: `In your folder: <date> · <folder label>` |
| `SettingsTail.kt` folder failure warning | — | `The last copy to your folder failed on <date>. Check that the folder is available, then tap Back up now or choose the folder again.` Show in the warning color when `offPhoneBackupFailedDay != null`. |
| `SettingsTail.kt` folder button | — | `Choose backup folder` when no folder is set; `Change backup folder` when one is set. |
| `SettingsTail.kt` remove button | — | `Remove folder` text button when a folder is set. |
| `SettingsTail.kt` manual button | — | `Back up now` |
| `SettingsTail.kt` share button | `Share latest encrypted backup` | Keep. |
| `SettingsTail.kt` share empty toast | `No automatic backup exists yet. Turn the backup on, or wait for the next scheduled one.` | `No automatic backup exists yet. Turn on automatic backup or tap Back up now.` |
| `SettingsTail.kt` footer | `The backup is locked with your passphrase (PBKDF2 and AES-256-GCM). Willow keeps the passphrase sealed on this phone so the schedule can run. If you lose the passphrase, the backup cannot be opened. Restore from backup above asks for the passphrase.` | `Every backup is locked with your passphrase (PBKDF2 and AES-256-GCM). Willow keeps the passphrase sealed on this phone so automatic backups can run. You need the passphrase to restore on another phone or after a reinstall. If you lose the passphrase, the backup cannot be opened.` |
| `SettingsTail.kt` second footer line | — | `A folder on this phone is still on this phone. To protect against phone loss, choose a folder on a memory card or in a cloud drive you control.` |
| `SettingsScreen.kt` passphrase dialog footer | `Willow keeps the passphrase sealed on this phone so the automatic backup can run. On another phone you must type it to restore. Write it down somewhere safe.` | `Willow keeps the passphrase sealed on this phone so automatic backups can run. On another phone, or after you reinstall Willow, you must type it to restore. Write it down somewhere safe.` |
| New folder prompt after the passphrase dialog closes | — | Title `Add an off-phone copy?` Body `Pick a folder for a second encrypted backup, such as a memory card or a cloud drive you control. If you skip this, the backup stays on this phone only.` Buttons `Choose folder` and `Not now`. Launch the folder picker for `Choose folder`. Show this only when no folder is set yet. |
| New remove-folder dialog | — | Title `Remove backup folder?` Body `Willow will stop copying backups to this folder. Files already in the folder stay there. You can pick the folder again later.` Buttons `Remove folder` (error color) and `Cancel`. |
| New folder toast | — | `Backup folder set. Willow will copy each encrypted backup there.` |
| New folder permission error toast | — | `Could not keep access to that folder. Choose it again.` |
| `SettingsScreen.kt` restore hint, second line (A7 adds the first line) | — | `To restore a copy from your folder, browse to the folder and pick the .willowbackup file.` |
| `strings.xml` `reminder_backup_sub` | `Rings when your automatic encrypted backup is due. Needs Encrypted local backup turned on.` | `Rings when your automatic encrypted backup is due. Needs Encrypted backup turned on.` |
| `NotificationText.kt` backup FULL text | `Open Willow and share the latest encrypted backup, or save a plain backup from Settings.` | `Open Willow to run or check your encrypted backup.` |
| `HelpContent.kt` backup question | `How do I back up and restore?` | Keep. |
| `HelpContent.kt` backup answer | Current answer in `HelpContent.kt` | `Settings, Your data, Save plain JSON creates an unencrypted JSON file through the system file picker. Use it only when you accept that the file is readable. Restore from backup opens a plain or encrypted file and asks before it replaces anything. For automatic backups, turn on Encrypted backup in Settings. Willow writes an encrypted file on this phone every 1, 3, 7 or 30 days. Tap Choose backup folder to add a second copy in a folder you pick, such as a memory card or a cloud drive you control. Tap Back up now to copy at any time. Keep your passphrase safe: Willow cannot recover it, and you need it to restore on another phone or after a reinstall.` |
| `HelpContent.kt` backup keywords | `backup restore export json encrypted passphrase save file move phone` | `backup restore export json encrypted passphrase save file move phone folder cloud memory card off phone` |

**New toast keys for `Back up now`:**

| Key | Exact text | When |
|---|---|---|
| `backup_toast_local_only` | `Encrypted backup saved on this phone. Choose a folder to add an off-phone copy.` | Done, `folderNotChosen` |
| `backup_toast_both` | `Encrypted backup saved on this phone and in your folder.` | Done, both written |
| `backup_toast_folder_failed` | `Encrypted backup saved on this phone, but the folder copy failed. Check the folder and try again.` | Done, local written, folder failed |
| `backup_toast_local_failed` | `The folder copy worked, but the on-phone copy failed. Check storage.` | Local failed, folder written |
| `backup_toast_failed` | `Could not save the backup. Check storage and try again.` | Both failed, or local failed with no folder |
| `backup_toast_no_passphrase` | `Turn automatic backup off and on again to set a passphrase.` | `NoPassphrase` |

Keep the existing labels `How often`, `Every day`, `Every N days`, `Set a backup passphrase`, `Passphrase (at least N characters)`, `Repeat passphrase`, `Turn on backup`, `Cancel`, `Back up now` rules, and the existing restore dialog copy except where a row above changes them. Replace `Save backup` and `Backup saved` as listed in A7.

### C6. Backup acceptance tests

**New `OffPhoneBackupTest.kt` (pure JVM)**

Require a pure helper `OffPhoneBackup.write(folder: BackupFolder, fileName: String, text: String): Boolean` that runs the temp file, verify, replace and prune steps. Test it with an in-memory fake `BackupFolder`.

1. `fileName_usesDateOnly` — `2026-12-23` → `willow-backup-2026-12-23.willowbackup`. No cycle data or note text in the name.
2. `filesToDelete_keepsNewestThreeOurs` — names include `willow-backup-2026-12-01.willowbackup` through `2026-12-05`, `notes.txt`, `willow-backup-x.willowbackup`, `willow-auto-2026-12-01.willowbackup` and `willow-backup-2026-12-01.tmp`. Expect only 2026-12-01 and 2026-12-02 deleted. Return empty for two or fewer matching files.
3. `write_encryptedTextRoundTrip` — encrypt a real `BackupCodec` JSON with `EncryptedBackup.encrypt(plain, passphrase)`, call `OffPhoneBackup.write(fake, name, encrypted)`, assert true, final file exists, temp file is gone, and the stored text does not contain the plain note or the plain JSON. Decrypt with the passphrase and decode with `BackupCodec`: result is `Success` with the same log dates and note.
4. `write_replacesSameDayAndKeepsOlder` — folder has today's final file with old content and two older files. Write new content. Expect the final file has the new content, old files remain, temp is gone.
5. `write_keepsGoodFinalWhenTempFails` — fake fails the temp write or read-back. Expect false, today's old final file still exists with the old content, and no temp file remains. Also test a rename failure: the fallback copies the verified bytes, and the final file is correct.
6. `write_prunesOnlyAfterSuccess` — folder has four old matching files. A failed write deletes none. A successful write leaves the newest three including today.

**New `BackupRunnerTest.kt`**

Use the internal overload with a fake `BackupFolder`, a fake profile/reminder/dao source, and a fixed `LocalDate`. Do not weaken `EncryptedBackupTest`; all its tests must still pass unchanged.

1. `disabled_returnsDisabled` — `autoBackupEnabled = false` → `Disabled`, no writes.
2. `notDue_returnsNotDue` — local and folder last day both within the interval → `NotDue`, no writes.
3. `noFolder_due_writesLocalOnly` — no folder URI → local file written, `autoBackupLastDay` set, result `folderNotChosen == true`.
4. `folderDue_writesBothAndUpdatesSeparateDays` — folder URI set, both due → local and folder written, both last days set, failed day cleared, result flags true.
5. `folderWriteFails_localStillSucceedsAndWarningSet` — fake folder returns false → local written, `autoBackupLastDay` set, `offPhoneBackupLastDay` unchanged, `offPhoneBackupFailedDay == today`, result `folderFailed == true`. Next run with a working folder clears the failed day.
6. `folderOnlyDue_writesFolderOnly` — local not due, folder due → local write count stays the same, folder written.
7. `force_writesBothEvenWhenNotDue` → both written when `force = true`.
8. `noPassphrase_returnsNoPassphrase` — sealed passphrase missing → `NoPassphrase`, no crash and no write.
9. `intervalBoundary_usesAutoBackupIsDue` — 7-day interval: day 6 not due, day 7 due. Use `AutoBackup.isDue` directly as the source of truth.

**New `OffPhoneBackupSchedulerTest.kt` (Robolectric, WorkManager test helper)**

Add `testImplementation("androidx.work:work-testing:2.10.0")` and initialize `WorkManagerTestInitHelper`.

1. `enableWithFolder_enqueuesUniquePeriodicWork` — call the scheduling function with folder set and interval 7. Assert one work item for unique name `willow-offphone-backup`, periodic, repeat interval 7 days.
2. `changeInterval_reschedules` — interval 1 → 30 replaces the work with 30 days.
3. `removeFolderOrDisable_cancelsWork` — after cancel, no unfinished work remains for that unique name.
4. `enabledWithoutFolder_doesNotEnqueue` — no periodic work without a folder. The on-open local check still runs through `BackupRunner`.

**New `BackupCopyTest.kt` (Robolectric)**

Load and assert the exact new strings in C5 and A7:

- `Encrypted local backup` is no longer the section label; the card uses `Encrypted backup`.
- `reminder_backup_sub` equals the new sentence.
- Switch subtitle, local status, folder status, folder failure warning, folder buttons, footer, passphrase footer, folder prompt, remove-folder dialog, folder toasts, backup toasts, restore hint, and Help backup answer match the tables.
- `NotificationText.backup(NotificationStyle.FULL).text` equals `Open Willow to run or check your encrypted backup.`
- The old sentences `Copy or share it to another place yourself.`, `Last automatic backup:`, `No automatic backup has run yet.`, `Needs Encrypted local backup turned on.`, and `share the latest encrypted backup, or save a plain backup` do not appear in the backup UI or notification resources.

**Manual device or emulator checks:**

1. Turn on automatic encrypted backup and set a passphrase. Confirm the "Add an off-phone copy?" dialog appears. Tap `Not now`. Confirm the dialog closes, does not reopen by itself, and the switch stays on. Use `Choose backup folder` from the card later. Pick a folder from Files, a memory card, or an installed cloud provider. Confirm the toast and that the URI permission survives an app restart.
2. Tap `Back up now`. Check the chosen folder for `willow-backup-YYYY-MM-DD.willowbackup`. On a computer or a second phone, check that the file is JSON with format `willow-backup-encrypted` and contains no logged note or symptom text. Do not print the passphrase.
3. Tap `Back up now` again on a different date (or change the device date in a test build). Confirm at most 3 matching files stay in the folder and unrelated files are untouched.
4. Turn on airplane mode and use a local folder. Tap `Back up now`. It must succeed. A cloud folder may need its provider's connection; Willow itself makes no network call.
5. Revoke or remove the chosen folder, then tap `Back up now`. Confirm the on-phone copy succeeds, the folder warning shows, and the folder day does not advance. Choose an available folder again and confirm the warning clears after the next success.
6. Clear Willow's app data or use a second emulator. Pick `Restore from backup`, browse to the folder file, and enter a wrong passphrase: it must show the existing error and replace nothing. Enter the right passphrase, confirm, and check logs, goal, cycle settings and reminders. On the same install, check the folder choice, passphrase and automatic backup switch are still set after restore.
7. Tap `Remove folder`, confirm, and check that files stay in the folder, the folder status changes to "No folder chosen", and no new folder copies are written.
8. Check that the backup card still works in Simple mode and with large font. No button overlaps and every warning is readable.

---

## 6. Checks and completion

Run these from the Willow repo root. The repo has no Gradle wrapper, so use `gradle`. If a wrapper is added later, use `./gradlew` instead.

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

Run the focused tests while you work. Run the full unit suite once at the end. Then run these searches from the repo root:

```bash
# Must print no matches in app/src/main.
grep -rn 'PregnancyChance\|prediction\.chance\|Chance of pregnancy\|chance (est\.)\|Most likely\|past predicted\|Period is late\|predicted period days' app/src/main

# Must print no matches in app/src/main (old import and backup copy).
grep -rn 'Pasted on this phone\|Step 1 · Paste the CSV\|copy all of it\|paste a CSV from Flo\|Encrypted local backup\|Copy or share it to another place yourself\|share the latest encrypted backup' app/src/main

# Must print the expected keys and constants in data and MainViewModel only.
grep -rn 'offPhoneBackupFolderUri\|offPhoneBackupLastDay\|willow-offphone-backup\|willow-backup-' app/src/main/java/com/mangotini/willow/data app/src/main/java/com/mangotini/willow/MainViewModel.kt
```

Do not pipe the test command through `head` or `tail`. Keep its exit status.

### Completion checklist

- [ ] Import: file picker, format detection, Flo parser, Clue ZIP/JSON parser with password, Apple streaming parser, CSV path kept, field-level merge, preview counts, all A7 copy applied.
- [ ] Prediction: `PregnancyChance` and `chance` removed, late count hidden, irregular fertility suppressed in logic, Today, ring, Calendar, summaries and tips, all B2 copy applied, ranges used everywhere.
- [ ] Backup: folder picker with persisted permission, safe encrypted folder write with newest-3 prune, shared `BackupRunner`, WorkManager schedule and cancel, manual Back up now, separate last-day and failure state, folder warning, restore hint, all C5 copy applied.
- [ ] Tests: all new and updated tests from A8, B3 and C6 pass. `gradle testDebugUnitTest` and `gradle assembleDebug` pass.
- [ ] Device checks: run the manual lists for all three workstreams on a device or emulator. If no device is available, say which checks you could not run.
- [ ] Out-of-scope: no other Edition 2 priority is started.

### Known limits to state in the report

- Flo TXT and Apple Cycle History PDF are not parsed. The UI and Help tell the user what to choose instead.
- This prompt adds no Google Health or Fitbit parser. The old CSV paste path still works for CSV files from any app.
- Clue custom tags are saved as note text because Willow has no custom tag field yet.
- A folder on the same phone does not protect against phone loss. The UI says so. Cloud and memory-card folders use the phone's system file provider; Willow itself makes no network call.
- WorkManager timing follows Android's scheduler. The on-open and after-log check is the catch-up. A 1-day interval is a request, not an exact alarm.
- A real Clue export may use new option names after the date of this prompt. Unknown options must show in the preview count and never be guessed.

### Out of scope

Do not work on these in this task: logging gaps and custom fields, new modes, content or clinical review, BBT charts, accessibility or localisation beyond the copy listed here, updater hardening, cloud sync or accounts, encrypted export format changes, Health Connect changes, or a new design system. If you find a blocking bug in one of those areas, report it and work around it without changing scope.

When you finish, report: files changed, commands run and their results, tests added and which passed, device checks done and which were not possible, and any parser case you could not verify against a real export. Do not commit real user export data.
