package pl.slaszu.module

import io.ktor.http.*
import io.ktor.openapi.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.plugins.swagger.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
import org.koin.ktor.ext.inject
import pl.slaszu.database.api.StockPricePersister
import pl.slaszu.database.api.StockPriceRepository
import pl.slaszu.database.api.StockRepository
import pl.slaszu.getIntQueryParam
import pl.slaszu.getLocalDatePathParam
import pl.slaszu.service.ImportService

fun Application.configureRouting() {

    val stockRepository by inject<StockRepository>()
    val stockPriceRepository by inject<StockPriceRepository>()
    val importService by inject<ImportService>()
    val stockPricePersister by inject<StockPricePersister>()

    routing {
        get("/") {
            call.respondText(
                text = "Go to <a href=\"/swagger\">Swagger</a>",
                contentType = ContentType.Text.Html
            )
        }
        authenticate("auth-basic") {
            swaggerUI("swagger") {
                info = OpenApiInfo("GPW Api", "1.0")
                source = OpenApiDocSource.File("openapi/documentation.yaml")
            }

            get("/stocks") {
                call.respond(stockRepository.getAll())
            }
            get("/stocks/prices/{code}") {

                val qty = call.getIntQueryParam("qty", 90)
                val code = call.parameters["code"] ?: throw IllegalArgumentException("Invalid Code")
                call.respond(stockPriceRepository.getLatest(code, qty))
            }
            get("/stocks/prices/{code}/from/{dateFrom}") {

                val qty = call.getIntQueryParam("qty", 90)
                val code = call.parameters["code"] ?: throw IllegalArgumentException("Invalid Code")
                val dateFrom = call.getLocalDatePathParam("dateFrom")
                call.respond(stockPriceRepository.getFromDate(code, dateFrom, qty))
            }
            get("/stocks/prices/{code}/to/{dateTo}") {

                val qty = call.getIntQueryParam("qty", 90)
                val code = call.parameters["code"] ?: throw IllegalArgumentException("Invalid Code")
                val dateTo = call.getLocalDatePathParam("dateTo")
                call.respond(stockPriceRepository.getToDate(code, dateTo, qty))
            }
            get("/import/for/{dateFor}") {

                val dateFor = call.getLocalDatePathParam("dateFor")
                importService.importData(dateFor)
                call.respondText("Import for $dateFor completed")

            }
            get("/import/from/{dateFrom}/to/{dateTo}") {

                val dateFrom = call.getLocalDatePathParam("dateFrom")
                val dateTo = call.getLocalDatePathParam("dateTo")
                importService.importData(dateFrom, dateTo)
                call.respondText("Import from $dateFrom to $dateTo completed")
            }
            get("/update-stock-code/{oldStockCode}/to/{newStockCode}") {

                val oldStockCode =
                    call.parameters["oldStockCode"] ?: throw IllegalArgumentException("Invalid oldStockCode")
                val newStockCode =
                    call.parameters["newStockCode"] ?: throw IllegalArgumentException("Invalid newStockCode")
                try {
                    stockPricePersister.updateStockCode(oldStockCode, newStockCode)
                    call.respondText("Updated stock code from $oldStockCode to $newStockCode completed")
                } catch (e: IllegalArgumentException) {
                    call.respondText("Error: ${e.message}")
                }
            }
        }
    }
}