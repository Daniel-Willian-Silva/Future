package com.example.ui.navigation

object Routes {
    const val HOME = "home"
    const val CATALOG = "catalog"
    const val COURSE_DETAIL = "course_detail/{courseId}"
    const val CART_CHECKOUT = "cart_checkout"
    const val SUBSCRIPTIONS = "subscriptions"
    const val MY_LEARNING = "my_learning"
    const val LESSON_PLAYER = "lesson_player/{courseId}/{lessonId}"
    const val ASSESSMENTS = "assessments"
    const val CERTIFICATES = "certificates"
    const val NOTIFICATIONS = "notifications"
    const val SUPPORT = "support"
    const val PROFILE = "profile"
    const val ADMIN = "admin"

    fun courseDetail(courseId: String) = "course_detail/$courseId"
    fun lessonPlayer(courseId: String, lessonId: String) = "lesson_player/$courseId/$lessonId"
    fun supportTicket(ticketId: String, ownerId: String = ""): String =
        if (ownerId.isNotBlank()) "support/$ticketId/$ownerId" else "support/$ticketId"
    fun adminTab(tabIndex: Int): String = "admin/$tabIndex"
}
