package com.kenz.ipchecker

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class IpData(
    val ip: String,
    val version: String,
    val hostname: String = NA,
    val asn: String = NA,
    val asnOrg: String = NA,
    val isp: String = NA,
    val org: String = NA,
    val range: String = NA,
    val cidr: String = NA,
    val mobile: Boolean? = null,
    val proxy: Boolean? = null,
    val hosting: Boolean? = null,
    val country: String = NA,
    val countryCode: String = NA,
    val continent: String = NA,
    val region: String = NA,
    val province: String = NA,
    val city: String = NA,
    val district: String = NA,
    val postal: String = NA,
    val lat: String = NA,
    val lon: String = NA,
    val timezone: String = NA,
    val source: String,
    val checkedAt: String
) {
    private fun yn(b: Boolean?) = when (b) {
        true -> "YA"
        false -> "TIDAK"
        null -> "Tidak tersedia dari sumber ini"
    }

    private fun connType() = when {
        mobile == true -> "Mobile / Cellular"
        hosting == true -> "Hosting / Datacenter"
        mobile == false && hosting == false -> "Fixed / Residential / Business (estimasi)"
        else -> NA
    }

    fun sections(): List<Pair<String, List<Pair<String, String>>>> = listOf(
        "INFO IP" to listOf(
            "IP Address" to ip, "IP Version" to version, "Hostname" to hostname,
            "Waktu Pemeriksaan" to checkedAt, "Sumber Data" to source
        ),
        "DEVICE INFO" to listOf(
            "Connection Type" to connType(),
            "Mobile Network Detection" to yn(mobile)
        ),
        "INFO DAERAH" to listOf(
            "Country" to country, "Country Code" to countryCode, "Continent" to continent,
            "Region" to region, "Province" to province, "City" to city, "District" to district,
            "Postal Code" to postal, "Latitude" to lat, "Longitude" to lon, "Timezone" to timezone
        ),
        "NETWORK INFORMATION" to listOf(
            "IP Address" to ip, "Organization" to org,
            "Network Range" to range, "CIDR" to cidr
        ),
        "ASN INFORMATION" to listOf("ASN Number" to asn, "ASN Organization" to asnOrg),
        "ISP INFORMATION" to listOf(
            "ISP Name" to isp, "ASN" to asn, "ASN Organization" to asnOrg,
            "Network Owner" to (if (asnOrg != NA) asnOrg else org),
            "Internet Provider" to isp
        ),
        "SECURITY INFORMATION" to listOf(
            "Proxy Detection" to yn(proxy),
            "VPN Detection" to (if (proxy == null) yn(null) else yn(proxy) + " (digabung dengan proxy/Tor oleh sumber)"),
            "Hosting Detection" to yn(hosting),
            "Catatan" to "Lokasi hanya estimasi, bukan alamat rumah. Akurasi tidak dijamin."
        )
    )

    fun asnRows(): List<Pair<String, String>> = listOf(
        "ASN Number" to asn, "ASN Name" to asnOrg, "ISP" to isp, "Organization" to org,
        "Network Prefix" to cidr, "Country" to country, "Data Source" to source
    )

    fun toReport(): String = buildString {
        appendLine("KENZ IP CHECKER V2")
        appendLine("=".repeat(32))
        sections().forEach { (title, rows) ->
            appendLine(); appendLine("[$title]")
            rows.forEach { (k, v) -> appendLine("$k: $v") }
        }
    }

    companion object { const val NA = "N/A" }
}

object IpLookup {
    private val IPV4 = Regex("^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$")

    /** @return 4, 6, atau null bila format tidak valid */
    fun validate(s: String): Int? {
        if (IPV4.matches(s)) return 4
        if (s.contains(':') && s.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' }) {
            return try {
                if (InetAddress.getByName(s) is Inet6Address) 6 else null
            } catch (e: Exception) { null }
        }
        return null
    }

