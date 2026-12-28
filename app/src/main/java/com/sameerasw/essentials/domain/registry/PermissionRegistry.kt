/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Domain Layer Registries
 * File: PermissionRegistry.kt
 * Description: Maps permissions to the features that declare a real requirement for them.
 */

package com.sameerasw.essentials.domain.registry

import com.sameerasw.essentials.domain.model.AppPermission

object PermissionRegistry {
    private val featureTitlesByPermission: Map<String, List<Int>> by lazy {
        val map = mutableMapOf<String, MutableList<Int>>()
        fun add(key: String, titleRes: Int) {
            val permission = AppPermission.fromKey(key) ?: return
            val normalized = normalizedKey(permission)
            val list = map.getOrPut(normalized) { mutableListOf() }
            if (!list.contains(titleRes)) list.add(titleRes)
        }
        FeatureRegistry.ALL_FEATURES.forEach { feature ->
            (feature.permissionKeys + feature.optionalPermissionKeys).forEach { key ->
                add(key, feature.title)
            }
        }
        map
    }

    private fun normalizedKey(permission: AppPermission): String = permission.name

    fun getFeatures(permission: AppPermission): List<Int> =
        featureTitlesByPermission[normalizedKey(permission)].orEmpty()

    fun getFeatures(permissionKey: String): List<Int> {
        val permission = AppPermission.fromKey(permissionKey) ?: return emptyList()
        return getFeatures(permission)
    }

    /** Permissions that at least one current feature declares as required or optional. */
    fun requiredPermissions(): Set<AppPermission> =
        FeatureRegistry.ALL_FEATURES
            .flatMap { it.permissionKeys + it.optionalPermissionKeys }
            .mapNotNull { AppPermission.fromKey(it) }
            .toSet()
}
