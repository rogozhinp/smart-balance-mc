package com.smartbalance.clientdata.controller

import com.smartbalance.clientdata.BaseIntegrationTest
import com.smartbalance.clientdata.model.*
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.*
import org.testng.Assert.*
import org.testng.annotations.Test
import java.math.BigDecimal

class TransactionControllerTest : BaseIntegrationTest() {

    private var clientId: Long = 0
    private var accountId: Long = 0

    @Test(priority = 1)
    fun `setup - create client and account`() {
        val client = restTemplate.exchange(
            "/clients", HttpMethod.POST, HttpEntity(ClientRequest(username = "txn_user", email = "txn@test.com"), adminHeaders()), Client::class.java
        )
        clientId = client.body!!.id

        val account = restTemplate.exchange(
            "/clients/$clientId/accounts", HttpMethod.POST, HttpEntity(AccountRequest(type = AccountType.CHECKING), adminHeaders()), Account::class.java
        )
        accountId = account.body!!.id
    }

    @Test(priority = 2, dependsOnMethods = ["setup - create client and account"])
    fun `POST transaction - records INCOME and updates balance`() {
        val request = TransactionRequest(
            accountId = accountId, amount = BigDecimal("5000.00"),
            type = TransactionType.INCOME, category = "SALARY", description = "Monthly salary"
        )
        val response = restTemplate.exchange("/clients/$clientId/transactions", HttpMethod.POST, HttpEntity(request, adminHeaders()), Transaction::class.java)

        assertEquals(response.statusCode, HttpStatus.CREATED)
        assertEquals(response.body!!.amount.compareTo(BigDecimal("5000.00")), 0)
        assertEquals(response.body!!.type, TransactionType.INCOME)
        assertEquals(response.body!!.category, "SALARY")

        val account = restTemplate.exchange("/accounts/$accountId", HttpMethod.GET, HttpEntity<Unit>(analystHeaders()), Account::class.java)
        assertEquals(account.body!!.balance.compareTo(BigDecimal("5000.00")), 0)
    }

    @Test(priority = 3, dependsOnMethods = ["POST transaction - records INCOME and updates balance"])
    fun `POST transaction - records EXPENSE and subtracts balance`() {
        val request = TransactionRequest(
            accountId = accountId, amount = BigDecimal("1500.00"),
            type = TransactionType.EXPENSE, category = "RENT"
        )
        val response = restTemplate.exchange("/clients/$clientId/transactions", HttpMethod.POST, HttpEntity(request, adminHeaders()), Transaction::class.java)

        assertEquals(response.statusCode, HttpStatus.CREATED)

        val account = restTemplate.exchange("/accounts/$accountId", HttpMethod.GET, HttpEntity<Unit>(analystHeaders()), Account::class.java)
        assertEquals(account.body!!.balance.compareTo(BigDecimal("3500.00")), 0)
    }

    @Test(priority = 4, dependsOnMethods = ["POST transaction - records EXPENSE and subtracts balance"])
    fun `POST transaction - rejects EXPENSE with insufficient balance`() {
        val request = TransactionRequest(
            accountId = accountId, amount = BigDecimal("99999.00"),
            type = TransactionType.EXPENSE, category = "FOOD"
        )
        val response = restTemplate.exchange("/clients/$clientId/transactions", HttpMethod.POST, HttpEntity(request, adminHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.BAD_REQUEST)
    }

    @Test(priority = 5, dependsOnMethods = ["setup - create client and account"])
    fun `POST transaction - rejects wrong account ownership`() {
        val otherClient = restTemplate.exchange(
            "/clients", HttpMethod.POST, HttpEntity(ClientRequest(username = "other_user", email = "other@test.com"), adminHeaders()), Client::class.java
        )
        val otherClientId = otherClient.body!!.id

        val request = TransactionRequest(
            accountId = accountId, amount = BigDecimal("100.00"),
            type = TransactionType.INCOME
        )
        val response = restTemplate.exchange("/clients/$otherClientId/transactions", HttpMethod.POST, HttpEntity(request, adminHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.BAD_REQUEST)
    }

    @Test(priority = 6, dependsOnMethods = ["POST transaction - records EXPENSE and subtracts balance"])
    fun `GET transactions - returns paginated list`() {
        val response = restTemplate.exchange(
            "/clients/$clientId/transactions?page=0&size=10",
            HttpMethod.GET, HttpEntity<Unit>(analystHeaders()),
            object : ParameterizedTypeReference<PageResponse<Transaction>>() {}
        )

        assertEquals(response.statusCode, HttpStatus.OK)
        assertTrue(response.body!!.content.size >= 2)
        assertEquals(response.body!!.page, 0)
    }

    @Test(priority = 7, dependsOnMethods = ["POST transaction - records EXPENSE and subtracts balance"])
    fun `GET transactions - filters by date range`() {
        val response = restTemplate.exchange(
            "/clients/$clientId/transactions?from=2020-01-01&to=2099-12-31",
            HttpMethod.GET, HttpEntity<Unit>(analystHeaders()),
            object : ParameterizedTypeReference<PageResponse<Transaction>>() {}
        )

        assertEquals(response.statusCode, HttpStatus.OK)
        assertTrue(response.body!!.content.isNotEmpty())
    }

    @Test(priority = 8)
    fun `GET transactions - returns 401 without token`() {
        val response = restTemplate.getForEntity("/clients/1/transactions", String::class.java)
        assertEquals(response.statusCode, HttpStatus.UNAUTHORIZED)
    }

    @Test(priority = 9)
    fun `POST transaction - returns 404 for non-existent account`() {
        val request = TransactionRequest(
            accountId = 999999, amount = BigDecimal("100.00"), type = TransactionType.INCOME
        )
        val response = restTemplate.exchange("/clients/$clientId/transactions", HttpMethod.POST, HttpEntity(request, adminHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.NOT_FOUND)
    }
}
