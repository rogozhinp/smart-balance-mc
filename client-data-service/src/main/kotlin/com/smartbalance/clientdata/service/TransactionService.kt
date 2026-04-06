package com.smartbalance.clientdata.service

import com.smartbalance.clientdata.event.ClientDataEvent
import com.smartbalance.clientdata.event.EventType
import com.smartbalance.clientdata.exception.AccountNotFoundException
import com.smartbalance.clientdata.exception.AccountOwnershipException
import com.smartbalance.clientdata.exception.ClientNotFoundException
import com.smartbalance.clientdata.exception.InsufficientBalanceException
import com.smartbalance.clientdata.model.PageResponse
import com.smartbalance.clientdata.model.Transaction
import com.smartbalance.clientdata.model.TransactionRequest
import com.smartbalance.clientdata.model.TransactionType
import com.smartbalance.clientdata.repository.AccountRepository
import com.smartbalance.clientdata.repository.ClientRepository
import com.smartbalance.clientdata.repository.TransactionRepository
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

@Service
class TransactionService(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val clientRepository: ClientRepository,
    private val eventPublisher: ApplicationEventPublisher
) {

    @Transactional
    fun recordTransaction(clientId: Long, request: TransactionRequest): Transaction {
        clientRepository.findById(clientId)
            ?: throw ClientNotFoundException(clientId)

        val account = accountRepository.findById(request.accountId)
            ?: throw AccountNotFoundException(request.accountId)

        if (account.clientId != clientId) {
            throw AccountOwnershipException(request.accountId, clientId)
        }

        if (request.type == TransactionType.EXPENSE && account.balance < request.amount) {
            throw InsufficientBalanceException(request.accountId, account.balance, request.amount)
        }

        val delta = when (request.type) {
            TransactionType.INCOME -> request.amount
            TransactionType.EXPENSE -> request.amount.negate()
            TransactionType.TRANSFER -> request.amount.negate()
        }
        transactionRepository.updateAccountBalance(request.accountId, delta)

        val transaction = transactionRepository.create(
            clientId = clientId,
            accountId = request.accountId,
            amount = request.amount,
            type = request.type,
            category = request.category,
            description = request.description
        )

        eventPublisher.publishEvent(ClientDataEvent(clientId, EventType.TRANSACTION_ADDED))
        eventPublisher.publishEvent(ClientDataEvent(clientId, EventType.BALANCE_CHANGED))

        return transaction
    }

    fun getClientTransactions(
        clientId: Long, from: LocalDate?, to: LocalDate?, page: Int, size: Int
    ): PageResponse<Transaction> {
        clientRepository.findById(clientId)
            ?: throw ClientNotFoundException(clientId)

        val transactions = transactionRepository.findByClientId(clientId, from, to, page, size)
        val total = transactionRepository.countByClientId(clientId, from, to)
        val totalPages = if (total == 0L) 0 else ((total + size - 1) / size).toInt()

        return PageResponse(
            content = transactions,
            page = page,
            size = size,
            totalElements = total,
            totalPages = totalPages
        )
    }
}
