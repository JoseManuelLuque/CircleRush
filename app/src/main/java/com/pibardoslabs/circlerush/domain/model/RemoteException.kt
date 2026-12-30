package com.pibardoslabs.circlerush.domain.model

class RemoteException(
    val code: String,
    cause: Throwable? = null
) : Exception(code, cause)
