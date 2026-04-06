package com.smartbalance.clientdata.controller

import com.smartbalance.clientdata.exception.ErrorResponse
import com.smartbalance.clientdata.model.Client
import com.smartbalance.clientdata.model.ClientRequest
import com.smartbalance.clientdata.model.PageResponse
import com.smartbalance.clientdata.service.ClientService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/clients")
@Tag(name = "Clients", description = "Client profile management")
class ClientController(private val clientService: ClientService) {

    @PostMapping
    @Operation(
        summary = "Create client profile",
        description = "Creates a new client with username, email, optional phone and branch",
        responses = [
            ApiResponse(responseCode = "201", description = "Client created"),
            ApiResponse(responseCode = "400", description = "Validation error", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "409", description = "Username already exists", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun createClient(@Valid @RequestBody request: ClientRequest): ResponseEntity<Client> {
        val client = clientService.createClient(request)
        return ResponseEntity.status(HttpStatus.CREATED).body(client)
    }

    @GetMapping("/{clientId}")
    @Operation(
        summary = "Get client by ID",
        description = "Returns client profile. Uses Redis cache (5min TTL) with PostgreSQL fallback",
        responses = [
            ApiResponse(responseCode = "200", description = "Client found"),
            ApiResponse(responseCode = "404", description = "Client not found", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getClient(
        @Parameter(description = "Client ID") @PathVariable clientId: Long
    ): ResponseEntity<Client> {
        return ResponseEntity.ok(clientService.getClient(clientId))
    }

    @GetMapping
    @Operation(
        summary = "List clients",
        description = "Returns paginated list of clients, optionally filtered by branch"
    )
    fun listClients(
        @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") page: Int,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "20") size: Int,
        @Parameter(description = "Filter by branch ID") @RequestParam(required = false) branchId: Long?
    ): ResponseEntity<PageResponse<Client>> {
        return ResponseEntity.ok(clientService.listClients(page, size, branchId))
    }

    @PutMapping("/{clientId}")
    @Operation(
        summary = "Update client profile",
        description = "Updates client data and invalidates Redis cache",
        responses = [
            ApiResponse(responseCode = "200", description = "Client updated"),
            ApiResponse(responseCode = "400", description = "Validation error", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Client not found", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun updateClient(
        @Parameter(description = "Client ID") @PathVariable clientId: Long,
        @Valid @RequestBody request: ClientRequest
    ): ResponseEntity<Client> {
        return ResponseEntity.ok(clientService.updateClient(clientId, request))
    }
}
