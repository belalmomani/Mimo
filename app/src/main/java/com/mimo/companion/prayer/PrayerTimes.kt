package com.mimo.companion.prayer

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

/** مدينة بإحداثياتها (يدوية — لا نفترض أن Android يوفر الأوقات) */
data class City(val nameAr: String, val lat: Double, val lng: Double, val tzId: String)

enum class CalcMethod(val labelAr: String, val fajrAngle: Double, val ishaAngle: Double, val ishaMinutesAfterMaghrib: Int = 0) {
    MWL("رابطة العالم الإسلامي", 18.0, 17.0),
    EGYPT("الهيئة المصرية العامة للمساحة", 19.5, 17.5),
    KARACHI("جامعة العلوم الإسلامية - كراتشي", 18.0, 18.0),
    UMM_AL_QURA("أم القرى - مكة المكرمة", 18.5, 0.0, 90),
    ISNA("أمريكا الشمالية", 15.0, 15.0),
    GULF("منطقة الخليج", 19.5, 0.0, 90)
}

enum class Prayer(val nameAr: String) {
    FAJR("الفجر"), SUNRISE("الشروق"), DHUHR("الظهر"), ASR("العصر"), MAGHRIB("المغرب"), ISHA("العشاء");
    /** الشروق ليس صلاة — لا يُذكَّر به */
    val isPrayer get() = this != SUNRISE
}

