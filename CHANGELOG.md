# Changelog

## v1.6.1
- **Smoother mini-player morph!** Shrinking and expanding the video player now flows as one continuous Liquid Glass transition with rounded corners, capsule controls that glide into place, and details that detach smoothly as you drag.

## v1.6.0
- **Rename any video!** Give videos your own custom titles across Feed, Recents, Channels, Playlists, Search, Player, Queue, and Notifications—and reset back to the original title anytime.
- **Drag-to-reorder your queue!** Grab the handle on any video in the inline queue card or full queue sheet to drag it up or down with tactile haptic feedback, just like YouTube.
- **Instant channel search!** Matching allowed channels now appear right at the top of Search as you type, so you can jump straight to a channel without waiting for video results.

## v1.5.0
- **Fresh, cleaner player bar + Share button!** We trimmed the text off the player buttons so they sit evenly in a sleek 5-icon row—and added a brand-new Share button to send videos to friends in one tap.
- **Stable Volume is here!** No more riding your volume buttons between quiet and loud videos. Flip on **Stable volume** right inside the speed menu to keep every video at a comfortable, even level.
- **One-tap Play/Pause in Background mode!** When you're already listening in the background, tapping the headphones button now pauses and resumes right away—no more jumping back into video mode first.
- **Better lock-screen & notification controls!** Your Next button now shows up reliably whenever there's another video in your queue, plus you get handy **-10s** and **+10s** skip buttons right on the notification card.
- **Always-fresh playlist counts!** Saved YouTube playlists now update their video count automatically when you open them or pull to refresh—no more stuck numbers from the day you added them!

## v1.4.1
- Replaced raw technical error messages with clear, plain-language cards across the player, feeds, channels, playlists, search, settings, and updater.
- Added dedicated status icons and tailored explanations for upcoming premieres, members-only, age-restricted, region-blocked, private/unavailable videos, and connection issues.
- Hid the Retry button automatically when a video cannot be retried.

## v1.4.0
- Rolled out the Liquid Glass design system app-wide across Feed, Search, Playlists, Channels, Add Channel/Playlist, Settings, Category Manager, Onboarding, and player overlays.
- Added Fluid Glide tab rows, Liquid Glass category chip rows, glass pill buttons, drag handles, empty medallions, and morphing mini-player shell with live Haze backdrop blur.
- Unified sheets, dialogs, controls, and HUD pills (speed dial, chapters, queue, gesture HUD, ended overlay, and update dialog) under shared Liquid Glass primitives.

## v1.3.0
- Redesigned the bottom dock with a Fluid Glide liquid-glass expanding pill, spring physics, caustic specular highlights, and drag-scrubbing with haptics.
- Added live Haze backdrop blur on Android 12+ (with frosted glass fallback on older devices).

## v1.2.1
- Fixed feed ordering to show the newest uploads across active channels first, followed by an unlimited shuffled feed.

## v1.2.0
- Added an unlimited, shuffled feed with paginated channel batches and automatic loading as you scroll.
- Added reactive watch progress and watched indicators across Feed, Channel, Playlists, Search, and History, with resume playback for partially watched videos.

## v1.1.0
- Added optional two-level channel categorisation with a feed header mode switcher and category bottom sheet.
- Added category management in Settings, including subcategories and channel assignment.
- Added quick category assignment when adding a channel and from channel pages.

## v1.0.17
- Fixed background queue transitions stalling by keeping the playback service alive and disabling the video renderer while the app is backgrounded

## v1.0.16
- Fixed playback state machine when switching videos so old timestamps never bleed into new videos or Watch History
- Fixed Replay button responsiveness and stream recovery so tapping Replay always restarts from 0:00
- Added automatic mid-video stream recovery for transient IO/HTTP/source errors and improved scrubber/chunked playback stability

## v1.0.15
- Fixed end-of-video completion to show the thumbnail backdrop with a centered Replay button instead of "Source error"
- Added `replay()` support and synced ended state across the player and queue sheets
- Removed the white borders around the collapsed mini-player capsule and its video thumbnail

## v1.0.14
- Upgraded player-to-mini-player morph to 60fps `TextureView` with synchronized floating dock slide and non-overlapping choreography
- Unified top video overlay controls (`CC`, `1x`, audio, quality, queue, fullscreen) with consistent monochrome pills
- Improved docked mini-player contrast and spacing above the floating bottom dock

## v1.0.13
- Added Picture-in-Picture (Pop-up Player) support with edge-to-edge PiP mode and `PopupPlayerActionButton`
- Added velocity-aware `PlayerTransitionPhysics` for smooth, interruptible swipe-to-mini-player gestures
- Unified the portrait player action row (Background, Pop-up, Queue, Speed) with monochrome matte-glass buttons

## v1.0.12
- Added Matte Glass and Liquid Glass surfaces across the player and floating mini-player capsule
- Replaced the player timeline with the machined hardware `PlayerScrubber` with chapter notches and haptic feedback
- Wired the modular speed dial, chapters, and queue sheets into the player and fixed monochrome contrast on badges, overlay pills, and dialogs

## v1.0.11
- Pure monochrome cinema-dark UI overhaul across Feed, Onboarding, Recents, and Settings
- New floating monochrome bottom dock, editorial video cards, and fused MiniPlayer
- Modular player upgrades: hardware-style playback speed dial, chapter-notched scrubber with haptics, monochrome chapters & queue sheets, and gesture HUDs
- Precision cooling-off countdown ring for pending channels and playlists

## v1.0.10
- Fixed the media notification disappearing or not updating when advancing to the next queued video in the background
- Updated the app launcher icon to remove muted background tiles

## v1.0.9
- Upgraded the underlying Android build toolchain, Kotlin, Room, Hilt, and Compose / Material3 libraries for better stability and performance

## v1.0.8
- Fixed queue playback stopping when the screen is off or app is in the background by preloading the next video for gapless transitions and holding wake/Wi-Fi locks during resolution
- Updated app launcher icon and media notification icon

## v1.0.7
- Fixed playback error ("Stream expired") at the end of videos in a playlist so Play All advances smoothly to the next video
- Added clean, human-readable "What's New" release notes in the in-app update dialog

## v1.0.6
- Kept currently playing and previously played videos visible in the Play Queue
- Fixed "Play All" on YouTube playlists to queue all playlist videos

## v1.0.5
- Fixed shared playlist links opening inside a separate window or doing nothing when the app is already running
