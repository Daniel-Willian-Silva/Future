package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.example.domain.model.BillingMode
import com.example.domain.model.Coupon
import com.example.domain.model.RefundRequest
import com.example.domain.model.RefundStatus
import com.example.domain.model.isOrderEligibleFor7DayRefund
import com.example.core.InputSecurity
import com.example.core.UiState
import com.example.core.formatBrlFromCents
import com.example.core.formatTimestampPtBr
import com.example.core.safeEnumValueOf
import com.example.data.remote.CardCheckoutInput
import com.example.domain.model.BillingCycle
import com.example.domain.model.Course
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.UserProfile
import com.example.ui.theme.AnimatedEntrance
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FuturePrimaryButton
import com.example.ui.theme.FutureShimmerCard
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.NeonBorderCard
import com.example.ui.theme.futureColors
import com.example.ui.viewmodel.CheckoutFeedback

@Composable
fun CartAndCheckoutScreen(
    profile: UserProfile?,
    allCourses: List<Course>,
    cartCourseIds: List<String>,
    ordersState: UiState<List<Order>>,
    checkoutFeedback: CheckoutFeedback,
    gatewayConfigured: Boolean,
    billingMode: BillingMode = BillingMode.ASAAS_DIRECT,
    appliedCoupon: Coupon? = null,
    refundRequests: List<RefundRequest> = emptyList(),
    onApplyCoupon: (String) -> Unit = {},
    onClearCoupon: () -> Unit = {},
    onRequestRefund: (Order, String) -> Unit = { _, _ -> },
    onPlayBillingCheckout: (Course) -> Unit = {},
    onRemoveFromCart: (String) -> Unit,
    onCheckout: (List<Course>, String, PaymentMethod, CardCheckoutInput?) -> Unit,
    onPollOrder: (Order) -> Unit,
    onOpenProfile: () -> Unit,
    onExploreCourses: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val cartCourses = allCourses.filter { it.id in cartCourseIds }
    val subtotalCents = cartCourses.sumOf { it.effectivePriceCents }
    val discountCents = appliedCoupon?.takeIf { it.isCurrentlyValid() }?.calculateDiscountCents(subtotalCents) ?: 0L
    val totalCents = (subtotalCents - discountCents).coerceAtLeast(0L)

    var couponInput by remember { mutableStateOf("") }
    var refundDialogOrder by remember { mutableStateOf<Order?>(null) }
    var refundReason by remember { mutableStateOf("") }

    var cpfCnpj by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.PIX) }
    var cardHolder by remember { mutableStateOf(profile?.fullName.orEmpty()) }
    var cardNumber by remember { mutableStateOf("") }
    var cardMonth by remember { mutableStateOf("") }
    var cardYear by remember { mutableStateOf("") }
    var cardCcv by remember { mutableStateOf("") }
    var cardCep by remember { mutableStateOf("") }
    var cardAddrNum by remember { mutableStateOf("") }
    var cardPhone by remember { mutableStateOf("") }

    val minorBlocked = profile != null && profile.minorAccount && !profile.guardianConsentAccepted

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Carrinho e Pedidos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!gatewayConfigured && billingMode == BillingMode.ASAAS_DIRECT) {
                item {
                    NeonBorderCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = c.warning)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Gateway de Pagamento (Secrets)",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Configure PAYMENT_BACKEND_URL (Cloud Functions) ou PAYMENT_API_KEY de Sandbox no painel Secrets do AI Studio para gerar cobranças reais.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                    }
                }
            }

            if (minorBlocked) {
                item {
                    NeonBorderCard(brightBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = c.warning)
                            Spacer(Modifier.width(8.dp))
                            Text("Proteção de Menores (LGPD)", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Contas de menores de 18 anos exigem autorização ativa do responsável legal antes de realizar compras.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        FutureOutlinedButton(text = "Configurar autorização no Perfil", onClick = onOpenProfile)
                    }
                }
            }

            // Cart Section
            item {
                NeonBorderCard(brightBorder = cartCourses.isNotEmpty()) {
                    Text("Seu Carrinho (${cartCourses.size})", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                    Spacer(Modifier.height(10.dp))

                    if (cartCourses.isEmpty()) {
                        Text("Carrinho vazio.", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        Spacer(Modifier.height(10.dp))
                        FutureOutlinedButton(text = "Explorar Cursos", onClick = onExploreCourses)
                    } else {
                        cartCourses.forEach { course ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(course.title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    Text(formatBrlFromCents(course.effectivePriceCents), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                }
                                IconButton(onClick = { onRemoveFromCart(course.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remover", tint = c.textSecondary)
                                }
                            }
                            HorizontalDivider(color = c.divider)
                        }

                        Spacer(Modifier.height(12.dp))
                        if (billingMode == BillingMode.ASAAS_DIRECT) {
                            if (appliedCoupon != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FutureTagChip(
                                        label = "Cupom ${appliedCoupon.code} (-${formatBrlFromCents(discountCents)})",
                                        selected = true,
                                        accentColor = c.success
                                    )
                                    TextButton(onClick = onClearCoupon) {
                                        Text("Remover", color = c.error)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = couponInput,
                                        onValueChange = { couponInput = it.uppercase() },
                                        label = { Text("Cupom de desconto") },
                                        leadingIcon = { Icon(Icons.Outlined.ConfirmationNumber, contentDescription = null, tint = c.accentGlow) },
                                        singleLine = true,
                                        colors = futureTextFieldColors(),
                                        modifier = Modifier.weight(1f).testTag("checkout_coupon_input")
                                    )
                                    FutureOutlinedButton(
                                        text = "Aplicar",
                                        onClick = { onApplyCoupon(couponInput) },
                                        modifier = Modifier.testTag("checkout_apply_coupon_button")
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        if (discountCents > 0L) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                Text(formatBrlFromCents(subtotalCents), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Desconto", style = MaterialTheme.typography.bodyMedium, color = c.success)
                                Text("-${formatBrlFromCents(discountCents)}", style = MaterialTheme.typography.bodyMedium, color = c.success)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total", style = MaterialTheme.typography.titleMedium, color = c.textSecondary)
                            Text(
                                text = formatBrlFromCents(totalCents),
                                style = MaterialTheme.typography.headlineMedium,
                                color = c.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        when (billingMode) {
                            BillingMode.CONSUMPTION_ONLY -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.surfaceElevated,
                                    border = BorderStroke(1.dp, c.borderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Modo Assinante Externo ativo: aquisições são liberadas externamente pela equipe FUTURE.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            BillingMode.PLAY_BILLING -> {
                                cartCourses.forEach { courseItem ->
                                    val configured = !courseItem.playProductId.isNullOrBlank()
                                    FuturePrimaryButton(
                                        text = if (configured) "Comprar ${courseItem.title} no Google Play" else "${courseItem.title} (Play ID pendente)",
                                        enabled = !minorBlocked && configured,
                                        onClick = { onPlayBillingCheckout(courseItem) }
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                            BillingMode.ASAAS_DIRECT -> {
                                OutlinedTextField(
                                    value = cpfCnpj,
                                    onValueChange = { cpfCnpj = it },
                                    label = { Text("CPF ou CNPJ do pagador") },
                                    placeholder = { Text("Somente números") },
                                    singleLine = true,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("checkout_cpf_input")
                                )

                                Spacer(Modifier.height(12.dp))
                                Text("Forma de pagamento", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                Spacer(Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PaymentMethod.entries.forEach { method ->
                                        val selected = selectedMethod == method
                                        val icon = when (method) {
                                            PaymentMethod.PIX -> Icons.Outlined.QrCode2
                                            PaymentMethod.CREDIT_CARD -> Icons.Outlined.CreditCard
                                            PaymentMethod.BOLETO -> Icons.Outlined.ReceiptLong
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) c.primaryCtaBg else c.surfaceElevated,
                                            border = BorderStroke(1.dp, if (selected) c.primaryCtaBg else c.borderSubtle),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { selectedMethod = method }
                                                .testTag("pay_method_${method.name}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Icon(
                                                    icon,
                                                    contentDescription = method.label,
                                                    tint = if (selected) c.textOnPrimaryCta else c.textPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = when (method) {
                                                        PaymentMethod.PIX -> "PIX"
                                                        PaymentMethod.CREDIT_CARD -> "Cartão"
                                                        PaymentMethod.BOLETO -> "Boleto"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) c.textOnPrimaryCta else c.textPrimary,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }

                                if (selectedMethod == PaymentMethod.CREDIT_CARD) {
                                    Spacer(Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = cardHolder,
                                        onValueChange = { cardHolder = it },
                                        label = { Text("Nome impresso no cartão") },
                                        colors = futureTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = cardNumber,
                                        onValueChange = { cardNumber = it },
                                        label = { Text("Número do cartão") },
                                        colors = futureTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = cardMonth,
                                            onValueChange = { cardMonth = it },
                                            label = { Text("Mês (MM)") },
                                            singleLine = true,
                                            colors = futureTextFieldColors(),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = cardYear,
                                            onValueChange = { cardYear = it },
                                            label = { Text("Ano") },
                                            singleLine = true,
                                            colors = futureTextFieldColors(),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = cardCcv,
                                            onValueChange = { cardCcv = it },
                                            label = { Text("CVV") },
                                            singleLine = true,
                                            visualTransformation = PasswordVisualTransformation(),
                                            colors = futureTextFieldColors(),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = cardCep,
                                            onValueChange = { cardCep = it },
                                            label = { Text("CEP") },
                                            singleLine = true,
                                            colors = futureTextFieldColors(),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = cardAddrNum,
                                            onValueChange = { cardAddrNum = it },
                                            label = { Text("Número") },
                                            singleLine = true,
                                            colors = futureTextFieldColors(),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = cardPhone,
                                        onValueChange = { cardPhone = it },
                                        label = { Text("Telefone com DDD") },
                                        singleLine = true,
                                        colors = futureTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Spacer(Modifier.height(14.dp))

                                FuturePrimaryButton(
                                    text = when (selectedMethod) {
                                        PaymentMethod.PIX -> "Gerar Cobrança PIX"
                                        PaymentMethod.CREDIT_CARD -> "Pagar com Cartão"
                                        PaymentMethod.BOLETO -> "Gerar Boleto Bancário"
                                    },
                                    enabled = !minorBlocked,
                                    isLoading = checkoutFeedback.isLoading,
                                    onClick = {
                                        val cardInput = if (selectedMethod == PaymentMethod.CREDIT_CARD) {
                                            CardCheckoutInput(
                                                holderName = cardHolder,
                                                number = cardNumber,
                                                expiryMonth = cardMonth,
                                                expiryYear = cardYear,
                                                ccv = cardCcv,
                                                postalCode = cardCep,
                                                addressNumber = cardAddrNum,
                                                phone = cardPhone
                                            )
                                        } else null
                                        onCheckout(cartCourses, cpfCnpj, selectedMethod, cardInput)
                                    },
                                    modifier = Modifier.testTag("checkout_submit_button")
                                )
                            }
                        }
                    }
                }
            }

            if (checkoutFeedback.errorMessage != null || checkoutFeedback.infoMessage != null) {
                item {
                    NeonBorderCard(brightBorder = true) {
                        checkoutFeedback.errorMessage?.let { err ->
                            Text(err, color = c.error, style = MaterialTheme.typography.bodyMedium)
                        }
                        checkoutFeedback.infoMessage?.let { info ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = if (checkoutFeedback.confirmed) c.success else c.textPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(info, color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        if (!checkoutFeedback.pixEncodedImage.isNullOrBlank()) {
                            val bitmap = remember(checkoutFeedback.pixEncodedImage) {
                                runCatching {
                                    val bytes = Base64.decode(checkoutFeedback.pixEncodedImage, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                }.getOrNull()
                            }
                            if (bitmap != null) {
                                Spacer(Modifier.height(12.dp))
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "QR Code PIX",
                                    modifier = Modifier.size(180.dp).align(Alignment.CenterHorizontally)
                                )
                            }
                        }
                        checkoutFeedback.pixPayload?.let { payload ->
                            Spacer(Modifier.height(10.dp))
                            FutureOutlinedButton(
                                text = "Copiar Código PIX Copia e Cola",
                                onClick = { clipboard.setText(AnnotatedString(payload)) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        checkoutFeedback.boletoIdentificationField?.let { line ->
                            Spacer(Modifier.height(10.dp))
                            Text("Linha Digitável do Boleto:", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                            Text(line, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                            Spacer(Modifier.height(6.dp))
                            FutureOutlinedButton(
                                text = "Copiar Linha Digitável",
                                onClick = { clipboard.setText(AnnotatedString(line)) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        checkoutFeedback.boletoUrl?.let { url ->
                            Spacer(Modifier.height(8.dp))
                            FuturePrimaryButton(
                                text = "Abrir PDF do Boleto",
                                onClick = {
                                    val raw = url.trim()
                                    if (InputSecurity.isSafeHttpsUrl(raw)) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw)))
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Meus Pedidos",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            when (ordersState) {
                is UiState.Success -> {
                    if (ordersState.data.isEmpty()) {
                        item {
                            NeonBorderCard {
                                Text("Nenhum pedido realizado ainda.", color = c.textSecondary)
                            }
                        }
                    } else {
                        items(ordersState.data, key = { it.id }) { order ->
                            val statusEnum = safeEnumValueOf(order.status, OrderStatus.PENDING)
                            val methodEnum = safeEnumValueOf(order.paymentMethod, PaymentMethod.PIX)
                            NeonBorderCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(methodEnum.label, style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                    FutureTagChip(
                                        label = statusEnum.label,
                                        selected = statusEnum == OrderStatus.CONFIRMED
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(order.courseTitles.joinToString(", "), style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Text(
                                    text = "${formatBrlFromCents(order.totalCents)} • ${formatTimestampPtBr(order.createdAt)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textSecondary
                                )
                                if (!order.couponCode.isNullOrBlank()) {
                                    Text(
                                        text = "Cupom ${order.couponCode} (-${formatBrlFromCents(order.discountCents)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.success
                                    )
                                }
                                order.boletoIdentificationField?.let { line ->
                                    Spacer(Modifier.height(6.dp))
                                    Text("Boleto: $line", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                                }
                                val existingRefund = refundRequests.firstOrNull { it.orderId == order.id }
                                if (existingRefund != null) {
                                    Spacer(Modifier.height(6.dp))
                                    val refStatus = safeEnumValueOf(existingRefund.status, RefundStatus.PENDING)
                                    FutureTagChip(
                                        label = "Reembolso: ${refStatus.label}",
                                        selected = refStatus == RefundStatus.APPROVED,
                                        accentColor = when (refStatus) {
                                            RefundStatus.APPROVED -> c.success
                                            RefundStatus.REJECTED -> c.error
                                            RefundStatus.PENDING -> c.warning
                                        }
                                    )
                                } else if (isOrderEligibleFor7DayRefund(order)) {
                                    Spacer(Modifier.height(8.dp))
                                    FutureOutlinedButton(
                                        text = "Solicitar Reembolso (CDC 7 dias)",
                                        onClick = {
                                            refundReason = ""
                                            refundDialogOrder = order
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (statusEnum == OrderStatus.PENDING) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FutureOutlinedButton(
                                            text = "Verificar Pagamento",
                                            onClick = { onPollOrder(order) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        order.boletoUrl?.let { url ->
                                            IconButton(onClick = {
                                                val raw = url.trim()
                                                if (InputSecurity.isSafeHttpsUrl(raw)) {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw)))
                                                    }
                                                }
                                            }) {
                                                Icon(Icons.Outlined.OpenInNew, contentDescription = "Abrir Boleto", tint = c.textPrimary)
                                            }
                                        }
                                        order.pixPayload?.let { pix ->
                                            IconButton(onClick = { clipboard.setText(AnnotatedString(pix)) }) {
                                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copiar PIX", tint = c.textPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                is UiState.Error -> item { Text(ordersState.message, color = c.error) }
                is UiState.Loading -> item { Text("Carregando pedidos...", color = c.textSecondary) }
            }
        }
    }

    refundDialogOrder?.let { targetOrder ->
        AlertDialog(
            onDismissRequest = { refundDialogOrder = null },
            containerColor = c.surfaceElevated,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Solicitar Reembolso (CDC Art. 49)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pedido: ${targetOrder.courseTitles.joinToString(", ")} (${formatBrlFromCents(targetOrder.totalCents)}). Prazo legal de 7 dias corridos.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = refundReason,
                        onValueChange = { refundReason = it },
                        label = { Text("Motivo do reembolso") },
                        minLines = 2,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val reasonClean = refundReason.trim().ifBlank { "Direito de arrependimento (CDC 7 dias)" }
                        onRequestRefund(targetOrder, reasonClean)
                        refundDialogOrder = null
                    }
                ) {
                    Text("Enviar Solicitação", color = c.warning, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { refundDialogOrder = null }) {
                    Text("Cancelar", color = c.textPrimary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionsScreen(
    profile: UserProfile?,
    plansState: UiState<List<SubscriptionPlan>>,
    subscriptionState: UiState<Subscription?>,
    checkoutFeedback: CheckoutFeedback,
    billingMode: BillingMode = BillingMode.ASAAS_DIRECT,
    onPlayBillingSubscribe: (SubscriptionPlan) -> Unit = {},
    onSubscribe: (SubscriptionPlan, String, PaymentMethod, CardCheckoutInput?) -> Unit,
    onCancelSubscription: () -> Unit
) {
    val c = MaterialTheme.futureColors
    var selectedPlan by remember { mutableStateOf<SubscriptionPlan?>(null) }
    var cpfCnpj by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.PIX) }
    var cardHolder by remember { mutableStateOf(profile?.fullName.orEmpty()) }
    var cardNumber by remember { mutableStateOf("") }
    var cardMonth by remember { mutableStateOf("") }
    var cardYear by remember { mutableStateOf("") }
    var cardCcv by remember { mutableStateOf("") }
    var cardCep by remember { mutableStateOf("") }
    var cardAddrNum by remember { mutableStateOf("") }
    var cardPhone by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Planos e Assinaturas",
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (subscriptionState is UiState.Success && subscriptionState.data != null) {
                val sub = subscriptionState.data
                val status = safeEnumValueOf(sub.status, SubscriptionStatus.PENDING)
                item {
                    NeonBorderCard(brightBorder = status == SubscriptionStatus.ACTIVE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sua Assinatura Atual",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            FutureTagChip(label = status.label, selected = status == SubscriptionStatus.ACTIVE)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(sub.planName, style = MaterialTheme.typography.titleLarge, color = c.textPrimary, fontWeight = FontWeight.Bold)
                        Text("${formatBrlFromCents(sub.priceCents)} • ${safeEnumValueOf(sub.billingCycle, BillingCycle.MONTHLY).label}", color = c.textSecondary)
                        if (status == SubscriptionStatus.ACTIVE) {
                            Spacer(Modifier.height(10.dp))
                            FutureOutlinedButton(text = "Cancelar Assinatura", onClick = onCancelSubscription)
                        }
                    }
                }
            }

            when (plansState) {
                is UiState.Success -> {
                    if (plansState.data.isEmpty()) {
                        item {
                            NeonBorderCard {
                                Text("Nenhum plano disponível.", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            }
                        }
                    } else {
                        itemsIndexed(plansState.data, key = { _, item -> item.id }) { index, plan ->
                            val cycleLabel = safeEnumValueOf(plan.billingCycle, BillingCycle.MONTHLY).label
                            val isSelected = selectedPlan?.id == plan.id
                            val isAnnual = plan.billingCycle == "ANNUAL"
                            AnimatedEntrance(delayMillis = (index * 70).coerceAtMost(210)) {
                                NeonBorderCard(
                                    brightBorder = isSelected || isAnnual,
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(12.dp),
                                    onClick = { selectedPlan = plan }
                                ) {
                                    if (isAnnual) {
                                        Text("MELHOR CUSTO-BENEFÍCIO • VIP", style = MaterialTheme.typography.labelSmall, color = c.accentGlow)
                                        Spacer(Modifier.height(2.dp))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = plan.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        FutureTagChip(label = cycleLabel, selected = true)
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(plan.description, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${formatBrlFromCents(plan.priceCents)} / ${if (isAnnual) "ano" else "mês"}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = c.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    plan.benefits.forEach { b ->
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = c.accentGlow, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(b, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    FuturePrimaryButton(
                                        text = if (isSelected) "Plano Selecionado ✓" else "Contratar ${plan.name}",
                                        onClick = { selectedPlan = plan }
                                    )
                                }
                            }
                        }
                    }
                }
                is UiState.Loading -> items(2) { FutureShimmerCard(height = 190.dp) }
                is UiState.Error -> item { Text(plansState.message, color = c.error) }
            }

            selectedPlan?.let { plan ->
                item {
                    NeonBorderCard(brightBorder = true) {
                        Text("Finalizar Assinatura: ${plan.name}", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        when (billingMode) {
                            BillingMode.CONSUMPTION_ONLY -> {
                                Text(
                                    text = "Modo Assinante Externo ativo: contrate sua assinatura no portal web oficial da FUTURE.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                            BillingMode.PLAY_BILLING -> {
                                val playConfigured = !plan.playProductId.isNullOrBlank()
                                FuturePrimaryButton(
                                    text = if (playConfigured) "Assinar pelo Google Play" else "Plano Google Play em configuração",
                                    enabled = playConfigured,
                                    onClick = { onPlayBillingSubscribe(plan) }
                                )
                            }
                            BillingMode.ASAAS_DIRECT -> {
                                OutlinedTextField(
                                    value = cpfCnpj,
                                    onValueChange = { cpfCnpj = it },
                                    label = { Text("CPF ou CNPJ") },
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PaymentMethod.entries.forEach { m ->
                                        FutureTagChip(
                                            label = m.label,
                                            selected = method == m,
                                            onClick = { method = m }
                                        )
                                    }
                                }
                                if (method == PaymentMethod.CREDIT_CARD) {
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(value = cardHolder, onValueChange = { cardHolder = it }, label = { Text("Titular do cartão") }, singleLine = true, colors = futureTextFieldColors(), modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedTextField(value = cardNumber, onValueChange = { cardNumber = it }, label = { Text("Número do cartão") }, singleLine = true, colors = futureTextFieldColors(), modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(value = cardMonth, onValueChange = { cardMonth = it }, label = { Text("MM") }, singleLine = true, colors = futureTextFieldColors(), modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = cardYear, onValueChange = { cardYear = it }, label = { Text("AAAA") }, singleLine = true, colors = futureTextFieldColors(), modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = cardCcv, onValueChange = { cardCcv = it }, label = { Text("CVV") }, singleLine = true, colors = futureTextFieldColors(), modifier = Modifier.weight(1f))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(value = cardCep, onValueChange = { cardCep = it }, label = { Text("CEP") }, singleLine = true, colors = futureTextFieldColors(), modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = cardAddrNum, onValueChange = { cardAddrNum = it }, label = { Text("Número") }, singleLine = true, colors = futureTextFieldColors(), modifier = Modifier.weight(1f))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedTextField(value = cardPhone, onValueChange = { cardPhone = it }, label = { Text("Telefone com DDD") }, singleLine = true, colors = futureTextFieldColors(), modifier = Modifier.fillMaxWidth())
                                }
                                Spacer(Modifier.height(12.dp))
                                FuturePrimaryButton(
                                    text = "Confirmar Assinatura",
                                    isLoading = checkoutFeedback.isLoading,
                                    onClick = {
                                        val card = if (method == PaymentMethod.CREDIT_CARD) {
                                            CardCheckoutInput(cardHolder, cardNumber, cardMonth, cardYear, cardCcv, cardCep, cardAddrNum, cardPhone)
                                        } else null
                                        onSubscribe(plan, cpfCnpj, method, card)
                                    }
                                )
                            }
                        }
                        checkoutFeedback.errorMessage?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, color = c.error)
                        }
                        checkoutFeedback.infoMessage?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, color = c.success)
                        }
                    }
                }
            }
        }
    }
}

