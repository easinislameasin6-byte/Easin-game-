package com.example.banglaLocalization

object BanglaStrings {
    const val APP_TITLE = "ইয়াসিনের হাট"
    const val YASIN_NAME = "ইয়াসিন"
    const val CURRENCY_SYMBOL = "৳"

    // HUD & Controls
    const val DAY_LABEL = "দিন"
    const val CAPITAL_LABEL = "মূলধন"
    const val REPUTATION_LABEL = "সুনাম"
    const val NEXT_DAY_BTN = "নতুন দিন"
    const val BUSINESS_BTN = "ব্যবসা"
    const val MAP_EDIT_BTN = "ম্যাপ এডিট"
    const val MAP_EDIT_DONE = "সম্পন্ন"
    const val TAP_BUILDING_HINT = "ভবনে ট্যাপ করে কর্মী, রেডিয়াস ও আয় দেখুন"
    const val RESET_WORLD = "রিসেট"

    // Map Edit Tools
    const val EDIT_MODE_TITLE = "ম্যাপ নির্মাণ, রাস্তা ও এডিট মোড"
    const val TOOL_PLACE = "স্থাপনা"
    const val TOOL_PAINT = "রাস্তা/পানি"
    const val TOOL_MOVE = "সরান"
    const val TOOL_REMOVE = "তুলুন"
    const val EXPAND_MAP_BTN = "ম্যাপ বড় করুন"
    const val POPULATION_LABEL = "জনসংখ্যা"
    const val HOUSING_LABEL = "আবাসন"
    const val AUTO_LIFE_ON = "স্বয়ংক্রিয় গ্রাম: চালু"
    const val AUTO_LIFE_OFF = "স্বয়ংক্রিয় গ্রাম: বন্ধ"
    const val SELECT_MOVE_SOURCE = "যে স্থাপনাটি সরাতে চান তাতে ট্যাপ করুন"
    const val SELECT_MOVE_DEST = "এখন নতুন খালি জায়গায় ট্যাপ করুন"
    const val SELECT_REMOVE_TARGET = "মুছে ফেলার জন্য স্থাপনায় ট্যাপ করুন"
    const val CANNOT_BUILD_ON_ROAD = "রাস্তা বা পানিতে স্থাপনা বসানো যাবে না!"
    const val NOT_ENOUGH_MONEY = "পর্যাপ্ত টাকা নেই!"
    const val PLACED_SUCCESS = "নতুন স্থাপনা যুক্ত হয়েছে!"
    const val MOVED_SUCCESS = "স্থাপনা সফলভাবে সরানো হয়েছে!"
    const val REMOVED_SUCCESS = "স্থাপনা সরিয়ে ৫০% খরচ ফেরত পাওয়া গেছে।"

    // Business Labels
    const val BUSINESS_PANEL_TITLE = "ইয়াসিনের ব্যবসা পরিচালনা"
    const val ACTIVE_BUSINESS_TAG = "সক্রিয়"
    const val UNLOCK_BUSINESS = "নতুন ব্যবসা চালু করুন"
    const val UPGRADE_BUSINESS = "ব্যবসা আপগ্রেড"
    const val BUY_CATTLE_TITLE = "গরু-ছাগল কিনুন (খামার)"
    const val MY_LIVESTOCK_TITLE = "খামারের পশু তালিকা"
    const val FEED_ALL_BTN = "সবাইকে খাবার দিন"
    const val SELL_BTN = "বিক্রি করুন"
    const val BUY_BTN = "কিনুন"
    const val DAILY_UPKEEP = "দৈনিক খরচ"
    const val EST_VALUE = "বর্তমান বাজার মূল্য"
    const val PROFIT_LABEL = "লাভ"

    // AI Notice (shown when Firebase AI Logic is not provisioned)
    const val AI_LOCAL_MODE_NOTICE =
        "এআই নোট: Firebase সক্রিয় না থাকায় চরিত্রগুলো এখন অফলাইন স্মার্ট বাংলা সংলাপ ব্যবহার করছে। ডাইনামিক Gemini এআই চ্যাটের জন্য Firebase চালু করুন।"

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBanglaDigits(number: Int): String {
        val str = number.toString()
        val sb = StringBuilder(str.length)
        for (ch in str) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toBanglaDigits(number: Long): String {
        val str = number.toString()
        val sb = StringBuilder(str.length)
        for (ch in str) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatTaka(amount: Int): String {
        val absVal = kotlin.math.abs(amount)
        val raw = absVal.toString()
        // South Asian grouping: 1,23,456
        val grouped = buildString {
            if (raw.length <= 3) {
                append(raw)
            } else {
                val lastThree = raw.takeLast(3)
                val prefix = raw.dropLast(3)
                var i = prefix.length
                val chunks = mutableListOf<String>()
                while (i > 0) {
                    val start = maxOf(0, i - 2)
                    chunks.add(0, prefix.substring(start, i))
                    i = start
                }
                append(chunks.joinToString(","))
                append(",")
                append(lastThree)
            }
        }
        val bangla = buildString {
            if (amount < 0) append('-')
            for (ch in grouped) {
                if (ch in '0'..'9') append(banglaDigits[ch - '0']) else append(ch)
            }
        }
        return "$CURRENCY_SYMBOL$bangla"
    }
}
