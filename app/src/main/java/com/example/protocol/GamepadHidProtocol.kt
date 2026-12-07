package com.example.protocol

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign

enum class HidCompatibilityProfile(
    val displayName: String,
    val shortBadge: String,
    val sdpDeviceName: String,
    val sdpDescription: String,
    val sdpProvider: String,
    val subclassByte: Byte
) {
    IPADOS_XBOX_WIRELESS(
        displayName = "iPadOS / Xbox Wireless HID (Model 1708 16-Byte XInput)",
        shortBadge = "iPadOS + XBOX",
        sdpDeviceName = "Xbox Wireless Controller",
        sdpDescription = "Xbox Wireless Gamepad (iPadOS GCController & PC)",
        sdpProvider = "Microsoft",
        subclassByte = 0x02.toByte() // BluetoothHidDevice.SUBCLASS2_GAMEPAD (0x02)
    ),
    PC_GENERIC_16BTN(
        displayName = "PC / Steam DirectInput (16-Button + Rotary Encoder)",
        shortBadge = "PC + ROTARY",
        sdpDeviceName = "TactilePad Pro Controller",
        sdpDescription = "Low-Latency Tactile PC Gamepad",
        sdpProvider = "TactilePad Studio",
        subclassByte = 0x02.toByte() // BluetoothHidDevice.SUBCLASS2_GAMEPAD (0x02)
    );

    val descriptorBytes: ByteArray
        get() = when (this) {
            IPADOS_XBOX_WIRELESS -> HidGamepadDescriptor.IPADOS_XBOX_DESCRIPTOR_BYTES
            PC_GENERIC_16BTN -> HidGamepadDescriptor.DESCRIPTOR_BYTES
        }
}

/**
 * Standard Bluetooth/USB HID Gamepad Report Descriptors (Report ID 1):
 * 1. `IPADOS_XBOX_DESCRIPTOR_BYTES`:
 *    Authentic Xbox One S Wireless Controller (Model 1708, VID 0x045E, PID 0x02FD) 150-byte HID Report Descriptor
 *    producing a 16-byte Report ID 1 payload expected by Apple `GCController` (`_GCXboxControllerProfile`),
 *    Windows XInput, macOS, Android, and Linux `xpadneo`:
 *    - Bytes 0..3: Left Stick X & Y (`uint16_t` 0..65535, neutral = 32768)
 *    - Bytes 4..7: Right Stick Z & Rz (`uint16_t` 0..65535, neutral = 32768)
 *    - Bytes 8..9: Left Trigger Brake (`0x05, 0x02, 0x09, 0xC5`, 10-bit 0..1023 + 6-bit pad)
 *    - Bytes 10..11: Right Trigger Accelerator (`0x05, 0x02, 0x09, 0xC4`, 10-bit 0..1023 + 6-bit pad)
 *    - Byte 12: 8-Way D-Pad Hat Switch (`0x09, 0x39`, Logical 1..8, Null = 0, 4 bits + 4-bit pad)
 *    - Bytes 13..14: 15 Digital Buttons (`0x05, 0x09, 0x19, 0x01, 0x29, 0x0F` + 1-bit pad)
 *    - Byte 15: Consumer Control `AC Back` (`0x05, 0x0C, 0x0A, 0x24, 0x02`, 1 bit + 7-bit pad)
 * 2. `DESCRIPTOR_BYTES`:
 *    PC / Steam 16-button bitmask + 4 signed stick axes + L2, R2, and Rotary Encoder Dial (9 bytes).
 */
object HidGamepadDescriptor {
    const val REPORT_ID: Int = 1

