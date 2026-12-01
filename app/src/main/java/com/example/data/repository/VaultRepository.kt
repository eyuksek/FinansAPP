package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.TransactionDao
import com.example.data.model.RecordType
import com.example.data.model.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(val ext: String, val mimeType: String) {
    CSV("csv", "text/csv"),
    EXCEL("xls", "application/vnd.ms-excel"),
    JSON("json", "application/json")
}

data class ExportResult(
    val file: File,
    val recordCount: Int,
    val sizeBytes: Long
)

class VaultRepository(private val dao: TransactionDao) {
    val allTransactions: Flow<List<TransactionEntity>> = dao.observeAllTransactions()

    fun observeTransaction(id: Long): Flow<TransactionEntity?> = dao.observeById(id)

    suspend fun getTransactionOnce(id: Long): TransactionEntity? = dao.getByIdOnce(id)

    suspend fun saveTransaction(entity: TransactionEntity): Long {
        return if (entity.id == 0L) {
            dao.insert(entity)
        } else {
            dao.update(entity)
            entity.id
        }
    }

    suspend fun deleteTransaction(id: Long) = dao.deleteById(id)

    suspend fun clearAllTransactions() = dao.deleteAll()

    suspend fun getAllTransactionsOnce(): List<TransactionEntity> = dao.getAllTransactionsOnce()

    suspend fun exportTransactions(
        context: Context,
        records: List<TransactionEntity>,
        format: ExportFormat,
        currencySymbol: String
    ): ExportResult = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(exportDir, "onevault_kayitlar_$stamp.${format.ext}")

        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale("tr", "TR"))

        val content: String = when (format) {
            ExportFormat.CSV -> {
                buildString {
                    append("\uFEFF") // UTF-8 BOM for Turkish characters in spreadsheets
                    appendLine("ID,Tur,Baslik,Kategori,AltKategori,Tutar,ParaBirimi,OdemeKanali,Tarih,Not")
                    records.forEach { r ->
                        val amountFormatted = String.format(Locale.US, "%.2f", r.amountMinor / 100.0)
                        appendLine(
                            listOf(
                                r.id.toString(),
                                r.type.name,
                                csvEscape(r.title),
                                csvEscape(r.category),
                                csvEscape(r.categorySubLabel),
                                amountFormatted,
                                currencySymbol,
                                csvEscape(r.paymentChannel),
                                dateFmt.format(Date(r.timestampMillis)),
                                csvEscape(r.note)
                            ).joinToString(",")
                        )
                    }
                }
            }

            ExportFormat.EXCEL -> {
                // Tab-separated SpreadsheetML / Excel-compatible UTF-8 BOM output
                buildString {
                    append("\uFEFF")
                    appendLine("ID\tTür\tBaşlık\tKategori\tAlt Kategori\tTutar\tPara Birimi\tÖdeme Kanalı\tTarih\tNot")
                    records.forEach { r ->
                        val typeTr = when (r.type) {
                            RecordType.INCOME -> "Gelir"
                            RecordType.EXPENSE -> "Gider"
                            RecordType.SAVING -> "Birikim"
                        }
                        val amountFormatted = String.format(Locale("tr", "TR"), "%.2f", r.amountMinor / 100.0)
                        appendLine(
                            listOf(
                                r.id.toString(),
                                typeTr,
                                r.title.replace("\t", " "),
                                r.category.replace("\t", " "),
                                r.categorySubLabel.replace("\t", " "),
                                amountFormatted,
                                currencySymbol,
                                r.paymentChannel.replace("\t", " "),
                                dateFmt.format(Date(r.timestampMillis)),
                                r.note.replace("\t", " ")
                            ).joinToString("\t")
                        )
                    }
                }
            }

            ExportFormat.JSON -> {
                val root = JSONObject()
                root.put("app", "OneVault")
                root.put("version", "1.4.0")
                root.put("exportedAt", System.currentTimeMillis())
                root.put("count", records.size)
                val arr = JSONArray()
                records.forEach { r ->
                    val obj = JSONObject().apply {
                        put("id", r.id)
                        put("type", r.type.name)
                        put("amountMinor", r.amountMinor)
                        put("category", r.category)
                        put("categorySubLabel", r.categorySubLabel)
                        put("title", r.title)
                        put("note", r.note)
                        put("paymentChannel", r.paymentChannel)
                        put("paymentChannelTag", r.paymentChannelTag)
                        put("timestampMillis", r.timestampMillis)
                        put("hasDigitalReceipt", r.hasDigitalReceipt)
                    }
                    arr.put(obj)
                }
                root.put("records", arr)
                root.toString(2)
            }
        }

        file.writeText(content, Charsets.UTF_8)
        ExportResult(file = file, recordCount = records.size, sizeBytes = file.length())
    }

    suspend fun importJsonBackup(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: throw IllegalStateException("Dosya okunamadı")
        val root = JSONObject(raw)
        val arr = root.getJSONArray("records")
        val imported = mutableListOf<TransactionEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val type = runCatching { RecordType.valueOf(obj.getString("type")) }
                .getOrDefault(RecordType.EXPENSE)
            imported.add(
                TransactionEntity(
                    id = 0L,
                    type = type,
                    amountMinor = obj.optLong("amountMinor", 0L),
                    category = obj.optString("category", "Diğer"),
                    categorySubLabel = obj.optString("categorySubLabel", "Genel"),
                    title = obj.optString("title", "Yedek Kayıt"),
                    note = obj.optString("note", ""),
                    paymentChannel = obj.optString("paymentChannel", "Nakit"),
                    paymentChannelTag = obj.optString("paymentChannelTag", ""),
                    timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                    hasDigitalReceipt = obj.optBoolean("hasDigitalReceipt", false)
                )
            )
        }
        if (imported.isNotEmpty()) {
            dao.insertAll(imported)
        }
        imported.size
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
