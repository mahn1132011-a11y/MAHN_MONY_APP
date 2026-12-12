package com.mahn.mony.core.finance

import com.mahn.mony.data.local.db.entities.CategoryEntity

/**
 * محرك التصنيف التلقائي الذكي للمصروفات بناءً على الوصف والملاحظة
 * (يعمل محلياً دون إنترنت بسرعة عالية مع إمكانية التعديل اليدوي قبل الحفظ).
 */
object AutoCategoryClassifier {

    private val keywordRules: List<Pair<String, List<String>>> = listOf(
        "الطعام" to listOf("طعام", "اكل", "أكل", "غداء", "فطور", "عشاء", "خبز", "لحم", "فروج", "مطعم", "شاورما", "فلافل", "بقالة", "خضار", "فواكه", "سندويش", "food", "pizza"),
        "الشراب" to listOf("شراب", "قهوة", "شاي", "عصير", "ماء", "مياه", "كافيه", "نسكافيه", "بيبسي", "كولا", "حليب", "لبن", "coffee", "tea"),
        "المواصلات" to listOf("مواصلات", "تكسي", "تاكسي", "سرفيس", "باص", "بولمان", "بنزين", "مازوت", "كراج", "سيارة", "توصيل", "اجرة", "أجرة", "نقل", "uber"),
        "الملابس" to listOf("ملابس", "لباس", "قميص", "بنطال", "حذاء", "كنزة", "جاكيت", "عباية", "فستان", "ثياب", "بنطلون", "جوارب", "clothes"),
        "الدراسة" to listOf("دراسة", "جامعة", "مدرسة", "كتاب", "دفتر", "قلم", "قرطاسية", "دورة", "معهد", "قسط", "محاضرة", "طبع", "تصوير ورق", "study"),
        "الصحة" to listOf("صحة", "دواء", "صيدلية", "طبيب", "دكتور", "مشفى", "مستشفى", "تحليل", "اشعة", "أشعة", "أسنان", "اسنان", "علاج", "فيتامين"),
        "الترفيه" to listOf("ترفيه", "سينما", "لعبة", "العاب", "ألعاب", "رحلة", "سفر", "حديقة", "نزهة", "ملعب", "مسبح", "تذكرة", "اشتراك لعبة"),
        "المشتريات" to listOf("مشتريات", "تسوق", "سوبرماركت", "مول", "هاتف", "شاحن", "سماعة", "هدية", "ساعة", "اكسسوار", "أغراض"),
        "المنزل" to listOf("منزل", "بيت", "ايجار", "إيجار", "كهرباء", "انترنت", "إنترنت", "واي فاي", "غاز", "تنظيف", "مسحوق", "صيانة", "أثاث", "فواتير")
    )

    fun suggestCategory(note: String, expenseCategories: List<CategoryEntity>): CategoryEntity? {
        if (expenseCategories.isEmpty()) return null
        val normalized = note.trim().lowercase()
        if (normalized.isEmpty()) return null

        for ((targetName, keywords) in keywordRules) {
            if (keywords.any { kw -> normalized.contains(kw) }) {
                val match = expenseCategories.firstOrNull { it.name.contains(targetName) }
                if (match != null) return match
            }
        }
        // بحث مباشر عن اسم أي تصنيف مخصص أضافه المستخدم
        return expenseCategories.firstOrNull { cat ->
            normalized.contains(cat.name.trim().lowercase())
        }
    }
}
