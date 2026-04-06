package com.smartbalance.clientdata.controller

import com.smartbalance.clientdata.BaseIntegrationTest
import com.smartbalance.clientdata.model.Account
import com.smartbalance.clientdata.model.AccountRequest
import com.smartbalance.clientdata.model.AccountType
import com.smartbalance.clientdata.model.Client
import com.smartbalance.clientdata.model.ClientRequest
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.*
import org.testng.Assert.*
import org.testng.annotations.Test
import java.math.BigDecimal

class AccountControllerTest : BaseIntegrationTest() {

    private var clientId: Long = 0
    private var accountId: Long = 0

    @Test(priority = 1)
    fun `setup - create client`() {
        val request = ClientRequest(username = "acc_test_user", email = "acc@test.com")
        val response = restTemplate.exchange("/clients", HttpMethod.POST, HttpEntity(request, adminHeaders()), Client::class.java)
        assertEquals(response.statusCode, HttpStatus.CREATED)
        clientId = response.body!!.id
    }

    @Test(priority = 2, dependsOnMethods = ["setup - create client"])
    fun `POST accounts - creates checking account`() {
        val request = AccountRequest(type = AccountType.CHECKING, currency = "RUB")
        val response = restTemplate.exchange("/clients/$clientId/accounts", HttpMethod.POST, HttpEntity(request, adminHeaders()), Account::class.java)

        assertEquals(response.statusCode, HttpStatus.CREATED)
        assertNotNull(response.body)
        assertEquals(response.body!!.clientId, clientId)
        assertEquals(response.body!!.type, AccountType.CHECKING)
        assertEquals(response.body!!.balance.compareTo(BigDecimal.ZERO), 0)
        assertEquals(response.body!!.currency, "RUB")
        accountId = response.body!!.id
    }

    @Test(priority = 3, dependsOnMethods = ["setup - create client"])
    fun `POST accounts - creates savings account with USD`() {
        val request = AccountRequest(type = AccountType.SAVINGS, currency = "USD")
        val response = restTemplate.exchange("/clients/$clientId/accounts", HttpMethod.POST, HttpEntity(request, adminHeaders()), Account::class.java)

        assertEquals(response.statusCode, HttpStatus.CREATED)
        assertEquals(response.body!!.type, AccountType.SAVINGS)
        assertEquals(response.body!!.currency, "USD")
    }

    @Test(priority = 4, dependsOnMethods = ["POST accounts - creates checking account"])
    fun `GET account by id - returns account with balance`() {
        val response = restTemplate.exchange("/accounts/$accountId", HttpMethod.GET, HttpEntity<Unit>(analystHeaders()), Account::class.java)

        assertEquals(response.statusCode, HttpStatus.OK)
        assertEquals(response.body!!.id, accountId)
        assertEquals(response.body!!.type, AccountType.CHECKING)
        assertNotNull(response.body!!.balance)
    }

    @Test(priority = 5, dependsOnMethods = ["POST accounts - creates savings account with USD"])
    fun `GET client accounts - returns list`() {
        val response = restTemplate.exchange(
            "/clients/$clientId/accounts",
            HttpMethod.GET,
            HttpEntity<Unit>(analystHeaders()),
            object : ParameterizedTypeReference<List<Account>>() {}
        )

        assertEquals(response.statusCode, HttpStatus.OK)
        assertEquals(response.body!!.size, 2)
    }

    @Test(priority = 6)
    fun `POST accounts - returns 404 for non-existent client`() {
        val request = AccountRequest(type = AccountType.CHECKING)
        val response = restTemplate.exchange("/clients/999999/accounts", HttpMethod.POST, HttpEntity(request, adminHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.NOT_FOUND)
    }

    @Test(priority = 7)
    fun `GET client accounts - returns 404 for non-existent client`() {
        val response = restTemplate.exchange("/clients/999999/accounts", HttpMethod.GET, HttpEntity<Unit>(analystHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.NOT_FOUND)
    }

    @Test(priority = 8)
    fun `GET account by id - returns 404 for non-existent`() {
        val response = restTemplate.exchange("/accounts/999999", HttpMethod.GET, HttpEntity<Unit>(analystHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.NOT_FOUND)
    }

    @Test(priority = 9)
    fun `POST accounts - returns 400 for invalid currency`() {
        val body = mapOf("type" to "CHECKING", "currency" to "GBP")
        val response = restTemplate.exchange("/clients/$clientId/accounts", HttpMethod.POST, HttpEntity(body, adminHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.BAD_REQUEST)
    }
}
