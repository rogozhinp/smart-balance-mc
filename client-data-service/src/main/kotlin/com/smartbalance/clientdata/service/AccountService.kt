package com.smartbalance.clientdata.service

import com.smartbalance.clientdata.exception.AccountNotFoundException
import com.smartbalance.clientdata.exception.ClientNotFoundException
import com.smartbalance.clientdata.model.Account
import com.smartbalance.clientdata.model.AccountRequest
import com.smartbalance.clientdata.repository.AccountRepository
import com.smartbalance.clientdata.repository.ClientRepository
import org.springframework.stereotype.Service

@Service
class AccountService(
    private val accountRepository: AccountRepository,
    private val clientRepository: ClientRepository
) {

    fun createAccount(clientId: Long, request: AccountRequest): Account {
        clientRepository.findById(clientId)
            ?: throw ClientNotFoundException(clientId)

        return accountRepository.create(
            clientId = clientId,
            type = request.type,
            currency = request.currency
        )
    }

    fun getAccount(id: Long): Account {
        return accountRepository.findById(id)
            ?: throw AccountNotFoundException(id)
    }

    fun getClientAccounts(clientId: Long): List<Account> {
        clientRepository.findById(clientId)
            ?: throw ClientNotFoundException(clientId)

        return accountRepository.findByClientId(clientId)
    }
}
