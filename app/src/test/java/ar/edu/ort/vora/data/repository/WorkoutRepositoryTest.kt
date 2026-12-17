package ar.edu.ort.vora.data.repository

import ar.edu.ort.vora.data.local.dao.WorkoutDao
import ar.edu.ort.vora.data.local.entity.ExerciseEntity
import ar.edu.ort.vora.data.local.entity.WorkoutEntity
import ar.edu.ort.vora.data.remote.ApiService
import ar.edu.ort.vora.data.remote.dto.ExerciseDto
import ar.edu.ort.vora.data.remote.dto.WorkoutDetailDto
import ar.edu.ort.vora.data.remote.dto.WorkoutDetailResponseDto
import ar.edu.ort.vora.data.remote.dto.WorkoutDto
import ar.edu.ort.vora.data.remote.dto.WorkoutResponseDto
import ar.edu.ort.vora.domain.model.DataError
import com.google.gson.Gson
import com.google.gson.stream.MalformedJsonException
import java.io.StringReader
import java.net.ConnectException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

// Un caso por escenario del servidor. Cada uno mira el resultado y cómo quedó la base.
class WorkoutRepositoryTest {

    private val api = FakeApi()
    private val dao = FakeDao()
    private val repository = WorkoutRepository(api, dao)

    private val summary = WorkoutDto("w01", "Upper Body", "intermediate", 42, 1)
    private val detail = WorkoutDetailDto(
        "w01", "Upper Body", "intermediate", 42, 1, "Fuerza",
        listOf(ExerciseDto("e01", "Bench Press", "Chest", 3, 10, 60, "Bajar", "Codos"))
    )

    private fun http(code: Int, body: String = "") = HttpException(Response.error<Any>(code, body.toResponseBody()))

    // Lee el JSON igual que el conversor de Retrofit (lector estricto), no con Gson.fromJson que es permisivo.
    private fun parseList(json: String): WorkoutResponseDto =
        Gson().run { getAdapter(WorkoutResponseDto::class.java).read(newJsonReader(StringReader(json))) }

    // Deja en la base el catálogo y el detalle de w01, como después de usar la app con conexión.
    private fun downloadEverything() = runBlocking {
        api.list = { WorkoutResponseDto(listOf(summary)) }
        api.detail = { WorkoutDetailResponseDto(detail) }
        assertEquals(RefreshResult.Updated, repository.refreshWorkouts())
        assertTrue(repository.getWorkoutDetail("w01") is DetailResult.Fresh)
    }

    @Test
    fun `respuesta normal guarda el catalogo y el detalle`() {
        downloadEverything()
        assertEquals(listOf("w01"), dao.workouts.keys.toList())
        assertEquals("Fuerza", dao.workouts["w01"]?.description)
        assertEquals(1, dao.exercises.size)
    }

    @Test
    fun `respuesta vacia no borra la cache`() = runBlocking {
        downloadEverything()
        api.list = { WorkoutResponseDto(emptyList()) }

        assertEquals(RefreshResult.Empty, repository.refreshWorkouts())
        assertEquals(1, dao.workouts.size)
        assertEquals(1, dao.exercises.size)
    }

    @Test
    fun `503 en el catalogo es error de servidor y no toca la base`() = runBlocking {
        downloadEverything()
        api.list = { throw http(503) }

        assertEquals(RefreshResult.Failed(DataError.Server(503)), repository.refreshWorkouts())
        assertEquals(1, dao.workouts.size)
    }

    @Test
    fun `json invalido es respuesta invalida`() = runBlocking {
        api.list = { throw MalformedJsonException("roto") }
        assertEquals(RefreshResult.Failed(DataError.InvalidResponse), repository.refreshWorkouts())
        // Lo que manda el servidor del profesor en el escenario malformed.
        api.list = { parseList("""{"data": INVALID_JSON""") }
        assertEquals(RefreshResult.Failed(DataError.InvalidResponse), repository.refreshWorkouts())

        // Gson deja en null los campos que faltan; el fallo aparece al convertir y no se guarda nada.
        api.list = { Gson().fromJson("""{"data":[{"id":"w09"}]}""", WorkoutResponseDto::class.java) }
        assertEquals(RefreshResult.Failed(DataError.InvalidResponse), repository.refreshWorkouts())
        api.list = { Gson().fromJson("{}", WorkoutResponseDto::class.java) }
        assertEquals(RefreshResult.Failed(DataError.InvalidResponse), repository.refreshWorkouts())
        assertTrue(dao.workouts.isEmpty())
    }

