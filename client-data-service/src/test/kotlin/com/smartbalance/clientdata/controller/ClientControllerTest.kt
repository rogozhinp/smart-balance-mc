package com.smartbalance.clientdata.controller

import com.smartbalance.clientdata.BaseIntegrationTest
import com.smartbalance.clientdata.model.Client
import com.smartbalance.clientdata.model.ClientRequest
import com.smartbalance.clientdata.model.PageResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.ParameterizedTypeReference
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.http.*
import org.testng.Assert.*
import org.testng.annotations.Test

class ClientControllerTest : BaseIntegrationTest() {

    @Autowired
    lateinit var clientRedisTemplate: RedisTemplate<String, Client>

    private var createdClientId: Long = 0

    @Test(priority = 1)
    fun `POST clients - creates client and returns 201`() {
        val request = ClientRequest(
            username = "john_doe",
            email = "john@example.com",
            phone = "+7-999-123-4567",
            branchId = 1
        )
        val response = restTemplate.exchange("/clients", HttpMethod.POST, HttpEntity(request, adminHeaders()), Client::class.java)

        assertEquals(response.statusCode, HttpStatus.CREATED)
        assertNotNull(response.body)
        assertEquals(response.body!!.username, "john_doe")
        assertEquals(response.body!!.email, "john@example.com")
        assertEquals(response.body!!.phone, "+7-999-123-4567")
        assertEquals(response.body!!.branchId, 1L)
        assertNotNull(response.body!!.createdAt)
        createdClientId = response.body!!.id
    }

    @Test(priority = 2, dependsOnMethods = ["POST clients - creates client and returns 201"])
    fun `POST clients - does not populate cache`() {
        val cached = clientRedisTemplate.opsForValue().get("client:$createdClientId")
        assertNull(cached, "Cache should not be populated on create")
    }

    @Test(priority = 3, dependsOnMethods = ["POST clients - does not populate cache"])
    fun `GET clients by id - cache miss then populates cache`() {
        val response = restTemplate.exchange("/clients/$createdClientId", HttpMethod.GET, HttpEntity<Unit>(analystHeaders()), Client::class.java)
        assertEquals(response.statusCode, HttpStatus.OK)
        assertEquals(response.body!!.username, "john_doe")

        val cached = clientRedisTemplate.opsForValue().get("client:$createdClientId")
        assertNotNull(cached, "Cache should be populated after GET")
        assertEquals(cached!!.username, "john_doe")
    }

    @Test(priority = 4, dependsOnMethods = ["GET clients by id - cache miss then populates cache"])
    fun `GET clients by id - cache hit returns from Redis`() {
        val response = restTemplate.exchange("/clients/$createdClientId", HttpMethod.GET, HttpEntity<Unit>(analystHeaders()), Client::class.java)
        assertEquals(response.statusCode, HttpStatus.OK)
        assertEquals(response.body!!.username, "john_doe")

        val cached = clientRedisTemplate.opsForValue().get("client:$createdClientId")
        assertNotNull(cached)
    }

    @Test(priority = 5, dependsOnMethods = ["GET clients by id - cache hit returns from Redis"])
    fun `PUT clients - updates client and invalidates cache`() {
        val request = ClientRequest(
            username = "john_updated",
            email = "john_new@example.com",
            phone = "+7-999-000-0000",
            branchId = 2
        )
        val response = restTemplate.exchange(
            "/clients/$createdClientId",
            HttpMethod.PUT,
            HttpEntity(request, adminHeaders()),
            Client::class.java
        )

        assertEquals(response.statusCode, HttpStatus.OK)
        assertEquals(response.body!!.username, "john_updated")

        val cached = clientRedisTemplate.opsForValue().get("client:$createdClientId")
        assertNull(cached, "Cache should be invalidated after PUT")
    }

