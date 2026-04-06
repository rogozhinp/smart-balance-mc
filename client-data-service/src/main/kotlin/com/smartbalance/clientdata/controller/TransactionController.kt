package com.smartbalance.clientdata.controller

import com.smartbalance.clientdata.exception.ErrorResponse
import com.smartbalance.clientdata.model.PageResponse
import com.smartbalance.clientdata.model.Transaction
import com.smartbalance.clientdata.model.TransactionRequest
import com.smartbalance.clientdata.service.TransactionService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDate

@RestController
@RequestMapping("/clients/{clientId}/transactions")
@Tag(name = "Transactions", description = "Record and query client transactions (INCOME, EXPENSE, TRANSFER)")
class TransactionController(private val transactionService: TransactionService) {

    @PostMapping
    @Operation(
        summary = "Record a transaction",
        description = "Records a transaction and atomically updates account balance. " +
            "INCOME adds to balance, EXPENSE/TRANSFER subtracts. Validates account ownership and sufficient balance.",
        responses = [
            ApiResponse(responseCode = "201", description = "Transaction recorded"),
            ApiResponse(responseCode = "400", description = "Validation error, insufficient balance, or account ownership mismatch",
                content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Client or account not found",
                content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun recordTransaction(
        @Parameter(description = "Client ID") @PathVariable clientId: Long,
        @Valid @RequestBody request: TransactionRequest
    ): ResponseEntity<Transaction> {
        val transaction = transactionService.recordTransaction(clientId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(transaction)
    }

    @GetMapping
    @Operation(
        summary = "List client transactions",
        description = "Returns paginated transaction history with optional date range filter"
    )
    fun getClientTransactions(
        @Parameter(description = "Client ID") @PathVariable clientId: Long,
        @Parameter(description = "Start date (inclusive, yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
        @Parameter(description = "End date (inclusive, yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
        @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") page: Int,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<PageResponse<Transaction>> {
        return ResponseEntity.ok(transactionService.getClientTransactions(clientId, from, to, page, size))
    }
}
