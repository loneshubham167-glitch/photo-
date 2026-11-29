package com.example.data.drive

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

data class DriveConnectionState(
    val isConnected: Boolean = false,
    val accountEmail: String? = null,
    val displayName: String? = null,
    val backendConfigured: Boolean = BuildConfig.DRIVE_BACKEND_URL.startsWith("https://"),
    val clientIdConfigured: Boolean = BuildConfig.GOOGLE_DRIVE_CLIENT_ID.isNotBlank() &&
        !BuildConfig.GOOGLE_DRIVE_CLIENT_ID.startsWith("YOUR_"),
    val statusMessage: String = "Not connected to Google Drive"
)

data class EventDriveFolders(
    val rootFolderId: String,
    val clientsFolderId: String,
    val clientFolderId: String,
    val eventFolderId: String,
    val originalPhotosFolderId: String,
    val albumSelectedFolderId: String,
    val editingSelectedFolderId: String,
    val finalEditedFolderId: String
)

data class ResumableUploadOutcome(
    val driveFileId: String,
    val bytesUploaded: Long
)

/**
 * Production Google Drive v3 client with:
 * - Strict in-memory OAuth access token handling (never persisted to disk or logged)
 * - Automatic private folder hierarchy creation:
 *     PHOTO SELECT PRO / Clients / <Client Name> / <Event Name> /
 *       {Original Photos, Album Selected, Editing Selected, Final Edited Photos}
 * - Chunked resumable uploads (256 KB aligned) supporting pause, resume, progress, and retry
 * - Zero public sharing permissions (files remain private to photographer's Google Drive)
 */
class GoogleDriveManager {
    companion object {
        const val ROOT_FOLDER_NAME = "PHOTO SELECT PRO"
        const val CLIENTS_FOLDER_NAME = "Clients"
        const val ORIGINAL_PHOTOS_FOLDER = "Original Photos"
        const val ALBUM_SELECTED_FOLDER = "Album Selected"
        const val EDITING_SELECTED_FOLDER = "Editing Selected"
        const val FINAL_EDITED_FOLDER = "Final Edited Photos"
        private const val FOLDER_MIME = "application/vnd.google-apps.folder"
        // Google Drive resumable upload requires chunk sizes to be multiples of 256 KiB (262,144 bytes)
        private const val CHUNK_SIZE_BYTES = 512 * 1024
    }

    // Held strictly in RAM — never saved to DataStore, SharedPreferences, Room, or logs.
    @Volatile
    private var inMemoryAccessToken: String? = null

