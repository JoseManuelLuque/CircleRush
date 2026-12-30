package com.jluqgon214.circlerush.domain.model

class RemoteException(
    val code: String,
    cause: Throwable? = null
) : Exception(code, cause)