    private fun http(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 8000
        c.setRequestProperty("User-Agent", "KenzIPChecker/2.0")
        c.setRequestProperty("Accept", "application/json")
        try {
            val code = c.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }

    private fun JSONObject.str(k: String): String? =
        if (has(k) && !isNull(k)) optString(k).trim().takeIf { it.isNotEmpty() } else null

    private fun now() = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())

    private fun base(ip: String) = IpData(ip = ip, version = "IPv${validate(ip) ?: "?"}", source = "", checkedAt = now())

    // ---- Sumber 1: ip-api.com (punya flag proxy/hosting/mobile) ----
    private fun ipApi(ip: String): IpData {
        val f = "status,message,continent,continentCode,country,countryCode,region,regionName,city,district,zip,lat,lon,timezone,isp,org,as,asname,mobile,proxy,hosting,query"
        val j = JSONObject(http("http://ip-api.com/json/$ip?fields=$f"))
        if (j.str("status") != "success") throw IOException(j.str("message") ?: "gagal")
        val asField = j.str("as")
        return base(ip).copy(
            asn = asField?.substringBefore(' ') ?: IpData.NA,
            asnOrg = j.str("asname") ?: asField?.substringAfter(' ', "")?.takeIf { it.isNotEmpty() } ?: IpData.NA,
            isp = j.str("isp") ?: IpData.NA, org = j.str("org") ?: IpData.NA,
            mobile = if (j.has("mobile")) j.optBoolean("mobile") else null,
            proxy = if (j.has("proxy")) j.optBoolean("proxy") else null,
            hosting = if (j.has("hosting")) j.optBoolean("hosting") else null,
            country = j.str("country") ?: IpData.NA, countryCode = j.str("countryCode") ?: IpData.NA,
            continent = j.str("continent") ?: IpData.NA,
            region = j.str("region") ?: IpData.NA, province = j.str("regionName") ?: IpData.NA,
            city = j.str("city") ?: IpData.NA, district = j.str("district") ?: IpData.NA,
            postal = j.str("zip") ?: IpData.NA,
            lat = j.str("lat") ?: IpData.NA, lon = j.str("lon") ?: IpData.NA,
            timezone = j.str("timezone") ?: IpData.NA, source = "ip-api.com"
        )
    }

    // ---- Fallback 1: ipwho.is ----
    private fun ipWho(ip: String): IpData {
        val j = JSONObject(http("https://ipwho.is/$ip"))
        if (!j.optBoolean("success", false)) throw IOException(j.str("message") ?: "gagal")
        val c = j.optJSONObject("connection")
        val asnNum = c?.str("asn")
        return base(ip).copy(
            asn = asnNum?.let { "AS$it" } ?: IpData.NA,
            asnOrg = c?.str("org") ?: IpData.NA, isp = c?.str("isp") ?: IpData.NA,
            org = c?.str("org") ?: IpData.NA,
            country = j.str("country") ?: IpData.NA, countryCode = j.str("country_code") ?: IpData.NA,
            continent = j.str("continent") ?: IpData.NA,
            region = j.str("region_code") ?: IpData.NA, province = j.str("region") ?: IpData.NA,
            city = j.str("city") ?: IpData.NA, postal = j.str("postal") ?: IpData.NA,
            lat = j.str("latitude") ?: IpData.NA, lon = j.str("longitude") ?: IpData.NA,
            timezone = j.optJSONObject("timezone")?.str("id") ?: IpData.NA, source = "ipwho.is"
        )
    }

