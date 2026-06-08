package com.deltaplax.nettools.core.network

/**
 * Minimal offline OUI (MAC prefix) -> vendor lookup.
 *
 * Ships with a small set of common prefixes for instant, offline results.
 * The architecture allows replacing [prefixes] with the full IEEE OUI registry
 * (bundled as an asset) without touching callers.
 */
object OuiLookup {

    private val prefixes: Map<String, String> = mapOf(
        "FC:FB:FB" to "Cisco", "00:1A:2B" to "Cisco", "00:0C:29" to "VMware",
        "00:50:56" to "VMware", "08:00:27" to "VirtualBox", "B8:27:EB" to "Raspberry Pi",
        "DC:A6:32" to "Raspberry Pi", "E4:5F:01" to "Raspberry Pi",
        "00:1B:63" to "Apple", "AC:DE:48" to "Apple", "F0:18:98" to "Apple",
        "3C:5A:B4" to "Google", "00:1A:11" to "Google", "DA:A1:19" to "Google",
        "00:25:9C" to "Cisco-Linksys", "C8:3A:35" to "Tenda", "50:C7:BF" to "TP-Link",
        "EC:08:6B" to "TP-Link", "00:0C:42" to "MikroTik", "48:8F:5A" to "MikroTik",
        "DC:2C:6E" to "MikroTik", "64:D1:54" to "MikroTik", "B8:69:F4" to "Routerboard",
        "00:15:6D" to "Ubiquiti", "24:A4:3C" to "Ubiquiti", "FC:EC:DA" to "Ubiquiti",
        "00:E0:4C" to "Realtek", "52:54:00" to "QEMU/KVM", "00:16:3E" to "Xen",
        "00:1D:0F" to "Huawei", "00:25:9E" to "Huawei", "48:7B:6B" to "Huawei",
        "00:24:D7" to "Intel", "3C:97:0E" to "Wistron", "F4:F5:E8" to "Google Nest"
    )

    fun vendorFor(mac: String): String? {
        val key = mac.uppercase().split(":").take(3).joinToString(":")
        return prefixes[key]
    }
}
