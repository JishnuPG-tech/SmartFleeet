package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.ShipmentEntity
import com.example.data.repository.OtpVerificationResult
import com.example.i18n.LocalAppStrings
import com.example.ui.components.PodCameraCaptureBox
import com.example.ui.components.SignatureCapturePad
import com.example.ui.components.VahanButton
import com.example.ui.components.VahanGroupedCard
import com.example.ui.theme.LocalVahanColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PodWizardScreen(
    shipment: ShipmentEntity,
    onVerifyOtp: (shipmentId: String, otp: String, onResult: (OtpVerificationResult) -> Unit) -> Unit,
    onSubmitPod: (shipmentId: String, otp: String, photoPath: String, signatureSvg: String, onDone: () -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    var step by remember { mutableIntStateOf(1) }
    var otpInput by remember { mutableStateOf("") }
    var otpError by remember { mutableStateOf<String?>(null) }
    var capturedPhotoPath by remember { mutableStateOf<String?>(null) }
    var signatureSvg by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = { Text("${strings.podTitle} • ${shipment.code}") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pod_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.text,
                    navigationIconContentColor = colors.text,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Step indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("1. OTP", "2. Photo", "3. Sign").forEachIndexed { idx, label ->
                        val stepNum = idx + 1
                        val active = step == stepNum
                        val done = step > stepNum
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                done -> colors.statusSuccessSoft
                                active -> colors.brand
                                else -> colors.surfaceElevated
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (done) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = colors.statusSuccess,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        done -> colors.statusSuccess
                                        active -> colors.onBrand
                                        else -> colors.textSecondary
                                    },
                                )
                            }
                        }
                    }
                }

                when (step) {
                    1 -> {
                        VahanGroupedCard(title = strings.podStep1) {
                            Text(
                                text = strings.otpModalSub,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceHighlight,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${shipment.receiverName} (${shipment.receiverPhone})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.text,
                                    )
                                    Text(
                                        text = "Ask receiver for 4-digit OTP",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.brand,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))

                            if (shipment.otpLocked) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.destructiveSoft,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.destructive)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = strings.otpLocked,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.destructive,
                                        )
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = otpInput,
                                    onValueChange = {
                                        otpInput = it.filter(Char::isDigit).take(6)
                                        otpError = null
                                    },
                                    label = { Text(strings.otpPlaceholder) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pod_otp_input"),
                                )
                                if (otpError != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = otpError!!,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.destructive,
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                VahanButton(
                                    text = strings.btnVerifyOtp,
                                    enabled = otpInput.length == 6,
                                    tag = "pod_verify_otp_button",
                                    onClick = {
                                        onVerifyOtp(shipment.id, otpInput) { result ->
                                            if (result.verified) {
                                                otpError = null
                                                step = 2
                                            } else if (result.locked) {
                                                otpError = strings.otpLocked
                                            } else {
                                                otpError = "${strings.otpError} (${result.remainingAttempts} tries left)"
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }

                    2 -> {
                        VahanGroupedCard(title = strings.podStep2) {
                            if (!hasCameraPermission) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(colors.brandLight),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Filled.CameraAlt,
                                            contentDescription = null,
                                            tint = colors.brand,
                                            modifier = Modifier.size(30.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = strings.cameraPermissionNeeded,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    VahanButton(
                                        text = strings.btnGrantCamera,
                                        icon = Icons.Filled.CameraAlt,
                                        tag = "pod_grant_camera_button",
                                        onClick = {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        },
                                    )
                                }
                            } else {
                                PodCameraCaptureBox(
                                    capturedPhotoPath = capturedPhotoPath,
                                    onPhotoCaptured = { path -> capturedPhotoPath = path },
                                    onRetake = { capturedPhotoPath = null },
                                )
                                if (capturedPhotoPath != null) {
                                    Spacer(Modifier.height(12.dp))
                                    VahanButton(
                                        text = strings.btnContinueSignature,
                                        icon = Icons.Filled.CheckCircle,
                                        tag = "pod_continue_signature_button",
                                        onClick = { step = 3 },
                                    )
                                }
                            }
                        }
                    }

                    3 -> {
                        VahanGroupedCard(title = strings.podStep3) {
                            SignatureCapturePad(
                                onSignatureChanged = { svg -> signatureSvg = svg },
                            )
                            Spacer(Modifier.height(16.dp))
                            VahanButton(
                                text = if (isSubmitting) "Submitting..." else strings.submitDeliveryProof,
                                enabled = signatureSvg.isNotBlank() && !isSubmitting,
                                icon = Icons.Filled.CheckCircle,
                                tag = "pod_submit_proof_button",
                                onClick = {
                                    isSubmitting = true
                                    onSubmitPod(
                                        shipment.id,
                                        otpInput,
                                        capturedPhotoPath.orEmpty(),
                                        signatureSvg,
                                    ) {
                                        isSubmitting = false
                                        onBack()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
