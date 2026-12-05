package com.starknova.winner.domain.transfer

data class TransferWindow(
    val opensAtEpochMillis: Long,
    val closesAtEpochMillis: Long
) {
    init {
        require(opensAtEpochMillis > 0) { "A abertura da janela é obrigatória." }
        require(closesAtEpochMillis >= opensAtEpochMillis) {
            "O encerramento da janela não pode anteceder a abertura."
        }
    }
}

/** Uses an inclusive opening/closing interval to avoid timezone-dependent date parsing. */
object TransferWindowPolicy {
    fun isOpen(window: TransferWindow, atEpochMillis: Long): Boolean =
        atEpochMillis in window.opensAtEpochMillis..window.closesAtEpochMillis

    fun requireOpen(window: TransferWindow, registrationAtEpochMillis: Long) {
        require(isOpen(window, registrationAtEpochMillis)) {
            "A janela de transferências está fechada na data solicitada."
        }
    }
}
