package com.example.data

import com.example.protocol.PcInputBinding
import com.example.protocol.ResponseCurveType
import kotlinx.coroutines.flow.Flow

class ControllerRepository(private val dao: ControllerDao) {

    val allProfiles: Flow<List<ControllerProfileEntity>> = dao.observeProfiles()
    val pairedHosts: Flow<List<PairedPcHostEntity>> = dao.observePairedHosts()

    fun observeWidgetsForProfile(profileId: Int): Flow<List<ControlWidgetEntity>> =
        dao.observeWidgetsForProfile(profileId)

    suspend fun ensureSeeded() {
        val existingProfiles = dao.getProfilesOnce()
        if (existingProfiles.size < GamepadTemplateType.entries.size) {
            val hadFpsBefore = existingProfiles.any { it.templateType == GamepadTemplateType.FPS.name }
            var fpsProfileId: Int? = null
            GamepadTemplateType.entries.forEach { template ->
                val alreadyHasTemplate = existingProfiles.any { it.templateType == template.name }
                if (!alreadyHasTemplate) {
                    val profileId = dao.insertProfile(
                        ControllerProfileEntity(
                            name = template.title,
                            subtitle = template.description,
                            templateType = template.name,
                            accentThemeName = template.defaultAccent,
                            defaultPollingHz = if (
                                template == GamepadTemplateType.FPS ||
                                template == GamepadTemplateType.STEAM_DECK
                            ) 1000 else 500,
                            responseCurveName = ResponseCurveType.S_CURVE_TACTICAL.name,
                            globalDeadzone = 0.05f,
                            isActive = template == GamepadTemplateType.FPS
                        )
                    ).toInt()
                    if (template == GamepadTemplateType.FPS) {
                        fpsProfileId = profileId
                    }
                    dao.insertWidgets(defaultWidgetsForTemplate(profileId, template))
                }
            }
            if (!hadFpsBefore && fpsProfileId != null) {
                dao.setActiveProfileId(fpsProfileId!!)
            }
        }

        if (dao.getPairedHostsOnce().isEmpty()) {
            dao.insertPairedHost(
                PairedPcHostEntity(
                    hostName = "Gaming Desktop • RTX Workstation",
                    hostAddress = "192.168.1.100",
                    port = 27015,
                    protocol = "HYBRID_BT_AND_UDP",
                    lastLatencyMs = 1.6f,
                    isPreferred = true
                )
            )
            dao.insertPairedHost(
                PairedPcHostEntity(
                    hostName = "Steam Deck / Living Room PC",
                    hostAddress = "192.168.1.142",
                    port = 27015,
                    protocol = "WIFI_UDP_DIRECT",
                    lastLatencyMs = 2.1f,
                    isPreferred = false
                )
            )
        }
    }

    suspend fun selectActiveProfile(profileId: Int) {
        dao.setActiveProfileId(profileId)
    }

    suspend fun updateProfile(profile: ControllerProfileEntity) {
        dao.updateProfile(profile)
    }

    suspend fun updateWidget(widget: ControlWidgetEntity) {
        dao.updateWidget(widget)
    }

    /**
     * One-tap Swap between Analog Thumb Joystick and Haptic Touch Trackpad.
     */
    suspend fun swapJoystickAndTrackpad(widget: ControlWidgetEntity) {
        val newType = if (widget.resolvedType == ControlWidgetType.THUMB_JOYSTICK) {
            ControlWidgetType.TOUCH_TRACKPAD
        } else {
            ControlWidgetType.THUMB_JOYSTICK
        }
        val newSubLabel = if (newType == ControlWidgetType.TOUCH_TRACKPAD) "TRACKPAD" else "JOYSTICK"
        dao.updateWidget(
            widget.copy(
                widgetType = newType.name,
                subLabel = newSubLabel
            )
        )
    }

    /**
     * Interchange / Swap the (normX, normY) positions of any two controls on the gamepad deck.
     */
    suspend fun interchangeWidgetPositions(first: ControlWidgetEntity, second: ControlWidgetEntity) {
        if (first.id == second.id) return
        dao.updateWidget(
            first.copy(
                normX = second.normX,
                normY = second.normY
            )
        )
        dao.updateWidget(
            second.copy(
                normX = first.normX,
                normY = first.normY
            )
        )
    }

