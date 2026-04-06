package com.smartbalance.clientdata.exception

class ClientNotFoundException(id: Long) : RuntimeException("Client not found: $id")