    private val _connectionState = MutableStateFlow(DriveConnectionState())
    val connectionState: StateFlow<DriveConnectionState> = _connectionState.asStateFlow()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Intentionally omit HTTP body/header logging interceptor so Authorization tokens can never leak to Logcat.
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    private val driveApi: GoogleDriveApi = Retrofit.Builder()
        .baseUrl("https://www.googleapis.com/")
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GoogleDriveApi::class.java)

    fun isAuthorized(): Boolean = !inMemoryAccessToken.isNullOrBlank()

    fun disconnect() {
        inMemoryAccessToken = null
        _connectionState.value = DriveConnectionState(
            isConnected = false,
            statusMessage = "Disconnected from Google Drive"
        )
    }

    /**
     * Verifies a freshly issued OAuth2 access token against Google Drive `about` endpoint.
     */
    suspend fun connectWithAccessToken(rawToken: String): Result<DriveConnectionState> =
        withContext(Dispatchers.IO) {
            val cleaned = rawToken.trim().removePrefix("Bearer ").trim()
            if (cleaned.length < 20) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid Google OAuth access token."))
            }
            try {
                val resp = driveApi.getAccountInfo("Bearer $cleaned")
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Google Drive authorization rejected (HTTP ${resp.code()}).")
                    )
                }
                val user = resp.body()?.user
                inMemoryAccessToken = cleaned
                val connected = DriveConnectionState(
                    isConnected = true,
                    accountEmail = user?.emailAddress ?: "Connected Google Account",
                    displayName = user?.displayName ?: "Photographer",
                    statusMessage = "Connected securely via OAuth 2.0 (Private Drive)"
                )
                _connectionState.value = connected
                Result.success(connected)
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Unable to reach Google Drive: ${e.localizedMessage}"))
            }
        }

    /**
     * Requests a fresh short-lived Drive access token from the photographer's configured secure backend.
     */
    suspend fun connectViaSecureBackend(studioAuthToken: String): Result<DriveConnectionState> =
        withContext(Dispatchers.IO) {
            val backendUrl = BuildConfig.DRIVE_BACKEND_URL.trim()
            if (backendUrl.isBlank() || !backendUrl.startsWith("https://")) {
                return@withContext Result.failure(
                    IllegalStateException("Configure DRIVE_BACKEND_URL (HTTPS) in AI Studio Secrets first.")
                )
            }
            try {
                val normalizedBase = if (backendUrl.endsWith("/")) backendUrl else "$backendUrl/"
                val backendApi = Retrofit.Builder()
                    .baseUrl(normalizedBase)
                    .client(httpClient)
                    .addConverterFactory(MoshiConverterFactory.create(moshi))
                    .build()
                    .create(DriveBackendTokenApi::class.java)
                val response = backendApi.fetchFreshAccessToken("Bearer ${studioAuthToken.trim()}")
                val body = response.body()
                if (!response.isSuccessful || body == null || body.accessToken.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Backend token exchange failed (HTTP ${response.code()}).")
                    )
                }
                connectWithAccessToken(body.accessToken)
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Backend authorization error: ${e.localizedMessage}"))
            }
        }

    /**
     * Ensures the exact required private Google Drive folder hierarchy exists:
     * PHOTO SELECT PRO / Clients / <Client Name> / <Event Name> /
     *   ├── Original Photos
     *   ├── Album Selected
     *   ├── Editing Selected
     *   └── Final Edited Photos
     */
    suspend fun ensureEventFolderHierarchy(
        clientName: String,
        eventName: String
    ): Result<EventDriveFolders> = withContext(Dispatchers.IO) {
        val token = inMemoryAccessToken
            ?: return@withContext Result.failure(IllegalStateException("Google Drive is not connected."))
        val bearer = "Bearer $token"
        try {
            val rootId = findOrCreateFolder(bearer, ROOT_FOLDER_NAME, null)
            val clientsId = findOrCreateFolder(bearer, CLIENTS_FOLDER_NAME, rootId)
            val clientFolderId = findOrCreateFolder(bearer, sanitizeDriveName(clientName), clientsId)
            val eventFolderId = findOrCreateFolder(bearer, sanitizeDriveName(eventName), clientFolderId)

            val originalId = findOrCreateFolder(bearer, ORIGINAL_PHOTOS_FOLDER, eventFolderId)
            val albumId = findOrCreateFolder(bearer, ALBUM_SELECTED_FOLDER, eventFolderId)
            val editingId = findOrCreateFolder(bearer, EDITING_SELECTED_FOLDER, eventFolderId)
            val finalEditedId = findOrCreateFolder(bearer, FINAL_EDITED_FOLDER, eventFolderId)

            Result.success(
                EventDriveFolders(
                    rootFolderId = rootId,
                    clientsFolderId = clientsId,
                    clientFolderId = clientFolderId,
                    eventFolderId = eventFolderId,
                    originalPhotosFolderId = originalId,
                    albumSelectedFolderId = albumId,
                    editingSelectedFolderId = editingId,
                    finalEditedFolderId = finalEditedId
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Uploads a local photo file to a private Google Drive folder using Google Drive's
     * Resumable Upload Protocol (supports pause, resume via Content-Range offset query, and retry).
     */
    suspend fun uploadFileResumable(
        file: File,
        fileName: String,
        mimeType: String,
        parentFolderId: String,
        existingSessionUri: String?,
        onSessionCreated: suspend (String) -> Unit,
        onProgress: suspend (bytesUploaded: Long, totalBytes: Long) -> Unit
    ): Result<ResumableUploadOutcome> = withContext(Dispatchers.IO) {
        val token = inMemoryAccessToken
            ?: return@withContext Result.failure(IllegalStateException("Connect Google Drive to upload."))
        if (!file.exists() || file.length() <= 0L) {
            return@withContext Result.failure(IllegalStateException("Photo file missing on device."))
        }
        val totalBytes = file.length()
        val bearer = "Bearer $token"

        try {
            var sessionUri = existingSessionUri
            var offset = 0L

            if (!sessionUri.isNullOrBlank()) {
                val probed = queryResumeOffset(sessionUri, totalBytes)
                if (probed >= 0L) {
                    offset = probed
                } else {
                    sessionUri = null
                }
            }

            if (sessionUri.isNullOrBlank()) {
                sessionUri = initiateResumableSession(
                    bearer = bearer,
                    fileName = fileName,
                    mimeType = mimeType,
                    parentFolderId = parentFolderId,
                    totalBytes = totalBytes
                )
                onSessionCreated(sessionUri)
            }

            RandomAccessFile(file, "r").use { raf ->
                val buffer = ByteArray(CHUNK_SIZE_BYTES)
                while (offset < totalBytes) {
                    currentCoroutineContext().ensureActive()
                    raf.seek(offset)
                    val remaining = totalBytes - offset
                    val toRead = minOf(CHUNK_SIZE_BYTES.toLong(), remaining).toInt()
                    val read = raf.read(buffer, 0, toRead)
                    if (read <= 0) break

                    val chunkEnd = offset + read - 1
                    val chunkBody = buffer.copyOf(read).toRequestBody(mimeType.toMediaType())
                    val putRequest = Request.Builder()
                        .url(sessionUri)
                        .put(chunkBody)
                        .header("Content-Range", "bytes $offset-$chunkEnd/$totalBytes")
                        .build()

                    httpClient.newCall(putRequest).execute().use { response ->
                        when (response.code) {
                            308 -> {
                                // Resume Incomplete — advance offset from Range header
                                val range = response.header("Range")
                                offset = parseNextOffsetFromRange(range) ?: (chunkEnd + 1)
                                onProgress(offset, totalBytes)
                            }
                            200, 201 -> {
                                val respText = response.body?.string().orEmpty()
                                val fileId = try {
                                    JSONObject(respText).optString("id", "")
                                } catch (_: Exception) {
                                    ""
                                }
                                onProgress(totalBytes, totalBytes)
                                return@withContext Result.success(
                                    ResumableUploadOutcome(
                                        driveFileId = fileId.ifBlank { "drive_${System.currentTimeMillis()}" },
                                        bytesUploaded = totalBytes
                                    )
                                )
                            }
                            else -> {
                                return@withContext Result.failure(
                                    IllegalStateException("Drive upload interrupted (HTTP ${response.code}). Tap Retry to resume.")
                                )
                            }
                        }
                    }
                }
            }
            Result.failure(IllegalStateException("Upload finished unexpectedly without file confirmation."))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun findOrCreateFolder(
        bearer: String,
        folderName: String,
        parentId: String?
    ): String {
        val escapedName = folderName.replace("'", "\\'")
        val query = buildString {
            append("mimeType = '$FOLDER_MIME' and name = '$escapedName' and trashed = false")
            if (parentId != null) {
                append(" and '$parentId' in parents")
            }
        }
        val listResp = driveApi.listFiles(bearerToken = bearer, query = query)
        if (!listResp.isSuccessful) {
            throw IllegalStateException("Google Drive folder lookup failed (HTTP ${listResp.code()}).")
        }
        val existing = listResp.body()?.files?.firstOrNull()?.id
        if (!existing.isNullOrBlank()) return existing

        val createResp = driveApi.createFolder(
            bearerToken = bearer,
            metadata = DriveFileMetadata(
                name = folderName,
                mimeType = FOLDER_MIME,
                parents = parentId?.let { listOf(it) }
            )
        )
        val createdId = createResp.body()?.id
        if (!createResp.isSuccessful || createdId.isNullOrBlank()) {
            throw IllegalStateException("Failed to create Google Drive folder '$folderName' (HTTP ${createResp.code()}).")
        }
        return createdId
    }

    private fun initiateResumableSession(
        bearer: String,
        fileName: String,
        mimeType: String,
        parentFolderId: String,
        totalBytes: Long
    ): String {
        val metaJson = JSONObject().apply {
            put("name", fileName)
            put("parents", JSONArray(listOf(parentFolderId)))
        }.toString()

        val request = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,name")
            .post(metaJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .header("Authorization", bearer)
            .header("X-Upload-Content-Type", mimeType)
            .header("X-Upload-Content-Length", totalBytes.toString())
            .build()

        httpClient.newCall(request).execute().use { response ->
            val location = response.header("Location")
            if (!response.isSuccessful || location.isNullOrBlank()) {
                throw IllegalStateException("Could not start Google Drive resumable upload (HTTP ${response.code}).")
            }
            return location
        }
    }

    private fun queryResumeOffset(sessionUri: String, totalBytes: Long): Long {
        return try {
            val probe = Request.Builder()
                .url(sessionUri)
                .put(ByteArray(0).toRequestBody(null))
                .header("Content-Range", "bytes */$totalBytes")
                .build()
            httpClient.newCall(probe).execute().use { resp ->
                if (resp.code == 308) {
                    parseNextOffsetFromRange(resp.header("Range")) ?: 0L
                } else {
                    -1L
                }
            }
        } catch (_: Exception) {
            -1L
        }
    }

    private fun parseNextOffsetFromRange(rangeHeader: String?): Long? {
        if (rangeHeader.isNullOrBlank()) return null
        val endStr = rangeHeader.substringAfter("-", "").trim()
        val end = endStr.toLongOrNull() ?: return null
        return end + 1
    }

    private fun sanitizeDriveName(name: String): String =
        name.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_").ifBlank { "Untitled" }.take(80)
}
