package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.protocol.PcInputBinding
import com.example.protocol.ResponseCurveType

enum class ControlWidgetType(val displayName: String, val shortBadge: String) {
    THUMB_JOYSTICK("360° Analog Joystick", "JOYSTICK"),
    TOUCH_TRACKPAD("Haptic Touch Trackpad", "TRACKPAD"),
    DPAD_CROSS("Sculpted 4-Way D-Pad", "D-PAD"),
    ROTARY_ENCODER("Tactile Rotary Dial", "ROTARY"),
    ANALOG_FADER("Analog Trigger Fader", "TRIGGER"),
    KEYCAP_SOLID("Anodized Solid Keycap", "KEY SOLID"),
    KEYCAP_OUTLINE("Carbon Rim Keycap", "KEY RIM"),
    CIRCULAR_WELL("Round Face Button", "FACE BTN"),
    PILL_INDICATOR("Shoulder / System Pill", "PILL BTN");

    val isSwappableStickOrPad: Boolean
        get() = this == THUMB_JOYSTICK || this == TOUCH_TRACKPAD
}

enum class TrackpadShape(val displayName: String, val shortTag: String) {
    ROUNDED_SQUARE("Square Pad", "SQUARE"),
    CIRCLE("Round Pad", "CIRCLE"),
    WIDE_RECT("Wide Touchbar", "WIDE BAR"),
    OCTAGON("Octa-Gate Pad", "OCTAGON")
}

enum class GamepadTemplateType(
    val title: String,
    val badge: String,
    val description: String,
    val defaultAccent: String
) {
    FPS(
        title = "fps",
        badge = "FPS",
        description = "Dual Corner L1/R1 Pads + Swapped RS/LS Trackpads + Turbo & Aim Assist Deck",
        defaultAccent = "CORAL_RED"
    ),
    XBOX(
        title = "Xbox Controller",
        badge = "XBOX",
        description = "Asymmetric Left Stick + ABXY Diamond + Impulse Triggers",
        defaultAccent = "XBOX_NEXUS"
    ),
    STEAM_DECK(
        title = "Steam Deck",
        badge = "STEAM DECK",
        description = "Dual Top Thumbsticks + Dual Haptic Square Trackpads",
        defaultAccent = "STEAM_DECK_CYAN"
    ),
    PS5(
        title = "PS5 DualSense",
        badge = "PS5",
        description = "Symmetric Bottom Sticks + Central Wide Trackpad + △○×□",
        defaultAccent = "COBALT_BLUE"
    ),
    NINTENDO(
        title = "Nintendo Pro",
        badge = "NINTENDO",
        description = "Reversed BAYX Diamond + Asymmetric Sticks + ZL/ZR",
        defaultAccent = "CORAL_RED"
    ),
    CUSTOM(
        title = "Custom Layout",
        badge = "CUSTOM",
        description = "User-Editable Hybrid Deck (Sticks, Trackpads, Rotary & Faders)",
        defaultAccent = "AMBER_PULSE"
    )
}

@Entity(tableName = "controller_profiles")
data class ControllerProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val subtitle: String,
    val templateType: String = GamepadTemplateType.FPS.name,
    val accentThemeName: String = "CORAL_RED",
    val defaultPollingHz: Int = 1000,
    val responseCurveName: String = ResponseCurveType.S_CURVE_TACTICAL.name,
    val globalDeadzone: Float = 0.05f,
    val isActive: Boolean = false
) {
    val resolvedTemplate: GamepadTemplateType
        get() = GamepadTemplateType.entries.firstOrNull { it.name == templateType }
            ?: GamepadTemplateType.FPS
}

@Entity(tableName = "control_widgets")
data class ControlWidgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val profileId: Int,
    val widgetType: String, // ControlWidgetType.name
    val label: String,
    val subLabel: String = "",
    val bindingCode: String, // PcInputBinding.code
    // Normalized coordinates in the customizable gamepad deck canvas (0.0f .. 1.0f)
    val normX: Float,
    val normY: Float,
    val scale: Float = 1.0f,
    // Independent Trackpad / Control Width & Height aspect ratio multipliers & shape
    val widthScale: Float = 1.0f,
    val heightScale: Float = 1.0f,
    val trackpadShape: String = TrackpadShape.ROUNDED_SQUARE.name,
    val deadzone: Float = 0.06f,
    val responseCurve: String = ResponseCurveType.LINEAR.name,
    val turboEnabled: Boolean = false,
    val turboRateHz: Int = 15,
    val hapticIntensity: Int = 2,
    val customColorHex: Long = 0L
) {
    val resolvedType: ControlWidgetType
        get() = ControlWidgetType.entries.firstOrNull { it.name == widgetType }
            ?: ControlWidgetType.CIRCULAR_WELL

    val resolvedBinding: PcInputBinding
        get() = PcInputBinding.fromCode(bindingCode)

    val resolvedCurve: ResponseCurveType
        get() = ResponseCurveType.entries.firstOrNull { it.name == responseCurve }
            ?: ResponseCurveType.LINEAR

    val resolvedTrackpadShape: TrackpadShape
        get() = TrackpadShape.entries.firstOrNull { it.name == trackpadShape }
            ?: TrackpadShape.ROUNDED_SQUARE
}

@Entity(tableName = "paired_pc_hosts")
data class PairedPcHostEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hostName: String,
    val hostAddress: String,
    val port: Int = 27015,
    val protocol: String = "HYBRID_BT_AND_UDP",
    val lastLatencyMs: Float = 1.8f,
    val isPreferred: Boolean = true,
    val lastConnectedTimestamp: Long = System.currentTimeMillis()
)
