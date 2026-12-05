package com.starknova.winner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TransferMarketDao {
    @Insert suspend fun insertOffer(offer: TransferOffer): Long
    @Insert suspend fun insertRevision(revision: TransferOfferRevision): Long
    @Insert suspend fun insertContract(contract: PlayerContract): Long
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertLoanAgreement(agreement: LoanAgreement): Long

    @Query("SELECT * FROM transfer_offers WHERE id = :offerId LIMIT 1")
    suspend fun getOffer(offerId: Long): TransferOffer?

    @Query("SELECT * FROM transfer_offers WHERE id = :offerId LIMIT 1")
    fun observeOffer(offerId: Long): kotlinx.coroutines.flow.Flow<TransferOffer?>

    @Query("SELECT COALESCE(MAX(revisionNumber), 0) FROM transfer_offer_revisions WHERE offerId = :offerId")
    suspend fun latestRevisionNumber(offerId: Long): Int

    @Query("SELECT * FROM transfer_offer_revisions WHERE offerId = :offerId ORDER BY revisionNumber")
    fun observeOfferHistory(offerId: Long): kotlinx.coroutines.flow.Flow<List<TransferOfferRevision>>

    @Query("SELECT * FROM loan_agreements WHERE offerId = :offerId LIMIT 1")
    suspend fun getLoanAgreement(offerId: Long): LoanAgreement?

    @Query("UPDATE transfer_offers SET status = :status, updatedAt = :updatedAt WHERE id = :offerId")
    suspend fun updateOfferStatus(offerId: Long, status: String, updatedAt: Long): Int

    @Query("SELECT COUNT(*) FROM player_contracts WHERE playerId = :playerId")
    suspend fun countContracts(playerId: Long): Int

    @Query("SELECT COUNT(*) FROM loan_agreements WHERE offerId = :offerId")
    suspend fun countLoans(offerId: Long): Int

    @Query("SELECT * FROM player_contracts WHERE playerId = :playerId ORDER BY startDate DESC")
    fun observeContracts(playerId: Long): kotlinx.coroutines.flow.Flow<List<PlayerContract>>
}