    // ---- Fallback 2: ipapi.co ----
    private fun ipapiCo(ip: String): IpData {
        val j = JSONObject(http("https://ipapi.co/$ip/json/"))
        if (j.optBoolean("error", false)) throw IOException(j.str("reason") ?: "gagal")
        return base(ip).copy(
            asn = j.str("asn") ?: IpData.NA, asnOrg = j.str("org") ?: IpData.NA,
            isp = j.str("org") ?: IpData.NA, org = j.str("org") ?: IpData.NA,
            cidr = j.str("network") ?: IpData.NA, range = j.str("network") ?: IpData.NA,
            country = j.str("country_name") ?: IpData.NA, countryCode = j.str("country_code") ?: IpData.NA,
            continent = j.str("continent_code") ?: IpData.NA,
            region = j.str("region_code") ?: IpData.NA, province = j.str("region") ?: IpData.NA,
            city = j.str("city") ?: IpData.NA, postal = j.str("postal") ?: IpData.NA,
            lat = j.str("latitude") ?: IpData.NA, lon = j.str("longitude") ?: IpData.NA,
            timezone = j.str("timezone") ?: IpData.NA, source = "ipapi.co"
        )
    }

    // ---- Pengayaan prefix/CIDR/ASN: RIPEstat ----
    private fun ripeEnrich(d: IpData): IpData {
        val j = JSONObject(http("https://stat.ripe.net/data/prefix-overview/data.json?resource=${d.ip}")).getJSONObject("data")
        val prefix = j.str("resource") ?: return d
        val asns = j.optJSONArray("asns")
        var out = d.copy(cidr = prefix, range = if (d.version == "IPv4") v4Range(prefix) else prefix)
        if (asns != null && asns.length() > 0) {
            val a = asns.getJSONObject(0)
            if (out.asn == IpData.NA) out = out.copy(asn = "AS${a.optLong("asn")}")
            if (out.asnOrg == IpData.NA) out = out.copy(asnOrg = a.str("holder") ?: IpData.NA)
        }
        return out.copy(source = out.source + " + RIPEstat")
    }

    private fun v4Range(cidr: String): String = try {
        val (a, l) = cidr.split("/")
        val p = l.toInt()
        val n = a.split(".").fold(0L) { acc, s -> acc * 256 + s.toLong() }
        val mask = if (p == 0) 0L else (0xFFFFFFFFL shl (32 - p)) and 0xFFFFFFFFL
        val s = n and mask
        val e = s or (mask.inv() and 0xFFFFFFFFL)
        fun t(x: Long) = "${(x shr 24) and 255}.${(x shr 16) and 255}.${(x shr 8) and 255}.${x and 255}"
        "${t(s)} - ${t(e)}"
    } catch (e: Exception) { cidr }

    private fun reverseDns(ip: String): String {
        var r = IpData.NA
        val t = Thread {
            try {
                val h = InetAddress.getByName(ip).canonicalHostName
                if (h != ip) r = h
            } catch (_: Exception) { }
        }
        t.isDaemon = true
        t.start()
        t.join(4000)
        return r
    }

    /** Blocking — panggil dari Dispatchers.IO */
    fun lookup(ip: String): IpData {
        val errors = mutableListOf<String>()
        val sources = listOf<Pair<String, (String) -> IpData>>(
            "ip-api.com" to ::ipApi, "ipwho.is" to ::ipWho, "ipapi.co" to ::ipapiCo
        )
        var result: IpData? = null
        for ((name, fn) in sources) {
            try { result = fn(ip); break } catch (e: Exception) { errors += "$name: ${e.message}" }
        }
        var d = result ?: throw IOException(
            "Semua API gagal (IP reserved/privat/dokumentasi tidak punya data publik, atau jaringan bermasalah):\n" + errors.joinToString("\n")
        )
        try { d = ripeEnrich(d) } catch (_: Exception) { }
        return d.copy(hostname = reverseDns(ip))
    }

    /** Deteksi IP publik koneksi pengguna sendiri */
    fun detectMine(): IpData {
        val ip = listOf("https://api64.ipify.org", "https://icanhazip.com").firstNotNullOfOrNull {
            try { http(it).trim().takeIf { v -> validate(v) != null } } catch (e: Exception) { null }
        } ?: throw IOException("Gagal mendeteksi IP publik. Periksa koneksi internet.")
        return lookup(ip)
    }
}
