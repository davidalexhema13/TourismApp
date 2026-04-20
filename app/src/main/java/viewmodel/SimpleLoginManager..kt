package viewmodel



import android.content.Context
import com.google.firebase.auth.FirebaseAuth

class SimpleLoginManager(private val context: Context) {
    private val auth = FirebaseAuth.getInstance()
    private val prefs = context.getSharedPreferences("login_prefs", Context.MODE_PRIVATE)

    private val MAX_ATTEMPTS = 5
    private val BLOCK_TIME_MS = 5 * 60 * 1000L // 5 minutos

    /**
     * Intenta hacer login. onSuccess si entró, onFailure con mensaje si falla o está bloqueado.
     */
    fun login(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val now = System.currentTimeMillis()
        val attempts = prefs.getInt("attempts", 0)
        val blockedUntil = prefs.getLong("blockedUntil", 0L)

        // Si está bloqueado aún
        if (blockedUntil > now) {
            val remainingMs = blockedUntil - now
            val seconds = (remainingMs / 1000)
            val minutes = seconds / 60
            val sec = seconds % 60
            onFailure("Demasiados intentos. Intenta en ${minutes}m ${sec}s")
            return
        }

        // Intento de Firebase Auth
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    // Reseteamos contador en caso de éxito
                    prefs.edit().putInt("attempts", 0).putLong("blockedUntil", 0L).apply()
                    onSuccess()
                } else {
                    // Falló: registramos intento localmente
                    val newAttempts = attempts + 1
                    val editor = prefs.edit()
                    if (newAttempts >= MAX_ATTEMPTS) {
                        // Bloquear por BLOCK_TIME_MS y resetear contador
                        editor.putInt("attempts", 0)
                        editor.putLong("blockedUntil", now + BLOCK_TIME_MS)
                        editor.apply()
                        onFailure("Has superado los intentos. Intenta de nuevo dentro de 5 minutos.")
                    } else {
                        editor.putInt("attempts", newAttempts).apply()
                        onFailure("Error de login. Intento $newAttempts de $MAX_ATTEMPTS")
                    }
                }
            }
            .addOnFailureListener { e ->
                onFailure(e.localizedMessage ?: "Error desconocido")
            }
    }

    /** Para debug: limpiar contador (dev only). */
    fun resetAttempts() {
        prefs.edit().putInt("attempts", 0).putLong("blockedUntil", 0L).apply()
    }

    /** Opcional: devuelve segundos restantes de bloqueo (0 si no hay bloqueo). */
    fun getRemainingBlockSeconds(): Long {
        val now = System.currentTimeMillis()
        val blockedUntil = prefs.getLong("blockedUntil", 0L)
        return if (blockedUntil > now) (blockedUntil - now) / 1000 else 0L
    }
}
