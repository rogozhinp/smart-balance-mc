package com.smartbalance.clientdata.service

import com.smartbalance.clientdata.cache.ClientCacheRepository
import com.smartbalance.clientdata.exception.ClientNotFoundException
import com.smartbalance.clientdata.model.Client
import com.smartbalance.clientdata.model.ClientRequest
import com.smartbalance.clientdata.model.PageResponse
import com.smartbalance.clientdata.repository.ClientRepository
import org.springframework.stereotype.Service

@Service
class ClientService(
    private val clientRepository: ClientRepository,
    private val clientCacheRepository: ClientCacheRepository
) {

    fun createClient(request: ClientRequest): Client {
        return clientRepository.create(
            username = request.username,
            email = request.email,
            phone = request.phone,
            branchId = request.branchId
        )
    }

    fun getClient(id: Long): Client {
        clientCacheRepository.get(id)?.let { return it }

        val client = clientRepository.findById(id)
            ?: throw ClientNotFoundException(id)

        clientCacheRepository.put(client)
        return client
    }

    fun listClients(page: Int, size: Int, branchId: Long?): PageResponse<Client> {
        val clients = clientRepository.findAll(page, size, branchId)
        val total = clientRepository.count(branchId)
        val totalPages = if (total == 0L) 0 else ((total + size - 1) / size).toInt()
        return PageResponse(
            content = clients,
            page = page,
            size = size,
            totalElements = total,
            totalPages = totalPages
        )
    }

    fun updateClient(id: Long, request: ClientRequest): Client {
        val client = clientRepository.update(
            id = id,
            username = request.username,
            email = request.email,
            phone = request.phone,
            branchId = request.branchId
        ) ?: throw ClientNotFoundException(id)

        clientCacheRepository.evict(id)
        return client
    }
}
