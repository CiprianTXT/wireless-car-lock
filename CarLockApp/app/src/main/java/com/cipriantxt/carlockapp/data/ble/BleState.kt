package com.cipriantxt.carlockapp.data.ble

enum class ConnectionState {
    DISCONNECTED, SCANNING, CONNECTING, CONNECTED, BONDED
}

enum class LockState {
    UNKNOWN, LOCKED, UNLOCKED
}
