package com.salat.nabi

import android.content.Context

/** Static religious content shown in the Library tab. Please have the texts reviewed by a scholar before publishing. */
class TextCard(val title: String?, val text: String, val source: String)

class Achievement(val title: String, val desc: String, val unlocked: (Stats.Snapshot) -> Boolean)

object Content {

    val virtues = listOf(
        TextCard(
            "أمر الله تعالى",
            "﴿إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ ۚ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا﴾",
            "سورة الأحزاب، الآية ٥٦"
        ),
        TextCard(
            "عشر صلوات",
            "«مَنْ صَلَّى عَلَيَّ صَلَاةً صَلَّى اللَّهُ عَلَيْهِ بِهَا عَشْرًا»",
            "رواه مسلم"
        ),
        TextCard(
            "الأقرب منزلة",
            "«أَوْلَى النَّاسِ بِي يَوْمَ الْقِيَامَةِ أَكْثَرُهُمْ عَلَيَّ صَلَاةً»",
            "رواه الترمذي"
        ),
        TextCard(
            "كفاية الهمّ ومغفرة الذنب",
            "قال أُبَيّ بن كعب رضي الله عنه: أَجْعَلُ لَكَ صَلَاتِي كُلَّهَا؟ قال ﷺ: «إِذًا تُكْفَى هَمَّكَ، وَيُغْفَرُ لَكَ ذَنْبُكَ»",
            "رواه الترمذي"
        ),
        TextCard(
            "الصلاة يوم الجمعة",
            "«فَأَكْثِرُوا عَلَيَّ مِنَ الصَّلَاةِ فِيهِ، فَإِنَّ صَلَاتَكُمْ مَعْرُوضَةٌ عَلَيَّ»",
            "رواه أبو داود، من حديث أوس بن أوس رضي الله عنه"
        ),
        TextCard(
            "ردّ السلام",
            "«مَا مِنْ أَحَدٍ يُسَلِّمُ عَلَيَّ إِلَّا رَدَّ اللَّهُ عَلَيَّ رُوحِي حَتَّى أَرُدَّ عَلَيْهِ السَّلَامَ»",
            "رواه أبو داود"
        ),
        TextCard(
            "التحذير من الترك",
            "«الْبَخِيلُ الَّذِي مَنْ ذُكِرْتُ عِنْدَهُ فَلَمْ يُصَلِّ عَلَيَّ»",
            "رواه الترمذي"
        )
    )

    val formulas = listOf(
        TextCard(
            "الصلاة الإبراهيمية",
            "اللهم صلِّ على محمدٍ وعلى آل محمد، كما صلَّيتَ على إبراهيمَ وعلى آل إبراهيم، إنك حميدٌ مجيد، اللهم بارك على محمدٍ وعلى آل محمد، كما باركتَ على إبراهيمَ وعلى آل إبراهيم، إنك حميدٌ مجيد",
            "متفق عليه بمعناه"
        ),
        TextCard(
            "صيغة أبي مسعود",
            "اللهم صلِّ على محمدٍ وعلى آل محمد، كما صلَّيتَ على آل إبراهيم، وبارك على محمدٍ وعلى آل محمد، كما باركتَ على آل إبراهيم، في العالمين إنك حميدٌ مجيد",
            "رواه مسلم"
        ),
        TextCard(
            "صيغة الأزواج والذرية",
            "اللهم صلِّ على محمدٍ وعلى أزواجه وذريته، كما صلَّيتَ على آل إبراهيم، وبارك على محمدٍ وعلى أزواجه وذريته، كما باركتَ على آل إبراهيم، إنك حميدٌ مجيد",
            "متفق عليه"
        ),
        TextCard(
            "صيغة «عبدك ورسولك»",
            "اللهم صلِّ على محمدٍ عبدك ورسولك، كما صلَّيتَ على آل إبراهيم، وبارك على محمدٍ وعلى آل محمد، كما باركتَ على آل إبراهيم",
            "رواه البخاري"
        ),
        TextCard(
            "صيغة مختصرة",
            "اللهم صلِّ وسلِّم على نبينا محمد",
            "صيغة شائعة"
        ),
        TextCard(
            "أخصر الصيغ",
            "صلى الله عليه وسلم",
            "امتثالًا لقوله تعالى: ﴿صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا﴾"
        )
    )

    val achievements = listOf(
        Achievement("البداية", "سجّلتَ أول صلاة على النبي ﷺ") { it.total >= 1 },
        Achievement("مئة صلاة", "وصل مجموعك إلى ١٠٠") { it.total >= 100 },
        Achievement("ألف صلاة", "وصل مجموعك إلى ١٠٠٠") { it.total >= 1000 },
        Achievement("عشرة آلاف", "وصل مجموعك إلى ١٠٠٠٠") { it.total >= 10000 },
        Achievement("يوم حافل", "١٠٠ صلاة في يوم واحد") { it.bestDay >= 100 },
        Achievement("يوم مبارك", "١٠٠٠ صلاة في يوم واحد") { it.bestDay >= 1000 },
        Achievement("ثلاثة أيام", "٣ أيام متتالية") { it.bestStreak >= 3 },
        Achievement("أسبوع كامل", "٧ أيام متتالية") { it.bestStreak >= 7 },
        Achievement("شهر من المداومة", "٣٠ يومًا متتاليًا") { it.bestStreak >= 30 },
        Achievement("مئة يوم", "١٠٠ يوم متتالٍ") { it.bestStreak >= 100 },
        Achievement("ملتزم", "سجّلتَ صلواتك في ٣٠ يومًا مختلفًا") { it.daysUsed >= 30 }
    )

    /** Marks newly earned achievements as seen and returns them. */
    fun newlyUnlocked(c: Context): List<Achievement> {
        val snap = Stats.snapshot(c)
        val done = Prefs.achievementsDone(c)
        val fresh = achievements.filter { it.unlocked(snap) && it.title !in done }
        if (fresh.isNotEmpty()) Prefs.setAchievementsDone(c, done + fresh.map { it.title })
        return fresh
    }
}
