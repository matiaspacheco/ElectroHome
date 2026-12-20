package com.example.ui.navigation

object ElectroHomeRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val PROJECTS = "projects"
    const val ELECTRICAL = "electrical"
    const val PANEL = "panel"
    const val AUTOMATION = "automation"
    const val DOCUMENTATION = "documentation"
    const val CATALOG = "catalog"
    const val SETTINGS = "settings"
    const val HELP = "help"
    const val ABOUT = "about"

    const val PROJECT_EDITOR_NEW = "project_editor/new"
    const val PROJECT_EDITOR_PATTERN = "project_editor/{projectId}"
    const val PROJECT_DETAIL_PATTERN = "project_detail/{projectId}"
    const val ROADMAP_PATTERN = "roadmap/{moduleId}"

    fun projectEditor(projectId: String): String = "project_editor/$projectId"
    fun projectDetail(projectId: String): String = "project_detail/$projectId"
    fun roadmap(moduleId: String): String = "roadmap/$moduleId"
}
