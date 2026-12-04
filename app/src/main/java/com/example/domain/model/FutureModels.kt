package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CourseCategory(val label: String, val subcategories: List<String>) {
    INFORMATICA(
        "Informática",
        listOf(
            "Hardware",
            "Software",
            "Sistemas operacionais",
            "Windows",
            "Linux",
            "macOS",
            "Pacote Office",
            "Microsoft Word",
            "Microsoft Excel",
            "Microsoft PowerPoint"
        )
    ),
    ADMINISTRACAO(
        "Administração",
        listOf(
            "Fundamentos da administração",
            "Gestão empresarial",
            "Organização administrativa",
            "Planejamento",
            "Processos administrativos"
        )
    ),
    RECURSOS_HUMANOS(
        "Recursos Humanos",
        listOf(
            "Gestão de pessoas",
            "Recrutamento e seleção",
            "Departamento pessoal",
            "Desenvolvimento profissional",
            "Rotinas de RH"
        )
    ),
    LOGISTICA(
        "Logística",
        listOf(
            "Gestão de estoque",
            "Armazenagem",
            "Transporte",
            "Distribuição",
            "Cadeia de suprimentos"
        )
    )
}

enum class DifficultyLevel(val label: String) {
    INICIANTE("Iniciante"),
    INTERMEDIARIO("Intermediário"),
    AVANCADO("Avançado")
}

enum class LessonContentType(val label: String) {
    VIDEO("Vídeo"),
    TEXT("Texto"),
    PDF("Apostila PDF"),
    IMAGE("Foto"),
    EXERCISE("Exercício")
}

enum class PaymentMethod(val label: String) {
    PIX("PIX"),
    CREDIT_CARD("Cartão de Crédito"),
    BOLETO("Boleto Bancário")
}

enum class OrderStatus(val label: String) {
    PENDING("Aguardando Pagamento"),
    CONFIRMED("Confirmado"),
    OVERDUE("Vencido"),
    REFUNDED("Reembolsado"),
    CANCELLED("Cancelado")
}

enum class SubscriptionStatus(val label: String) {
    PENDING("Pendente"),
    ACTIVE("Ativa"),
    OVERDUE("Inadimplente"),
    CANCELLED("Cancelada"),
    EXPIRED("Expirada")
}

enum class BillingCycle(val label: String) {
    MONTHLY("Mensal"),
    ANNUAL("Anual")
}

enum class TicketStatus(val label: String) {
    OPEN("Aberto"),
    IN_PROGRESS("Em Atendimento"),
    RESOLVED("Resolvido")
}

enum class NotificationCategory(val label: String) {
    PURCHASE("Compra"),
    ENROLLMENT("Matrícula"),
    LESSON("Aula"),
    ASSESSMENT("Avaliação"),
    CERTIFICATE("Certificado"),
    SUBSCRIPTION("Assinatura"),
    SUPPORT("Mensagem"),
    ADMIN("Comunicado")
}

enum class ActivityType(val label: String) {
    PURCHASE("Compra"),
    PAYMENT("Pagamento"),
    SUBSCRIPTION("Assinatura"),
    ENROLLMENT("Matrícula"),
    LESSON_COMPLETED("Aula Concluída"),
    ASSESSMENT("Avaliação"),
    CERTIFICATE("Certificado"),
    SUPPORT("Suporte"),
    ACCOUNT("Conta")
}

enum class QuestionType(val label: String) {
    MULTIPLE_CHOICE("Múltipla Escolha"),
    TRUE_FALSE("Verdadeiro ou Falso"),
    ESSAY("Discursiva")
}

enum class AttendanceStatus(val label: String) {
    ABSENT("Falta"),
    PRESENT("Presença")
}

enum class ReportType(val label: String) {
    GENERAL("Denúncia Geral"),
    USER("Denúncia de Usuário"),
    MESSAGE("Denúncia de Mensagem")
}

