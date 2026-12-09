package com.umy.elaporprambanan.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.gson.Gson
import com.umy.elaporprambanan.data.model.*
import com.umy.elaporprambanan.data.remote.ApiService
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

sealed class CreateReportOutcome {
    data class Success(val data: CreatedReportData, val message: String) : CreateReportOutcome()
    data class DuplicateDetected(val message: String, val existing: DuplicateReportInfo?) : CreateReportOutcome()
    data class Error(val message: String) : CreateReportOutcome()
}

class ReportRepository(private val apiService: ApiService) {

    suspend fun getActiveMapReports(): Result<List<ReportDto>> = safeCall {
        val res = apiService.getActiveMapReports()
        if (res.isSuccessful && res.body()?.success == true) {
            Result.success(res.body()!!.data)
        } else {
            Result.failure(Exception(parseError(res.errorBody()?.string(), "Gagal memuat peta insiden.")))
        }
    }

    suspend fun getReports(
        search: String? = null,
        categoryId: Int? = null,
        status: String? = null,
        mine: Boolean? = null
    ): Result<List<ReportDto>> = safeCall {
        val res = apiService.getAllReports(
            search = search?.takeIf { it.isNotBlank() },
            categoryId = categoryId,
            status = status?.takeIf { it.isNotBlank() && it != "ALL" },
            mine = mine
        )
        if (res.isSuccessful && res.body()?.success == true) {
            Result.success(res.body()!!.data)
        } else {
            Result.failure(Exception(parseError(res.errorBody()?.string(), "Gagal memuat daftar laporan.")))
        }
    }

    suspend fun getReportDetail(reportId: String): Result<ReportDetailDto> = safeCall {
        val res = apiService.getReportDetail(reportId)
        val detail = res.body()?.data
        if (res.isSuccessful && res.body()?.success == true && detail != null) {
            Result.success(detail)
        } else {
            Result.failure(Exception(parseError(res.errorBody()?.string(), "Detail laporan tidak ditemukan.")))
        }
    }

    suspend fun createReport(
        context: Context,
        categoryId: Int,
        title: String,
        description: String,
        priorityLevel: String,
        incidentLocation: String,
        latitude: Double,
        longitude: Double,
        isAnonymous: Boolean,
        forceSubmit: Boolean,
        imageUri: Uri?
    ): CreateReportOutcome {
        return try {
            val imagePart = imageUri?.let { uriToCompressedMultipart(context, it, "image") }
            val res = apiService.createReport(
                categoryId = categoryId.toString().toPlainBody(),
                title = title.trim().toPlainBody(),
                description = description.trim().toPlainBody(),
                priorityLevel = priorityLevel.toPlainBody(),
                incidentLocation = incidentLocation.trim().toPlainBody(),
                latitude = latitude.toString().toPlainBody(),
                longitude = longitude.toString().toPlainBody(),
                isAnonymous = isAnonymous.toString().toPlainBody(),
                forceSubmit = forceSubmit.toString().toPlainBody(),
                image = imagePart
            )

            if (res.isSuccessful && res.body()?.success == true) {
                val body = res.body()!!
                CreateReportOutcome.Success(
                    data = body.data!!,
                    message = body.message ?: "Laporan berhasil dikirim."
                )
            } else if (res.code() == 409) {
                val rawError = res.errorBody()?.string()
                val parsed = try {
                    Gson().fromJson(rawError, CreateReportResponse::class.java)
                } catch (_: Exception) {
                    null
                }
                CreateReportOutcome.DuplicateDetected(
                    message = parsed?.message ?: "Terdeteksi laporan serupa di sekitar lokasi ini.",
                    existing = parsed?.existingReport
                )
            } else {
                val errMsg = parseError(res.errorBody()?.string(), "Gagal mengirim laporan (${res.code()}).")
                CreateReportOutcome.Error(errMsg)
            }
        } catch (e: Exception) {
            CreateReportOutcome.Error("Koneksi server gagal: ${e.localizedMessage}")
        }
    }

    suspend fun updateReport(
        context: Context,
        reportId: String,
        categoryId: Int,
        title: String,
        description: String,
        priorityLevel: String,
        incidentLocation: String,
        imageUri: Uri?
    ): Result<String> = safeCall {
        val imagePart = imageUri?.let { uriToCompressedMultipart(context, it, "image") }
        val res = apiService.updateReport(
            reportId = reportId,
            categoryId = categoryId.toString().toPlainBody(),
            title = title.trim().toPlainBody(),
            description = description.trim().toPlainBody(),
            priorityLevel = priorityLevel.toPlainBody(),
            incidentLocation = incidentLocation.trim().toPlainBody(),
            image = imagePart
        )
        if (res.isSuccessful && res.body()?.success == true) {
            Result.success(res.body()?.message ?: "Laporan diperbarui.")
        } else {
            Result.failure(Exception(parseError(res.errorBody()?.string(), "Gagal memperbarui laporan.")))
        }
    }

    suspend fun deleteReport(reportId: String): Result<String> = safeCall {
        val res = apiService.deleteReport(reportId)
        if (res.isSuccessful && res.body()?.success == true) {
            Result.success(res.body()?.message ?: "Laporan dihapus.")
        } else {
            Result.failure(Exception(parseError(res.errorBody()?.string(), "Gagal menghapus laporan.")))
        }
    }

    suspend fun respondToReport(
        context: Context,
        reportId: String,
        status: String,
        notes: String,
        proofImageUri: Uri?
    ): Result<String> = safeCall {
        val proofPart = proofImageUri?.let { uriToCompressedMultipart(context, it, "proof_image") }
        val res = apiService.respondToReport(
            reportId = reportId,
            status = status.toPlainBody(),
            notes = notes.trim().toPlainBody(),
            proofImage = proofPart
        )
        if (res.isSuccessful && res.body()?.success == true) {
            Result.success(res.body()?.message ?: "Tindak lanjut berhasil dikirim.")
        } else {
            Result.failure(Exception(parseError(res.errorBody()?.string(), "Gagal mengirim tindak lanjut.")))
        }
    }

    private fun String.toPlainBody(): RequestBody =
        this.toRequestBody("text/plain".toMediaTypeOrNull())

    private fun uriToCompressedMultipart(context: Context, uri: Uri, partName: String): MultipartBody.Part? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            val tempFile = File(context.cacheDir, "compressed_${System.currentTimeMillis()}.jpg")
            if (originalBitmap != null) {
                val maxDim = 1280
                val scale = maxDim.toFloat() / max(originalBitmap.width, originalBitmap.height).toFloat()
                val finalBitmap = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        originalBitmap,
                        (originalBitmap.width * scale).toInt(),
                        (originalBitmap.height * scale).toInt(),
                        true
                    )
                } else {
                    originalBitmap
                }
                FileOutputStream(tempFile).use { out ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
            } else {
                val fallbackStream = context.contentResolver.openInputStream(uri) ?: return null
                FileOutputStream(tempFile).use { out -> fallbackStream.copyTo(out) }
                fallbackStream.close()
            }

            val reqFile = tempFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
            MultipartBody.Part.createFormData(partName, tempFile.name, reqFile)
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun <T> safeCall(block: suspend () -> Result<T>): Result<T> {
        return try {
            block()
        } catch (e: Exception) {
            Result.failure(Exception("Koneksi gagal: ${e.localizedMessage}"))
        }
    }

    private fun parseError(errorJson: String?, fallback: String): String {
        if (errorJson.isNullOrBlank()) return fallback
        return try {
            JSONObject(errorJson).optString("message", fallback)
        } catch (_: Exception) {
            fallback
        }
    }
}