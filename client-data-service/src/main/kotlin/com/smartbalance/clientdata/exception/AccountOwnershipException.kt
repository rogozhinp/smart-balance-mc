package com.smartbalance.clientdata.exception

class AccountOwnershipException(accountId: Long, clientId: Long)
    : RuntimeException("Account $accountId does not belong to client $clientId")