    @Test(priority = 6, dependsOnMethods = ["PUT clients - updates client and invalidates cache"])
    fun `GET clients by id after update - repopulates cache with new data`() {
        val response = restTemplate.exchange("/clients/$createdClientId", HttpMethod.GET, HttpEntity<Unit>(analystHeaders()), Client::class.java)
        assertEquals(response.statusCode, HttpStatus.OK)
        assertEquals(response.body!!.username, "john_updated")

        val cached = clientRedisTemplate.opsForValue().get("client:$createdClientId")
        assertNotNull(cached)
        assertEquals(cached!!.username, "john_updated")
    }

    @Test(priority = 7)
    fun `GET clients - returns paginated list`() {
        val response = restTemplate.exchange(
            "/clients?page=0&size=10",
            HttpMethod.GET,
            HttpEntity<Unit>(analystHeaders()),
            object : ParameterizedTypeReference<PageResponse<Client>>() {}
        )

        assertEquals(response.statusCode, HttpStatus.OK)
        assertTrue(response.body!!.content.isNotEmpty())
        assertEquals(response.body!!.page, 0)
        assertEquals(response.body!!.size, 10)
        assertTrue(response.body!!.totalElements > 0)
    }

    @Test(priority = 8)
    fun `GET clients by id - returns 404 for non-existent`() {
        val response = restTemplate.exchange("/clients/999999", HttpMethod.GET, HttpEntity<Unit>(analystHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.NOT_FOUND)
    }

    @Test(priority = 9)
    fun `POST clients - returns 400 for missing email`() {
        val body = mapOf("username" to "no_email_user")
        val response = restTemplate.exchange("/clients", HttpMethod.POST, HttpEntity(body, adminHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.BAD_REQUEST)
    }

    @Test(priority = 10)
    fun `POST clients - returns 400 for invalid email`() {
        val body = mapOf("username" to "bad_email", "email" to "not-an-email")
        val response = restTemplate.exchange("/clients", HttpMethod.POST, HttpEntity(body, adminHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.BAD_REQUEST)
    }

    @Test(priority = 11)
    fun `POST clients - returns 400 for invalid phone`() {
        val body = mapOf("username" to "bad_phone", "email" to "ok@test.com", "phone" to "abc")
        val response = restTemplate.exchange("/clients", HttpMethod.POST, HttpEntity(body, adminHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.BAD_REQUEST)
    }

    @Test(priority = 12)
    fun `POST clients - returns 409 for duplicate username`() {
        val request = ClientRequest(username = "unique_user", email = "u1@test.com")
        restTemplate.exchange("/clients", HttpMethod.POST, HttpEntity(request, adminHeaders()), Client::class.java)

        val duplicate = ClientRequest(username = "unique_user", email = "u2@test.com")
        val response = restTemplate.exchange("/clients", HttpMethod.POST, HttpEntity(duplicate, adminHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.CONFLICT)
    }

    @Test(priority = 13)
    fun `PUT clients - returns 404 for non-existent`() {
        val request = ClientRequest(username = "ghost", email = "ghost@test.com")
        val response = restTemplate.exchange(
            "/clients/999999",
            HttpMethod.PUT,
            HttpEntity(request, adminHeaders()),
            String::class.java
        )
        assertEquals(response.statusCode, HttpStatus.NOT_FOUND)
    }

    @Test(priority = 14)
    fun `GET clients - returns 401 without token`() {
        val response = restTemplate.getForEntity("/clients/1", String::class.java)
        assertEquals(response.statusCode, HttpStatus.UNAUTHORIZED)
    }

    @Test(priority = 15)
    fun `POST clients - returns 403 for ANALYST role`() {
        val request = ClientRequest(username = "forbidden_user", email = "f@test.com")
        val response = restTemplate.exchange("/clients", HttpMethod.POST, HttpEntity(request, analystHeaders()), String::class.java)
        assertEquals(response.statusCode, HttpStatus.FORBIDDEN)
    }
}
