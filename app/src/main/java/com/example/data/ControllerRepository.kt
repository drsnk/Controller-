package com.example.data

import com.example.protocol.PcInputBinding
import com.example.protocol.ResponseCurveType
import kotlinx.coroutines.flow.Flow

class ControllerRepository(private val dao: ControllerDao) {

    val allProfiles: Flow<List<ControllerProfileEntity>> = dao.observeProfiles()
    val pairedHosts: Flow<List<PairedPcHostEntity>> = dao.observePairedHosts()

    fun observeWidgetsForProfile(profileId: Int): Flow<List<ControlWidgetEntity>> =
        dao.observeWidgetsForProfile(profileId)

    /**
     * Seeds a single blank canvas workspace with zero pre-populated buttons so the user
     * starts with an empty screen and adds their own buttons, sticks, trackpads, and combos.
     */
    suspend fun ensureSeeded() {
        val existingProfiles = dao.getProfilesOnce()
        if (existingProfiles.isEmpty()) {
            dao.insertProfile(
                ControllerProfileEntity(
                    name = "Custom Layout",
                    subtitle = "Empty User Canvas",
                    templateType = GamepadTemplateType.CUSTOM.name,
                    accentThemeName = "CORAL_RED",
                    defaultPollingHz = 1000,
                    responseCurveName = ResponseCurveType.S_CURVE_TACTICAL.name,
                    globalDeadzone = 0.05f,
                    isActive = true
                )
            )
        } else {
            val primary = existingProfiles.firstOrNull { it.isActive } ?: existingProfiles.first()
            dao.setActiveProfileId(primary.id)
            if (existingProfiles.size > 1) {
                dao.deleteOtherProfiles(primary.id)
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

    private suspend fun computeSmartSpawnPoint(
        profileId: Int,
        binding: PcInputBinding
    ): Pair<Float, Float> {
        val currentWidgets = dao.getWidgetsForProfileOnce(profileId)
        val index = currentWidgets.size
        // Give sensible default starting zones based on control type, staggered slightly so buttons never stack invisibly
        val basePair = when (binding) {
            PcInputBinding.LEFT_STICK_XY -> 0.22f to 0.68f
            PcInputBinding.RIGHT_STICK_XY -> 0.78f to 0.68f
            PcInputBinding.XINPUT_LB, PcInputBinding.AXIS_L2_TRIGGER -> 0.18f to 0.20f
            PcInputBinding.XINPUT_RB, PcInputBinding.AXIS_R2_TRIGGER -> 0.82f to 0.20f
            else -> {
                val col = index % 5
                val row = (index / 5) % 4
                (0.30f + col * 0.10f).coerceIn(0.14f, 0.86f) to
                    (0.32f + row * 0.14f).coerceIn(0.18f, 0.82f)
            }
        }
        val occupiedNearby = currentWidgets.any {
            kotlin.math.abs(it.normX - basePair.first) < 0.04f &&
                kotlin.math.abs(it.normY - basePair.second) < 0.04f
        }
        return if (!occupiedNearby) {
            basePair
        } else {
            val offsetCol = (index % 6) * 0.07f
            val offsetRow = ((index / 6) % 4) * 0.09f
            (0.28f + offsetCol).coerceIn(0.12f, 0.88f) to
                (0.28f + offsetRow).coerceIn(0.16f, 0.84f)
        }
    }

    suspend fun addCustomWidget(
        profileId: Int,
        type: ControlWidgetType,
        binding: PcInputBinding,
        label: String,
        trackpadShape: TrackpadShape = TrackpadShape.ROUNDED_SQUARE,
        customColorHex: Long = 0L
    ): Int {
        val (spawnX, spawnY) = computeSmartSpawnPoint(profileId, binding)
        return dao.insertWidget(
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = type.name,
                label = label.ifBlank { binding.shortTag },
                subLabel = type.shortBadge,
                bindingCode = binding.code,
                normX = spawnX,
                normY = spawnY,
                scale = 1.0f,
                widthScale = if (trackpadShape == TrackpadShape.WIDE_RECT) 1.35f else 1.0f,
                heightScale = if (trackpadShape == TrackpadShape.WIDE_RECT) 0.82f else 1.0f,
                trackpadShape = trackpadShape.name,
                deadzone = 0.06f,
                responseCurve = ResponseCurveType.LINEAR.name,
                turboEnabled = false,
                turboRateHz = 15,
                customColorHex = customColorHex
            )
        ).toInt()
    }

    suspend fun addComboWidget(
        profileId: Int,
        type: ControlWidgetType = ControlWidgetType.KEYCAP_SOLID,
        comboBindings: List<PcInputBinding>,
        customLabel: String = ""
    ): Int {
        val validBindings = comboBindings.distinct().ifEmpty {
            listOf(PcInputBinding.XINPUT_LB, PcInputBinding.XINPUT_RB)
        }
        val encoded = PcInputBinding.encodeComboCodes(validBindings)
        val comboTag = customLabel.ifBlank { PcInputBinding.formatComboLabel(validBindings) }
        val (spawnX, spawnY) = computeSmartSpawnPoint(profileId, validBindings.first())
        return dao.insertWidget(
            ControlWidgetEntity(
                profileId = profileId,
                widgetType = type.name,
                label = comboTag,
                subLabel = "COMBO",
                bindingCode = encoded,
                normX = spawnX,
                normY = spawnY,
                scale = 1.0f,
                widthScale = if (validBindings.size >= 3) 1.35f else 1.15f,
                heightScale = 1.0f,
                trackpadShape = TrackpadShape.ROUNDED_SQUARE.name,
                deadzone = 0.06f,
                responseCurve = ResponseCurveType.LINEAR.name,
                turboEnabled = false,
                turboRateHz = 15
            )
        ).toInt()
    }

    suspend fun deleteWidget(widgetId: Int) {
        dao.deleteWidgetById(widgetId)
    }

    /**
     * Clears all widgets from the active workspace, returning the controller canvas to an empty screen.
     */
    suspend fun resetProfileLayout(profileId: Int) {
        dao.deleteWidgetsForProfile(profileId)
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
}
