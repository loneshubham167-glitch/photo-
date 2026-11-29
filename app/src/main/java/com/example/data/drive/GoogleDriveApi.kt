package com.example.data.drive

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class DriveFileMetadata(
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "mimeType") val mimeType: String? = null,
    @Json(name = "parents") val parents: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class DriveFileListResponse(
    @Json(name = "files") val files: List<DriveFileMetadata> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DriveAboutUser(
    @Json(name = "displayName") val displayName: String? = null,
    @Json(name = "emailAddress") val emailAddress: String? = null
)

@JsonClass(generateAdapter = true)
data class DriveAboutResponse(
    @Json(name = "user") val user: DriveAboutUser? = null
)

@JsonClass(generateAdapter = true)
data class BackendTokenResponse(
    @Json(name = "accessToken") val accessToken: String,
    @Json(name = "accountEmail") val accountEmail: String? = null,
    @Json(name = "expiresInSeconds") val expiresInSeconds: Long? = 3600L
)

/**
 * Official Google Drive API v3 REST interface for private folder management and account verification.
 * All files remain strictly private (no public permissions endpoint is ever invoked).
 */
interface GoogleDriveApi {
    @GET("drive/v3/about?fields=user(displayName,emailAddress)")
    suspend fun getAccountInfo(
        @Header("Authorization") bearerToken: String
    ): Response<DriveAboutResponse>

    @GET("drive/v3/files")
    suspend fun listFiles(
        @Header("Authorization") bearerToken: String,
        @Query("q") query: String,
        @Query("fields") fields: String = "files(id,name,mimeType,parents)",
        @Query("spaces") spaces: String = "drive",
        @Query("pageSize") pageSize: Int = 20
    ): Response<DriveFileListResponse>

    @POST("drive/v3/files?fields=id,name,mimeType,parents")
    suspend fun createFolder(
        @Header("Authorization") bearerToken: String,
        @Body metadata: DriveFileMetadata
    ): Response<DriveFileMetadata>
}

/**
 * Optional photographer backend endpoint (configured via DRIVE_BACKEND_URL in Secrets)
 * that securely exchanges/refreshes Google Drive OAuth tokens server-side so client secrets
 * never enter the Android APK.
 */
interface DriveBackendTokenApi {
    @POST("oauth/drive/token")
    suspend fun fetchFreshAccessToken(
        @Header("Authorization") studioSessionHeader: String
    ): Response<BackendTokenResponse>
}
