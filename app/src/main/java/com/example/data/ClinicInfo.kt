package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class DoctorProfile(
    val id: String,
    val nameBn: String,
    val specialtyBn: String,
    val departmentName: String,
    val visitFeeBn: String? = null,
)

object ZamZamClinicInfo {
    const val NAME_BN = "জম জম"
    const val ADDRESS_BN = "৫৬/৪০ কোর্ট স্টেশন রোড, হবিগঞ্জ"
    const val PHONE_DISPLAY_BN = "০১৬১১২০১৪০১"
    const val PHONE_DIAL = "01611201401"

    val doctors: List<DoctorProfile> = listOf(
        DoctorProfile(
            id = "wahidul",
            nameBn = "ডাঃ মোঃ ওয়াহিদুল ইসলাম",
            specialtyBn = "বক্ষব্যাধি, মেডিসিন ও ডায়াবেটিস",
            departmentName = "বক্ষব্যাধি ও মেডিসিন",
            visitFeeBn = "৪০০ টাকা",
        ),
        DoctorProfile(
            id = "mukhlesur",
            nameBn = "ডাঃ মুখলেছুর রহমান শামীম",
            specialtyBn = "নাক-কান-গলা",
            departmentName = "নাক-কান-গলা",
            visitFeeBn = "৮০০ টাকা",
        ),
        DoctorProfile(
            id = "morshed",
            nameBn = "ডাঃ এম. মোর্শেদ",
            specialtyBn = "ইউরোলজি",
            departmentName = "ইউরোলজি",
            visitFeeBn = null,
        ),
        DoctorProfile(
            id = "kamal",
            nameBn = "অধ্যাপক ডাঃ কামাল আহমদ",
            specialtyBn = "নিউরোলজি ও মেডিসিন",
            departmentName = "নিউরোলজি ও মেডিসিন",
            visitFeeBn = "১০০০ টাকা",
        ),
        DoctorProfile(
            id = "wahiduzzaman",
            nameBn = "ডাঃ মোঃ ওয়াহিদুজ্জামান মজুমদার",
            specialtyBn = "শিশুরোগ",
            departmentName = "শিশুরোগ",
            visitFeeBn = "৮০০ টাকা",
        ),
        DoctorProfile(
            id = "moinul",
            nameBn = "ডাঃ মোঃ মঈনুল ইসলাম",
            specialtyBn = "অর্থোপেডিক্স",
            departmentName = "অর্থোপেডিক্স",
            visitFeeBn = null,
        ),
        DoctorProfile(
            id = "mubin",
            nameBn = "ডাঃ মোঃ মুবিন উদ্দিন",
            specialtyBn = "মানসিক রোগ",
            departmentName = "মানসিক রোগ",
            visitFeeBn = "৮০০ টাকা",
        ),
    )

    val clinicDepartments: List<String> = listOf(
        "বক্ষব্যাধি ও মেডিসিন",
        "নাক-কান-গলা",
        "ইউরোলজি",
        "নিউরোলজি ও মেডিসিন",
        "শিশুরোগ",
        "অর্থোপেডিক্স",
        "মানসিক রোগ",
        "ল্যাব",
        "General",
    )
}