enum class ReportStatus(val label: String) {
    OPEN("Aberta"),
    REVIEWING("Em Análise"),
    RESOLVED("Resolvida")
}

enum class BillingMode(val label: String, val description: String) {
    ASAAS_DIRECT(
        "Asaas Direto (PIX / Cartão / Boleto)",
        "Checkout completo via backend Asaas com PIX instantâneo, boleto e cartão."
    ),
    PLAY_BILLING(
        "Google Play Billing",
        "Compras e assinaturas processadas nativamente pelo faturamento da Google Play."
    ),
    CONSUMPTION_ONLY(
        "Catálogo / Assinante Externo",
        "Modo leitor para Play Store: oculta compra no app e libera cursos já adquiridos ou liberados pelo Admin."
    )
}

enum class RefundStatus(val label: String) {
    PENDING("Em Análise"),
    APPROVED("Reembolso Aprovado"),
    REJECTED("Recusado")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val birthDate: String = "2000-01-01",
    val ageYears: Long = 18L,
    val minorAccount: Boolean = false,
    val guardianName: String? = null,
    val guardianEmail: String? = null,
    val guardianConsentAccepted: Boolean = false,
    val parentalConsentVerified: Boolean = false,
    val parentalVerifiedAt: Timestamp? = null,
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val promoNotificationsEnabled: Boolean = true,
    val themePreference: String = "DARK",
    val certificateFullName: String? = null,
    val certificateNameConfirmed: Boolean = false,
    val certificateNameConfirmedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "fullName" to fullName,
        "email" to email,
        "photoUrl" to photoUrl,
        "birthDate" to birthDate,
        "ageYears" to ageYears,
        "minorAccount" to minorAccount,
        "guardianName" to guardianName,
        "guardianEmail" to guardianEmail,
        "guardianConsentAccepted" to guardianConsentAccepted,
        "termsAccepted" to termsAccepted,
        "privacyAccepted" to privacyAccepted,
        "notificationsEnabled" to notificationsEnabled,
        "promoNotificationsEnabled" to promoNotificationsEnabled,
        "themePreference" to themePreference,
        "certificateFullName" to certificateFullName,
        "certificateNameConfirmed" to certificateNameConfirmed,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val category: String = CourseCategory.INFORMATICA.name,
    val subcategory: String = "",
    val objectives: List<String> = emptyList(),
    val syllabus: List<String> = emptyList(),
    val workloadHours: Long = 10L,
    val workloadMinutes: Long? = null,
    val difficulty: String = DifficultyLevel.INICIANTE.name,
    val targetAudience: String = "",
    val prerequisites: String = "",
    val priceCents: Long = 0L,
    val promoPriceCents: Long? = null,
    val includedInSubscription: Boolean = true,
    val instructorName: String = "",
    val moduleCount: Long = 1L,
    val lessonCount: Long = 1L,
    val minPassingScore: Long = 70L,
    val featured: Boolean = false,
    val popular: Boolean = false,
    val published: Boolean = true,
    val coverKey: String = "img_feed_hardware",
    val coverImageUrl: String? = null,
    val playProductId: String? = null,
    val ratingAverage: Double = 0.0,
    val ratingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectivePriceCents: Long
        get() = promoPriceCents?.takeIf { it in 1 until priceCents } ?: priceCents

    val effectiveWorkloadMinutes: Long
        get() = (workloadMinutes ?: (workloadHours * 60L)).coerceIn(1L, 60_000L)

    val requiredStudySeconds: Long
        get() = effectiveWorkloadMinutes * 60L

    fun formatWorkloadShort(): String = formatWorkloadMinutesShort(effectiveWorkloadMinutes)

