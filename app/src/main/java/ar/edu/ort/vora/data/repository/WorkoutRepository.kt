package ar.edu.ort.vora.data.repository

import ar.edu.ort.vora.data.local.dao.WorkoutDao
import ar.edu.ort.vora.data.local.mapper.toDomain
import ar.edu.ort.vora.data.local.mapper.toEntity
import ar.edu.ort.vora.data.mapper.toDomain
import ar.edu.ort.vora.data.remote.ApiService
import ar.edu.ort.vora.domain.model.DataError
import ar.edu.ort.vora.domain.model.Workout
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.EOFException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException

sealed interface RefreshResult {
    data object Updated : RefreshResult
    data object Empty : RefreshResult
    data class Failed(val error: DataError) : RefreshResult
}

sealed interface DetailResult {
    data class Fresh(val workout: Workout) : DetailResult
    // Copia de Room: el pedido falló por `error`, pero el detalle ya se había descargado.
    data class Cached(val workout: Workout, val error: DataError) : DetailResult
    data class Failed(val error: DataError) : DetailResult
}

@Singleton
class WorkoutRepository @Inject constructor(
    private val apiService: ApiService,
    private val workoutDao: WorkoutDao
) {

    fun observeWorkouts(): Flow<List<Workout>> =
        workoutDao.observeWorkouts().map { entities ->
            entities.map { entity -> entity.toDomain() }
        }

    // Room solo se escribe con una respuesta válida y con datos.
    suspend fun refreshWorkouts(): RefreshResult = try {
        val workouts = apiService.getWorkouts().data.map { dto ->
            dto.toDomain().toEntity()
        }

        if (workouts.isEmpty()) {
            // Una lista vacía no llega al DAO: sincronizar contra "nada" borraría toda la caché.
            RefreshResult.Empty
        } else {
            workoutDao.syncWorkoutSummaries(workouts)
            RefreshResult.Updated
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        RefreshResult.Failed(exception.toDataError())
    }

    suspend fun getWorkoutDetail(workoutId: String): DetailResult = try {
        val workout = apiService.getWorkoutById(workoutId).data.toDomain()

        workoutDao.saveWorkoutDetail(
            workout = workout.toEntity(),
            exercises = workout.exercises.map { exercise ->
                exercise.toEntity()
            }
        )

        DetailResult.Fresh(workout)
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        val error = exception.toDataError()

        if (error == DataError.Server(404) && !exception.isMissingRoute()) {
            // El servidor contestó que no existe: no es un problema de red, no se usa la copia.
            DetailResult.Failed(DataError.NotFound)
        } else {
            // Solo sirve como respaldo si tiene ejercicios: un workout
            // cacheado solo con el resumen del listado no alcanza.
            val cached = getCachedWorkout(workoutId)?.takeIf { it.exercises.isNotEmpty() }
            if (cached != null) DetailResult.Cached(cached, error) else DetailResult.Failed(error)
        }
    }

    private suspend fun getCachedWorkout(workoutId: String): Workout? {
        val workoutEntity = workoutDao.getWorkoutById(workoutId)
            ?: return null

        val exercises = workoutDao
            .getExercisesByWorkoutId(workoutId)
            .map { entity -> entity.toDomain() }

        return workoutEntity.toDomain(exercises)
    }

    // 404 con código genérico "NOT_FOUND": el servidor no tiene la ruta (por ejemplo, si publica otra API).
    // No dice nada sobre este entrenamiento, así que se trata como error de servidor y vale la copia.
    private fun Throwable.isMissingRoute(): Boolean =
        this is HttpException &&
            runCatching { response()?.errorBody()?.string() }.getOrNull()?.contains("\"NOT_FOUND\"") == true

    private fun Throwable.toDataError(): DataError = when (this) {
        is HttpException -> DataError.Server(code())
        // Antes que IOException: los dos últimos son subtipos de IOException, pero indican
        // que llegó una respuesta con JSON roto o incompleto, no un problema de red.
        // NullPointerException: Gson no valida campos faltantes y el fallo aparece al convertir el DTO.
        is JsonParseException, is NullPointerException, is MalformedJsonException, is EOFException ->
            DataError.InvalidResponse
        is IOException -> DataError.Connection
        else -> DataError.Unexpected
    }
}