    val IPADOS_XBOX_DESCRIPTOR_BYTES: ByteArray = byteArrayOf(
        0x05.toByte(), 0x01.toByte(),       // Usage Page (Generic Desktop Ctrls)
        0x09.toByte(), 0x05.toByte(),       // Usage (Game Pad)
        0xA1.toByte(), 0x01.toByte(),       // Collection (Application)
        0x85.toByte(), REPORT_ID.toByte(),  //   Report ID (1)

        // 1. Left Thumbstick X & Y (16-bit unsigned 0..65535, 4 bytes)
        0x09.toByte(), 0x01.toByte(),       //   Usage (Pointer)
        0xA1.toByte(), 0x00.toByte(),       //   Collection (Physical)
        0x09.toByte(), 0x30.toByte(),       //     Usage (X)
        0x09.toByte(), 0x31.toByte(),       //     Usage (Y)
        0x15.toByte(), 0x00.toByte(),       //     Logical Minimum (0)
        0x27.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0x00.toByte(), 0x00.toByte(), // Logical Maximum (65535)
        0x95.toByte(), 0x02.toByte(),       //     Report Count (2)
        0x75.toByte(), 0x10.toByte(),       //     Report Size (16)
        0x81.toByte(), 0x02.toByte(),       //     Input (Data,Var,Abs)
        0xC0.toByte(),                      //   End Collection

        // 2. Right Thumbstick Z & Rz (16-bit unsigned 0..65535, 4 bytes)
        0x09.toByte(), 0x01.toByte(),       //   Usage (Pointer)
        0xA1.toByte(), 0x00.toByte(),       //   Collection (Physical)
        0x09.toByte(), 0x32.toByte(),       //     Usage (Z)
        0x09.toByte(), 0x35.toByte(),       //     Usage (Rz)
        0x15.toByte(), 0x00.toByte(),       //     Logical Minimum (0)
        0x27.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0x00.toByte(), 0x00.toByte(), // Logical Maximum (65535)
        0x95.toByte(), 0x02.toByte(),       //     Report Count (2)
        0x75.toByte(), 0x10.toByte(),       //     Report Size (16)
        0x81.toByte(), 0x02.toByte(),       //     Input (Data,Var,Abs)
        0xC0.toByte(),                      //   End Collection

        // 3. Left Trigger L2 (Sim Controls: Brake 0xC5, 10-bit 0..1023 + 6-bit pad = 2 bytes)
        0x05.toByte(), 0x02.toByte(),       //   Usage Page (Sim Ctrls)
        0x09.toByte(), 0xC5.toByte(),       //   Usage (Brake)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x03.toByte(), // Logical Maximum (1023)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x75.toByte(), 0x0A.toByte(),       //   Report Size (10)
        0x81.toByte(), 0x02.toByte(),       //   Input (Data,Var,Abs)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x00.toByte(),       //   Logical Maximum (0)
        0x75.toByte(), 0x06.toByte(),       //   Report Size (6)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x81.toByte(), 0x03.toByte(),       //   Input (Const,Var,Abs)

        // 4. Right Trigger R2 (Sim Controls: Accelerator 0xC4, 10-bit 0..1023 + 6-bit pad = 2 bytes)
        0x05.toByte(), 0x02.toByte(),       //   Usage Page (Sim Ctrls)
        0x09.toByte(), 0xC4.toByte(),       //   Usage (Accelerator)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x03.toByte(), // Logical Maximum (1023)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x75.toByte(), 0x0A.toByte(),       //   Report Size (10)
        0x81.toByte(), 0x02.toByte(),       //   Input (Data,Var,Abs)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x00.toByte(),       //   Logical Maximum (0)
        0x75.toByte(), 0x06.toByte(),       //   Report Size (6)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x81.toByte(), 0x03.toByte(),       //   Input (Const,Var,Abs)

        // 5. 8-Way D-Pad Hat Switch (1..8, Null State = 0, 4 bits + 4-bit pad = 1 byte)
        0x05.toByte(), 0x01.toByte(),       //   Usage Page (Generic Desktop Ctrls)
        0x09.toByte(), 0x39.toByte(),       //   Usage (Hat switch)
        0x15.toByte(), 0x01.toByte(),       //   Logical Minimum (1)
        0x25.toByte(), 0x08.toByte(),       //   Logical Maximum (8)
        0x35.toByte(), 0x00.toByte(),       //   Physical Minimum (0)
        0x46.toByte(), 0x3B.toByte(), 0x01.toByte(), // Physical Maximum (315)
        0x66.toByte(), 0x14.toByte(), 0x00.toByte(), // Unit (Eng Rot: Angular Pos)
        0x75.toByte(), 0x04.toByte(),       //   Report Size (4)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x81.toByte(), 0x42.toByte(),       //   Input (Data,Var,Abs,Null State)
        0x75.toByte(), 0x04.toByte(),       //   Report Size (4)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x00.toByte(),       //   Logical Maximum (0)
        0x35.toByte(), 0x00.toByte(),       //   Physical Minimum (0)
        0x45.toByte(), 0x00.toByte(),       //   Physical Maximum (0)
        0x65.toByte(), 0x00.toByte(),       //   Unit (None)
        0x81.toByte(), 0x03.toByte(),       //   Input (Const,Var,Abs)

        // 6. 15 Digital Buttons (Button 1..15 + 1-bit pad = 2 bytes)
        0x05.toByte(), 0x09.toByte(),       //   Usage Page (Button)
        0x19.toByte(), 0x01.toByte(),       //   Usage Minimum (0x01)
        0x29.toByte(), 0x0F.toByte(),       //   Usage Maximum (0x0F)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(),       //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(),       //   Report Size (1)
        0x95.toByte(), 0x0F.toByte(),       //   Report Count (15)
        0x81.toByte(), 0x02.toByte(),       //   Input (Data,Var,Abs)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x00.toByte(),       //   Logical Maximum (0)
        0x75.toByte(), 0x01.toByte(),       //   Report Size (1)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x81.toByte(), 0x03.toByte(),       //   Input (Const,Var,Abs)

        // 7. Consumer Control AC Back (View/Select button on Xbox 1708, 1 bit + 7-bit pad = 1 byte)
        0x05.toByte(), 0x0C.toByte(),       //   Usage Page (Consumer)
        0x0A.toByte(), 0x24.toByte(), 0x02.toByte(), // Usage (AC Back 0x0224)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(),       //   Logical Maximum (1)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x75.toByte(), 0x01.toByte(),       //   Report Size (1)
        0x81.toByte(), 0x02.toByte(),       //   Input (Data,Var,Abs)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x00.toByte(),       //   Logical Maximum (0)
        0x75.toByte(), 0x07.toByte(),       //   Report Size (7)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x81.toByte(), 0x03.toByte(),       //   Input (Const,Var,Abs)

        0xC0.toByte()                       // End Collection
    )

