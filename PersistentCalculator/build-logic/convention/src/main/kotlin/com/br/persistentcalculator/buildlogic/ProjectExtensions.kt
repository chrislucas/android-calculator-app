package com.br.persistentcalculator.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

/** Catálogo `libs` (gradle/libs.versions.toml) visto de dentro de um convention plugin. */
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.version(alias: String): String = findVersion(alias).get().requiredVersion

internal fun Project.booleanProperty(name: String, default: Boolean): Boolean =
    providers.gradleProperty(name).map(String::toBoolean).getOrElse(default)

internal fun Project.doubleProperty(name: String, default: Double): Double =
    providers.gradleProperty(name).map(String::toDouble).getOrElse(default)
