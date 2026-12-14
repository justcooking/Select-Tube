package com.selecttube.app.ui.theme

import androidx.compose.ui.graphics.Color

// ── Cinema-Dark surface ramp (Warm Obsidian) ───────────────────────────────
val Surface0       = Color(0xFF09090B)   // page canvas
val Surface1       = Color(0xFF111113)   // elevated surface / sheet / card
val Surface2       = Color(0xFF1C1C20)   // raised control / input / active row
val Surface3       = Color(0xFF27272C)   // subtle pressed / chip fill
val Hairline       = Color(0x14FFFFFF)   // white @ 8%  — precision 0.5dp framing
val HairlineStrong = Color(0x29FFFFFF)   // white @ 16% — focused / active border

// ── Matte Glass / Liquid Glass tokens (Dark) ───────────────────────────────
val GlassSurface        = Color(0xCC131317)  // translucent matte obsidian (~80%)
val GlassSurfaceStrong  = Color(0xE016161B)  // elevated frosted dock / capsule (~88%)
val GlassSpecularTop    = Color(0x38FFFFFF)  // top-edge light catch (~22%)
val GlassSpecularBottom = Color(0x0AFFFFFF)  // bottom-edge falloff (~4%)
val GlassInnerSheen     = Color(0x12FFFFFF)  // subtle top inner glaze (~7%)

// ── True Black (AMOLED) surface ramp ───────────────────────────────────────
val OledSurface0   = Color(0xFF000000)   // true black canvas
val OledSurface1   = Color(0xFF0A0A0C)   // subtle lifted surface
val OledSurface2   = Color(0xFF141417)   // raised control / input
val OledSurface3   = Color(0xFF1F1F24)   // active / pressed fill

// ── Warm Parchment (Light) surface ramp ────────────────────────────────────
val LightSurface0            = Color(0xFFF6F5F1)   // warm parchment canvas
val LightSurface1            = Color(0xFFECEAE3)   // card / sheet
val LightSurface2            = Color(0xFFE0DDD4)   // raised control / input
val LightSurface3            = Color(0xFFD3CFC4)   // active / pressed fill
val LightHairline            = Color(0x14000000)   // black @ 8%
val LightHairlineStrong      = Color(0x29000000)   // black @ 16%
val LightGlassSurface        = Color(0xCCF4F2EC)   // frosted parchment (~80%)
val LightGlassSurfaceStrong  = Color(0xE6F0EDE6)   // elevated frosted dock (~90%)
val LightGlassSpecularTop    = Color(0xCCFFFFFF)   // crisp white specular rim
val LightGlassSpecularBottom = Color(0x14000000)   // soft bottom edge shadow
val LightGlassInnerSheen     = Color(0x4DFFFFFF)   // soft top sheen

// ── Text (Dark) — Warm Bone instead of harsh pure white ────────────────────
val TextPrimary   = Color(0xFFF2F0EB)
val TextSecondary = Color(0xFFA1A1AA)
val TextMuted     = Color(0xFF71717A)

// ── Text (Light) ───────────────────────────────────────────────────────────
val LightTextPrimary   = Color(0xFF111113)
val LightTextSecondary = Color(0xFF52525B)
val LightTextMuted     = Color(0xFF71717A)

// ── Pure Monochrome Accent ─────────────────────────────────────────────────
// Thumbnails own 100% of the color in the room; chrome stays bone-white & obsidian.
val Accent      = Color(0xFFF2F0EB)   // warm bone primary action / active state
val OnAccent    = Color(0xFF09090B)   // obsidian ink on bone surfaces
val AccentMuted = Color(0xFF27272C)   // subtle container tint

val LightAccent      = Color(0xFF111113)
val LightOnAccent    = Color(0xFFF6F5F1)
val LightAccentMuted = Color(0xFFE0DDD4)

// ── Semantic (restrained, matte tones) ─────────────────────────────────────
val DestructiveRed = Color(0xFFE5534B)
val WarmAmber      = Color(0xFFE0A458)
val SuccessGreen   = Color(0xFF3FB950)

// ── Legacy aliases (deprecated — scheduled for removal) ────────────────────
@Deprecated("Use MaterialTheme.colorScheme.background or Surface0", ReplaceWith("Surface0"))
val Brand900 = Surface0

@Deprecated("Use MaterialTheme.colorScheme.surface or Surface1", ReplaceWith("Surface1"))
val Brand700 = Surface1

@Deprecated("Use MaterialTheme.colorScheme.primary or Accent", ReplaceWith("Accent"))
val Brand500 = Accent