    val DESCRIPTOR_BYTES: ByteArray = byteArrayOf(
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop Ctrls)
        0x09.toByte(), 0x05.toByte(), // Usage (Game Pad)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), REPORT_ID.toByte(), //   Report ID (1)
        // 16 Buttons (2 bytes)
        0x05.toByte(), 0x09.toByte(), //   Usage Page (Button)
        0x19.toByte(), 0x01.toByte(), //   Usage Minimum (0x01)
        0x29.toByte(), 0x10.toByte(), //   Usage Maximum (0x10)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(), //   Report Size (1 bit)
        0x95.toByte(), 0x10.toByte(), //   Report Count (16 buttons)
        0x81.toByte(), 0x02.toByte(), //   Input (Data,Var,Abs)
        // 4 Signed Axes: LX, LY, RX, RY (4 bytes)
        0x05.toByte(), 0x01.toByte(), //   Usage Page (Generic Desktop Ctrls)
        0x09.toByte(), 0x30.toByte(), //   Usage (X)
        0x09.toByte(), 0x31.toByte(), //   Usage (Y)
        0x09.toByte(), 0x32.toByte(), //   Usage (Z)
        0x09.toByte(), 0x35.toByte(), //   Usage (Rz)
        0x15.toByte(), 0x81.toByte(), //   Logical Minimum (-127)
        0x25.toByte(), 0x7F.toByte(), //   Logical Maximum (127)
        0x75.toByte(), 0x08.toByte(), //   Report Size (8 bits)
        0x95.toByte(), 0x04.toByte(), //   Report Count (4 axes)
        0x81.toByte(), 0x02.toByte(), //   Input (Data,Var,Abs)
        // 3 Unsigned Analog Channels: L2, R2, Rotary Dial (3 bytes)
        0x09.toByte(), 0x33.toByte(), //   Usage (Rx - Left Trigger)
        0x09.toByte(), 0x34.toByte(), //   Usage (Ry - Right Trigger)
        0x09.toByte(), 0x37.toByte(), //   Usage (Dial / Rotary Encoder)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x00.toByte(), // Logical Maximum (255)
        0x75.toByte(), 0x08.toByte(), //   Report Size (8 bits)
        0x95.toByte(), 0x03.toByte(), //   Report Count (3 analog faders/dial)
        0x81.toByte(), 0x02.toByte(), //   Input (Data,Var,Abs)
        0xC0.toByte()                 // End Collection
    )
}