    @Test
    fun `sin conexion el detalle descargado sale de la cache con el motivo`() = runBlocking {
        downloadEverything()
        api.detail = { throw ConnectException() }

        val result = repository.getWorkoutDetail("w01") as DetailResult.Cached
        assertEquals(DataError.Connection, result.error)
        assertEquals(listOf("Bench Press"), result.workout.exercises.map { it.name })
    }

    @Test
    fun `sin conexion un detalle nunca descargado falla aunque este en el listado`() = runBlocking {
        api.list = { WorkoutResponseDto(listOf(summary)) }
        repository.refreshWorkouts()
        api.detail = { throw ConnectException() }

        assertEquals(DetailResult.Failed(DataError.Connection), repository.getWorkoutDetail("w01"))
    }

    @Test
    fun `503 y json invalido en el detalle tambien usan la cache`() = runBlocking {
        downloadEverything()

        api.detail = { throw http(503) }
        assertEquals(DataError.Server(503), (repository.getWorkoutDetail("w01") as DetailResult.Cached).error)
        api.detail = { throw MalformedJsonException("roto") }
        assertEquals(DataError.InvalidResponse, (repository.getWorkoutDetail("w01") as DetailResult.Cached).error)
    }

    @Test
    fun `404 es no encontrado, no usa la cache ni la borra`() = runBlocking {
        downloadEverything()
        api.detail = { throw http(404, """{"error": {"code": "WORKOUT_NOT_FOUND", "message": "No existe."}}""") }

        assertEquals(DetailResult.Failed(DataError.NotFound), repository.getWorkoutDetail("w01"))
        assertEquals(1, dao.exercises.size)
    }

    @Test
    fun `404 de ruta inexistente es error de servidor y usa la cache`() = runBlocking {
        downloadEverything()
        api.detail = { throw http(404, """{"error": {"code": "NOT_FOUND", "message": "La ruta no existe."}}""") }

        assertEquals(DataError.Server(404), (repository.getWorkoutDetail("w01") as DetailResult.Cached).error)
    }

    @Test
    fun `al volver la conexion el reintento trae datos nuevos`() = runBlocking {
        downloadEverything()
        api.detail = { throw ConnectException() }
        assertTrue(repository.getWorkoutDetail("w01") is DetailResult.Cached)

        api.detail = { WorkoutDetailResponseDto(detail.copy(description = "Nueva")) }
        assertTrue(repository.getWorkoutDetail("w01") is DetailResult.Fresh)
        assertEquals("Nueva", dao.workouts["w01"]?.description)
    }
}

private class FakeApi : ApiService {
    var list: () -> WorkoutResponseDto = { error("sin configurar") }
    var detail: () -> WorkoutDetailResponseDto = { error("sin configurar") }
    override suspend fun getWorkouts() = list()
    override suspend fun getWorkoutById(workoutId: String) = detail()
}

// Base en memoria con el mismo comportamiento que las consultas del DAO real, incluido el borrado en cascada.
private class FakeDao : WorkoutDao {
    val workouts = linkedMapOf<String, WorkoutEntity>()
    val exercises = linkedMapOf<String, ExerciseEntity>()

    override fun observeWorkouts(): Flow<List<WorkoutEntity>> = flowOf(workouts.values.toList())
    override suspend fun getWorkoutById(workoutId: String) = workouts[workoutId]
    override suspend fun getExercisesByWorkoutId(workoutId: String) = exercises.values.filter { it.workoutId == workoutId }
    override suspend fun insertWorkoutIfAbsent(workout: WorkoutEntity): Long =
        if (workout.id in workouts) -1L else 1L.also { workouts[workout.id] = workout }
    override suspend fun updateWorkout(workout: WorkoutEntity) { workouts[workout.id] = workout }
    override suspend fun updateWorkoutSummary(id: String, name: String, level: String, durationMinutes: Int, exerciseCount: Int) {
        workouts[id] = workouts.getValue(id).copy(name = name, level = level, durationMinutes = durationMinutes, exerciseCount = exerciseCount)
    }
    override suspend fun deleteWorkoutsNotIn(keepIds: List<String>) {
        workouts.keys.retainAll(keepIds.toSet())
        exercises.values.removeAll { it.workoutId !in workouts }
    }
    override suspend fun insertExercises(exercises: List<ExerciseEntity>) { exercises.forEach { this.exercises[it.id] = it } }
    override suspend fun deleteExercisesByWorkoutId(workoutId: String) { exercises.values.removeAll { it.workoutId == workoutId } }
}
