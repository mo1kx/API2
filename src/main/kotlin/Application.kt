import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.request.*
import io.ktor.server.routing.*
import io.ktor.http.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Item(val id: Int, val name: String)

fun main() {
    val items = mutableListOf(
        Item(1, "Apple"),
        Item(2, "Banana"),
        Item(3, "Orange")
    )

    embeddedServer(Netty, port = 8080) {
        install(ContentNegotiation) {
            json(Json {
                prettyPrint = true
                isLenient = true
            })
        }

        routing {
            // Главная страница
            get("/") {
                call.respondText(
                    "<h1>Добро пожаловать на Ktor сервер!</h1>" +
                            "<p>Используйте <a href='/items'>/items</a> для работы с JSON</p>",
                    ContentType.Text.Html
                )
            }

            // GET /items - все элементы или фильтр по query ?name=
            get("/items") {
                val nameFilter = call.request.queryParameters["name"]
                val result = if (!nameFilter.isNullOrBlank()) {
                    items.filter { it.name.contains(nameFilter, ignoreCase = true) }
                } else {
                    items
                }
                call.respond(HttpStatusCode.OK, result)
            }

            // GET /items/{id} - получить элемент по id
            get("/items/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid id"))
                    return@get
                }

                val item = items.find { it.id == id }
                if (item == null) {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Item not found"))
                } else {
                    call.respond(HttpStatusCode.OK, item)
                }
            }

            // POST /items - добавить новый элемент
            post("/items") {
                val newItem = try {
                    call.receive<Item>()
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid request body"))
                    return@post
                }

                if (items.any { it.id == newItem.id }) {
                    call.respond(HttpStatusCode.Conflict, mapOf("error" to "Item with this ID already exists"))
                } else {
                    items.add(newItem)
                    call.respond(HttpStatusCode.Created, newItem)
                }
            }

            // DELETE /items/{id} - удалить элемент по id
            delete("/items/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid id"))
                    return@delete
                }

                val removed = items.removeIf { it.id == id }
                if (removed) {
                    call.respond(HttpStatusCode.OK, mapOf("message" to "Item deleted"))
                } else {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Item not found"))
                }
            }
        }
    }.start(wait = true)
}
