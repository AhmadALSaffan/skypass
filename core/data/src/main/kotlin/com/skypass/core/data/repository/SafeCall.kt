package com.skypass.core.data.repository

import android.util.Log
import com.skypass.core.model.AppError
import com.skypass.core.model.Outcome
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.CancellationException
import java.io.IOException

/**
 * Runs a Supabase call and turns exceptions into [AppError]s the UI can explain.
 *
 * The app opens on the session saved on the phone without waiting for Supabase to refresh it, so
 * every call first waits for Auth to finish loading: the request then carries a fresh token.
 */
internal suspend fun <T> SupabaseClient.safeCall(block: suspend () -> T): Outcome<T, AppError> = try {
    awaitFreshSession()
    Outcome.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpRequestException) {
    Outcome.Failure(AppError.Network)
} catch (e: IOException) {
    Outcome.Failure(AppError.Network)
} catch (e: RestException) {
    Log.w("Skypass", "Supabase refused: ${e.error}", e)
    Outcome.Failure(if (e.statusCode == 401) AppError.Unauthorized else AppError.Unknown(e.error))
} catch (e: Exception) {
    Log.w("Skypass", "Request failed", e)
    Outcome.Failure(AppError.Unknown(e.message))
}

/**
 * Waits for Auth to load the saved session. When that session has expired and can't be refreshed
 * (offline), it fails like any lost connection: the request would otherwise go out without the
 * traveller's token and come back as an empty list.
 */
internal suspend fun SupabaseClient.awaitFreshSession() {
    auth.awaitInitialization()
    if (auth.sessionStatus.value is SessionStatus.RefreshFailure) throw IOException("The session couldn't be refreshed")
}

/** The signed-in user's id. Still known while offline with an expired token: they haven't signed out. */
internal suspend fun SupabaseClient.signedInUserId(): String? {
    auth.awaitInitialization()
    return auth.currentUserOrNull()?.id ?: auth.sessionManager.loadSessionOrNull()?.user?.id
}
