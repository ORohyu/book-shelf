# AGENTS.md

## Project shape
- Single Android module `:app`; Kotlin + Jetpack Compose + Material3.
- Package/namespace `com.ORohyu.bookshelf` (capital `O`/`R` — keep exactly).
- Entrypoint `app/src/main/java/com/ORohyu/bookshelf/MainActivity.kt`: Compose `NavHost` with routes `list` and `detail/{isbn}`. One shared `BookViewModel` (`by viewModels()`) serves both screens.
- Layers: `data/` (Room + repository), `data/network/` (Retrofit/Open Library), `ui/screens`, `ui/viewmodel`, `utils/ShareUtils`.
- No README, CI, lint, formatting, or typecheck tooling exists. Do not invent tasks; verify with the Gradle commands below.

## Commands (Windows PowerShell)
- Build debug APK: `.\gradlew.bat assembleDebug` → `app/build/outputs/apk/debug/`
- JVM unit tests: `.\gradlew.bat testDebugUnitTest`
- Single test: `.\gradlew.bat testDebugUnitTest --tests "com.ORohyu.bookshelf.ExampleUnitTest"`
- Instrumented tests (needs device/emulator): `.\gradlew.bat connectedDebugAndroidTest`
- First build is slow: wrapper downloads Gradle 9.6 and the Foojay resolver provisions JDK 25.

## Toolchain quirks
- Gradle 9.6, AGP 9.4.0, Kotlin 2.2.10, KSP 2.2.10-2.0.2; JDK 25 required by `gradle/gradle-daemon-jvm.properties`, while Java source/target is 11.
- `compileSdk`/`targetSdk` 37, `minSdk` 24. AGP 9 DSL is in use: `compileSdk { version = release(37) }` and `optimization { enable = false }` (release minification/R8 is disabled).
- Configuration cache is enabled (`gradle.properties`).
- All dependency versions live in `gradle/libs.versions.toml`; add dependencies through `libs.*` aliases, not inline versions.
- R8 keep rules belong in `app/src/main/keepRules/` (AGP 9 location), not a `proguard-rules.pro`.

## Data and network gotchas
- Room DB is `book_database`, version 2, `exportSchema = false`, with explicit `MIGRATION_1_2` (adds `description TEXT NOT NULL DEFAULT ''`) in `AppDatabase.kt`. Never use destructive migrations; bump the version and add a migration when `Book` changes.
- `Book.isbn` is the primary key (String); list/detail use it as identity.
- `BookRepository.fetchAndSaveByIsbn` calls `BookApi` (Open Library, `https://openlibrary.org/api/books`) with `bibkeys=ISBN:<isbn>&format=json&jscmd=data`; on any exception or empty result it falls back to local fake data (`图书-XXXX (真实扫码)`, 300 pages) so offline use still works. OkHttp call/connect/read/write timeouts are 3 s; cover URLs are rewritten from `http://` to `https://`.
- Status values are plain Chinese strings flowing through `Book.status`, `BookDao.getBooksByStatus`, and `BookViewModel.updateProgress`: `想读` (default), `在读`, `已读完`. Keep them exact and consistent.
- UI text is Simplified Chinese; code comments are short English only.

## Feature wiring
- Adding books lives in `BookListScreen`: camera scan opens `ui/scan/MlKitScannerScreen` (CameraX + ML Kit EAN-13/EAN-8), gallery images are decoded with ZXing core (`decodeBarcodeFromUri`), long-press the add icon for the manual-ISBN dialog. All three paths call `BookViewModel.addBookByIsbn`. `play-services-code-scanner` is declared but unused.
- Sharing: `ShareUtils` draws a bitmap card and uses `FileProvider` authority `${applicationId}.fileprovider`; paths are in `res/xml/file_paths.xml`.
- `INTERNET`, `ACCESS_NETWORK_STATE`, and `CAMERA` permissions are already declared in the manifest.
- `local.properties` contains a machine-specific `sdk.dir` and is gitignored.
