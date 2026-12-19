package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = false)
data class GitHubReleaseDto(
    @Json(name = "tag_name") val tagName: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "html_url") val htmlUrl: String? = null
)

@JsonClass(generateAdapter = false)
data class GitHubWorkflowRunDto(
    @Json(name = "status") val status: String? = null,
    @Json(name = "conclusion") val conclusion: String? = null,
    @Json(name = "head_branch") val headBranch: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    @Json(name = "html_url") val htmlUrl: String? = null
)

@JsonClass(generateAdapter = false)
data class GitHubActionsRunsResponseDto(
    @Json(name = "workflow_runs") val workflowRuns: List<GitHubWorkflowRunDto>? = null
)

interface GitHubApiService {
    @Headers(
        "Accept: application/vnd.github+json",
        "User-Agent: WineDock-Android-Manager/1.0"
    )
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): GitHubReleaseDto

    @Headers(
        "Accept: application/vnd.github+json",
        "User-Agent: WineDock-Android-Manager/1.0"
    )
    @GET("repos/{owner}/{repo}/actions/runs?per_page=1")
    suspend fun getLatestWorkflowRun(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): GitHubActionsRunsResponseDto

    companion object {
        fun create(): GitHubApiService {
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()

            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl("https://api.github.com/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(GitHubApiService::class.java)
        }
    }
}
