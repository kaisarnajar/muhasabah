package com.kaisarnajar.muhasabah.domain

val CALCULATION_METHODS = linkedMapOf(
    1 to "University of Islamic Sciences, Karachi",
    2 to "Islamic Society of North America (ISNA)",
    3 to "Muslim World League (MWL)",
    4 to "Umm Al-Qura University, Makkah",
    5 to "Egyptian General Authority of Survey",
    7 to "Institute of Geophysics, University of Tehran",
    12 to "Union Organisation Islamique de France",
    13 to "Diyanet İşleri Başkanlığı, Turkey",
    14 to "Spiritual Administration of Muslims of Russia",
)

val ASR_TIMINGS = linkedMapOf(0 to "Earlier Asr (shadow factor 1×)", 1 to "Later Asr (shadow factor 2×)")

val GYM_TIMES = linkedMapOf(
    "NONE" to "No Gym",
    "AFTER_FAJR" to "Right after Fajr",
    "BEFORE_OFFICE" to "Before leaving Office",
    "MAGHRIB_TO_ISHA" to "Maghrib to Isha",
    "AFTER_ISHA" to "After Isha",
)
