package com.happypuppy.cipherpursuit.ui

enum class ScreenRoute {
    INTRO,
    TITLE,
    CONTRACT_SELECT,
    GARAGE,
    HIGH_SCORES,
    IN_GAME,
    SETTINGS,
    ABOUT,
}

enum class ConfirmKind {
    NONE,
    RESET_SCORES,
    RESTART_RUN,
    ABORT_TO_MENU,
}

class RouteNavigator {
    var route: ScreenRoute = ScreenRoute.INTRO
        private set
    var settingsReturnRoute: ScreenRoute = ScreenRoute.TITLE
        private set
    var confirmKind: ConfirmKind = ConfirmKind.NONE
        private set

    fun finishIntro() {
        if (route == ScreenRoute.INTRO) {
            route = ScreenRoute.TITLE
        }
    }

    fun openRoute(target: ScreenRoute) {
        if (target == ScreenRoute.SETTINGS && route != ScreenRoute.SETTINGS && route != ScreenRoute.ABOUT) {
            settingsReturnRoute = route
        }
        confirmKind = ConfirmKind.NONE
        route = target
    }

    fun openConfirm(kind: ConfirmKind) {
        confirmKind = kind
    }

    fun dismissConfirm() {
        confirmKind = ConfirmKind.NONE
    }

    fun navigateBack(): Boolean {
        if (confirmKind != ConfirmKind.NONE) {
            confirmKind = ConfirmKind.NONE
            return true
        }
        return when (route) {
            ScreenRoute.INTRO -> false
            ScreenRoute.TITLE -> false
            ScreenRoute.ABOUT -> {
                route = ScreenRoute.SETTINGS
                true
            }
            ScreenRoute.SETTINGS -> {
                route = settingsReturnRoute
                true
            }
            ScreenRoute.CONTRACT_SELECT,
            ScreenRoute.GARAGE,
            ScreenRoute.HIGH_SCORES,
            -> {
                route = ScreenRoute.TITLE
                true
            }
            ScreenRoute.IN_GAME -> false // Handled by game pause/resume
        }
    }
}
