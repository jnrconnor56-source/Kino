package com.example.ui.navigation

object KinoRoutes {
    const val HOME = "home"
    const val DISCOVER = "discover"
    const val CREATE = "create"
    const val INBOX = "inbox"
    const val PROFILE = "profile"

    const val EDITOR = "editor"
    const val MUSIC_LIBRARY = "music_library"
    const val PUBLISH = "publish"
    const val CHAT = "chat/{convId}"
    const val EDIT_PROFILE = "edit_profile"
    const val CONNECTIONS = "connections/{userId}/{initialTab}"
    const val USER_PROFILE = "user_profile/{userId}"
    const val PROFILE_VIDEO_VIEWER = "profile_video_viewer/{userId}/{sourceTab}/{startPostId}"
    const val CREATOR_STUDIO = "creator_studio"
    const val WALLET = "wallet"
    const val LIVE = "live"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val SECURITY = "security"
    const val HELP = "help"
    const val ADMIN = "admin"

    fun chatRoute(convId: String): String = "chat/$convId"
    fun userProfileRoute(userId: String): String = "user_profile/$userId"
    fun connectionsRoute(userId: String, initialTab: Int): String = "connections/$userId/$initialTab"
    fun profileVideoViewerRoute(userId: String, sourceTab: String, startPostId: String): String =
        "profile_video_viewer/$userId/$sourceTab/$startPostId"
}
