package com.tyretrack.app.utils

import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

enum class ErrorCategory {
    NETWORK,
    SESSION_EXPIRED,
    AUTHENTICATION,
    VALIDATION,
    DATABASE,
    CONFIGURATION,
    UNKNOWN
}

data class AppError(
    val category: ErrorCategory,
    val message: String
)

object ErrorHandler {

    fun classify(throwable: Throwable): AppError {
        if (throwable is UnknownHostException ||
            throwable is ConnectException ||
            throwable is SocketTimeoutException
        ) {
            return AppError(
                category = ErrorCategory.NETWORK,
                message = "Check your internet connection and try again."
            )
        }

        val raw = throwable.message.orEmpty()
        val lower = raw.lowercase()

        return when {
            "not configured" in lower -> AppError(
                category = ErrorCategory.CONFIGURATION,
                message = "Supabase is not configured. Add your URL and publishable key."
            )

            "jwt expired" in lower ||
                "session expired" in lower ||
                "token has expired" in lower ||
                "refresh_token" in lower ||
                "sign in with your supabase account" in lower ||
                "not authenticated" in lower -> AppError(
                category = ErrorCategory.SESSION_EXPIRED,
                message = "Your session has expired. Please sign in again."
            )

            "invalid login credentials" in lower || "invalid credentials" in lower -> AppError(
                category = ErrorCategory.AUTHENTICATION,
                message = "Email or password is incorrect."
            )

            "email not confirmed" in lower || "confirm your email" in lower -> AppError(
                category = ErrorCategory.AUTHENTICATION,
                message = "Confirm your email address before signing in."
            )

            "rate limit" in lower || "too many requests" in lower -> AppError(
                category = ErrorCategory.AUTHENTICATION,
                message = "Too many attempts. Please wait a moment and try again."
            )

            "network" in lower ||
                "connection" in lower ||
                "timeout" in lower ||
                "unreachable" in lower -> AppError(
                category = ErrorCategory.NETWORK,
                message = "Check your internet connection and try again."
            )

            throwable is IllegalArgumentException ||
                "violates check constraint" in lower ||
                "invalid input" in lower -> AppError(
                category = ErrorCategory.VALIDATION,
                message = "Please check your entered values and try again."
            )

            "duplicate key" in lower || "unique constraint" in lower -> AppError(
                category = ErrorCategory.DATABASE,
                message = "A matching record already exists."
            )

            "violates foreign key" in lower -> AppError(
                category = ErrorCategory.DATABASE,
                message = "This record is linked to another item that could not be found."
            )

            "row-level security" in lower || "permission denied" in lower -> AppError(
                category = ErrorCategory.DATABASE,
                message = "You do not have permission to access or modify this record."
            )

            "postgrest" in lower || "database" in lower || "sql" in lower -> AppError(
                category = ErrorCategory.DATABASE,
                message = "A database error occurred. Please try again."
            )

            else -> AppError(
                category = ErrorCategory.UNKNOWN,
                message = raw.ifBlank { "Something went wrong. Please try again." }
            )
        }
    }

    fun toUserMessage(throwable: Throwable): String = classify(throwable).message
}