enum class PcInputBinding(
    val code: String,
    val displayName: String,
    val shortTag: String,
    val category: String,
    val bitMask: Int = 0
) {
    XINPUT_A("XINPUT_A", "Gamepad A (Cross)", "A", "XInput Buttons", 1 shl 0),
    XINPUT_B("XINPUT_B", "Gamepad B (Circle)", "B", "XInput Buttons", 1 shl 1),
    XINPUT_X("XINPUT_X", "Gamepad X (Square)", "X", "XInput Buttons", 1 shl 2),
    XINPUT_Y("XINPUT_Y", "Gamepad Y (Triangle)", "Y", "XInput Buttons", 1 shl 3),
    XINPUT_LB("XINPUT_LB", "Left Bumper (L1)", "L1", "XInput Buttons", 1 shl 4),
    XINPUT_RB("XINPUT_RB", "Right Bumper (R1)", "R1", "XInput Buttons", 1 shl 5),
    XINPUT_BACK("XINPUT_BACK", "Select / View", "SEL", "XInput Buttons", 1 shl 6),
    XINPUT_START("XINPUT_START", "Start / Menu", "STR", "XInput Buttons", 1 shl 7),
    XINPUT_L3("XINPUT_L3", "Left Stick Click (L3)", "L3", "XInput Buttons", 1 shl 8),
    XINPUT_R3("XINPUT_R3", "Right Stick Click (R3)", "R3", "XInput Buttons", 1 shl 9),
    DPAD_UP("DPAD_UP", "D-Pad Up", "UP", "Directional Pad", 1 shl 10),
    DPAD_DOWN("DPAD_DOWN", "D-Pad Down", "DN", "Directional Pad", 1 shl 11),
    DPAD_LEFT("DPAD_LEFT", "D-Pad Left", "LT", "Directional Pad", 1 shl 12),
    DPAD_RIGHT("DPAD_RIGHT", "D-Pad Right", "RT", "Directional Pad", 1 shl 13),
    KEY_SPACE("KEY_SPACE", "PC Key: Spacebar (Jump/Brake)", "SPC", "PC Scancode", 1 shl 14),
    KEY_RELOAD("KEY_RELOAD", "PC Key: R (Reload / Reset)", "RLD", "PC Scancode", 1 shl 15),
    XINPUT_GUIDE("XINPUT_GUIDE", "Xbox Guide / Home Nexus", "XBOX", "System & FPS Macros", 1 shl 14),
    SPECIAL_FUNCTION("SPECIAL_FUNC", "Special / Capture / Macro", "SPEC", "System & FPS Macros", 1 shl 15),
    TOGGLE_TURBO("TOGGLE_TURBO", "Turbo Rapid-Fire Toggle (On/Off)", "TURBO", "System & FPS Macros", 0),
    TOGGLE_AIM_ASSIST("TOGGLE_AIM_ASSIST", "Aim Assist Precision Toggle (On/Off)", "AIM+", "System & FPS Macros", 0),
    AXIS_L2_TRIGGER("AXIS_L2", "Left Analog Trigger (0..255)", "L2", "Analog Axes", 0),
    AXIS_R2_TRIGGER("AXIS_R2", "Right Analog Trigger (0..255)", "R2", "Analog Axes", 0),
    ROTARY_DIAL_AXIS("ROTARY_DIAL", "Rotary Encoder (Trim/FOV/Wheel)", "DIAL", "Analog Axes", 0),
    LEFT_STICK_XY("LEFT_STICK", "Left Analog Stick (X/Y)", "LS", "Analog Axes", 0),
    RIGHT_STICK_XY("RIGHT_STICK", "Right Analog Stick (X/Y)", "RS", "Analog Axes", 0);

    val isDpad: Boolean
        get() = this == DPAD_UP || this == DPAD_DOWN || this == DPAD_LEFT || this == DPAD_RIGHT

    val isCombinableButton: Boolean
        get() = this != LEFT_STICK_XY &&
            this != RIGHT_STICK_XY &&
            this != ROTARY_DIAL_AXIS &&
            this != TOGGLE_TURBO &&
            this != TOGGLE_AIM_ASSIST

    companion object {
        val combinableBindings: List<PcInputBinding>
            get() = entries.filter { it.isCombinableButton }

        fun fromCode(code: String): PcInputBinding {
            val primaryToken = code.substringBefore("+").substringBefore(",").trim()
            return entries.firstOrNull {
                it.code.equals(primaryToken, ignoreCase = true) ||
                    it.shortTag.equals(primaryToken, ignoreCase = true)
            } ?: XINPUT_A
        }

        fun parseComboCodes(bindingCode: String): List<PcInputBinding> {
            val tokens = bindingCode.split("+", ",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (tokens.isEmpty()) return listOf(XINPUT_A)
            return tokens.mapNotNull { token ->
                entries.firstOrNull {
                    it.code.equals(token, ignoreCase = true) ||
                        it.shortTag.equals(token, ignoreCase = true)
                }
            }.distinct().ifEmpty { listOf(fromCode(bindingCode)) }
        }

        fun encodeComboCodes(bindings: Collection<PcInputBinding>): String {
            val distinct = bindings.distinct()
            if (distinct.isEmpty()) return XINPUT_A.code
            return distinct.joinToString("+") { it.code }
        }

        fun formatComboLabel(bindings: Collection<PcInputBinding>): String {
            val distinct = bindings.distinct()
            if (distinct.isEmpty()) return XINPUT_A.shortTag
            return distinct.joinToString("+") { it.shortTag }
        }
    }
}

enum class ResponseCurveType(
    val displayName: String,
    val description: String,
    val exponent: Float
) {
    LINEAR("Linear 1:1", "Raw proportional hardware response", 1.0f),
    EXPONENTIAL_PRECISION("Precision Expo", "Fine micro-aim around center, full speed at edge", 2.1f),
    S_CURVE_TACTICAL("Tactical S-Curve", "Balanced mid-range acceleration with smooth ramp", 1.55f),
    AGGRESSIVE_SNAP("Instant Snap", "Fast competitive trigger and quick turn response", 0.6f);

    fun transform(rawInput: Float, deadzone: Float): Float {
        val clampedDeadzone = deadzone.coerceIn(0f, 0.45f)
        val magnitude = abs(rawInput)
        if (magnitude <= clampedDeadzone) return 0f
        val rescaled = ((magnitude - clampedDeadzone) / (1f - clampedDeadzone)).coerceIn(0f, 1f)
        val curved = matchCurve(rescaled)
        return (curved * sign(rawInput)).coerceIn(-1f, 1f)
    }

    private fun matchCurve(x: Float): Float = when (this) {
        LINEAR -> x
        EXPONENTIAL_PRECISION -> x.pow(exponent)
        AGGRESSIVE_SNAP -> x.pow(exponent)
        S_CURVE_TACTICAL -> {
            // Smoothstep cubic S-curve blended with linear
            val smooth = x * x * (3f - 2f * x)
            (0.65f * smooth + 0.35f * x).coerceIn(0f, 1f)
        }
    }
}

enum class PollingRatePreset(
    val hz: Int,
    val intervalMs: Long,
    val label: String,
    val shortBadge: String
) {
    RATE_125HZ(125, 8L, "125 Hz Eco", "125Hz"),
    RATE_250HZ(250, 4L, "250 Hz Balanced", "250Hz"),
    RATE_500HZ(500, 2L, "500 Hz Low-Latency", "500Hz"),
    RATE_1000HZ(1000, 1L, "1000 Hz Esports", "1000Hz")
}

data class GamepadHidReport(
    val sequenceNumber: Int = 0,
    val buttonsMask: Int = 0,
    val leftStickX: Int = 0,   // -127..127
    val leftStickY: Int = 0,   // -127..127
    val rightStickX: Int = 0,  // -127..127
    val rightStickY: Int = 0,  // -127..127
    val leftTrigger: Int = 0,  // 0..255
    val rightTrigger: Int = 0, // 0..255
    val rotaryDial: Int = 128, // 0..255
    val timestampNanos: Long = System.nanoTime()
) {
    /**
     * 8-Way Hat Switch value (1..8, 0 = Centered/Null) for iPadOS `GCController` / Xbox Wireless HID.
     */
    fun computeHatSwitchValue(): Int {
        val up = (buttonsMask and PcInputBinding.DPAD_UP.bitMask) != 0
        val down = (buttonsMask and PcInputBinding.DPAD_DOWN.bitMask) != 0
        val left = (buttonsMask and PcInputBinding.DPAD_LEFT.bitMask) != 0
        val right = (buttonsMask and PcInputBinding.DPAD_RIGHT.bitMask) != 0

        return when {
            up && right -> 2   // NE (45°)
            up && left -> 8    // NW (315°)
            down && right -> 4 // SE (135°)
            down && left -> 6  // SW (225°)
            up -> 1            // N (0°)
            right -> 3         // E (90°)
            down -> 5          // S (180°)
            left -> 7          // W (270°)
            else -> 0          // Null State (Centered)
        }
    }

    /**
     * Converts internal button bitmask into the 15-bit Xbox One S (Model 1708) Bluetooth HID button layout:
     * Bit 0: A, Bit 1: B, Bit 3: X, Bit 4: Y, Bit 6: LB, Bit 7: RB,
     * Bit 10: Back/View, Bit 11: Start/Menu, Bit 12: Xbox Guide, Bit 13: L3, Bit 14: R3.
     */
    fun computeXbox1708ButtonMask(): Int {
        var xMask = 0
        if ((buttonsMask and PcInputBinding.XINPUT_A.bitMask) != 0) xMask = xMask or (1 shl 0)
        if ((buttonsMask and PcInputBinding.XINPUT_B.bitMask) != 0) xMask = xMask or (1 shl 1)
        if ((buttonsMask and PcInputBinding.XINPUT_X.bitMask) != 0) xMask = xMask or (1 shl 3)
        if ((buttonsMask and PcInputBinding.XINPUT_Y.bitMask) != 0) xMask = xMask or (1 shl 4)
        if ((buttonsMask and PcInputBinding.XINPUT_LB.bitMask) != 0) xMask = xMask or (1 shl 6)
        if ((buttonsMask and PcInputBinding.XINPUT_RB.bitMask) != 0) xMask = xMask or (1 shl 7)
        if ((buttonsMask and PcInputBinding.XINPUT_BACK.bitMask) != 0) xMask = xMask or (1 shl 10)
        if ((buttonsMask and PcInputBinding.XINPUT_START.bitMask) != 0) xMask = xMask or (1 shl 11)
        if ((buttonsMask and PcInputBinding.XINPUT_GUIDE.bitMask) != 0) xMask = xMask or (1 shl 12)
        if ((buttonsMask and PcInputBinding.XINPUT_L3.bitMask) != 0) xMask = xMask or (1 shl 13)
        if ((buttonsMask and PcInputBinding.XINPUT_R3.bitMask) != 0) xMask = xMask or (1 shl 14)
        if ((buttonsMask and PcInputBinding.SPECIAL_FUNCTION.bitMask) != 0) xMask = xMask or (1 shl 2)
        return xMask
    }

    /**
     * Bluetooth HID Gamepad payload matching the selected `HidCompatibilityProfile`:
     * - `IPADOS_XBOX_WIRELESS`: Authentic 16-byte Xbox One S (Model 1708) Report ID 1 payload.
     * - `PC_GENERIC_16BTN`: 9-byte PC / DirectInput payload.
     */
    fun toBluetoothHidPayload(
        profile: HidCompatibilityProfile = HidCompatibilityProfile.IPADOS_XBOX_WIRELESS
    ): ByteArray {
        return when (profile) {
            HidCompatibilityProfile.IPADOS_XBOX_WIRELESS -> {
                val lx16 = signedByteToUnsigned16(leftStickX)
                val ly16 = signedByteToUnsigned16(leftStickY)
                val rx16 = signedByteToUnsigned16(rightStickX)
                val ry16 = signedByteToUnsigned16(rightStickY)
                val l210 = ((leftTrigger.coerceIn(0, 255) * 1023) / 255).coerceIn(0, 1023)
                val r210 = ((rightTrigger.coerceIn(0, 255) * 1023) / 255).coerceIn(0, 1023)
                val hatByte = (computeHatSwitchValue() and 0x0F).toByte()
                val xboxBtns = computeXbox1708ButtonMask()
                val acBackByte = if ((buttonsMask and PcInputBinding.XINPUT_BACK.bitMask) != 0) 0x01.toByte() else 0x00.toByte()

                byteArrayOf(
                    (lx16 and 0xFF).toByte(),
                    ((lx16 ushr 8) and 0xFF).toByte(),
                    (ly16 and 0xFF).toByte(),
                    ((ly16 ushr 8) and 0xFF).toByte(),
                    (rx16 and 0xFF).toByte(),
                    ((rx16 ushr 8) and 0xFF).toByte(),
                    (ry16 and 0xFF).toByte(),
                    ((ry16 ushr 8) and 0xFF).toByte(),
                    (l210 and 0xFF).toByte(),
                    ((l210 ushr 8) and 0xFF).toByte(),
                    (r210 and 0xFF).toByte(),
                    ((r210 ushr 8) and 0xFF).toByte(),
                    hatByte,
                    (xboxBtns and 0xFF).toByte(),
                    ((xboxBtns ushr 8) and 0xFF).toByte(),
                    acBackByte
                )
            }

            HidCompatibilityProfile.PC_GENERIC_16BTN -> {
                val btnLow = (buttonsMask and 0xFF).toByte()
                val btnHigh = ((buttonsMask ushr 8) and 0xFF).toByte()
                byteArrayOf(
                    btnLow,
                    btnHigh,
                    leftStickX.coerceIn(-127, 127).toByte(),
                    leftStickY.coerceIn(-127, 127).toByte(),
                    rightStickX.coerceIn(-127, 127).toByte(),
                    rightStickY.coerceIn(-127, 127).toByte(),
                    leftTrigger.coerceIn(0, 255).toByte(),
                    rightTrigger.coerceIn(0, 255).toByte(),
                    rotaryDial.coerceIn(0, 255).toByte()
                )
            }
        }
    }

    /**
     * 12-byte Low-Latency UDP frame:
     * [Magic 0x54 'T'][Seq 1B][9B PC HID Payload][CRC8 1B]
     */
    fun toUdpFrame(): ByteArray {
        val hid = toBluetoothHidPayload(HidCompatibilityProfile.PC_GENERIC_16BTN)
        val packet = ByteArray(12)
        packet[0] = 0x54.toByte() // 'T' for TactilePad frame header
        packet[1] = (sequenceNumber and 0xFF).toByte()
        System.arraycopy(hid, 0, packet, 2, hid.size)
        packet[11] = computeCrc8(packet, 11)
        return packet
    }

    fun toHexInspectionString(): String {
        val frame = toBluetoothHidPayload(HidCompatibilityProfile.IPADOS_XBOX_WIRELESS)
        return frame.joinToString(" ") { byte ->
            "%02X".format(byte.toInt() and 0xFF)
        }
    }

    companion object {
        fun signedByteToUnsigned16(signedByte: Int): Int {
            val clamped = signedByte.coerceIn(-127, 127)
            if (clamped == 0) return 32768
            return (32768 + ((clamped * 32767) / 127)).coerceIn(0, 65535)
        }
        fun computeCrc8(data: ByteArray, length: Int): Byte {
            var crc = 0x00
            for (i in 0 until length) {
                crc = crc xor (data[i].toInt() and 0xFF)
                for (bit in 0 until 8) {
                    crc = if ((crc and 0x80) != 0) {
                        ((crc shl 1) xor 0x07) and 0xFF
                    } else {
                        (crc shl 1) and 0xFF
                    }
                }
            }
            return crc.toByte()
        }

        fun floatToSignedAxisByte(value: Float): Int =
            (value.coerceIn(-1f, 1f) * 127f).roundToInt().coerceIn(-127, 127)

        fun floatToUnsignedByte(value: Float): Int =
            (value.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
    }
}