    fun formatWorkloadFull(): String = formatWorkloadMinutesFull(effectiveWorkloadMinutes)

    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "title" to title,
        "subtitle" to subtitle,
        "description" to description,
        "category" to category,
        "subcategory" to subcategory,
        "objectives" to objectives.take(20),
        "syllabus" to syllabus.take(40),
        "workloadHours" to ((effectiveWorkloadMinutes + 59L) / 60L).coerceIn(1L, 1000L),
        "workloadMinutes" to effectiveWorkloadMinutes,
        "difficulty" to difficulty,
        "targetAudience" to targetAudience,
        "prerequisites" to prerequisites,
        "priceCents" to priceCents,
        "promoPriceCents" to promoPriceCents,
        "includedInSubscription" to includedInSubscription,
        "instructorName" to instructorName,
        "moduleCount" to moduleCount,
        "lessonCount" to lessonCount,
        "minPassingScore" to minPassingScore,
        "featured" to featured,
        "popular" to popular,
        "published" to published,
        "coverKey" to coverKey,
        "coverImageUrl" to coverImageUrl?.takeIf { it.isNotBlank() },
        "playProductId" to playProductId?.trim()?.takeIf { it.isNotBlank() },
        "ratingAverage" to ratingAverage,
        "ratingCount" to ratingCount,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class LessonContent(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val moduleOrder: Long = 1L,
    val moduleTitle: String = "",
    val lessonOrder: Long = 1L,
    val title: String = "",
    val contentType: String = LessonContentType.TEXT.name,
    val durationMinutes: Long = 10L,
    val bodyText: String = "",
    val studyGuideText: String? = null,
    val videoUrl: String? = null,
    val imageUrl: String? = null,
    val materialUrl: String? = null,
    val preview: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "courseId" to courseId,
        "moduleOrder" to moduleOrder,
        "moduleTitle" to moduleTitle,
        "lessonOrder" to lessonOrder,
        "title" to title,
        "contentType" to contentType,
        "durationMinutes" to durationMinutes,
        "bodyText" to bodyText,
        "studyGuideText" to studyGuideText,
        "videoUrl" to videoUrl,
        "imageUrl" to imageUrl?.takeIf { it.isNotBlank() },
        "materialUrl" to materialUrl?.takeIf { it.isNotBlank() },
        "preview" to preview,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class AssessmentQuestion(
    val id: String = "",
    val prompt: String = "",
    val type: String = QuestionType.MULTIPLE_CHOICE.name,
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val points: Long = 20L,
    val explanation: String? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "prompt" to prompt,
        "type" to type,
        "options" to options,
        "correctIndex" to correctIndex,
        "points" to points,
        "explanation" to explanation?.trim()?.takeIf { it.isNotBlank() }
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Assessment(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val title: String = "",
    val instructions: String? = null,
    val passingScore: Long = 70L,
    val maxScore: Long = 100L,
    val timeLimitMinutes: Long = 30L,
    val maxAttempts: Long = 3L,
    val allowEssay: Boolean = false,
    val essayPrompt: String? = null,
    val shuffleQuestions: Boolean = false,
    val cooldownHours: Long = 0L,
    val questions: List<AssessmentQuestion> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "courseId" to courseId,
        "title" to title,
        "instructions" to instructions?.takeIf { it.isNotBlank() },
        "passingScore" to passingScore,
        "maxScore" to maxScore,
        "timeLimitMinutes" to timeLimitMinutes,
        "maxAttempts" to maxAttempts,
        "allowEssay" to allowEssay,
        "essayPrompt" to essayPrompt?.takeIf { it.isNotBlank() },
        "shuffleQuestions" to shuffleQuestions,
        "cooldownHours" to cooldownHours.coerceIn(0L, 720L),
        "questions" to questions.take(25).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class FeedPost(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val imageKey: String = "img_feed_rhythm",
    val imageUrl: String? = null,
    val courseId: String? = null,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val displayOrder: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "title" to title,
        "subtitle" to subtitle,
        "imageKey" to imageKey,
        "imageUrl" to imageUrl?.takeIf { it.isNotBlank() },
        "courseId" to courseId,
        "likesCount" to likesCount,
        "commentsCount" to commentsCount,
        "displayOrder" to displayOrder,
        "published" to published,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class FeedComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionPlan(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val billingCycle: String = BillingCycle.MONTHLY.name,
    val priceCents: Long = 0L,
    val benefits: List<String> = emptyList(),
    val maxCourses: Long = 50L,
    val active: Boolean = true,
    val playProductId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name,
        "description" to description,
        "billingCycle" to billingCycle,
        "priceCents" to priceCents,
        "benefits" to benefits.take(15),
        "maxCourses" to maxCourses,
        "active" to active,
        "playProductId" to playProductId?.trim()?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseIds: List<String> = emptyList(),
    val courseTitles: List<String> = emptyList(),
    val totalCents: Long = 0L,
    val couponCode: String? = null,
    val discountCents: Long = 0L,
    val paymentMethod: String = PaymentMethod.PIX.name,
    val status: String = OrderStatus.PENDING.name,
    val gatewayCustomerId: String? = null,
    val gatewayPaymentId: String? = null,
    val pixPayload: String? = null,
    val pixEncodedImage: String? = null,
    val boletoUrl: String? = null,
    val boletoIdentificationField: String? = null,
    val cardLast4: String? = null,
    val guardianAuthorized: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "courseIds" to courseIds,
        "courseTitles" to courseTitles,
        "totalCents" to totalCents,
        "couponCode" to couponCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() },
        "discountCents" to discountCents.coerceAtLeast(0L),
        "paymentMethod" to paymentMethod,
        "status" to status,
        "gatewayCustomerId" to gatewayCustomerId,
        "gatewayPaymentId" to gatewayPaymentId,
        "pixPayload" to pixPayload,
        "pixEncodedImage" to pixEncodedImage,
        "boletoUrl" to boletoUrl,
        "boletoIdentificationField" to boletoIdentificationField,
        "cardLast4" to cardLast4,
        "guardianAuthorized" to guardianAuthorized,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Subscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "",
    val planName: String = "",
    val billingCycle: String = BillingCycle.MONTHLY.name,
    val priceCents: Long = 0L,
    val paymentMethod: String = PaymentMethod.PIX.name,
    val status: String = SubscriptionStatus.PENDING.name,
    val gatewayPaymentId: String? = null,
    val boletoUrl: String? = null,
    val boletoIdentificationField: String? = null,
    val pixPayload: String? = null,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "planId" to planId,
        "planName" to planName,
        "billingCycle" to billingCycle,
        "priceCents" to priceCents,
        "paymentMethod" to paymentMethod,
        "status" to status,
        "gatewayPaymentId" to gatewayPaymentId,
        "boletoUrl" to boletoUrl,
        "boletoIdentificationField" to boletoIdentificationField,
        "pixPayload" to pixPayload,
        "expiresAtMillis" to expiresAtMillis,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Enrollment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val courseCategory: String = "",
    val sourceType: String = "PURCHASE",
    val orderId: String? = null,
    val status: String = "ACTIVE",
    val progressPercent: Long = 0L,
    val certificateProgressPercent: Long = 0L,
    val attendedLessonsCount: Long = 0L,
    val lastLessonId: String? = null,
    val completedLessonsCount: Long = 0L,
    val totalLessonsCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "courseId" to courseId,
        "courseTitle" to courseTitle,
        "courseCategory" to courseCategory,
        "sourceType" to sourceType,
        "orderId" to orderId,
        "status" to status,
        "progressPercent" to progressPercent,
        "certificateProgressPercent" to certificateProgressPercent,
        "attendedLessonsCount" to attendedLessonsCount,
        "lastLessonId" to lastLessonId,
        "completedLessonsCount" to completedLessonsCount,
        "totalLessonsCount" to totalLessonsCount,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class LessonProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val lessonId: String = "",
    val completed: Boolean = false,
    val lastPositionSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonAttendance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val lessonId: String = "",
    val lessonTitle: String = "",
    val attendedSeconds: Long = 0L,
    val attendanceStatus: String = AttendanceStatus.ABSENT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isPresent: Boolean
        get() = attendanceStatus == AttendanceStatus.PRESENT.name && attendedSeconds > 3600L

    val remainingSecondsForPresence: Long
        get() = (3601L - attendedSeconds).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class AssessmentAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val assessmentId: String = "",
    val assessmentTitle: String = "",
    val objectiveScore: Long = 0L,
    val essayAnswer: String? = null,
    val finalScore: Long = 0L,
    val passed: Boolean = false,
    val status: String = "GRADED",
    val feedback: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Certificate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val workloadHours: Long = 10L,
    val workloadMinutes: Long? = null,
    val finalScore: Long = 100L,
    val validationCode: String = "",
    val issuedAtLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveWorkloadMinutes: Long
        get() = (workloadMinutes ?: (workloadHours * 60L)).coerceIn(1L, 60_000L)

    fun formatWorkloadShort(): String = formatWorkloadMinutesShort(effectiveWorkloadMinutes)
    fun formatWorkloadFull(): String = formatWorkloadMinutesFull(effectiveWorkloadMinutes)
}

@Keep
@IgnoreExtraProperties
data class CertificateValidation(
    @DocumentId val id: String = "",
    val code: String = "",
    val userId: String = "",
    val studentDisplayName: String = "",
    val courseTitle: String = "",
    val workloadHours: Long = 10L,
    val workloadMinutes: Long? = null,
    val issuedAtLabel: String = "",
    val valid: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val effectiveWorkloadMinutes: Long
        get() = (workloadMinutes ?: (workloadHours * 60L)).coerceIn(1L, 60_000L)

    fun formatWorkloadShort(): String = formatWorkloadMinutesShort(effectiveWorkloadMinutes)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = NotificationCategory.ADMIN.name,
    val targetRoute: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = ActivityType.ACCOUNT.name,
    val title: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhotoUrl: String? = null,
    val subject: String = "",
    val category: String = "Geral",
    val status: String = TicketStatus.OPEN.name,
    val lastMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val ticketOwnerId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderPhotoUrl: String? = null,
    val fromAdmin: Boolean = false,
    val text: String = "",
    val attachmentName: String? = null,
    val imageUrl: String? = null,
    val imageVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val targetType: String = ReportType.GENERAL.name,
    val targetUserId: String? = null,
    val targetUserName: String? = null,
    val messageId: String? = null,
    val ticketId: String? = null,
    val messageExcerpt: String? = null,
    val reason: String = "",
    val details: String = "",
    val status: String = ReportStatus.OPEN.name,
    val adminNotes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "reporterId" to reporterId,
        "reporterName" to reporterName,
        "targetType" to targetType,
        "targetUserId" to targetUserId,
        "targetUserName" to targetUserName,
        "messageId" to messageId,
        "ticketId" to ticketId,
        "messageExcerpt" to messageExcerpt,
        "reason" to reason,
        "details" to details,
        "status" to status,
        "adminNotes" to adminNotes,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class SystemErrorLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "GENERAL",
    val component: String = "",
    val description: String = "",
    val metadata: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "settings",
    val billingMode: String = BillingMode.ASAAS_DIRECT.name,
    val institutionName: String = "FUTURE Educação e Tecnologia",
    val institutionCnpj: String? = null,
    val publicWebUrl: String = "https://future-3ccdc.web.app",
    val supportEmail: String = "suporte@future-3ccdc.web.app",
    val dpoEmail: String = "privacidade@future-3ccdc.web.app",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedBillingMode: BillingMode
        get() = runCatching { BillingMode.valueOf(billingMode) }.getOrDefault(BillingMode.ASAAS_DIRECT)

    @Suppress("UNCHECKED_CAST")
    fun toSaveMap(): Map<String, Any> = mapOf(
        "billingMode" to parsedBillingMode.name,
        "institutionName" to institutionName.trim().take(160).ifBlank { "FUTURE Educação e Tecnologia" },
        "institutionCnpj" to institutionCnpj?.trim()?.take(32)?.takeIf { it.isNotBlank() },
        "publicWebUrl" to publicWebUrl.trim().trimEnd('/').take(300).ifBlank { "https://future-3ccdc.web.app" },
        "supportEmail" to supportEmail.trim().take(160).ifBlank { "suporte@future-3ccdc.web.app" },
        "dpoEmail" to dpoEmail.trim().take(160).ifBlank { "privacidade@future-3ccdc.web.app" },
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val discountPercent: Long = 0L,
    val discountCents: Long = 0L,
    val active: Boolean = true,
    val maxUses: Long = 0L,
    val usedCount: Long = 0L,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCurrentlyValid(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!active) return false
        if (expiresAtMillis > 0L && nowMillis > expiresAtMillis) return false
        if (maxUses > 0L && usedCount >= maxUses) return false
        return discountPercent > 0L || discountCents > 0L
    }

    fun calculateDiscountCents(subtotalCents: Long): Long {
        if (subtotalCents <= 0L) return 0L
        val pctDiscount = if (discountPercent > 0L) {
            (subtotalCents * discountPercent.coerceIn(0L, 95L)) / 100L
        } else 0L
        return maxOf(pctDiscount, discountCents).coerceIn(0L, subtotalCents)
    }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "code" to code.trim().uppercase(),
        "discountPercent" to discountPercent.coerceIn(0L, 95L),
        "discountCents" to discountCents.coerceIn(0L, 1_000_000L),
        "active" to active,
        "maxUses" to maxUses.coerceAtLeast(0L),
        "usedCount" to usedCount.coerceAtLeast(0L),
        "expiresAtMillis" to expiresAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CourseReview(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonQuestion(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val lessonId: String = "",
    val lessonTitle: String = "",
    val userId: String = "",
    val authorName: String = "",
    val questionText: String = "",
    val answerText: String? = null,
    val answeredBy: String? = null,
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RefundRequest(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val userId: String = "",
    val userName: String = "",
    val totalCents: Long = 0L,
    val courseTitles: List<String> = emptyList(),
    val reason: String = "",
    val status: String = RefundStatus.PENDING.name,
    val adminNotes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun calculateCourseCertificateProgressPercent(
    totalCourseAttendedSeconds: Long,
    requiredCourseMinutes: Long
): Long {
    val requiredSeconds = (requiredCourseMinutes.coerceAtLeast(1L)) * 60L
    val safeAttended = totalCourseAttendedSeconds.coerceAtLeast(0L)
    return ((safeAttended * 100L) / requiredSeconds).coerceIn(0L, 100L)
}

fun formatWorkloadMinutesShort(totalMinutes: Long): String {
    val safe = totalMinutes.coerceAtLeast(1L)
    val h = safe / 60L
    val m = safe % 60L
    return when {
        h == 0L -> "${m}min"
        m == 0L -> "${h}h"
        else -> "${h}h ${m}m"
    }
}

fun formatWorkloadMinutesFull(totalMinutes: Long): String {
    val safe = totalMinutes.coerceAtLeast(1L)
    val h = safe / 60L
    val m = safe % 60L
    return when {
        h == 0L -> if (m == 1L) "1 minuto" else "$m minutos"
        m == 0L -> if (h == 1L) "1 hora" else "$h horas"
        else -> "${h}h ${m}min"
    }
}

fun isOrderEligibleFor7DayRefund(order: Order, nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (order.status != OrderStatus.CONFIRMED.name) return false
    val createdMs = order.createdAt?.toDate()?.time ?: return false
    val sevenDaysMs = 7L * 24L * 3600L * 1000L
    return (nowMillis - createdMs) in 0L..sevenDaysMs
}
