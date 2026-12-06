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
        displayName = "iPadOS / Xbox Wireless HID (GCExtendedGamepad + PC)",
        shortBadge = "iPadOS + XBOX",
        sdpDeviceName = "Xbox Wireless Controller",
        sdpDescription = "Xbox Wireless Gamepad (iPadOS GCController & PC)",
        sdpProvider = "Microsoft",
        subclassByte = 0x08.toByte() // Peripheral Subclass: Gamepad (CoD 0x002508)
    ),
    PC_GENERIC_16BTN(
        displayName = "PC / Steam DirectInput (16-Button + Rotary Encoder)",
        shortBadge = "PC + ROTARY",
        sdpDeviceName = "TactilePad Pro Controller",
        sdpDescription = "Low-Latency Tactile PC Gamepad",
        sdpProvider = "TactilePad Studio",
        subclassByte = 0xC0.toByte() // Combo HID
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
 *    Matches Apple `GCController` (`GCExtendedGamepad`) & Xbox Wireless HID layout:
 *    - 4 Signed 8-bit Analog Stick Axes: X (LX), Y (LY), Z (RX), Rz (RY) (-127..127)
 *    - 2 Unsigned 8-bit Analog Triggers: Rx (L2), Ry (R2) (0..255)
 *    - 1 Standard 8-Way D-Pad Hat Switch (Usage 0x39, Logical 1..8, Null State, 4 bits + 4-bit pad)
 *    - 16 Digital Buttons (Usage Page 0x09 Button 1..16, 2 bytes)
 * 2. `DESCRIPTOR_BYTES`:
 *    PC / Steam 16-button bitmask + 4 signed stick axes + L2, R2, and Rotary Encoder Dial.
 */
object HidGamepadDescriptor {
    const val REPORT_ID: Int = 1

    val IPADOS_XBOX_DESCRIPTOR_BYTES: ByteArray = byteArrayOf(
        0x05.toByte(), 0x01.toByte(),       // Usage Page (Generic Desktop Ctrls)
        0x09.toByte(), 0x05.toByte(),       // Usage (Game Pad)
        0xA1.toByte(), 0x01.toByte(),       // Collection (Application)
        0x85.toByte(), REPORT_ID.toByte(),  //   Report ID (1)
        // 4 Signed 8-bit Stick Axes: LX (X), LY (Y), RX (Z), RY (Rz) (4 bytes)
        0x05.toByte(), 0x01.toByte(),       //   Usage Page (Generic Desktop Ctrls)
        0x09.toByte(), 0x30.toByte(),       //   Usage (X - Left Thumbstick X)
        0x09.toByte(), 0x31.toByte(),       //   Usage (Y - Left Thumbstick Y)
        0x09.toByte(), 0x32.toByte(),       //   Usage (Z - Right Thumbstick X)
        0x09.toByte(), 0x35.toByte(),       //   Usage (Rz - Right Thumbstick Y)
        0x15.toByte(), 0x81.toByte(),       //   Logical Minimum (-127)
        0x25.toByte(), 0x7F.toByte(),       //   Logical Maximum (127)
        0x75.toByte(), 0x08.toByte(),       //   Report Size (8 bits)
        0x95.toByte(), 0x04.toByte(),       //   Report Count (4 axes)
        0x81.toByte(), 0x02.toByte(),       //   Input (Data,Var,Abs)
        // 2 Unsigned 8-bit Analog Triggers: L2 (Rx), R2 (Ry) (2 bytes)
        0x09.toByte(), 0x33.toByte(),       //   Usage (Rx - Left Trigger L2)
        0x09.toByte(), 0x34.toByte(),       //   Usage (Ry - Right Trigger R2)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x00.toByte(), // Logical Maximum (255)
        0x75.toByte(), 0x08.toByte(),       //   Report Size (8 bits)
        0x95.toByte(), 0x02.toByte(),       //   Report Count (2 triggers)
        0x81.toByte(), 0x02.toByte(),       //   Input (Data,Var,Abs)
        // 8-Way D-Pad Hat Switch (4 bits, 1..8 with 0 = Null/Centered) + 4-bit padding (1 byte)
        0x09.toByte(), 0x39.toByte(),       //   Usage (Hat switch)
        0x15.toByte(), 0x01.toByte(),       //   Logical Minimum (1)
        0x25.toByte(), 0x08.toByte(),       //   Logical Maximum (8)
        0x35.toByte(), 0x00.toByte(),       //   Physical Minimum (0)
        0x46.toByte(), 0x3B.toByte(), 0x01.toByte(), // Physical Maximum (315 degrees)
        0x65.toByte(), 0x14.toByte(),       //   Unit (Eng Rot: Angular Pos, Degrees)
        0x75.toByte(), 0x04.toByte(),       //   Report Size (4 bits)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1 hat switch)
        0x81.toByte(), 0x42.toByte(),       //   Input (Data,Var,Abs,Null State)
        0x65.toByte(), 0x00.toByte(),       //   Unit (None)
        0x75.toByte(), 0x04.toByte(),       //   Report Size (4 bits constant padding)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x81.toByte(), 0x03.toByte(),       //   Input (Const,Var,Abs)
        // 16 Digital Action & System Buttons (2 bytes)
        0x05.toByte(), 0x09.toByte(),       //   Usage Page (Button)
        0x19.toByte(), 0x01.toByte(),       //   Usage Minimum (Button 1)
        0x29.toByte(), 0x10.toByte(),       //   Usage Maximum (Button 16)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(),       //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(),       //   Report Size (1 bit)
        0x95.toByte(), 0x10.toByte(),       //   Report Count (16 buttons)
        0x81.toByte(), 0x02.toByte(),       //   Input (Data,Var,Abs)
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

    companion object {
        fun fromCode(code: String): PcInputBinding =
            entries.firstOrNull { it.code == code } ?: XINPUT_A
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
     * 9-byte Bluetooth HID Gamepad payload matching the selected `HidCompatibilityProfile`.
     */
    fun toBluetoothHidPayload(
        profile: HidCompatibilityProfile = HidCompatibilityProfile.IPADOS_XBOX_WIRELESS
    ): ByteArray {
        val btnLow = (buttonsMask and 0xFF).toByte()
        val btnHigh = ((buttonsMask ushr 8) and 0xFF).toByte()

        return when (profile) {
            HidCompatibilityProfile.IPADOS_XBOX_WIRELESS -> {
                val hatByte = (computeHatSwitchValue() and 0x0F).toByte()
                byteArrayOf(
                    leftStickX.coerceIn(-127, 127).toByte(),
                    leftStickY.coerceIn(-127, 127).toByte(),
                    rightStickX.coerceIn(-127, 127).toByte(),
                    rightStickY.coerceIn(-127, 127).toByte(),
                    leftTrigger.coerceIn(0, 255).toByte(),
                    rightTrigger.coerceIn(0, 255).toByte(),
                    hatByte,
                    btnLow,
                    btnHigh
                )
            }

            HidCompatibilityProfile.PC_GENERIC_16BTN -> {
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
     * [Magic 0x54 'T'][Seq 1B][9B HID Payload][CRC8 1B]
     */
    fun toUdpFrame(): ByteArray {
        val hid = toBluetoothHidPayload()
        val packet = ByteArray(12)
        packet[0] = 0x54.toByte() // 'T' for TactilePad frame header
        packet[1] = (sequenceNumber and 0xFF).toByte()
        System.arraycopy(hid, 0, packet, 2, hid.size)
        packet[11] = computeCrc8(packet, 11)
        return packet
    }

    fun toHexInspectionString(): String {
        val frame = toUdpFrame()
        return frame.joinToString(" ") { byte ->
            "%02X".format(byte.toInt() and 0xFF)
        }
    }

    companion object {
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
