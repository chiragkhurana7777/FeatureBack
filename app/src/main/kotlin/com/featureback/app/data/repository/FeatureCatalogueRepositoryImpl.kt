package com.featureback.app.data.repository

import com.featureback.app.domain.models.FeatureCategory
import com.featureback.app.domain.models.FeatureIconKey
import com.featureback.app.domain.models.FeatureStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Static Stage 1 [FeatureCatalogueRepository] defining FeatureBack's core restoration pillars.
 *
 * All entries represent planned or experimental non-root experiences built on public APIs.
 */
class FeatureCatalogueRepositoryImpl : FeatureCatalogueRepository {

    override fun observeFeatureCategories(): Flow<List<FeatureCategory>> = flowOf(STAGE_ONE_CATEGORIES)

    private companion object {
        val STAGE_ONE_CATEGORIES = listOf(
            FeatureCategory(
                id = "camera_restoration",
                name = "Camera Restoration",
                shortDescription = "Restore classic camera capture controls, shutter layouts, and manual presets.",
                restorationApproach = "Companion capture experience built with public Camera2 and CameraX APIs without altering OEM camera packages.",
                targetApiScope = "CameraX / Camera2 Public APIs",
                iconKey = FeatureIconKey.CAMERA,
                status = FeatureStatus.COMING_SOON,
            ),
            FeatureCategory(
                id = "launcher_restoration",
                name = "Launcher Restoration",
                shortDescription = "Recreate clean app drawer layouts, classic grid density, and icon styling.",
                restorationApproach = "Optional user-selected Home role app powered by standard LauncherApps and AppWidgetHost APIs.",
                targetApiScope = "RoleManager / LauncherApps APIs",
                iconKey = FeatureIconKey.LAUNCHER,
                status = FeatureStatus.EXPERIMENTAL,
            ),
            FeatureCategory(
                id = "gallery_restoration",
                name = "Gallery Restoration",
                shortDescription = "Bring back chronological folder-first browsing and distraction-free album views.",
                restorationApproach = "Non-destructive media viewer reading local collections via MediaStore and Android Photo Picker APIs.",
                targetApiScope = "MediaStore / Photo Picker APIs",
                iconKey = FeatureIconKey.GALLERY,
                status = FeatureStatus.COMING_SOON,
            ),
            FeatureCategory(
                id = "battery_experience",
                name = "Battery Experience",
                shortDescription = "Classic charge timelines, screen-on summaries, and clear power insights.",
                restorationApproach = "Read-only diagnostics using public BatteryManager broadcasts and user-approved usage summaries.",
                targetApiScope = "BatteryManager / Power Insights",
                iconKey = FeatureIconKey.BATTERY,
                status = FeatureStatus.COMING_SOON,
            ),
        )
    }
}
