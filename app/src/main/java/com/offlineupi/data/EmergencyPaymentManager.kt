package com.offlineupi.data

import android.content.Context
import com.offlineupi.security.SecurityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class EmergencyPaymentManager(private val context: Context) {
    
    private val securityManager = SecurityManager(context)
    private val prefs = context.getSharedPreferences("emergency_prefs", Context.MODE_PRIVATE)
    
    private val _emergencyContacts = MutableStateFlow<List<EmergencyContact>>(emptyList())
    val emergencyContacts: StateFlow<List<EmergencyContact>> = _emergencyContacts
    
    private val _isEmergencyModeActive = MutableStateFlow(false)
    val isEmergencyModeActive: StateFlow<Boolean> = _isEmergencyModeActive
    
    companion object {
        private const val EMERGENCY_LIMIT = 10000.0
        private const val MAX_EMERGENCY_TRANSACTIONS = 3
        private const val EMERGENCY_WINDOW = 24 * 60 * 60 * 1000 // 24 hours
    }
    
    init {
        loadEmergencyContacts()
    }
    
    fun activateEmergencyMode() {
        _isEmergencyModeActive.value = true
    }
    
    fun deactivateEmergencyMode() {
        _isEmergencyModeActive.value = false
    }
    
    fun addEmergencyContact(contact: EmergencyContact) {
        val currentList = _emergencyContacts.value.toMutableList()
        currentList.add(contact)
        _emergencyContacts.value = currentList
        saveEmergencyContacts()
    }
    
    fun removeEmergencyContact(contactId: String) {
        val currentList = _emergencyContacts.value.toMutableList()
        currentList.removeAll { it.id == contactId }
        _emergencyContacts.value = currentList
        saveEmergencyContacts()
    }
    
    fun canMakeEmergencyPayment(amount: Double): EmergencyCheckResult {
        // Check if emergency mode is enabled
        if (!_isEmergencyModeActive.value) {
            return EmergencyCheckResult(
                allowed = false,
                reason = "Emergency mode is not active"
            )
        }
        
        // Check amount limit
        if (amount > EMERGENCY_LIMIT) {
            return EmergencyCheckResult(
                allowed = false,
                reason = "Emergency payments limited to ₹${EMERGENCY_LIMIT}"
            )
        }
        
        // Check transaction count
        val emergencyCount = getEmergencyTransactionCount()
        if (emergencyCount >= MAX_EMERGENCY_TRANSACTIONS) {
            return EmergencyCheckResult(
                allowed = false,
                reason = "Maximum $MAX_EMERGENCY_TRANSACTIONS emergency transactions per 24 hours"
            )
        }
        
        // Check for suspicious activity
        val suspiciousCheck = securityManager.isTransactionSuspicious(
            amount = amount,
            recipient = "EMERGENCY",
            isOffline = true
        )
        
        if (suspiciousCheck.isSuspicious && suspiciousCheck.riskScore > 0.8f) {
            return EmergencyCheckResult(
                allowed = false,
                reason = "Transaction flagged as suspicious: ${suspiciousCheck.reason}"
            )
        }
        
        return EmergencyCheckResult(allowed = true)
    }
    
    fun initiateEmergencyPayment(
        contact: EmergencyContact,
        amount: Double,
        reason: String = "Emergency"
    ): EmergencyPaymentResult {
        val checkResult = canMakeEmergencyPayment(amount)
        
        if (!checkResult.allowed) {
            return EmergencyPaymentResult(
                success = false,
                error = checkResult.reason
            )
        }
        
        // Record emergency transaction
        recordEmergencyTransaction(amount)
        
        return EmergencyPaymentResult(
            success = true,
            transactionId = java.util.UUID.randomUUID().toString(),
            message = "Emergency payment of ₹$amount initiated to ${contact.name}"
        )
    }
    
    fun getEmergencyContactsByPriority(): List<EmergencyContact> {
        return _emergencyContacts.value.sortedByDescending { it.isTrusted }
    }
    
    fun isContactInEmergencyList(mobileNumber: String): Boolean {
        return _emergencyContacts.value.any { it.mobileNumber == mobileNumber }
    }
    
    private fun getEmergencyTransactionCount(): Int {
        val currentTime = System.currentTimeMillis()
        val windowStart = currentTime - EMERGENCY_WINDOW
        
        return prefs.getStringSet("emergency_transactions", emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.count { it > windowStart }
            ?: 0
    }
    
    private fun recordEmergencyTransaction(amount: Double) {
        val currentTime = System.currentTimeMillis()
        val transactions = prefs.getStringSet("emergency_transactions", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
        transactions.add(currentTime.toString())
        
        // Clean old transactions
        val windowStart = currentTime - EMERGENCY_WINDOW
        transactions.removeAll { (it.toLongOrNull() ?: 0) < windowStart }
        
        prefs.edit()
            .putStringSet("emergency_transactions", transactions)
            .putString("last_emergency_amount", amount.toString())
            .putLong("last_emergency_time", currentTime)
            .apply()
    }
    
    private fun loadEmergencyContacts() {
        // Load from preferences or database
        // For now, return empty list
        _emergencyContacts.value = emptyList()
    }
    
    private fun saveEmergencyContacts() {
        // Save to preferences or database
    }
    
    fun triggerPanicButton() {
        // Send SOS message to all emergency contacts
        _emergencyContacts.value.forEach { contact ->
            sendSosMessage(contact)
        }
    }
    
    private fun sendSosMessage(contact: EmergencyContact) {
        // In a real implementation, this would send SMS
        // For demo purposes, we just log it
        android.util.Log.d("Emergency", "SOS sent to ${contact.name} at ${contact.mobileNumber}")
    }
}

data class EmergencyCheckResult(
    val allowed: Boolean,
    val reason: String? = null
)

data class EmergencyPaymentResult(
    val success: Boolean,
    val transactionId: String? = null,
    val error: String? = null,
    val message: String? = null
)