package com.smartbalance.clientdata.controller

import com.smartbalance.clientdata.exception.ErrorResponse
import com.smartbalance.clientdata.model.Account
import com.smartbalance.clientdata.model.AccountRequest
import com.smartbalance.clientdata.service.AccountService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "Accounts", description = "Client account management (CHECKING, SAVINGS, CREDIT, DEPOSIT)")
class AccountController(private val accountService: AccountService) {

    @PostMapping("/clients/{clientId}/accounts")
    @Operation(
        summary = "Create account for client",
        description = "Creates a new account with zero balance. Types: CHECKING, SAVINGS, CREDIT, DEPOSIT. Currencies: RUB, USD, EUR",
        responses = [
            ApiResponse(responseCode = "201", description = "Account created"),
            ApiResponse(responseCode = "400", description = "Invalid type or currency", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Client not found", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun createAccount(
        @Parameter(description = "Client ID") @PathVariable clientId: Long,
        @Valid @RequestBody request: AccountRequest
    ): ResponseEntity<Account> {
        val account = accountService.createAccount(clientId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(account)
    }

    @GetMapping("/clients/{clientId}/accounts")
    @Operation(
        summary = "List client accounts",
        description = "Returns all accounts belonging to the specified client",
        responses = [
            ApiResponse(responseCode = "200", description = "Account list", content = [Content(array = ArraySchema(schema = Schema(implementation = Account::class)))]),
            ApiResponse(responseCode = "404", description = "Client not found", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getClientAccounts(
        @Parameter(description = "Client ID") @PathVariable clientId: Long
    ): ResponseEntity<List<Account>> {
        return ResponseEntity.ok(accountService.getClientAccounts(clientId))
    }

    @GetMapping("/accounts/{accountId}")
    @Operation(
        summary = "Get account by ID",
        description = "Returns a single account with current balance",
        responses = [
            ApiResponse(responseCode = "200", description = "Account found"),
            ApiResponse(responseCode = "404", description = "Account not found", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getAccount(
        @Parameter(description = "Account ID") @PathVariable accountId: Long
    ): ResponseEntity<Account> {
        return ResponseEntity.ok(accountService.getAccount(accountId))
    }
}
