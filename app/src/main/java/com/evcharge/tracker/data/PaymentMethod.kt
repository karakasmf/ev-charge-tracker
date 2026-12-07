package com.evcharge.tracker.data

enum class PaymentMethod(val label: String) {
    CREDIT_CARD("Kredi Kartı"),
    RFID_CARD("Şarj Kartı (RFID)"),
    MOBILE_APP("Mobil Uygulama"),
    CASH("Nakit"),
    OTHER("Diğer")
}
