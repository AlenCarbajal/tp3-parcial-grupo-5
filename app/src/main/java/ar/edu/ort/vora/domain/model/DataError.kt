package ar.edu.ort.vora.domain.model

// Motivos por los que puede fallar un pedido al servidor, sin nombres de librerías:
// el Repository traduce las excepciones a uno de estos y la pantalla elige el texto.
sealed interface DataError {
    data object Connection : DataError
    data class Server(val code: Int) : DataError
    data object InvalidResponse : DataError
    data object NotFound : DataError
    data object Unexpected : DataError
}
