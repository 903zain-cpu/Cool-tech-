package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.database.BusinessSettingsEntity
import com.example.models.InvoiceWithItems
import com.example.pdf.InvoicePdfGenerator
import com.example.ui.components.CoolPrimaryButton
import com.example.ui.components.CoolSecondaryButton
import com.example.ui.components.CoolTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.CoolBackground
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PdfInvoicePreviewScreen(
    invoiceWithItems: InvoiceWithItems?,
    settings: BusinessSettingsEntity,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isGenerating by remember { mutableStateOf(true) }

    LaunchedEffect(invoiceWithItems, settings) {
        if (invoiceWithItems == null) {
            isGenerating = false
            return@LaunchedEffect
        }
        isGenerating = true
        errorMessage = null
        try {
            val result = withContext(Dispatchers.IO) {
                val file = InvoicePdfGenerator.generateInvoicePdf(context, invoiceWithItems, settings)
                val bmp = InvoicePdfGenerator.renderPdfPageToBitmap(file, pageIndex = 0, scale = 2)
                file to bmp
            }
            pdfFile = result.first
            pageBitmap = result.second
        } catch (e: Exception) {
            errorMessage = "Unable to generate PDF preview: ${e.message}"
        } finally {
            isGenerating = false
        }
    }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "Invoice Preview",
                subtitle = invoiceWithItems?.invoice?.invoiceNumber,
                onNavigateBack = onBack
            )
        }
    ) { innerPadding ->
        if (invoiceWithItems == null) {
            Box(Modifier.padding(innerPadding).fillMaxSize()) {
                EmptyStateView(Icons.Outlined.PictureAsPdf, "Invoice not found", "Return to invoices and select a saved invoice.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                isGenerating -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = CoolBluePrimary)
                            Spacer(Modifier.height(10.dp))
                            Text("Rendering PDF preview...", color = CoolTextSecondary)
                        }
                    }
                }
                errorMessage != null -> {
                    EmptyStateView(Icons.Outlined.PictureAsPdf, "Preview Error", errorMessage ?: "")
                }
                pageBitmap != null -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 6.dp,
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            bitmap = pageBitmap!!.asImageBitmap(),
                            contentDescription = "PDF Invoice Preview",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(595f / 842f)
                                .background(Color.White)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoolPrimaryButton(
                    text = "Share PDF",
                    icon = Icons.Outlined.Share,
                    enabled = pdfFile != null,
                    onClick = {
                        pdfFile?.let {
                            try {
                                InvoicePdfGenerator.sharePdf(context, it, "Share ${invoiceWithItems.invoice.invoiceNumber}")
                            } catch (e: Exception) {
                                onMessage("Unable to share PDF: ${e.message}")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                CoolSecondaryButton(
                    text = "Print",
                    icon = Icons.Outlined.Print,
                    enabled = pdfFile != null,
                    onClick = {
                        pdfFile?.let {
                            try {
                                InvoicePdfGenerator.printPdf(context, it, invoiceWithItems.invoice.invoiceNumber)
                            } catch (e: Exception) {
                                onMessage("Unable to print PDF: ${e.message}")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
