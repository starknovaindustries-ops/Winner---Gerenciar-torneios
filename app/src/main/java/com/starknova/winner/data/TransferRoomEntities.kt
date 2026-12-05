package com.starknova.winner.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "player_contracts", indices = [Index(value = ["playerId"]), Index(value = ["teamId"])])
data class PlayerContract(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerId: Long,
    val teamId: Long,
    val startDate: Long,
    val endDate: Long,
    val salaryAmountMinor: Long,
    val currencyCode: String,
    val salaryPeriod: String,
    val signingBonusMinor: Long = 0,
    val agentCommissionBasisPoints: Int = 0,
    val releaseClauseAmountMinor: Long? = null,
    val status: String = "ACTIVE",
    val createdAt: Long
)

@Entity(tableName = "transfer_offers", indices = [Index(value = ["playerId"]), Index(value = ["fromTeamId"]), Index(value = ["toTeamId"])])
data class TransferOffer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerId: Long,
    val fromTeamId: Long?,
    val toTeamId: Long,
    val transferType: String,
    val feeAmountMinor: Long,
    val currencyCode: String,
    val status: String = "DRAFT",
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "transfer_offer_revisions",
    indices = [Index(value = ["offerId", "revisionNumber"], unique = true), Index(value = ["offerId"])]
)
data class TransferOfferRevision(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val offerId: Long,
    val revisionNumber: Int,
    val actorTeamId: Long?,
    val feeAmountMinor: Long,
    val currencyCode: String,
    val status: String,
    val message: String = "",
    val createdAt: Long
)

@Entity(tableName = "loan_agreements", indices = [Index(value = ["offerId"], unique = true), Index(value = ["playerId"])])
data class LoanAgreement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val offerId: Long,
    val playerId: Long,
    val parentClubId: Long,
    val borrowingClubId: Long,
    val loanStartDate: Long,
    val loanEndDate: Long,
    val loanFeeAmountMinor: Long,
    val currencyCode: String,
    val parentClubWageShareBasisPoints: Int,
    val borrowingClubWageShareBasisPoints: Int,
    val purchaseClauseType: String = "NONE",
    val purchaseFeeAmountMinor: Long? = null,
    val purchaseConditionKey: String? = null,
    val status: String = "ACTIVE",
    val createdAt: Long
)
