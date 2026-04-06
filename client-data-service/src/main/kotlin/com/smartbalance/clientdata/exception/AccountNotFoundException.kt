package com.smartbalance.clientdata.exception

class AccountNotFoundException(id: Long) : RuntimeException("Account not found: $id")