    suspend fun addCustomWidget(
        profileId: Int,
        type: ControlWidgetType,
        binding: PcInputBinding,
        label: String,
        trackpadShape: TrackpadShape = TrackpadShape.ROUNDED_SQUARE
    ) {
        dao.insertWidget(
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = type.name,
                label = label.ifBlank { binding.shortTag },
                subLabel = type.shortBadge,
                bindingCode = binding.code,
                normX = 0.50f,
                normY = 0.50f,
                scale = 1.0f,
                widthScale = if (trackpadShape == TrackpadShape.WIDE_RECT) 1.35f else 1.0f,
                heightScale = if (trackpadShape == TrackpadShape.WIDE_RECT) 0.82f else 1.0f,
                trackpadShape = trackpadShape.name,
                deadzone = 0.06f,
                responseCurve = ResponseCurveType.LINEAR.name,
                turboEnabled = false,
                turboRateHz = 15
            )
        )
    }

    suspend fun deleteWidget(widgetId: Int) {
        dao.deleteWidgetById(widgetId)
    }

    suspend fun resetProfileLayout(profileId: Int) {
        dao.deleteWidgetsForProfile(profileId)
        val profiles = dao.getProfilesOnce()
        val profile = profiles.firstOrNull { it.id == profileId }
        val template = profile?.resolvedTemplate ?: GamepadTemplateType.FPS
        dao.insertWidgets(defaultWidgetsForTemplate(profileId, template))
    }

    suspend fun addOrUpdateHost(hostName: String, ipOrMac: String, port: Int, protocol: String) {
        dao.insertPairedHost(
            PairedPcHostEntity(
                hostName = hostName.ifBlank { "Custom PC Host" },
                hostAddress = ipOrMac.ifBlank { "192.168.1.100" },
                port = port,
                protocol = protocol,
                lastLatencyMs = 1.7f,
                isPreferred = true
            )
        )
    }

    suspend fun deleteHost(id: Int) {
        dao.deletePairedHost(id)
    }

    companion object {
        fun defaultWidgetsForTemplate(
            profileId: Int,
            template: GamepadTemplateType
        ): List<ControlWidgetEntity> = when (template) {
            GamepadTemplateType.FPS -> defaultFpsLayout(profileId)
            GamepadTemplateType.XBOX -> defaultXboxLayout(profileId)
            GamepadTemplateType.STEAM_DECK -> defaultSteamDeckLayout(profileId)
            GamepadTemplateType.PS5 -> defaultPs5DualSenseLayout(profileId)
            GamepadTemplateType.NINTENDO -> defaultNintendoProLayout(profileId)
            GamepadTemplateType.CUSTOM -> defaultCustomUserLayout(profileId)
        }

        /**
         * 0. Default "fps" Layout (matching user's schematic diagram):
         * - Top-Left large pink rectangular L1 pad
         * - Top-Right large pink rectangular R1 pad
         * - Top-Center-Right wide orange "Xbox" Guide bar, with "Turbo on/off" and "Aim assist on/off" orange squares below it
         * - Vertical column of 3 green square buttons ("Menu", "Options", "Special") between the Xbox group and R1
         * - Bottom-Left large pink "Track pad (RS)" with boxed "R3" button in its top-left corner
         * - Bottom-Right large pink "Track pad (LS)" with boxed "L3" button in its top-right corner
         * - Above the right-side LS trackpad: horizontal row of 4 red square buttons ("X", "Y", "A", "B")
         * - To the left of the right-side LS trackpad: vertical column of 4 blue square D-pad buttons ("up", "down", "right", "left")
         * - Bottom-Center (left of the blue D-pad column): diagonal pair of circular "R2" and "L2" trigger buttons
         */
        private fun defaultFpsLayout(profileId: Int): List<ControlWidgetEntity> = listOf(
            // Top-Left Large Pink Rectangular L1 Pad
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "L1",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_LB.code,
                normX = 0.115f,
                normY = 0.155f,
                scale = 1.0f,
                widthScale = 2.35f,
                heightScale = 1.45f,
                customColorHex = 0xFFF472B6
            ),
            // Top-Right Large Pink Rectangular R1 Pad
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "R1",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_RB.code,
                normX = 0.885f,
                normY = 0.155f,
                scale = 1.0f,
                widthScale = 2.35f,
                heightScale = 1.45f,
                customColorHex = 0xFFF472B6
            ),
            // Wide Orange Horizontal "Xbox" Guide Bar
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "Xbox",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_GUIDE.code,
                normX = 0.555f,
                normY = 0.080f,
                scale = 1.0f,
                widthScale = 2.10f,
                heightScale = 0.68f,
                customColorHex = 0xFFF59E0B
            ),
            // Orange Square: Turbo Toggle (Icon)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "Turbo",
                subLabel = "",
                bindingCode = PcInputBinding.TOGGLE_TURBO.code,
                normX = 0.514f,
                normY = 0.215f,
                scale = 1.0f,
                widthScale = 0.90f,
                heightScale = 0.82f,
                customColorHex = 0xFFF59E0B
            ),
            // Orange Square: Aim Assist Toggle (Icon)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "Aim",
                subLabel = "",
                bindingCode = PcInputBinding.TOGGLE_AIM_ASSIST.code,
                normX = 0.596f,
                normY = 0.215f,
                scale = 1.0f,
                widthScale = 0.90f,
                heightScale = 0.82f,
                customColorHex = 0xFFF59E0B
            ),
            // Green Column (Top): Menu (Icon)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "Menu",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_START.code,
                normX = 0.714f,
                normY = 0.080f,
                scale = 1.0f,
                widthScale = 0.84f,
                heightScale = 0.74f,
                customColorHex = 0xFF22C55E
            ),
            // Green Column (Middle): Options (Icon)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "Options",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_BACK.code,
                normX = 0.714f,
                normY = 0.215f,
                scale = 1.0f,
                widthScale = 0.84f,
                heightScale = 0.74f,
                customColorHex = 0xFF22C55E
            ),
            // Green Column (Bottom): Special (Icon)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "Special",
                subLabel = "",
                bindingCode = PcInputBinding.SPECIAL_FUNCTION.code,
                normX = 0.714f,
                normY = 0.350f,
                scale = 1.0f,
                widthScale = 0.84f,
                heightScale = 0.74f,
                customColorHex = 0xFF22C55E
            ),
            // Bottom-Left Large Pink Rectangular Trackpad: RS
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.TOUCH_TRACKPAD.name,
                label = "RS",
                subLabel = "",
                bindingCode = PcInputBinding.RIGHT_STICK_XY.code,
                normX = 0.175f,
                normY = 0.775f,
                scale = 1.0f,
                widthScale = 1.60f,
                heightScale = 1.18f,
                trackpadShape = TrackpadShape.WIDE_RECT.name,
                responseCurve = ResponseCurveType.EXPONENTIAL_PRECISION.name,
                customColorHex = 0xFFF472B6
            ),
            // Top-Left Corner of Left Trackpad: Boxed "R3" Button
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_OUTLINE.name,
                label = "R3",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_R3.code,
                normX = 0.068f,
                normY = 0.632f,
                scale = 1.0f,
                widthScale = 0.76f,
                heightScale = 0.68f,
                customColorHex = 0xFFF472B6
            ),
            // Bottom-Center Diagonal Circular Triggers: "R2" (upper-right) & "L2" (lower-left)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "R2",
                subLabel = "",
                bindingCode = PcInputBinding.AXIS_R2_TRIGGER.code,
                normX = 0.505f,
                normY = 0.710f,
                scale = 0.88f,
                turboEnabled = true,
                customColorHex = 0xFF38BDF8
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "L2",
                subLabel = "",
                bindingCode = PcInputBinding.AXIS_L2_TRIGGER.code,
                normX = 0.445f,
                normY = 0.855f,
                scale = 0.92f,
                customColorHex = 0xFF38BDF8
            ),
            // Vertical Column of 4 Blue Square D-Pad Buttons (Arrow Icons)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "up",
                subLabel = "",
                bindingCode = PcInputBinding.DPAD_UP.code,
                normX = 0.618f,
                normY = 0.500f,
                scale = 1.0f,
                widthScale = 0.78f,
                heightScale = 0.68f,
                customColorHex = 0xFF5865F2
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "down",
                subLabel = "",
                bindingCode = PcInputBinding.DPAD_DOWN.code,
                normX = 0.618f,
                normY = 0.630f,
                scale = 1.0f,
                widthScale = 0.78f,
                heightScale = 0.68f,
                customColorHex = 0xFF5865F2
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "right",
                subLabel = "",
                bindingCode = PcInputBinding.DPAD_RIGHT.code,
                normX = 0.618f,
                normY = 0.760f,
                scale = 1.0f,
                widthScale = 0.78f,
                heightScale = 0.68f,
                customColorHex = 0xFF5865F2
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "left",
                subLabel = "",
                bindingCode = PcInputBinding.DPAD_LEFT.code,
                normX = 0.618f,
                normY = 0.890f,
                scale = 1.0f,
                widthScale = 0.78f,
                heightScale = 0.68f,
                customColorHex = 0xFF5865F2
            ),
            // Horizontal Row of 4 Red Square Action Buttons ("X", "Y", "A", "B") above Right Trackpad
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "X",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_X.code,
                normX = 0.696f,
                normY = 0.500f,
                scale = 1.0f,
                widthScale = 0.78f,
                heightScale = 0.68f,
                turboEnabled = true,
                customColorHex = 0xFFEF4444
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "Y",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_Y.code,
                normX = 0.774f,
                normY = 0.500f,
                scale = 1.0f,
                widthScale = 0.78f,
                heightScale = 0.68f,
                turboEnabled = true,
                customColorHex = 0xFFEF4444
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "A",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_A.code,
                normX = 0.852f,
                normY = 0.500f,
                scale = 1.0f,
                widthScale = 0.78f,
                heightScale = 0.68f,
                turboEnabled = true,
                customColorHex = 0xFFEF4444
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "B",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_B.code,
                normX = 0.930f,
                normY = 0.500f,
                scale = 1.0f,
                widthScale = 0.78f,
                heightScale = 0.68f,
                turboEnabled = true,
                customColorHex = 0xFFEF4444
            ),
            // Bottom-Right Large Pink Rectangular Trackpad: LS
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.TOUCH_TRACKPAD.name,
                label = "LS",
                subLabel = "",
                bindingCode = PcInputBinding.LEFT_STICK_XY.code,
                normX = 0.825f,
                normY = 0.780f,
                scale = 1.0f,
                widthScale = 1.56f,
                heightScale = 1.14f,
                trackpadShape = TrackpadShape.WIDE_RECT.name,
                customColorHex = 0xFFF472B6
            ),
            // Top-Right Corner of Right Trackpad: Boxed "L3" Button
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_OUTLINE.name,
                label = "L3",
                subLabel = "",
                bindingCode = PcInputBinding.XINPUT_L3.code,
                normX = 0.932f,
                normY = 0.642f,
                scale = 1.0f,
                widthScale = 0.76f,
                heightScale = 0.68f,
                customColorHex = 0xFFF472B6
            )
        )

        /**
         * 1. Xbox Wireless Controller Template (Full-Screen Landscape):
         * Asymmetric Left Stick (upper-left) + D-Pad (lower-left),
         * ABXY Diamond (upper-right) + Right Stick (lower-right),
         * LT/LB and RB/RT top shoulder controls + View/Menu flanking the center Settings Nexus button.
         */
        private fun defaultXboxLayout(profileId: Int): List<ControlWidgetEntity> = listOf(
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "LT",
                subLabel = "TRIGGER",
                bindingCode = PcInputBinding.AXIS_L2_TRIGGER.code,
                normX = 0.11f,
                normY = 0.12f,
                scale = 1.05f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "LB",
                subLabel = "BUMPER",
                bindingCode = PcInputBinding.XINPUT_LB.code,
                normX = 0.25f,
                normY = 0.12f,
                scale = 1.05f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_OUTLINE.name,
                label = "VIEW",
                subLabel = "BACK",
                bindingCode = PcInputBinding.XINPUT_BACK.code,
                normX = 0.40f,
                normY = 0.16f,
                scale = 0.85f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_OUTLINE.name,
                label = "MENU",
                subLabel = "START",
                bindingCode = PcInputBinding.XINPUT_START.code,
                normX = 0.60f,
                normY = 0.16f,
                scale = 0.85f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "RB",
                subLabel = "BUMPER",
                bindingCode = PcInputBinding.XINPUT_RB.code,
                normX = 0.75f,
                normY = 0.12f,
                scale = 1.05f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "RT",
                subLabel = "TRIGGER",
                bindingCode = PcInputBinding.AXIS_R2_TRIGGER.code,
                normX = 0.89f,
                normY = 0.12f,
                scale = 1.05f
            ),
            // Upper Left: Left Analog Thumbstick (LS)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.THUMB_JOYSTICK.name,
                label = "LS",
                subLabel = "LEFT STICK",
                bindingCode = PcInputBinding.LEFT_STICK_XY.code,
                normX = 0.18f,
                normY = 0.42f,
                scale = 1.12f
            ),
            // Lower Left: Sculpted D-Pad Cross
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.DPAD_CROSS.name,
                label = "D-PAD",
                subLabel = "FACETED",
                bindingCode = PcInputBinding.DPAD_UP.code,
                normX = 0.32f,
                normY = 0.75f,
                scale = 1.0f
            ),
            // Upper Right: Xbox ABXY Diamond
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "Y",
                subLabel = "TOP",
                bindingCode = PcInputBinding.XINPUT_Y.code,
                normX = 0.82f,
                normY = 0.28f,
                scale = 0.96f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "X",
                subLabel = "LEFT",
                bindingCode = PcInputBinding.XINPUT_X.code,
                normX = 0.74f,
                normY = 0.44f,
                scale = 0.96f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "B",
                subLabel = "RIGHT",
                bindingCode = PcInputBinding.XINPUT_B.code,
                normX = 0.90f,
                normY = 0.44f,
                scale = 0.96f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "A",
                subLabel = "ACTION",
                bindingCode = PcInputBinding.XINPUT_A.code,
                normX = 0.82f,
                normY = 0.60f,
                scale = 0.98f
            ),
            // Lower Right: Right Analog Thumbstick (RS)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.THUMB_JOYSTICK.name,
                label = "RS",
                subLabel = "RIGHT STICK",
                bindingCode = PcInputBinding.RIGHT_STICK_XY.code,
                normX = 0.65f,
                normY = 0.75f,
                scale = 1.12f
            )
        )

        /**
         * 2. Steam Deck Controller Template (Full-Screen Landscape):
         * Symmetric top thumbsticks + Dual Haptic Square Trackpads underneath + outer D-pad & ABXY.
         */
        private fun defaultSteamDeckLayout(profileId: Int): List<ControlWidgetEntity> = listOf(
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "L2",
                subLabel = "TRIGGER",
                bindingCode = PcInputBinding.AXIS_L2_TRIGGER.code,
                normX = 0.10f,
                normY = 0.11f,
                scale = 1.0f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "L1",
                subLabel = "BUMPER",
                bindingCode = PcInputBinding.XINPUT_LB.code,
                normX = 0.24f,
                normY = 0.11f,
                scale = 1.0f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "R1",
                subLabel = "BUMPER",
                bindingCode = PcInputBinding.XINPUT_RB.code,
                normX = 0.76f,
                normY = 0.11f,
                scale = 1.0f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "R2",
                subLabel = "TRIGGER",
                bindingCode = PcInputBinding.AXIS_R2_TRIGGER.code,
                normX = 0.90f,
                normY = 0.11f,
                scale = 1.0f
            ),
            // Outer Upper Left D-Pad
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.DPAD_CROSS.name,
                label = "D-PAD",
                subLabel = "DECK",
                bindingCode = PcInputBinding.DPAD_UP.code,
                normX = 0.14f,
                normY = 0.42f,
                scale = 0.96f
            ),
            // Inner Upper Left & Right Symmetric Thumbsticks
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.THUMB_JOYSTICK.name,
                label = "LS",
                subLabel = "CAPACITIVE",
                bindingCode = PcInputBinding.LEFT_STICK_XY.code,
                normX = 0.34f,
                normY = 0.38f,
                scale = 1.04f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.THUMB_JOYSTICK.name,
                label = "RS",
                subLabel = "CAPACITIVE",
                bindingCode = PcInputBinding.RIGHT_STICK_XY.code,
                normX = 0.66f,
                normY = 0.38f,
                scale = 1.04f
            ),
            // Outer Upper Right ABXY Diamond
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "Y",
                subLabel = "STEAM",
                bindingCode = PcInputBinding.XINPUT_Y.code,
                normX = 0.86f,
                normY = 0.27f,
                scale = 0.90f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "X",
                subLabel = "STEAM",
                bindingCode = PcInputBinding.XINPUT_X.code,
                normX = 0.79f,
                normY = 0.42f,
                scale = 0.90f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "B",
                subLabel = "STEAM",
                bindingCode = PcInputBinding.XINPUT_B.code,
                normX = 0.93f,
                normY = 0.42f,
                scale = 0.90f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "A",
                subLabel = "STEAM",
                bindingCode = PcInputBinding.XINPUT_A.code,
                normX = 0.86f,
                normY = 0.57f,
                scale = 0.92f
            ),
            // Dual Steam Deck Square Haptic Trackpads below the thumbsticks
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.TOUCH_TRACKPAD.name,
                label = "L-PAD",
                subLabel = "HAPTIC PAD",
                bindingCode = PcInputBinding.LEFT_STICK_XY.code,
                normX = 0.31f,
                normY = 0.77f,
                scale = 1.05f,
                widthScale = 1.10f,
                heightScale = 1.0f,
                trackpadShape = TrackpadShape.ROUNDED_SQUARE.name
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.TOUCH_TRACKPAD.name,
                label = "R-PAD",
                subLabel = "HAPTIC PAD",
                bindingCode = PcInputBinding.RIGHT_STICK_XY.code,
                normX = 0.69f,
                normY = 0.77f,
                scale = 1.05f,
                widthScale = 1.10f,
                heightScale = 1.0f,
                trackpadShape = TrackpadShape.ROUNDED_SQUARE.name
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_OUTLINE.name,
                label = "STM",
                subLabel = "OVERLAY",
                bindingCode = PcInputBinding.XINPUT_BACK.code,
                normX = 0.12f,
                normY = 0.80f,
                scale = 0.85f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_OUTLINE.name,
                label = "QAM",
                subLabel = "QUICK •••",
                bindingCode = PcInputBinding.XINPUT_START.code,
                normX = 0.88f,
                normY = 0.80f,
                scale = 0.85f
            )
        )

        /**
         * 3. PS5 DualSense Controller Template (Full-Screen Landscape):
         * Central Wide Capacitive Trackpad below top Settings button, symmetric bottom thumbsticks,
         * D-Pad on upper-left, and PlayStation △ ○ × □ symbols on upper-right.
         */
        private fun defaultPs5DualSenseLayout(profileId: Int): List<ControlWidgetEntity> = listOf(
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "L2",
                subLabel = "ADAPTIVE",
                bindingCode = PcInputBinding.AXIS_L2_TRIGGER.code,
                normX = 0.11f,
                normY = 0.12f,
                scale = 1.05f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "L1",
                subLabel = "BUMPER",
                bindingCode = PcInputBinding.XINPUT_LB.code,
                normX = 0.25f,
                normY = 0.12f,
                scale = 1.05f
            ),
            // Central Wide PS5 DualSense Capacitive Touchpad
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.TOUCH_TRACKPAD.name,
                label = "TOUCHPAD",
                subLabel = "DUALSENSE",
                bindingCode = PcInputBinding.RIGHT_STICK_XY.code,
                normX = 0.50f,
                normY = 0.36f,
                scale = 1.05f,
                widthScale = 1.55f,
                heightScale = 0.85f,
                trackpadShape = TrackpadShape.WIDE_RECT.name
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "R1",
                subLabel = "BUMPER",
                bindingCode = PcInputBinding.XINPUT_RB.code,
                normX = 0.75f,
                normY = 0.12f,
                scale = 1.05f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "R2",
                subLabel = "ADAPTIVE",
                bindingCode = PcInputBinding.AXIS_R2_TRIGGER.code,
                normX = 0.89f,
                normY = 0.12f,
                scale = 1.05f
            ),
            // Mid-Left D-Pad
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.DPAD_CROSS.name,
                label = "D-PAD",
                subLabel = "PS5",
                bindingCode = PcInputBinding.DPAD_UP.code,
                normX = 0.17f,
                normY = 0.45f,
                scale = 1.02f
            ),
            // Mid-Right PlayStation Symbol Diamond (△ ○ × □)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "△",
                subLabel = "TRIANGLE",
                bindingCode = PcInputBinding.XINPUT_Y.code,
                normX = 0.83f,
                normY = 0.29f,
                scale = 0.94f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "□",
                subLabel = "SQUARE",
                bindingCode = PcInputBinding.XINPUT_X.code,
                normX = 0.75f,
                normY = 0.45f,
                scale = 0.94f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "○",
                subLabel = "CIRCLE",
                bindingCode = PcInputBinding.XINPUT_B.code,
                normX = 0.91f,
                normY = 0.45f,
                scale = 0.94f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "×",
                subLabel = "CROSS",
                bindingCode = PcInputBinding.XINPUT_A.code,
                normX = 0.83f,
                normY = 0.61f,
                scale = 0.96f
            ),
            // Symmetric Bottom Thumbsticks (L3 / R3)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.THUMB_JOYSTICK.name,
                label = "L3",
                subLabel = "LEFT STICK",
                bindingCode = PcInputBinding.LEFT_STICK_XY.code,
                normX = 0.36f,
                normY = 0.76f,
                scale = 1.12f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.THUMB_JOYSTICK.name,
                label = "R3",
                subLabel = "RIGHT STICK",
                bindingCode = PcInputBinding.RIGHT_STICK_XY.code,
                normX = 0.64f,
                normY = 0.76f,
                scale = 1.12f
            )
        )

        /**
         * 4. Nintendo Switch Pro Controller Template (Full-Screen Landscape):
         * Reversed Nintendo BAYX diamond (X top, Y left, A right, B bottom),
         * asymmetric sticks, Cross D-Pad, and ZL / L / - / + / R / ZR shoulder & system controls.
         */
        private fun defaultNintendoProLayout(profileId: Int): List<ControlWidgetEntity> = listOf(
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "ZL",
                subLabel = "TRIGGER",
                bindingCode = PcInputBinding.AXIS_L2_TRIGGER.code,
                normX = 0.11f,
                normY = 0.12f,
                scale = 1.05f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "L",
                subLabel = "SHOULDER",
                bindingCode = PcInputBinding.XINPUT_LB.code,
                normX = 0.25f,
                normY = 0.12f,
                scale = 1.05f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_OUTLINE.name,
                label = "−",
                subLabel = "MINUS",
                bindingCode = PcInputBinding.XINPUT_BACK.code,
                normX = 0.40f,
                normY = 0.16f,
                scale = 0.84f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_OUTLINE.name,
                label = "+",
                subLabel = "PLUS",
                bindingCode = PcInputBinding.XINPUT_START.code,
                normX = 0.60f,
                normY = 0.16f,
                scale = 0.84f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "R",
                subLabel = "SHOULDER",
                bindingCode = PcInputBinding.XINPUT_RB.code,
                normX = 0.75f,
                normY = 0.12f,
                scale = 1.05f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.PILL_INDICATOR.name,
                label = "ZR",
                subLabel = "TRIGGER",
                bindingCode = PcInputBinding.AXIS_R2_TRIGGER.code,
                normX = 0.89f,
                normY = 0.12f,
                scale = 1.05f
            ),
            // Upper Left Stick & Lower Left Cross D-Pad
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.THUMB_JOYSTICK.name,
                label = "LS",
                subLabel = "PRO STICK",
                bindingCode = PcInputBinding.LEFT_STICK_XY.code,
                normX = 0.18f,
                normY = 0.42f,
                scale = 1.12f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.DPAD_CROSS.name,
                label = "D-PAD",
                subLabel = "PLUS PAD",
                bindingCode = PcInputBinding.DPAD_UP.code,
                normX = 0.32f,
                normY = 0.75f,
                scale = 1.0f
            ),
            // Nintendo Reversed Diamond: X (Top), Y (Left), A (Right), B (Bottom)
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "X",
                subLabel = "TOP",
                bindingCode = PcInputBinding.XINPUT_Y.code,
                normX = 0.82f,
                normY = 0.28f,
                scale = 0.96f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "Y",
                subLabel = "LEFT",
                bindingCode = PcInputBinding.XINPUT_X.code,
                normX = 0.74f,
                normY = 0.44f,
                scale = 0.96f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "A",
                subLabel = "CONFIRM",
                bindingCode = PcInputBinding.XINPUT_B.code,
                normX = 0.90f,
                normY = 0.44f,
                scale = 0.98f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.CIRCULAR_WELL.name,
                label = "B",
                subLabel = "BACK",
                bindingCode = PcInputBinding.XINPUT_A.code,
                normX = 0.82f,
                normY = 0.60f,
                scale = 0.96f
            ),
            // Lower Right Thumbstick
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.THUMB_JOYSTICK.name,
                label = "RS",
                subLabel = "PRO STICK",
                bindingCode = PcInputBinding.RIGHT_STICK_XY.code,
                normX = 0.65f,
                normY = 0.75f,
                scale = 1.12f
            )
        )

        /**
         * 5. Custom User Hybrid Deck Template (Full-Screen Landscape):
         * Features Left Thumbstick, Right Haptic Trackpad (swappable & resizable),
         * Central Tactile Rotary Dial, Analog Fader Triggers, and Action Keycaps.
         */
        private fun defaultCustomUserLayout(profileId: Int): List<ControlWidgetEntity> = listOf(
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.THUMB_JOYSTICK.name,
                label = "LS",
                subLabel = "MOVE STICK",
                bindingCode = PcInputBinding.LEFT_STICK_XY.code,
                normX = 0.17f,
                normY = 0.36f,
                scale = 1.10f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.ROTARY_ENCODER.name,
                label = "TRIM / FOV",
                subLabel = "ROTARY",
                bindingCode = PcInputBinding.ROTARY_DIAL_AXIS.code,
                normX = 0.50f,
                normY = 0.46f,
                scale = 1.0f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.TOUCH_TRACKPAD.name,
                label = "AIM PAD",
                subLabel = "TRACKPAD",
                bindingCode = PcInputBinding.RIGHT_STICK_XY.code,
                normX = 0.82f,
                normY = 0.36f,
                scale = 1.10f,
                widthScale = 1.15f,
                heightScale = 1.05f,
                trackpadShape = TrackpadShape.OCTAGON.name
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.DPAD_CROSS.name,
                label = "D-PAD",
                subLabel = "4-WAY",
                bindingCode = PcInputBinding.DPAD_UP.code,
                normX = 0.20f,
                normY = 0.77f,
                scale = 0.96f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "A",
                subLabel = "FIRE",
                bindingCode = PcInputBinding.XINPUT_A.code,
                normX = 0.43f,
                normY = 0.80f,
                scale = 1.0f,
                turboEnabled = true
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_SOLID.name,
                label = "B",
                subLabel = "ALT",
                bindingCode = PcInputBinding.XINPUT_B.code,
                normX = 0.57f,
                normY = 0.80f,
                scale = 1.0f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.KEYCAP_OUTLINE.name,
                label = "SPC",
                subLabel = "JUMP",
                bindingCode = PcInputBinding.KEY_SPACE.code,
                normX = 0.71f,
                normY = 0.80f,
                scale = 1.0f
            ),
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = ControlWidgetType.ANALOG_FADER.name,
                label = "R2",
                subLabel = "THROTTLE",
                bindingCode = PcInputBinding.AXIS_R2_TRIGGER.code,
                normX = 0.91f,
                normY = 0.74f,
                scale = 0.95f
            )
        )
    }
}
