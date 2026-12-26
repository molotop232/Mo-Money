package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Unwraps ContextWrapper chains to safely resolve the hosting Activity for Credential Manager UI.
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult
    data object Cancelled : AuthResult
    data object NoAuthorizedAccount : AuthResult
    data class Failure(val message: String) : AuthResult
}

object GoogleAuthHelper {

    suspend fun attemptAutoSignIn(context: Context): AuthResult {
        val current = Firebase.auth.currentUser
        if (current != null) return AuthResult.Success(current)

        val activity = context.findActivity() ?: return AuthResult.NoAuthorizedAccount
        val credentialManager = CredentialManager.create(context)
        val webClientId = context.getString(R.string.default_web_client_id)

        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = credentialManager.getCredential(activity, request)
            signInWithCredentialResponse(response.credential)
        } catch (_: NoCredentialException) {
            AuthResult.NoAuthorizedAccount
        } catch (_: GetCredentialCancellationException) {
            Log.w("Auth", "Auto sign-in dismissed by user")
            AuthResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.w("Auth", "Auto sign-in unavailable: ${e.message}")
            AuthResult.NoAuthorizedAccount
        } catch (e: Exception) {
            Log.e("Auth", "Auto sign-in unexpected error", e)
            AuthResult.NoAuthorizedAccount
        }
    }

    suspend fun signInInteractive(context: Context): AuthResult {
        val activity = context.findActivity()
            ?: return AuthResult.Failure("No se pudo abrir la ventana de Google en esta pantalla.")
        val credentialManager = CredentialManager.create(context)
        val webClientId = context.getString(R.string.default_web_client_id)

        return try {
            val option = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val response = credentialManager.getCredential(activity, request)
            signInWithCredentialResponse(response.credential)
        } catch (_: GetCredentialCancellationException) {
            Log.w("Auth", "Google sign-in cancelled by user")
            AuthResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Credential Manager error", e)
            AuthResult.Failure("No se pudo conectar con Google. Verifica tu cuenta y conexión.")
        } catch (e: Exception) {
            Log.e("Auth", "Sign-in error", e)
            AuthResult.Failure(e.localizedMessage ?: "Error al iniciar sesión con Google.")
        }
    }

    private suspend fun signInWithCredentialResponse(credential: androidx.credentials.Credential): AuthResult {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
            val user = authResult.user
                ?: return AuthResult.Failure("No se recibió la cuenta de Firebase.")
            return AuthResult.Success(user)
        }
        return AuthResult.Failure("Credencial de Google no compatible.")
    }

    suspend fun signOut(context: Context, onBeforeSignOut: () -> Unit) {
        onBeforeSignOut()
        withContext(NonCancellable) {
            runCatching { Firebase.auth.signOut() }
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }
}