object Cities {
    val all = listOf(
        City("عمّان", 31.9454, 35.9284, "Asia/Amman"),
        City("القدس", 31.7683, 35.2137, "Asia/Jerusalem"),
        City("غزة", 31.5017, 34.4668, "Asia/Gaza"),
        City("رام الله", 31.9038, 35.2034, "Asia/Hebron"),
        City("إربد", 32.5556, 35.8469, "Asia/Amman"),
        City("الزرقاء", 32.0728, 36.0880, "Asia/Amman"),
        City("العقبة", 29.5321, 35.0063, "Asia/Amman"),
        City("دمشق", 33.5138, 36.2765, "Asia/Damascus"),
        City("بيروت", 33.8938, 35.5018, "Asia/Beirut"),
        City("بغداد", 33.3152, 44.3661, "Asia/Baghdad"),
        City("القاهرة", 30.0444, 31.2357, "Africa/Cairo"),
        City("الإسكندرية", 31.2001, 29.9187, "Africa/Cairo"),
        City("الرياض", 24.7136, 46.6753, "Asia/Riyadh"),
        City("جدة", 21.4858, 39.1925, "Asia/Riyadh"),
        City("مكة المكرمة", 21.3891, 39.8579, "Asia/Riyadh"),
        City("المدينة المنورة", 24.5247, 39.5692, "Asia/Riyadh"),
        City("الدمام", 26.4207, 50.0888, "Asia/Riyadh"),
        City("دبي", 25.2048, 55.2708, "Asia/Dubai"),
        City("أبوظبي", 24.4539, 54.3773, "Asia/Dubai"),
        City("الدوحة", 25.2854, 51.5310, "Asia/Qatar"),
        City("الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        City("المنامة", 26.2285, 50.5860, "Asia/Bahrain"),
        City("مسقط", 23.5880, 58.3829, "Asia/Muscat"),
        City("صنعاء", 15.3694, 44.1910, "Asia/Aden"),
        City("الخرطوم", 15.5007, 32.5599, "Africa/Khartoum"),
        City("طرابلس", 32.8872, 13.1913, "Africa/Tripoli"),
        City("تونس", 36.8065, 10.1815, "Africa/Tunis"),
        City("الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        City("الرباط", 34.0209, -6.8416, "Africa/Casablanca"),
        City("الدار البيضاء", 33.5731, -7.5898, "Africa/Casablanca"),
        City("إسطنبول", 41.0082, 28.9784, "Europe/Istanbul"),
        City("لندن", 51.5074, -0.1278, "Europe/London"),
        City("نيويورك", 40.7128, -74.0060, "America/New_York"),
    )
}

/**
 * حساب أوقات الصلاة فلكياً (خوارزمية PrayTimes المعروفة).
 * الأوقات حسابية وتقريبية (دقة نحو دقيقة إلى دقيقتين) — تُعرض للمستخدم على هذا الأساس،
 * ويُنصح بمطابقتها مع تقويم الجهة الرسمية في بلده.
 */
object PrayerCalculator {

    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
    private fun fix(a: Double, b: Double): Double { val r = a - b * floor(a / b); return r }

    private fun julian(y: Int, m: Int, d: Int): Double {
        var yy = y; var mm = m
        if (mm <= 2) { yy -= 1; mm += 12 }
        val a = floor(yy / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (yy + 4716)) + floor(30.6001 * (mm + 1)) + d + b - 1524.5
    }

    private data class Sun(val decl: Double, val eqt: Double)

    private fun sunPosition(jd: Double): Sun {
        val d = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0
        val eqt = q / 15.0 - fix(ra, 24.0)
        val decl = deg(asin(sin(rad(e)) * sin(rad(l))))
        return Sun(decl, eqt)
    }

    /** الوقت (بالساعات) الذي تبلغ فيه الشمس زاوية معينة تحت/فوق الأفق */
    private fun hourAngleTime(angle: Double, lat: Double, decl: Double, noon: Double, ccw: Boolean): Double {
        val cosH = (-sin(rad(angle)) - sin(rad(lat)) * sin(rad(decl))) / (cos(rad(lat)) * cos(rad(decl)))
        val h = deg(acos(cosH.coerceIn(-1.0, 1.0))) / 15.0
        return noon + if (ccw) -h else h
    }

    private fun asrTime(decl: Double, lat: Double, noon: Double): Double {
        val factor = 1.0 // الجمهور (الشافعي/المالكي/الحنبلي)
        val angle = -deg(atan(1.0 / (factor + tan(rad(abs(lat - decl))))))
        return hourAngleTime(angle, lat, decl, noon, false)
    }

    /** يُرجع: وقت كل صلاة بالمللي ثانية (UTC epoch) ليوم التقويم المعطى في منطقة المدينة */
    fun compute(city: City, method: CalcMethod, year: Int, month: Int, day: Int): Map<Prayer, Long> {
        val tz = TimeZone.getTimeZone(city.tzId)
        val cal = Calendar.getInstance(tz).apply { clear(); set(year, month - 1, day, 12, 0, 0) }
        val tzOffsetH = tz.getOffset(cal.timeInMillis) / 3_600_000.0

        val jd = julian(year, month, day) - city.lng / (15.0 * 24.0)
        val sun = sunPosition(jd + 0.5)
        val noon = 12.0 + tzOffsetH - city.lng / 15.0 - sun.eqt

        val sunrise = hourAngleTime(0.833, city.lat, sun.decl, noon, true)
        val sunset = hourAngleTime(0.833, city.lat, sun.decl, noon, false)
        val fajr = hourAngleTime(method.fajrAngle, city.lat, sun.decl, noon, true)
        val dhuhr = noon + 1.0 / 60.0   // احتياط دقيقة بعد الزوال
        val asr = asrTime(sun.decl, city.lat, noon)
        val maghrib = sunset + 1.0 / 60.0
        val isha = if (method.ishaMinutesAfterMaghrib > 0) maghrib + method.ishaMinutesAfterMaghrib / 60.0
                   else hourAngleTime(method.ishaAngle, city.lat, sun.decl, noon, false)

        fun toMs(h: Double): Long {
            val hh = fix(h, 24.0)
            val c = Calendar.getInstance(tz).apply { clear(); set(year, month - 1, day, 0, 0, 0) }
            return c.timeInMillis + (hh * 3_600_000.0).roundToLong()
        }
        return linkedMapOf(
            Prayer.FAJR to toMs(fajr),
            Prayer.SUNRISE to toMs(sunrise),
            Prayer.DHUHR to toMs(dhuhr),
            Prayer.ASR to toMs(asr),
            Prayer.MAGHRIB to toMs(maghrib),
            Prayer.ISHA to toMs(isha),
        )
    }

    /** اليوم (بتوقيت المدينة) */
    fun today(city: City, method: CalcMethod, offsetDays: Int = 0): Map<Prayer, Long> {
        val c = Calendar.getInstance(TimeZone.getTimeZone(city.tzId)).apply { add(Calendar.DAY_OF_YEAR, offsetDays) }
        return compute(city, method, c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    /** أقرب صلاة قادمة (تتجاوز للغد عند الحاجة) */
    fun next(city: City, method: CalcMethod, now: Long = System.currentTimeMillis()): Pair<Prayer, Long> {
        for (off in 0..1) {
            val m = today(city, method, off)
            m.entries.filter { it.key.isPrayer && it.value > now }.minByOrNull { it.value }?.let { return it.key to it.value }
        }
        val m = today(city, method, 1)
        return Prayer.FAJR to m.getValue(Prayer.FAJR)
    }
}
