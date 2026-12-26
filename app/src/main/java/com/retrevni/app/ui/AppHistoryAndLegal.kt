package com.retrevni.app.ui

enum class ChangeKind(val prefix: String) {
    ADDED("+"),
    CHANGED("~"),
    REMOVED("-"),
}

data class ChangeEntry(
    val kind: ChangeKind,
    val text: String,
)

data class VersionChangelog(
    val version: String,
    val entries: List<ChangeEntry>,
)

data class LegalDocument(
    val title: String,
    val body: String,
)

object AppHistoryAndLegal {

    val fullChangelog: List<VersionChangelog> = listOf(
        VersionChangelog(
            version = "4.5.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Shared-element photo zoom in Albums expanding from the exact grid tile and shrinking back on swipe-down or back"),
                ChangeEntry(ChangeKind.ADDED, "Smooth Light and Dark theme crossfade when toggling appearance"),
                ChangeEntry(ChangeKind.ADDED, "Vertical rolling odometer numbers for photo counts across Home, Albums, Recycle Bin, and Batch mode"),
                ChangeEntry(ChangeKind.ADDED, "3D directional axis motion on Flip H, Flip V, and Rotate paired with the halftone dot sweep"),
                ChangeEntry(ChangeKind.ADDED, "Sliding blue segmented pill between All and Favorites in Albums"),
                ChangeEntry(ChangeKind.ADDED, "Elastic rubber-band resistance and spring rebound at pinch-to-zoom and grid column limits"),
            )
        ),
        VersionChangelog(
            version = "4.2.0",
            entries = listOf(
                ChangeEntry(ChangeKind.CHANGED, "Fixed pinch-to-zoom across photo previews, editor, and photo grids for instant, smooth zooming"),
                ChangeEntry(ChangeKind.ADDED, "Pinch-to-zoom column count (2 to 5 columns) in Albums and Recycle Bin"),
                ChangeEntry(ChangeKind.ADDED, "Undo and Redo history stack in the editor to step backward and forward through flips and rotations"),
                ChangeEntry(ChangeKind.ADDED, "Search bar and Sort menu (Newest, Oldest, Largest) in Albums"),
                ChangeEntry(ChangeKind.ADDED, "Live photo count on the Home screen Albums tile with a Recycle Bin indicator dot"),
                ChangeEntry(ChangeKind.ADDED, "Quick Share button right beside Saved after saving single or batch photos"),
            )
        ),
        VersionChangelog(
            version = "3.9.0",
            entries = listOf(
                ChangeEntry(ChangeKind.REMOVED, "Background fills behind icons across Home, Settings, Photo Info, Albums, Batch tiles, and Empty states"),
                ChangeEntry(ChangeKind.CHANGED, "Polished animations app-wide with unified zero-wobble screen transitions, smoother scrubber motion, and refined tactile press feedback"),
            )
        ),
        VersionChangelog(
            version = "3.7.0",
            entries = listOf(
                ChangeEntry(ChangeKind.REMOVED, "Dot background pattern on both Light Mode and Dark Mode across the app"),
                ChangeEntry(ChangeKind.REMOVED, "Outlines on icons inside cards, tiles, and info sheets"),
                ChangeEntry(ChangeKind.CHANGED, "Simplified headers, segmented Albums filter, and icon containers across the app for cleaner navigation"),
            )
        ),
        VersionChangelog(
            version = "3.5.0",
            entries = listOf(
                ChangeEntry(ChangeKind.CHANGED, "Made the floating rounded navigation bar flat, simple, and clean without shadows or gradients"),
                ChangeEntry(ChangeKind.CHANGED, "Redesigned the Home screen with outlined top icons, a flat Select Photos button, and clean Albums and Camera tiles"),
                ChangeEntry(ChangeKind.CHANGED, "Redesigned Settings with clear Output and About section groups, consistent icon badges, and full-row tap targets"),
            )
        ),
        VersionChangelog(
            version = "3.3.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Date section headers (Today, Yesterday, Month) and draggable fast scroller in Select Photos and Albums"),
                ChangeEntry(ChangeKind.ADDED, "Double-tap to zoom in photo previews and swipe-down gesture to dismiss Album preview"),
                ChangeEntry(ChangeKind.ADDED, "Custom pill Split-Compare scrubber with live percentage readout and 50% center snap detent"),
                ChangeEntry(ChangeKind.ADDED, "Outlined Phosphor empty-state icons across Select Photos, Albums, Favorites, and Recycle Bin"),
                ChangeEntry(ChangeKind.ADDED, "Batch mode Flip V and Rotate tools matching single-photo style"),
                ChangeEntry(ChangeKind.CHANGED, "Kept Select Photos full-width on the home screen with Album and Camera side-by-side below it"),
                ChangeEntry(ChangeKind.CHANGED, "Made Favorite and Select All compact outlined icon buttons in Albums and Recycle Bin selection headers"),
            )
        ),
        VersionChangelog(
            version = "3.0.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Drag-to-select across photo grids in Select Photos, Albums, and Recycle Bin"),
                ChangeEntry(ChangeKind.ADDED, "Photo Info sheet showing file size, camera model, lens, exposure, and GPS status when tapping date or resolution"),
                ChangeEntry(ChangeKind.ADDED, "Swipe left and right between photos in Album preview"),
                ChangeEntry(ChangeKind.ADDED, "Auto-Delete Original toggle in Settings to trash the original after saving"),
                ChangeEntry(ChangeKind.ADDED, "Quick Camera capture button on the main screen that auto-unmirrors photos losslessly"),
                ChangeEntry(ChangeKind.ADDED, "Star favorites and Favorites filter in Albums"),
            )
        ),
        VersionChangelog(
            version = "2.7.0",
            entries = listOf(
                ChangeEntry(ChangeKind.CHANGED, "Moved the light and dark mode toggle beside Settings on the main screen with simple sun and moon icons"),
                ChangeEntry(ChangeKind.CHANGED, "Moved Check for Updates to the very bottom middle of the main screen as a simple download icon and label"),
                ChangeEntry(ChangeKind.REMOVED, "Appearance and App Updates sections from Settings"),
            )
        ),
        VersionChangelog(
            version = "2.5.0",
            entries = listOf(
                ChangeEntry(ChangeKind.CHANGED, "Made the floating navigation bar solid opaque across the app"),
                ChangeEntry(ChangeKind.CHANGED, "Upgraded photo skeleton loading with a staggered silk shimmer, subtle photo frame silhouette, and smooth reveal"),
            )
        ),
        VersionChangelog(
            version = "2.4.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Date taken badge in the top-left corner of photos"),
                ChangeEntry(ChangeKind.CHANGED, "Redesigned the frosted glass floating nav bar to match a sleek concentric glass pill with press-only highlight fill"),
                ChangeEntry(ChangeKind.CHANGED, "Moved the photo count below the back arrow on Albums and Recycle Bin screens"),
                ChangeEntry(ChangeKind.REMOVED, "Count numbers beside the Albums and Recycle Bin titles"),
            )
        ),
        VersionChangelog(
            version = "2.3.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Frosted glass floating navigation bars across Photo Picker, Albums, and Recycle Bin"),
                ChangeEntry(ChangeKind.ADDED, "Select All button in the Recycle Bin"),
                ChangeEntry(ChangeKind.ADDED, "Dust dissolve animation when deleting photos in Albums and materialize-back animation when restored from Recycle Bin"),
                ChangeEntry(ChangeKind.ADDED, "Slow skeleton shimmer animation loading only photos visible on screen"),
                ChangeEntry(ChangeKind.CHANGED, "Made the red Cancel button in Select Photos unselect selected photos"),
                ChangeEntry(ChangeKind.CHANGED, "Expanded pinch-to-zoom grid columns from 2 up to 5 with smoother column transitions"),
                ChangeEntry(ChangeKind.CHANGED, "Slowed down the update download animation so it stays smooth even on fast connections"),
                ChangeEntry(ChangeKind.CHANGED, "Moved Albums and Recycle Bin actions into frosted floating bars that appear only when photos are selected"),
                ChangeEntry(ChangeKind.REMOVED, "Restored notification banner in Albums"),
            )
        ),
        VersionChangelog(
            version = "2.2.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Mini-dot grid background on Dark Mode matching Light Mode"),
                ChangeEntry(ChangeKind.ADDED, "Rounded outline on the three-dot menu button with rotation animation"),
                ChangeEntry(ChangeKind.ADDED, "Interactive spring bounce, icon motion, and fluid screen animations across the entire app"),
                ChangeEntry(ChangeKind.ADDED, "Pinch-to-zoom 2, 3, or 4 column grid switching in the photo picker"),
                ChangeEntry(ChangeKind.CHANGED, "Made Edit and Delete visible in Albums and moved Save into the three-dot menu"),
                ChangeEntry(ChangeKind.CHANGED, "Added clean spacing between the photo folder button and dropdown menu"),
                ChangeEntry(ChangeKind.CHANGED, "Replaced the photo picker bottom bar with a floating Cancel & Select nav bar using a regular check icon"),
                ChangeEntry(ChangeKind.CHANGED, "Made the Split Compare divider outline thinner"),
            )
        ),
        VersionChangelog(
            version = "2.1.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Dedicated Split Compare slider directly below the photo"),
                ChangeEntry(ChangeKind.ADDED, "Subtle mini-dot grid background in Light Mode"),
                ChangeEntry(ChangeKind.ADDED, "Device folder picker for choosing where Output Folder saves photos"),
                ChangeEntry(ChangeKind.ADDED, "Confirmation prompts before deleting or restoring photos in Albums and Recycle Bin"),
                ChangeEntry(ChangeKind.CHANGED, "Arranged transform tools into a balanced 2-column grid below the photo"),
                ChangeEntry(ChangeKind.CHANGED, "Matched Reset button style and size to the Save pill button"),
                ChangeEntry(ChangeKind.CHANGED, "Raised the photo position slightly for cleaner spacing above controls"),
                ChangeEntry(ChangeKind.CHANGED, "Slowed down the lightning download animation"),
                ChangeEntry(ChangeKind.CHANGED, "Updated main screen Light Mode buttons to pure black with white icon and text"),
                ChangeEntry(ChangeKind.CHANGED, "Defaulted saved filenames to retrevni_ prefix"),
                ChangeEntry(ChangeKind.CHANGED, "Renamed the albums screen title to Albums and moved Share & Edit into a three-dot menu"),
                ChangeEntry(ChangeKind.REMOVED, "Slider arrows icon from the photo split outline"),
                ChangeEntry(ChangeKind.REMOVED, "Filename Format setting option"),
                ChangeEntry(ChangeKind.REMOVED, "Delete notification banner in Albums"),
            )
        ),
        VersionChangelog(
            version = "2.0.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Light Mode theme with System / Light / Dark appearance switcher in Settings"),
                ChangeEntry(ChangeKind.ADDED, "Lossless Vertical Flip and 90° Rotate tools powered by native libjpeg-turbo D4 math"),
                ChangeEntry(ChangeKind.ADDED, "Interactive Split-Slider Before / After Loupe on transformed photos"),
                ChangeEntry(ChangeKind.ADDED, "Pinch-to-Zoom and pan on photo previews and Inverted Album viewer"),
                ChangeEntry(ChangeKind.ADDED, "EXIF Metadata Cleaner toggle in Settings to strip GPS and camera metadata losslessly"),
                ChangeEntry(ChangeKind.ADDED, "Custom Output Folder and Filename Format options in Settings"),
                ChangeEntry(ChangeKind.ADDED, "Share-to-Retrevni support from Gallery, Photos, and system Share menus"),
                ChangeEntry(ChangeKind.ADDED, "Quick Share action and labeled action chips across the Album and Recycle Bin"),
                ChangeEntry(ChangeKind.CHANGED, "Redesigned app icon to blue and white split-frame reflection mark"),
                ChangeEntry(ChangeKind.CHANGED, "Increased spacing inside the photo folder dropdown menu"),
            )
        ),
        VersionChangelog(
            version = "1.9.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Hold photo to peek at the original un-inverted photo"),
                ChangeEntry(ChangeKind.ADDED, "Slow confetti animation after saving photos"),
                ChangeEntry(ChangeKind.ADDED, "Slow lightning-strike download animation in Settings"),
                ChangeEntry(ChangeKind.ADDED, "Micro transitions when navigating between screens"),
                ChangeEntry(ChangeKind.ADDED, "File type badge inside the top-right corner of the photo"),
                ChangeEntry(ChangeKind.CHANGED, "Moved blue Inverted indicator outside the top-left of the photo with resolution only on the outside top-right"),
                ChangeEntry(ChangeKind.CHANGED, "Switched inverting animation to pure black-and-white dot matrix"),
                ChangeEntry(ChangeKind.CHANGED, "Improved spacing across all screens"),
                ChangeEntry(ChangeKind.REMOVED, "Top-right Undo button on the photo"),
                ChangeEntry(ChangeKind.REMOVED, "Dot and border outline on the Inverted indicator"),
                ChangeEntry(ChangeKind.REMOVED, "Notification banner after clicking Save"),
            )
        ),
        VersionChangelog(
            version = "1.8.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "App name in the top-left corner of the main screen"),
                ChangeEntry(ChangeKind.ADDED, "Rounded outlines around every section in Settings"),
                ChangeEntry(ChangeKind.CHANGED, "Replaced the Recycle Bin number badge with a clean dot indicator"),
                ChangeEntry(ChangeKind.CHANGED, "Standardized DM Sans typography scale across all screens"),
                ChangeEntry(ChangeKind.REMOVED, "Manual refresh buttons from the album and photo selector"),
                ChangeEntry(ChangeKind.REMOVED, "Version range hint text on the Changelog row"),
            )
        ),
        VersionChangelog(
            version = "1.7.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Full-screen Settings screen with complete changelog history and legal documents"),
                ChangeEntry(ChangeKind.ADDED, "Curly wave download progress animation"),
                ChangeEntry(ChangeKind.ADDED, "App name and version footer in Settings"),
                ChangeEntry(ChangeKind.CHANGED, "Repositioned Album button below Select Photos with matching pill styling"),
                ChangeEntry(ChangeKind.CHANGED, "Standardized changelog markers (+ added, ~ changed, - removed)"),
                ChangeEntry(ChangeKind.REMOVED, "End stop-indicator dot on download progress bars"),
            )
        ),
        VersionChangelog(
            version = "1.6.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "DM Sans typography bundled offline across the app"),
                ChangeEntry(ChangeKind.ADDED, "Phosphor Regular and Fill icon set across all screens"),
                ChangeEntry(ChangeKind.ADDED, "Hold-to-select in Inverted Album with top-right Edit, Save, and Delete actions"),
                ChangeEntry(ChangeKind.ADDED, "30-day Recycle Bin inside the Inverted Album with Restore and Permanent Delete"),
                ChangeEntry(ChangeKind.ADDED, "Undo All button above Save and default select-all with per-photo unselect for batch inversions"),
                ChangeEntry(ChangeKind.CHANGED, "Save button color updated to studio cobalt blue"),
                ChangeEntry(ChangeKind.CHANGED, "Redesigned app icon into a modern mirrored half-capsule mark"),
                ChangeEntry(ChangeKind.REMOVED, "App logo and title from the main screen"),
            )
        ),
        VersionChangelog(
            version = "1.5.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Undo button in the top-right corner of inverted photos"),
                ChangeEntry(ChangeKind.ADDED, "Three-dot overflow menu on the invert screen"),
                ChangeEntry(ChangeKind.ADDED, "Photo resolution label outside the top edge of the photo"),
                ChangeEntry(ChangeKind.CHANGED, "Invert flow hides Save until inverted, then swaps cleanly from Invert to Save"),
                ChangeEntry(ChangeKind.CHANGED, "Sped up invert animation to 0.5s and bounded it strictly to the photo size"),
                ChangeEntry(ChangeKind.CHANGED, "Replaced top-left close icon with a Back arrow and rounded all buttons"),
                ChangeEntry(ChangeKind.REMOVED, "Center-screen save check popup"),
                ChangeEntry(ChangeKind.REMOVED, "App logo and version subtitle from Settings header"),
            )
        ),
        VersionChangelog(
            version = "1.4.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Diagonal halftone dot-matrix GPU shader animation for photo inversion"),
                ChangeEntry(ChangeKind.ADDED, "Dedicated Inverted Album viewer"),
                ChangeEntry(ChangeKind.CHANGED, "Album filter inside the photo selector switched from swipeable pills to a dropdown menu"),
                ChangeEntry(ChangeKind.REMOVED, "Main screen card container and logo frame outline"),
            )
        ),
        VersionChangelog(
            version = "1.3.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Animated Save button with saving sheen and stroke-drawn checkmark"),
                ChangeEntry(ChangeKind.CHANGED, "Converted photo selector into a native edge-to-edge overlay so bottom actions never clip"),
                ChangeEntry(ChangeKind.REMOVED, "Nested inner card inside Settings"),
            )
        ),
        VersionChangelog(
            version = "1.2.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Built-in MediaStore photo selector with album filters and unlimited multi-select"),
                ChangeEntry(ChangeKind.REMOVED, "External system document picker redirection"),
                ChangeEntry(ChangeKind.REMOVED, "Hint and helper texts across the app for a labels-only interface"),
            )
        ),
        VersionChangelog(
            version = "1.1.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Settings screen with built-in GitHub Releases in-app updater"),
                ChangeEntry(ChangeKind.CHANGED, "Extended photo inversion animation duration"),
            )
        ),
        VersionChangelog(
            version = "1.0.0",
            entries = listOf(
                ChangeEntry(ChangeKind.ADDED, "Offline local horizontal photo mirroring engine"),
                ChangeEntry(ChangeKind.ADDED, "Native libjpeg-turbo lossless DCT JPEG flip with EXIF orientation support"),
                ChangeEntry(ChangeKind.ADDED, "Lossless PNG and WebP full-resolution export to Pictures/Retrevni"),
                ChangeEntry(ChangeKind.ADDED, "Single-photo and unlimited batch studio modes"),
            )
        ),
    )

    val legalDocuments: List<LegalDocument> = listOf(
        LegalDocument(
            title = "Privacy Policy",
            body = """
Retrevni is designed to keep your photos private and local on your device.

1. On-Device Photo Processing
All photo viewing, mirroring, lossless saving, album browsing, and 30-day Recycle Bin storage happen 100% locally on your device. Your photos and photo metadata are never uploaded, transmitted, analyzed, or shared with any external server.

2. Permissions
• Photo / Media Access: Used solely to display your device photos in the in-app selector and your Inverted Album.
• Storage Access (Android 8–9): Used solely to save lossless copies into Pictures/Retrevni.
• Internet & Package Install Access: Used solely when you manually check for, download, or install app updates from GitHub Releases inside Settings.

3. Data Collection
Retrevni does not collect personal data, analytics, telemetry, crash reports, or advertising identifiers.

4. Local Recycle Bin
Photos deleted from the Inverted Album are kept in app-private local storage for up to 30 days so you can restore them, after which they are permanently erased from your device.
            """.trimIndent()
        ),
        LegalDocument(
            title = "Terms of Use",
            body = """
By using Retrevni, you agree to the following terms:

1. Local Tool Usage
Retrevni is provided as a local, offline utility for horizontally mirroring your own photos without quality loss. You retain full ownership and responsibility for all images you process and save.

2. Originals & Backups
Retrevni saves inverted copies into Pictures/Retrevni while leaving original photos untouched. Deleted album items remain in the local Recycle Bin for 30 days before permanent deletion.

3. Software Provided As-Is
Retrevni is provided "as is", without warranty of any kind, express or implied. In no event shall the developer be liable for any data loss or indirect damages arising from the use of this software.
            """.trimIndent()
        ),
        LegalDocument(
            title = "Open Source Licenses",
            body = """
Retrevni includes the following open-source software:

• libjpeg-turbo (3.1.0)
Licensed under the IJG (Independent JPEG Group) License, Modified (3-clause) BSD License, and zlib License. Used for true lossless JPEG DCT transformations.

• Jetpack Compose & AndroidX Libraries
Copyright The Android Open Source Project. Licensed under the Apache License, Version 2.0.

• Coil 3 (coil-compose)
Copyright Coil Contributors. Licensed under the Apache License, Version 2.0.

• Phosphor Icons (Compose)
Copyright Phosphor Icons Contributors. Licensed under the MIT License.

• DM Sans Font Family
Copyright The DM Sans Project Authors. Licensed under the SIL Open Font License, Version 1.1.
            """.trimIndent()
        ),
    )
}
